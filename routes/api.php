<?php

use Illuminate\Support\Facades\Route;

// Public health & Android Lite auto-discovery + Native Mobile Token Auth endpoints
Route::get('/ping-lite', 'AppController@pingLite');
Route::post('/mobile/login', 'Api\MobileAuthApiController@login');
Route::post('/mobile/register', 'Api\MobileAuthApiController@register');

Route::middleware('auth:api')->namespace('Api')->group(function () {
    Route::post('/mobile/logout', 'MobileAuthApiController@logout');
    // 1. Current User & Profiles
    Route::get('/me', 'ProfileApiController@me');
    Route::post('/me', 'ProfileApiController@update');
    Route::put('/me', 'ProfileApiController@update');
    Route::put('/profile', 'ProfileApiController@update');
    Route::post('/profile', 'ProfileApiController@update');
    Route::get('/users/{userId}/profile', 'ProfileApiController@show');
    Route::get('/users/{userId}', 'ProfileApiController@show')->where('userId', '[0-9]+');

    // 2. Friends, Friend Requests & User Blocking
    Route::get('/friends', 'FriendshipApiController@index');
    Route::get('/friends/overview', 'FriendshipApiController@index');
    Route::post('/friends/requests', 'FriendshipApiController@sendRequest');
    Route::post('/friends/request', 'FriendshipApiController@sendRequest');
    Route::post('/friends/requests/{requestId}/respond', 'FriendshipApiController@respondRequest');
    Route::post('/friends/requests/{requestId}/accept', 'FriendshipApiController@acceptRequest');
    Route::delete('/friends/requests/{requestId}', 'FriendshipApiController@cancelRequest');
    Route::delete('/friends/{friendUserId}', 'FriendshipApiController@unfriend');
    Route::post('/users/{userId}/block', 'UserDashboardApiController@blockUser');
    Route::delete('/users/{userId}/block', 'UserDashboardApiController@unblockUser');

    // 3. News Feed, Posts & Saved Posts
    Route::get('/feed', 'PostApiController@feed');
    Route::get('/feed/saved', 'PostApiController@savedPosts');
    Route::post('/posts', 'PostApiController@store');
    Route::get('/posts/{postId}', 'PostApiController@show');
    Route::post('/posts/{postId}/update', 'PostApiController@update');
    Route::put('/posts/{postId}', 'PostApiController@update');
    Route::delete('/posts/{postId}', 'PostApiController@destroy');
    Route::post('/posts/{postId}/like', 'PostApiController@toggleLike');
    Route::post('/posts/{postId}/save', 'PostApiController@toggleSave');
    Route::post('/posts/{postId}/share', 'PostApiController@share');

    // 4. Comments & Comment Replies / Likes
    Route::get('/posts/{postId}/comments', 'CommentApiController@index');
    Route::post('/posts/{postId}/comments', 'CommentApiController@store');
    Route::put('/comments/{commentId}', 'CommentApiController@update');
    Route::delete('/comments/{commentId}', 'CommentApiController@destroy');
    Route::post('/comments/{commentId}/like', 'CommentApiController@toggleLike');

    // 5. Messenger (Conversations & Messages)
    Route::get('/conversations', 'MessengerApiController@conversations');
    Route::post('/conversations/direct', 'MessengerApiController@openDirect');
    Route::get('/conversations/{conversationId}/messages', 'MessengerApiController@messages');
    Route::post('/conversations/{conversationId}/messages', 'MessengerApiController@sendMessage');
    Route::delete('/conversations/{conversationId}', 'MessengerApiController@deleteConversation');

    // 6. Pages & Page Admin Dashboard (Level 3)
    Route::get('/pages', 'PageApiController@index');
    Route::post('/pages', 'PageApiController@store');
    Route::get('/pages/{idOrSlug}', 'PageApiController@show');
    Route::post('/pages/{pageId}/update', 'PageApiController@update');
    Route::put('/pages/{pageId}', 'PageApiController@update');
    Route::delete('/pages/{pageId}', 'PageApiController@destroy');
    Route::post('/pages/{pageId}/follow', 'PageApiController@toggleFollow');

    Route::get('/pages/{pageId}/manage/overview', 'PageManageApiController@overview');
    Route::get('/pages/{pageId}/manage/posts', 'PageManageApiController@posts');
    Route::post('/pages/{pageId}/manage/posts/{postId}/pin', 'PageManageApiController@togglePin');
    Route::post('/pages/{pageId}/manage/comments/{commentId}/moderate', 'PageManageApiController@moderateComment');
    Route::get('/pages/{pageId}/manage/followers', 'PageManageApiController@followers');
    Route::post('/pages/{pageId}/manage/followers/{userId}/block', 'PageManageApiController@blockFollower');
    Route::delete('/pages/{pageId}/manage/followers/{userId}/block', 'PageManageApiController@unblockFollower');
    Route::get('/pages/{pageId}/manage/roles', 'PageManageApiController@roles');
    Route::post('/pages/{pageId}/manage/roles', 'PageManageApiController@assignRole');
    Route::delete('/pages/{pageId}/manage/roles/{userId}', 'PageManageApiController@removeRole');

    // 7. Groups & Group Admin Dashboard (Level 4)
    Route::get('/groups', 'GroupApiController@index');
    Route::post('/groups', 'GroupApiController@store');
    Route::get('/groups/{idOrSlug}', 'GroupApiController@show');
    Route::post('/groups/{groupId}/update', 'GroupApiController@update');
    Route::put('/groups/{groupId}', 'GroupApiController@update');
    Route::delete('/groups/{groupId}', 'GroupApiController@destroy');
    Route::post('/groups/{groupId}/join', 'GroupApiController@join');
    Route::post('/groups/{groupId}/leave', 'GroupApiController@leave');
    Route::post('/groups/{groupId}/requests/{memberUserId}', 'GroupApiController@respondMemberRequest');
    Route::post('/groups/{groupId}/requests/{memberUserId}/{action}', 'GroupApiController@respondMemberRequestAction');
    Route::post('/groups/{groupId}/members/{memberUserId}', 'GroupApiController@manageMember');

    Route::get('/groups/{groupId}/manage/overview', 'GroupManageApiController@overview');
    Route::get('/groups/{groupId}/manage/members', 'GroupManageApiController@members');
    Route::post('/groups/{groupId}/manage/members/invite', 'GroupManageApiController@inviteMember');
    Route::delete('/groups/{groupId}/manage/bans/{userId}', 'GroupManageApiController@unbanMember');
    Route::get('/groups/{groupId}/manage/posts', 'GroupManageApiController@posts');
    Route::post('/groups/{groupId}/manage/posts/{postId}/moderate', 'GroupManageApiController@moderatePost');
    Route::post('/groups/{groupId}/manage/reports/{reportId}', 'GroupManageApiController@resolveGroupReport');
    Route::post('/groups/{groupId}/manage/transfer', 'GroupManageApiController@transferOwnership');

    // 8. Notifications, Search & Realtime Sync
    Route::get('/notifications', 'NotificationApiController@index');
    Route::post('/notifications/read-all', 'NotificationApiController@markAllRead');
    Route::post('/notifications/{notificationId}/read', 'NotificationApiController@markRead');
    Route::get('/search', 'SearchApiController@search');
    Route::get('/realtime/sync', 'RealtimeSyncApiController@sync');

    // 9. Reports & User Personal Dashboard (Level 2)
    Route::post('/reports', 'ReportApiController@store');
    Route::get('/reports/mine', 'ReportApiController@mine');

    Route::get('/dashboard/overview', 'UserDashboardApiController@overview');
    Route::post('/dashboard/security', 'UserDashboardApiController@updateSecurity');
    Route::get('/dashboard/content', 'UserDashboardApiController@content');
    Route::get('/dashboard/activity', 'UserDashboardApiController@activity');
    Route::get('/dashboard/blocks', 'UserDashboardApiController@blocks');

    // 10. Platform Moderator Dashboard (Level 5 — Moderators & Super Admins)
    Route::middleware('platform_moderator')->prefix('moderator')->group(function () {
        Route::get('/overview', 'ModeratorApiController@overview');
        Route::get('/reports', 'ModeratorApiController@reports');
        Route::post('/reports/{reportId}/action', 'ModeratorApiController@handleReport');
        Route::get('/content', 'ModeratorApiController@content');
        Route::post('/content/action', 'ModeratorApiController@moderateContent');
    });

    // 11. Super Admin Dashboard (Level 1 — Super Admins ONLY)
    Route::middleware('super_admin')->prefix('admin')->group(function () {
        Route::get('/overview', 'SuperAdminApiController@overview');
        Route::get('/users', 'SuperAdminApiController@users');
        Route::get('/users/{userId}/activity', 'SuperAdminApiController@userActivity');
        Route::post('/users/{userId}/action', 'SuperAdminApiController@userAction');
        Route::put('/users/{userId}/status', 'SuperAdminApiController@updateUserStatus');
        Route::get('/content', 'SuperAdminApiController@content');
        Route::post('/content/action', 'SuperAdminApiController@contentAction');
        Route::get('/pages', 'SuperAdminApiController@pages');
        Route::post('/pages/{pageId}/action', 'SuperAdminApiController@pageAction');
        Route::get('/groups', 'SuperAdminApiController@groups');
        Route::post('/groups/{groupId}/action', 'SuperAdminApiController@groupAction');
        Route::get('/reports', 'SuperAdminApiController@reports');
        Route::post('/reports/{reportId}/resolve', 'SuperAdminApiController@resolveReport');
        Route::get('/settings', 'SuperAdminApiController@settings');
        Route::put('/settings', 'SuperAdminApiController@updateSettings');
        Route::post('/lock-super-admin-forever', 'SuperAdminApiController@lockSuperAdminForever');

        // AI Moderation & Content/Group Generator (OpenRouter Free Models)
        Route::get('/ai/status', 'AdminAiApiController@status');
        Route::put('/ai/settings', 'SuperAdminApiController@updateSettings');
        Route::post('/ai/test', 'AdminAiApiController@testModerationOrConnection');
        Route::post('/ai/scan-existing', 'AdminAiApiController@scanExistingContent');
        Route::post('/ai/generate-posts', 'AdminAiApiController@generatePosts');
        Route::post('/ai/publish-drafts', 'AdminAiApiController@publishDraftPosts');
        Route::post('/ai/generate-groups', 'AdminAiApiController@generateGroups');
        Route::post('/ai/create-draft-groups', 'AdminAiApiController@createDraftGroups');
    });
});
