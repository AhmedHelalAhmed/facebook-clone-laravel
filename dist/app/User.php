<?php

namespace App;

use Illuminate\Foundation\Auth\User as Authenticatable;
use Illuminate\Notifications\Notifiable;
use Laravel\Passport\HasApiTokens;

class User extends Authenticatable
{
    use Notifiable, HasApiTokens;

    protected $fillable = [
        'name',
        'email',
        'password',
        'bio',
        'location',
        'website',
        'profession',
        'medical_specialty',
        'avatar',
        'cover',
        'locale',
        'dark_mode',
        'last_seen_at',
        'account_status',
        'suspended_until',
        'ban_reason',
        'default_post_visibility',
        'allow_friend_requests',
        'allow_messages',
        'email_notifications',
    ];

    protected $hidden = [
        'password',
        'remember_token',
    ];

    protected $casts = [
        'email_verified_at' => 'datetime',
        'last_seen_at' => 'datetime',
        'suspended_until' => 'datetime',
        'dark_mode' => 'boolean',
        'allow_friend_requests' => 'boolean',
        'email_notifications' => 'boolean',
    ];

    public function isOnline(): bool
    {
        if (!$this->last_seen_at) {
            return false;
        }
        return $this->last_seen_at->gt(now()->subMinutes(2));
    }

    public function effectiveStatus(): string
    {
        $status = $this->account_status ?: 'active';
        if ($status === 'suspended' && $this->suspended_until && $this->suspended_until->isPast()) {
            return 'active';
        }
        return $status;
    }

    public function isRestricted(): bool
    {
        return in_array($this->effectiveStatus(), ['disabled', 'suspended', 'banned'], true);
    }

    public function friendships()
    {
        return $this->hasMany(Friendship::class, 'user_id');
    }

    public function friendUsers()
    {
        return $this->belongsToMany(User::class, 'friendships', 'user_id', 'friend_id')->withTimestamps();
    }

    public function sentFriendRequests()
    {
        return $this->hasMany(FriendRequest::class, 'sender_id');
    }

    public function receivedFriendRequests()
    {
        return $this->hasMany(FriendRequest::class, 'receiver_id');
    }

    public function posts()
    {
        return $this->hasMany(Post::class);
    }

    public function ownedPages()
    {
        return $this->hasMany(Page::class, 'owner_id');
    }

    public function pageAdminRoles()
    {
        return $this->hasMany(PageAdmin::class, 'user_id');
    }

    public function followedPages()
    {
        return $this->belongsToMany(Page::class, 'page_followers', 'user_id', 'page_id')->withTimestamps();
    }

    public function ownedGroups()
    {
        return $this->hasMany(Group::class, 'owner_id');
    }

    public function groupMemberships()
    {
        return $this->hasMany(GroupMember::class, 'user_id');
    }

    public function groupAdminRoles()
    {
        return $this->hasMany(GroupAdmin::class, 'user_id');
    }

    public function userRoles()
    {
        return $this->hasMany(UserRole::class, 'user_id');
    }

    public function savedPosts()
    {
        return $this->hasMany(SavedPost::class, 'user_id');
    }

    public function blockedUsers()
    {
        return $this->hasMany(UserBlock::class, 'blocker_id');
    }

    public function appNotifications()
    {
        return $this->hasMany(AppNotification::class, 'user_id');
    }

    public function friendIds(): array
    {
        return Friendship::where('user_id', $this->id)
            ->pluck('friend_id')
            ->map(function ($id) {
                return (int) $id;
            })
            ->all();
    }

    public function blockedAndBlockerIds(): array
    {
        $blocked = UserBlock::where('blocker_id', $this->id)->pluck('blocked_id')->all();
        $blockers = UserBlock::where('blocked_id', $this->id)->pluck('blocker_id')->all();
        return array_values(array_unique(array_map('intval', array_merge($blocked, $blockers))));
    }

    public function blockedAllIds(): array
    {
        return $this->blockedAndBlockerIds();
    }

