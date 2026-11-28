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
        'avatar',
        'cover',
        'locale',
        'dark_mode',
        'last_seen_at',
    ];

    protected $hidden = [
        'password',
        'remember_token',
    ];

    protected $casts = [
        'email_verified_at' => 'datetime',
        'last_seen_at' => 'datetime',
        'dark_mode' => 'boolean',
    ];

    public function isOnline(): bool
    {
        if (!$this->last_seen_at) {
            return false;
        }
        return $this->last_seen_at->gt(now()->subMinutes(2));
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

    public function toSummaryArray(): array
    {
        return [
            'id' => (int) $this->id,
            'name' => $this->name,
            'bio' => $this->bio,
            'location' => $this->location,
            'website' => $this->website,
            'avatar' => $this->avatar,
            'cover' => $this->cover,
            'locale' => $this->locale ?: 'fr',
            'dark_mode' => (bool) $this->dark_mode,
            'is_online' => $this->isOnline(),
            'last_seen_at' => $this->last_seen_at ? $this->last_seen_at->toIso8601String() : null,
            'joined_at' => $this->created_at ? $this->created_at->toIso8601String() : null,
        ];
    }
}
