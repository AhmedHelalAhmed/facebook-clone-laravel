<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

class CreateSocialNetworkCoreTables extends Migration
{
    public function up()
    {
        // 1. Enhance Users table
        Schema::table('users', function (Blueprint $table) {
            if (!Schema::hasColumn('users', 'bio')) {
                $table->text('bio')->nullable();
            }
            if (!Schema::hasColumn('users', 'location')) {
                $table->string('location', 191)->nullable();
            }
            if (!Schema::hasColumn('users', 'website')) {
                $table->string('website', 191)->nullable();
            }
            if (!Schema::hasColumn('users', 'avatar')) {
                $table->longText('avatar')->nullable();
            }
            if (!Schema::hasColumn('users', 'cover')) {
                $table->longText('cover')->nullable();
            }
            if (!Schema::hasColumn('users', 'locale')) {
                $table->string('locale', 10)->default('fr');
            }
            if (!Schema::hasColumn('users', 'dark_mode')) {
                $table->boolean('dark_mode')->default(false);
            }
            if (!Schema::hasColumn('users', 'last_seen_at')) {
                $table->timestamp('last_seen_at')->nullable()->index();
            }
        });

        // 2. Friendships table
        if (!Schema::hasTable('friendships')) {
            Schema::create('friendships', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('user_id');
                $table->unsignedBigInteger('friend_id');
                $table->timestamps();

                $table->unique(['user_id', 'friend_id']);
                $table->index('friend_id');
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
                $table->foreign('friend_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        // 3. FriendRequests table
        if (!Schema::hasTable('friend_requests')) {
            Schema::create('friend_requests', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('sender_id');
                $table->unsignedBigInteger('receiver_id');
                $table->string('status', 20)->default('pending')->index();
                $table->timestamps();

                $table->unique(['sender_id', 'receiver_id']);
                $table->index(['receiver_id', 'status']);
                $table->foreign('sender_id')->references('id')->on('users')->onDelete('cascade');
                $table->foreign('receiver_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        // 4. Pages table
        if (!Schema::hasTable('pages')) {
            Schema::create('pages', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('owner_id');
                $table->string('name', 191)->index();
                $table->string('slug', 191)->unique();
                $table->string('category', 100)->nullable();
                $table->text('description')->nullable();
                $table->longText('avatar')->nullable();
                $table->longText('cover')->nullable();
                $table->timestamps();

                $table->index('owner_id');
                $table->foreign('owner_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        // 5. PageFollowers table
        if (!Schema::hasTable('page_followers')) {
            Schema::create('page_followers', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('page_id');
                $table->unsignedBigInteger('user_id');
                $table->timestamps();

                $table->unique(['page_id', 'user_id']);
                $table->index('user_id');
                $table->foreign('page_id')->references('id')->on('pages')->onDelete('cascade');
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        // 6. Groups table
        if (!Schema::hasTable('groups')) {
            Schema::create('groups', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('owner_id');
                $table->string('name', 191)->index();
                $table->string('slug', 191)->unique();
                $table->string('privacy', 20)->default('public')->index();
                $table->text('description')->nullable();
                $table->longText('avatar')->nullable();
                $table->longText('cover')->nullable();
                $table->timestamps();

                $table->index('owner_id');
                $table->foreign('owner_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        // 7. GroupMembers table
        if (!Schema::hasTable('group_members')) {
            Schema::create('group_members', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('group_id');
                $table->unsignedBigInteger('user_id');
                $table->string('role', 20)->default('member'); // owner, admin, member
                $table->string('status', 20)->default('approved')->index(); // pending, approved
                $table->timestamps();

                $table->unique(['group_id', 'user_id']);
                $table->index(['user_id', 'status']);
                $table->foreign('group_id')->references('id')->on('groups')->onDelete('cascade');
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        // 8. Enhance Posts table
        Schema::table('posts', function (Blueprint $table) {
            if (!Schema::hasColumn('posts', 'media_image')) {
                $table->longText('media_image')->nullable();
            }
            if (!Schema::hasColumn('posts', 'media_video')) {
                $table->longText('media_video')->nullable();
            }
            if (!Schema::hasColumn('posts', 'visibility')) {
                $table->string('visibility', 20)->default('public')->index(); // public, friends
            }
            if (!Schema::hasColumn('posts', 'shared_post_id')) {
                $table->unsignedBigInteger('shared_post_id')->nullable()->index();
            }
            if (!Schema::hasColumn('posts', 'page_id')) {
                $table->unsignedBigInteger('page_id')->nullable()->index();
            }
            if (!Schema::hasColumn('posts', 'group_id')) {
                $table->unsignedBigInteger('group_id')->nullable()->index();
            }
            if (!Schema::hasColumn('posts', 'edited_at')) {
                $table->timestamp('edited_at')->nullable();
            }
        });

        // 9. GroupPosts table
        if (!Schema::hasTable('group_posts')) {
            Schema::create('group_posts', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('group_id');
                $table->unsignedBigInteger('post_id');
                $table->unsignedBigInteger('user_id');
                $table->timestamps();

                $table->unique(['group_id', 'post_id']);
                $table->index(['group_id', 'created_at']);
                $table->foreign('group_id')->references('id')->on('groups')->onDelete('cascade');
                $table->foreign('post_id')->references('id')->on('posts')->onDelete('cascade');
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        // 10. PostLikes table
        if (!Schema::hasTable('post_likes')) {
            Schema::create('post_likes', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('post_id');
                $table->unsignedBigInteger('user_id');
                $table->timestamps();

                $table->unique(['post_id', 'user_id']);
                $table->index('user_id');
                $table->foreign('post_id')->references('id')->on('posts')->onDelete('cascade');
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        // 11. Comments table
        if (!Schema::hasTable('comments')) {
            Schema::create('comments', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('post_id');
                $table->unsignedBigInteger('user_id');
                $table->unsignedBigInteger('parent_id')->nullable();
                $table->text('body');
                $table->timestamp('edited_at')->nullable();
                $table->timestamps();

                $table->index(['post_id', 'created_at']);
                $table->index('parent_id');
                $table->foreign('post_id')->references('id')->on('posts')->onDelete('cascade');
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
                $table->foreign('parent_id')->references('id')->on('comments')->onDelete('cascade');
            });
        }

        // 12. CommentLikes table
        if (!Schema::hasTable('comment_likes')) {
            Schema::create('comment_likes', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('comment_id');
                $table->unsignedBigInteger('user_id');
                $table->timestamps();

                $table->unique(['comment_id', 'user_id']);
                $table->index('user_id');
                $table->foreign('comment_id')->references('id')->on('comments')->onDelete('cascade');
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        // 13. Conversations table
        if (!Schema::hasTable('conversations')) {
            Schema::create('conversations', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->string('type', 20)->default('direct');
                $table->timestamp('last_message_at')->nullable()->index();
                $table->timestamps();
            });
        }

        // 14. ConversationMembers table
        if (!Schema::hasTable('conversation_members')) {
            Schema::create('conversation_members', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('conversation_id');
                $table->unsignedBigInteger('user_id');
                $table->timestamp('last_read_at')->nullable();
                $table->timestamp('deleted_at')->nullable();
                $table->timestamps();

                $table->unique(['conversation_id', 'user_id']);
                $table->index(['user_id', 'deleted_at']);
                $table->foreign('conversation_id')->references('id')->on('conversations')->onDelete('cascade');
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        // 15. Messages table
        if (!Schema::hasTable('messages')) {
            Schema::create('messages', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('conversation_id');
                $table->unsignedBigInteger('sender_id');
                $table->text('body')->nullable();
                $table->longText('image')->nullable();
                $table->timestamp('read_at')->nullable();
                $table->timestamps();

                $table->index(['conversation_id', 'created_at']);
                $table->index('sender_id');
                $table->foreign('conversation_id')->references('id')->on('conversations')->onDelete('cascade');
                $table->foreign('sender_id')->references('id')->on('users')->onDelete('cascade');
            });
        }

        // 16. Notifications table
        if (!Schema::hasTable('notifications')) {
            Schema::create('notifications', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('user_id');
                $table->unsignedBigInteger('actor_id')->nullable();
                $table->string('type', 50)->index();
                $table->string('target_type', 50)->nullable();
                $table->unsignedBigInteger('target_id')->nullable();
                $table->text('data')->nullable();
                $table->timestamp('read_at')->nullable();
                $table->timestamps();

                $table->index(['user_id', 'read_at', 'created_at']);
                $table->foreign('user_id')->references('id')->on('users')->onDelete('cascade');
                $table->foreign('actor_id')->references('id')->on('users')->onDelete('cascade');
            });
        }
    }

    public function down()
    {
        Schema::dropIfExists('notifications');
        Schema::dropIfExists('messages');
        Schema::dropIfExists('conversation_members');
        Schema::dropIfExists('conversations');
        Schema::dropIfExists('comment_likes');
        Schema::dropIfExists('comments');
        Schema::dropIfExists('post_likes');
        Schema::dropIfExists('group_posts');
        Schema::dropIfExists('group_members');
        Schema::dropIfExists('groups');
        Schema::dropIfExists('page_followers');
        Schema::dropIfExists('pages');
        Schema::dropIfExists('friend_requests');
        Schema::dropIfExists('friendships');
    }
}