    public function hasBlockedRelationshipWith(int $otherUserId): bool
    {
        return UserBlock::where(function ($q) use ($otherUserId) {
            $q->where('blocker_id', $this->id)->where('blocked_id', $otherUserId);
        })->orWhere(function ($q) use ($otherUserId) {
            $q->where('blocker_id', $otherUserId)->where('blocked_id', $this->id);
        })->exists();
    }

    protected $cachedPlatformRoles = null;

    public function platformRoles(): array
    {
        if ($this->cachedPlatformRoles !== null) {
            return $this->cachedPlatformRoles;
        }

        if (\App\Services\RbacService::isFirstCreatedUser((int) $this->id)) {
            $this->cachedPlatformRoles = ['super_admin'];
            return $this->cachedPlatformRoles;
        }

        if ($this->relationLoaded('userRoles')) {
            $roles = $this->userRoles
                ->where('scope_type', 'platform')
                ->map(function (UserRole $ur) {
                    return ($ur->relationLoaded('role') && $ur->role) ? $ur->role->slug : null;
                })
                ->filter(function ($slug) {
                    return $slug && $slug !== 'super_admin';
                })
                ->values()
                ->all();
            $this->cachedPlatformRoles = $roles;
            return $this->cachedPlatformRoles;
        }

        $roles = UserRole::with('role')
            ->where('user_id', $this->id)
            ->where('scope_type', 'platform')
            ->get()
            ->map(function (UserRole $ur) {
                return $ur->role ? $ur->role->slug : null;
            })
            ->filter(function ($slug) {
                return $slug && $slug !== 'super_admin';
            })
            ->values()
            ->all();

        $this->cachedPlatformRoles = $roles;
        return $this->cachedPlatformRoles;
    }

    public function isSuperAdmin(): bool
    {
        return \App\Services\RbacService::isFirstCreatedUser((int) $this->id);
    }

    public function isPlatformModerator(): bool
    {
        $roles = $this->platformRoles();
        return in_array('super_admin', $roles, true) || in_array('platform_moderator', $roles, true);
    }

    public function isDoctor(): bool
    {
        return ($this->profession ?: 'other') === 'doctor';
    }

    public function toSummaryArray(): array
    {
        $roles = $this->platformRoles();
        $profSlug = $this->profession ?: 'other';
        $profMeta = \App\Services\MedicalAiService::professionMeta($profSlug);
        return [
            'id' => (int) $this->id,
            'name' => $this->name,
            'bio' => $this->bio,
            'location' => $this->location,
            'website' => $this->website,
            'profession' => $profSlug,
            'profession_meta' => $profMeta,
            'medical_specialty' => $this->medical_specialty,
            'is_doctor' => $this->isDoctor(),
            'avatar' => $this->avatar,
            'cover' => $this->cover,
            'locale' => $this->locale ?: 'fr',
            'dark_mode' => (bool) $this->dark_mode,
            'account_status' => $this->effectiveStatus(),
            'suspended_until' => $this->suspended_until ? $this->suspended_until->toIso8601String() : null,
            'default_post_visibility' => $this->default_post_visibility ?: 'public',
            'allow_friend_requests' => $this->allow_friend_requests === null ? true : (bool) $this->allow_friend_requests,
            'allow_messages' => $this->allow_messages ?: 'everyone',
            'email_notifications' => $this->email_notifications === null ? true : (bool) $this->email_notifications,
            'platform_roles' => $roles,
            'is_super_admin' => in_array('super_admin', $roles, true),
            'is_moderator' => in_array('platform_moderator', $roles, true) || in_array('super_admin', $roles, true),
            'is_platform_moderator' => in_array('platform_moderator', $roles, true) || in_array('super_admin', $roles, true),
            'is_online' => $this->isOnline(),
            'last_seen_at' => $this->last_seen_at ? $this->last_seen_at->toIso8601String() : null,
            'joined_at' => $this->created_at ? $this->created_at->toIso8601String() : null,
        ];
    }
}
