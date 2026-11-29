<?php

namespace App\Services;

use App\Group;
use App\GroupAdmin;
use App\GroupMember;
use App\Page;
use App\PageAdmin;
use App\PageRole;
use App\Permission;
use App\Role;
use App\RolePermission;
use App\User;
use App\UserRole;
use Illuminate\Support\Facades\Cache;

class RbacService
{
    private static $bootstrapped = false;
    private static $firstUserIdMemo = null;

    public static function resetRuntimeCache(): void
    {
        self::$bootstrapped = false;
        self::$firstUserIdMemo = null;
        Cache::forget('rbac_bootstrapped_v5');
        Cache::forget('first_created_user_id_v1');
    }

    public static function firstCreatedUserId(): ?int
    {
        if (self::$firstUserIdMemo !== null) {
            return self::$firstUserIdMemo ?: null;
        }

        $id = Cache::remember('first_created_user_id_v1', 300, function () {
            $minId = User::orderBy('id', 'asc')->value('id');
            return $minId ? (int) $minId : 0;
        });

        if (!$id) {
            Cache::forget('first_created_user_id_v1');
            return null;
        }

        self::$firstUserIdMemo = (int) $id;
        return self::$firstUserIdMemo;
    }

    public static function isFirstCreatedUser(int $userId): bool
    {
        $firstId = self::firstCreatedUserId();
        return $firstId !== null && $firstId === $userId;
    }

