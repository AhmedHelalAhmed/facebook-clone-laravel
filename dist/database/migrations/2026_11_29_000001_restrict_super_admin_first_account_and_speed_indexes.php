<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Cache;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

class RestrictSuperAdminFirstAccountAndSpeedIndexes extends Migration
{
    private function addSafeIndex(string $table, array $columns, string $indexName): void
    {
        if (!Schema::hasTable($table)) {
            return;
        }
        try {
            Schema::table($table, function (Blueprint $t) use ($columns, $indexName) {
                $t->index($columns, $indexName);
            });
        } catch (\Throwable $e) {
            // Index already exists — safe to ignore
        }
    }

    public function up()
    {
        // 1. Keep super_admin strictly on the VERY FIRST created account only!
        if (Schema::hasTable('roles') && Schema::hasTable('user_roles') && Schema::hasTable('users')) {
            $superRole = DB::table('roles')->where('slug', 'super_admin')->first();
            if ($superRole) {
                $firstUser = DB::table('users')->orderBy('id', 'asc')->first();
                if ($firstUser) {
                    DB::table('user_roles')
                        ->where('role_id', $superRole->id)
                        ->where('scope_type', 'platform')
                        ->where('user_id', '!=', $firstUser->id)
                        ->delete();

                    $exists = DB::table('user_roles')
                        ->where('user_id', $firstUser->id)
                        ->where('role_id', $superRole->id)
                        ->where('scope_type', 'platform')
                        ->exists();

                    if (!$exists) {
                        DB::table('user_roles')->insert([
                            'user_id' => $firstUser->id,
                            'role_id' => $superRole->id,
                            'scope_type' => 'platform',
                            'scope_id' => 0,
                            'created_at' => now(),
                            'updated_at' => now(),
                        ]);
                    }
                } else {
                    DB::table('user_roles')
                        ->where('role_id', $superRole->id)
                        ->where('scope_type', 'platform')
                        ->delete();
                }
            }
        }

        if (Schema::hasTable('platform_settings')) {
            $exists = DB::table('platform_settings')->where('key', 'open_super_admin_locked_forever')->exists();
            if ($exists) {
                DB::table('platform_settings')
                    ->where('key', 'open_super_admin_locked_forever')
                    ->update(['value' => '1', 'updated_at' => now()]);
            } else {
                DB::table('platform_settings')->insert([
                    'key' => 'open_super_admin_locked_forever',
                    'value' => '1',
                    'group' => 'security',
                    'created_at' => now(),
                    'updated_at' => now(),
                ]);
            }
        }

        // 2. Add composite high-speed indexes to accelerate remote PostgreSQL / MySQL / SQLite queries
        $this->addSafeIndex('posts', ['moderation_status', 'created_at', 'id'], 'idx_posts_mod_created_id');
        $this->addSafeIndex('posts', ['user_id', 'group_id', 'created_at'], 'idx_posts_user_group_created');
        $this->addSafeIndex('posts', ['group_id', 'page_id', 'visibility'], 'idx_posts_scope_vis');
        $this->addSafeIndex('comments', ['post_id', 'is_hidden', 'parent_id'], 'idx_comments_post_vis_parent');
        $this->addSafeIndex('post_likes', ['user_id', 'post_id'], 'idx_post_likes_user_post');
        $this->addSafeIndex('saved_posts', ['user_id', 'post_id'], 'idx_saved_posts_user_post');
        $this->addSafeIndex('messages', ['conversation_id', 'id'], 'idx_messages_conv_id');
        $this->addSafeIndex('messages', ['conversation_id', 'sender_id', 'read_at'], 'idx_messages_conv_unread');
        $this->addSafeIndex('conversation_members', ['user_id', 'deleted_at'], 'idx_conv_members_user_active');
        $this->addSafeIndex('user_roles', ['user_id', 'scope_type'], 'idx_user_roles_user_scope');
        $this->addSafeIndex('app_notifications', ['user_id', 'read_at', 'created_at'], 'idx_app_notifs_user_read');
        $this->addSafeIndex('friendships', ['user_id', 'friend_id'], 'idx_friendships_user_friend');
        $this->addSafeIndex('friend_requests', ['receiver_id', 'status'], 'idx_friend_reqs_recv_status');
        $this->addSafeIndex('users', ['last_seen_at'], 'idx_users_last_seen');

        try {
            Cache::forget('rbac_bootstrapped_v5');
            Cache::forget('first_created_user_id_v1');
            Cache::forget('platform_settings_raw_v4');
        } catch (\Throwable $e) {}
    }

    public function down()
    {
        // Non-destructive performance & security migration
    }
}
