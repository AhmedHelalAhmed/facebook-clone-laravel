<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

class CreateMultiLevelAdminTables extends Migration
{
    public function up()
    {
        // 1. Extend users table for account governance & user privacy settings
        Schema::table('users', function (Blueprint $table) {
            if (!Schema::hasColumn('users', 'account_status')) {
                $table->string('account_status', 24)->default('active')->index();
            }
            if (!Schema::hasColumn('users', 'suspended_until')) {
                $table->timestamp('suspended_until')->nullable();
            }
            if (!Schema::hasColumn('users', 'ban_reason')) {
                $table->text('ban_reason')->nullable();
            }
            if (!Schema::hasColumn('users', 'default_post_visibility')) {
                $table->string('default_post_visibility', 20)->default('public');
            }
            if (!Schema::hasColumn('users', 'allow_friend_requests')) {
                $table->boolean('allow_friend_requests')->default(true);
            }
            if (!Schema::hasColumn('users', 'allow_messages')) {
                $table->string('allow_messages', 20)->default('everyone');
            }
            if (!Schema::hasColumn('users', 'email_notifications')) {
                $table->boolean('email_notifications')->default(true);
            }
        });

        // 2. Extend posts table for moderation, pinning, and comment locking
        Schema::table('posts', function (Blueprint $table) {
            if (!Schema::hasColumn('posts', 'moderation_status')) {
                $table->string('moderation_status', 24)->default('approved')->index();
            }
            if (!Schema::hasColumn('posts', 'is_pinned')) {
                $table->boolean('is_pinned')->default(false)->index();
            }
            if (!Schema::hasColumn('posts', 'comments_locked')) {
                $table->boolean('comments_locked')->default(false);
            }
        });

        // 3. Extend comments table for hiding violating comments
        Schema::table('comments', function (Blueprint $table) {
            if (!Schema::hasColumn('comments', 'is_hidden')) {
                $table->boolean('is_hidden')->default(false)->index();
            }
        });

        // 4. Extend pages table for publishing/moderation status & contact settings
        Schema::table('pages', function (Blueprint $table) {
            if (!Schema::hasColumn('pages', 'status')) {
                $table->string('status', 24)->default('active')->index();
            }
            if (!Schema::hasColumn('pages', 'contact_email')) {
                $table->string('contact_email')->nullable();
            }
            if (!Schema::hasColumn('pages', 'contact_phone')) {
                $table->string('contact_phone', 60)->nullable();
            }
            if (!Schema::hasColumn('pages', 'website')) {
                $table->string('website')->nullable();
            }
        });

        // 5. Extend groups table for moderation status & pre-approval setting
        Schema::table('groups', function (Blueprint $table) {
            if (!Schema::hasColumn('groups', 'status')) {
                $table->string('status', 24)->default('active')->index();
            }
            if (!Schema::hasColumn('groups', 'require_post_approval')) {
                $table->boolean('require_post_approval')->default(false);
            }
        });

        // 6. Central RBAC: roles, permissions, role_permissions, user_roles
        if (!Schema::hasTable('roles')) {
            Schema::create('roles', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->string('slug', 64)->unique();
                $table->string('name', 120);
                $table->string('scope', 32)->default('platform')->index(); // platform, user, page, group
                $table->text('description')->nullable();
                $table->timestamps();
            });
        }