    public static function ensureBootstrapped(): void
    {
        if (self::$bootstrapped) {
            return;
        }
        self::$bootstrapped = true;

        if (Cache::get('rbac_bootstrapped_v5') === true) {
            return;
        }

        $roleDefs = [
            ['slug' => 'super_admin', 'name' => 'Super Admin', 'scope' => 'platform', 'description' => 'Full platform administration and settings control'],
            ['slug' => 'platform_moderator', 'name' => 'Platform Moderator', 'scope' => 'platform', 'description' => 'Reviews reports, posts, and comments without access to sensitive platform settings'],
            ['slug' => 'regular_user', 'name' => 'Regular User', 'scope' => 'user', 'description' => 'Standard community member'],
            ['slug' => 'page_owner', 'name' => 'Page Owner', 'scope' => 'page', 'description' => 'Full ownership and deletion rights over a Page'],
            ['slug' => 'page_admin', 'name' => 'Page Admin', 'scope' => 'page', 'description' => 'Manages Page posts, comments, followers, roles, and settings'],
            ['slug' => 'page_editor', 'name' => 'Page Editor', 'scope' => 'page', 'description' => 'Creates, edits, pins Page posts and moderates comments'],
            ['slug' => 'group_owner', 'name' => 'Group Owner', 'scope' => 'group', 'description' => 'Full ownership, transfer, and deletion rights over a Group'],
            ['slug' => 'group_admin', 'name' => 'Group Admin', 'scope' => 'group', 'description' => 'Manages Group members, join requests, moderation, and settings'],
            ['slug' => 'group_moderator', 'name' => 'Group Moderator', 'scope' => 'group', 'description' => 'Moderates Group posts, comments, requests, and member reports'],
            ['slug' => 'group_member', 'name' => 'Group Member', 'scope' => 'group', 'description' => 'Approved Group participant'],
        ];

        if (Role::count() < count($roleDefs)) {
            foreach ($roleDefs as $rd) {
                Role::firstOrCreate(['slug' => $rd['slug']], $rd);
            }
        }

        $permDefs = [
            ['slug' => 'platform.dashboard.view', 'name' => 'View Super Admin Overview', 'scope' => 'platform'],
            ['slug' => 'platform.users.manage', 'name' => 'Manage Users & Account Status', 'scope' => 'platform'],
            ['slug' => 'platform.roles.manage', 'name' => 'Assign Platform Roles & Permissions', 'scope' => 'platform'],
            ['slug' => 'platform.content.manage', 'name' => 'Moderate Platform Posts & Comments', 'scope' => 'platform'],
            ['slug' => 'platform.pages.manage', 'name' => 'Review & Manage Pages', 'scope' => 'platform'],
            ['slug' => 'platform.groups.manage', 'name' => 'Review & Manage Groups', 'scope' => 'platform'],
            ['slug' => 'platform.reports.manage', 'name' => 'Review & Resolve Reports', 'scope' => 'platform'],
            ['slug' => 'platform.settings.manage', 'name' => 'Manage Sensitive Platform Settings', 'scope' => 'platform'],
            ['slug' => 'platform.audit.view', 'name' => 'View Administrative Audit Logs', 'scope' => 'platform'],
            ['slug' => 'user.dashboard.manage', 'name' => 'Manage Own Account, Content & Privacy', 'scope' => 'user'],
            ['slug' => 'user.reports.create', 'name' => 'Submit & Track Reports', 'scope' => 'user'],
            ['slug' => 'page.posts.publish', 'name' => 'Publish & Edit Page Posts', 'scope' => 'page'],
            ['slug' => 'page.comments.moderate', 'name' => 'Hide or Delete Page Comments', 'scope' => 'page'],
            ['slug' => 'page.followers.manage', 'name' => 'Manage & Block Page Followers', 'scope' => 'page'],
            ['slug' => 'page.roles.manage', 'name' => 'Assign Page Admins & Editors', 'scope' => 'page'],
            ['slug' => 'page.settings.manage', 'name' => 'Edit Page Settings & Visibility', 'scope' => 'page'],
            ['slug' => 'page.delete', 'name' => 'Delete Page', 'scope' => 'page'],
            ['slug' => 'group.posts.moderate', 'name' => 'Approve, Pin & Moderate Group Posts', 'scope' => 'group'],
            ['slug' => 'group.members.manage', 'name' => 'Approve, Invite, Remove & Ban Members', 'scope' => 'group'],
            ['slug' => 'group.roles.manage', 'name' => 'Assign Group Admins & Moderators', 'scope' => 'group'],
            ['slug' => 'group.settings.manage', 'name' => 'Update Group Privacy & Posting Rules', 'scope' => 'group'],
            ['slug' => 'group.delete_or_transfer', 'name' => 'Delete Group or Transfer Ownership', 'scope' => 'group'],
        ];

        if (Permission::count() < count($permDefs)) {
            foreach ($permDefs as $pd) {
                Permission::firstOrCreate(['slug' => $pd['slug']], $pd);
            }

            $allRoles = Role::all()->keyBy('slug');
            $allPerms = Permission::all()->keyBy('slug');

            $matrix = [
                'super_admin' => array_keys($allPerms->all()),
                'platform_moderator' => ['platform.content.manage', 'platform.reports.manage'],
                'regular_user' => ['user.dashboard.manage', 'user.reports.create'],
                'page_owner' => ['page.posts.publish', 'page.comments.moderate', 'page.followers.manage', 'page.roles.manage', 'page.settings.manage', 'page.delete'],
                'page_admin' => ['page.posts.publish', 'page.comments.moderate', 'page.followers.manage', 'page.roles.manage', 'page.settings.manage'],
                'page_editor' => ['page.posts.publish', 'page.comments.moderate'],
                'group_owner' => ['group.posts.moderate', 'group.members.manage', 'group.roles.manage', 'group.settings.manage', 'group.delete_or_transfer'],
                'group_admin' => ['group.posts.moderate', 'group.members.manage', 'group.roles.manage', 'group.settings.manage'],
                'group_moderator' => ['group.posts.moderate', 'group.members.manage'],
                'group_member' => [],
            ];

            foreach ($matrix as $roleSlug => $permSlugs) {
                $role = $allRoles->get($roleSlug);
                if (!$role) {
                    continue;
                }
                foreach ($permSlugs as $ps) {
                    $perm = $allPerms->get($ps);
                    if ($perm) {
                        RolePermission::firstOrCreate([
                            'role_id' => $role->id,
                            'permission_id' => $perm->id,
                        ]);
                    }
                }
            }
        }

        if (PageRole::count() === 0) {
            PageRole::firstOrCreate(['slug' => 'owner'], [
                'name' => 'Page Owner',
                'permissions' => ['publish', 'moderate_comments', 'manage_followers', 'manage_roles', 'manage_settings', 'delete_page'],
            ]);
            PageRole::firstOrCreate(['slug' => 'admin'], [
                'name' => 'Page Admin',
                'permissions' => ['publish', 'moderate_comments', 'manage_followers', 'manage_roles', 'manage_settings'],
            ]);
            PageRole::firstOrCreate(['slug' => 'editor'], [
                'name' => 'Page Editor',
                'permissions' => ['publish', 'moderate_comments'],
            ]);
            PageRole::firstOrCreate(['slug' => 'moderator'], [
                'name' => 'Page Moderator',
                'permissions' => ['moderate_comments', 'manage_followers'],
            ]);
        }

        // Enforce strictly: ONLY the very first created user holds super_admin!
        self::enforceExclusiveFirstUserAdmin();

        Cache::forever('rbac_bootstrapped_v5', true);
    }

    public static function enforceExclusiveFirstUserAdmin(): void
    {
        $superRole = Role::where('slug', 'super_admin')->first();
        if (!$superRole) {
            return;
        }

        $firstUser = User::orderBy('id', 'asc')->first();
        if ($firstUser) {
            self::$firstUserIdMemo = (int) $firstUser->id;
            Cache::put('first_created_user_id_v1', (int) $firstUser->id, 300);

            UserRole::firstOrCreate([
                'user_id' => $firstUser->id,
                'role_id' => $superRole->id,
                'scope_type' => 'platform',
                'scope_id' => 0,
            ]);

            UserRole::where('role_id', $superRole->id)
                ->where('scope_type', 'platform')
                ->where('user_id', '!=', $firstUser->id)
                ->delete();
        }
    }