        if (!Schema::hasTable('permissions')) {
            Schema::create('permissions', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->string('slug', 80)->unique();
                $table->string('name', 140);
                $table->string('scope', 32)->default('platform')->index();
                $table->timestamps();
            });
        }

        if (!Schema::hasTable('role_permissions')) {
            Schema::create('role_permissions', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('role_id');
                $table->unsignedBigInteger('permission_id');
                $table->timestamps();

                $table->unique(['role_id', 'permission_id']);
                $table->foreign('role_id')->references('id')->on('roles')->onDelete('cascade');
                $table->foreign('permission_id')->references('id')->on('permissions')->onDelete('cascade');
            });
        }

        if (!Schema::hasTable('user_roles')) {
            Schema::create('user_roles', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('user_id')->index();
                $table->unsignedBigInteger('role_id')->index();
                $table->string('scope_type', 32)->default('platform')->index(); // platform, user, page, group
                $table->unsignedBigInteger('scope_id')->default(0)->index();
                $table->unsignedBigInteger('assigned_by')->nullable();
                $table->timestamps();

                $table->unique(['user_id', 'role_id', 'scope_type', 'scope_id'], 'user_roles_scoped_unique');
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
                $table->foreign('role_id')->references('id')->on('roles')->onDelete('cascade');
            });
        }

        // 7. Page Scoped Management Tables: page_roles, page_admins, page_posts, page_blocked_users
        if (!Schema::hasTable('page_roles')) {
            Schema::create('page_roles', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->string('slug', 48)->unique();
                $table->string('name', 100);
                $table->text('permissions')->nullable();
                $table->timestamps();
            });
        }

        if (!Schema::hasTable('page_admins')) {
            Schema::create('page_admins', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('page_id')->index();
                $table->unsignedBigInteger('user_id')->index();
                $table->string('role', 32)->default('editor')->index(); // owner, admin, editor, moderator
                $table->text('permissions')->nullable();
                $table->unsignedBigInteger('assigned_by')->nullable();
                $table->timestamps();

                $table->unique(['page_id', 'user_id']);
                $table->foreign('page_id')->references('id')->on('pages')->onDelete('cascade');
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        if (!Schema::hasTable('page_posts')) {
            Schema::create('page_posts', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('page_id')->index();
                $table->unsignedBigInteger('post_id')->index();
                $table->unsignedBigInteger('posted_by_user_id')->nullable();
                $table->boolean('is_pinned')->default(false);
                $table->timestamps();

                $table->unique(['page_id', 'post_id']);
                $table->foreign('page_id')->references('id')->on('pages')->onDelete('cascade');
                $table->foreign('post_id')->references('id')->on('posts')->onDelete('cascade');
            });
        }

        if (!Schema::hasTable('page_blocked_users')) {
            Schema::create('page_blocked_users', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('page_id')->index();
                $table->unsignedBigInteger('user_id')->index();
                $table->unsignedBigInteger('blocked_by')->nullable();
                $table->string('reason')->nullable();
                $table->timestamps();

                $table->unique(['page_id', 'user_id']);
                $table->foreign('page_id')->references('id')->on('pages')->onDelete('cascade');
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        // 8. Group Scoped Management Tables: group_admins, group_join_requests, group_bans
        if (!Schema::hasTable('group_admins')) {
            Schema::create('group_admins', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('group_id')->index();
                $table->unsignedBigInteger('user_id')->index();
                $table->string('role', 32)->default('moderator')->index(); // owner, admin, moderator
                $table->unsignedBigInteger('assigned_by')->nullable();
                $table->timestamps();

                $table->unique(['group_id', 'user_id']);
                $table->foreign('group_id')->references('id')->on('groups')->onDelete('cascade');
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        if (!Schema::hasTable('group_join_requests')) {
            Schema::create('group_join_requests', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('group_id')->index();
                $table->unsignedBigInteger('user_id')->index();
                $table->unsignedBigInteger('invited_by')->nullable();
                $table->string('status', 24)->default('pending')->index(); // pending, approved, rejected, invited
                $table->unsignedBigInteger('reviewed_by')->nullable();
                $table->timestamps();

                $table->unique(['group_id', 'user_id']);
                $table->foreign('group_id')->references('id')->on('groups')->onDelete('cascade');
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        if (!Schema::hasTable('group_bans')) {
            Schema::create('group_bans', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('group_id')->index();
                $table->unsignedBigInteger('user_id')->index();
                $table->unsignedBigInteger('banned_by')->nullable();
                $table->string('reason')->nullable();
                $table->timestamps();

                $table->unique(['group_id', 'user_id']);
                $table->foreign('group_id')->references('id')->on('groups')->onDelete('cascade');
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        // 9. Reports, ModerationActions, AuditLogs, UserBlocks, SavedPosts, PlatformSettings
        if (!Schema::hasTable('reports')) {
            Schema::create('reports', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('reporter_id')->index();
                $table->string('target_type', 32)->index(); // post, comment, user, page, group
                $table->unsignedBigInteger('target_id')->index();
                $table->unsignedBigInteger('page_id')->nullable()->index();
                $table->unsignedBigInteger('group_id')->nullable()->index();
                $table->string('reason', 160);
                $table->text('details')->nullable();
                $table->string('status', 24)->default('new')->index(); // new, in_review, resolved, rejected
                $table->text('admin_notes')->nullable();
                $table->text('resolution')->nullable();
                $table->unsignedBigInteger('reviewed_by')->nullable();
                $table->timestamp('reviewed_at')->nullable();
                $table->timestamps();

                $table->foreign('reporter_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        if (!Schema::hasTable('moderation_actions')) {
            Schema::create('moderation_actions', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('actor_id')->index();
                $table->unsignedBigInteger('report_id')->nullable()->index();
                $table->string('target_type', 32)->index();
                $table->unsignedBigInteger('target_id')->index();
                $table->string('scope', 32)->default('platform')->index(); // platform, page, group
                $table->string('action_type', 64)->index();
                $table->string('reason')->nullable();
                $table->text('notes')->nullable();
                $table->timestamps();

                $table->foreign('actor_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        if (!Schema::hasTable('audit_logs')) {
            Schema::create('audit_logs', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('actor_id')->nullable()->index();
                $table->string('action', 80)->index();
                $table->string('target_type', 48)->index();
                $table->unsignedBigInteger('target_id')->nullable()->index();
                $table->string('scope', 32)->default('platform')->index();
                $table->longText('old_values')->nullable();
                $table->longText('new_values')->nullable();
                $table->text('reason')->nullable();
                $table->string('ip_address', 64)->nullable();
                $table->timestamps();
            });
        }

        if (!Schema::hasTable('user_blocks')) {
            Schema::create('user_blocks', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('blocker_id')->index();
                $table->unsignedBigInteger('blocked_id')->index();
                $table->timestamps();

                $table->unique(['blocker_id', 'blocked_id']);
                $table->foreign('blocker_id')->references('id')->on('users')->onDelete('cascade');
                $table->foreign('blocked_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        if (!Schema::hasTable('saved_posts')) {
            Schema::create('saved_posts', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('user_id')->index();
                $table->unsignedBigInteger('post_id')->index();
                $table->timestamps();

                $table->unique(['user_id', 'post_id']);
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
                $table->foreign('post_id')->references('id')->on('posts')->onDelete('cascade');
            });
        }

        if (!Schema::hasTable('platform_settings')) {
            Schema::create('platform_settings', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->string('key', 80)->unique();
                $table->longText('value')->nullable();
                $table->string('group', 40)->default('general')->index();
                $table->unsignedBigInteger('updated_by')->nullable();
                $table->timestamps();
            });
        }
    }

    public function down()
    {
        Schema::dropIfExists('platform_settings');
        Schema::dropIfExists('saved_posts');
        Schema::dropIfExists('user_blocks');
        Schema::dropIfExists('audit_logs');
        Schema::dropIfExists('moderation_actions');
        Schema::dropIfExists('reports');
        Schema::dropIfExists('group_bans');
        Schema::dropIfExists('group_join_requests');
        Schema::dropIfExists('group_admins');
        Schema::dropIfExists('page_blocked_users');
        Schema::dropIfExists('page_posts');
        Schema::dropIfExists('page_admins');
        Schema::dropIfExists('page_roles');
        Schema::dropIfExists('user_roles');
        Schema::dropIfExists('role_permissions');
        Schema::dropIfExists('permissions');
        Schema::dropIfExists('roles');
    }
}