    public static function isOpenSuperAdminUnlocked(): bool
    {
        return false;
    }

    public static function lockSuperAdminForever(User $owner): void
    {
        self::ensureBootstrapped();
        self::enforceExclusiveFirstUserAdmin();
    }

    public static function ensureUserDefaultRole(User $user): void
    {
        self::ensureBootstrapped();
        $regRole = Role::where('slug', 'regular_user')->first();
        if ($regRole) {
            UserRole::firstOrCreate([
                'user_id' => $user->id,
                'role_id' => $regRole->id,
                'scope_type' => 'user',
                'scope_id' => 0,
            ]);
        }

        // Grant super_admin ONLY if this is the very first created account on the platform
        $firstId = self::firstCreatedUserId();
        if ($firstId !== null && (int) $user->id === $firstId) {
            $superRole = Role::where('slug', 'super_admin')->first();
            if ($superRole) {
                UserRole::firstOrCreate([
                    'user_id' => $user->id,
                    'role_id' => $superRole->id,
                    'scope_type' => 'platform',
                    'scope_id' => 0,
                ]);
            }
        }
    }

    public static function setPlatformRole(User $target, string $roleSlug, ?int $assignedBy = null): void
    {
        self::ensureBootstrapped();

        // Protect first created account: always keeps super_admin
        if (self::isFirstCreatedUser((int) $target->id)) {
            return;
        }

        // Prevent granting super_admin to any other user (super_admin stays strictly on first created account)
        if ($roleSlug === 'super_admin') {
            $roleSlug = 'platform_moderator';
        }

        $platformRoleIds = Role::where('scope', 'platform')->pluck('id')->all();
        UserRole::where('user_id', $target->id)
            ->where('scope_type', 'platform')
            ->whereIn('role_id', $platformRoleIds)
            ->delete();

        if ($roleSlug === 'platform_moderator') {
            $role = Role::where('slug', 'platform_moderator')->first();
            if ($role) {
                UserRole::firstOrCreate([
                    'user_id' => $target->id,
                    'role_id' => $role->id,
                    'scope_type' => 'platform',
                    'scope_id' => 0,
                ], [
                    'assigned_by' => $assignedBy,
                ]);
            }
        }
    }

    public static function pageRole(?User $user, Page $page): ?string
    {
        if (!$user) {
            return null;
        }
        if ((int) $page->owner_id === (int) $user->id) {
            return 'owner';
        }
        $admin = PageAdmin::where('page_id', $page->id)
            ->where('user_id', $user->id)
            ->first();
        return $admin ? $admin->role : null;
    }

    public static function canManagePage(?User $user, Page $page, string $capability = 'view'): bool
    {
        if (!$user) {
            return false;
        }
        if ($user->isSuperAdmin()) {
            return true;
        }
        $role = self::pageRole($user, $page);
        if (!$role) {
            return false;
        }
        if ($role === 'owner') {
            return true;
        }
        $map = [
            'admin' => ['view', 'publish', 'moderate', 'followers', 'roles', 'settings'],
            'editor' => ['view', 'publish', 'moderate'],
            'moderator' => ['view', 'moderate', 'followers'],
        ];
        return in_array($capability, $map[$role] ?? [], true);
    }

    public static function groupRole(?User $user, Group $group): ?string
    {
        if (!$user) {
            return null;
        }
        if ((int) $group->owner_id === (int) $user->id) {
            return 'owner';
        }
        $ga = GroupAdmin::where('group_id', $group->id)
            ->where('user_id', $user->id)
            ->first();
        if ($ga) {
            return $ga->role;
        }
        $gm = GroupMember::where('group_id', $group->id)
            ->where('user_id', $user->id)
            ->where('status', 'approved')
            ->first();
        return $gm ? $gm->role : null;
    }

    public static function canManageGroup(?User $user, Group $group, string $capability = 'view'): bool
    {
        if (!$user) {
            return false;
        }
        if ($user->isSuperAdmin()) {
            return true;
        }
        $role = self::groupRole($user, $group);
        if (!$role || $role === 'member') {
            return false;
        }
        if ($role === 'owner') {
            return true;
        }
        $map = [
            'admin' => ['view', 'posts', 'members', 'requests', 'roles', 'settings'],
            'moderator' => ['view', 'posts', 'members', 'requests'],
        ];
        return in_array($capability, $map[$role] ?? [], true);
    }
}
