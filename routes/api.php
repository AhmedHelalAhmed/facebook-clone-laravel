<?php

use Illuminate\Support\Facades\Route;

Route::middleware('auth:api')->namespace('Api')->group(function () {
    // 1. Current User & Profiles
    Route::get('/me', 'ProfileApiController@me');
    Route::post('/me', 'ProfileApiController@update');
    Route::put('/me', 'ProfileApiController@update');
    Route::get('/users/{userId}/profile', 'ProfileApiController@show');

    // 2. Friends & Friend Requests
    Route::get('/friends', 'FriendshipApiController@index');
    Route::post('/friends/requests', 'FriendshipApiController@sendRequest');
    Route::post('/friends/requests/{requestId}/respond', 'FriendshipApiController@respondRequest');
    Route::delete('/friends/requests/{requestId}', 'FriendshipApiController@cancelRequest');
    Route::delete('/friends/{friendUserId}', 'FriendshipApiController@unfriend');

    // 3. News Feed & Posts
    Route::get('/feed', 'PostApiController@feed');
    Route::post('/posts', 'PostApiController@store');
    Route::get('/posts/{postId}', 'PostApiController@show');
    Route::post('/posts/{postId}/update', 'PostApiController@update');
    Route::put('/posts/{postId}', 'PostApiController@update');
    Route::delete('/posts/{postId}', 'PostApiController@destroy');
    Route::post('/posts/{postId}/like', 'PostApiController@toggleLike');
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

    // 6. Pages
    Route::get('/pages', 'PageApiController@index');
    Route::post('/pages', 'PageApiController@store');
    Route::get('/pages/{idOrSlug}', 'PageApiController@show');
    Route::post('/pages/{pageId}/update', 'PageApiController@update');
    Route::put('/pages/{pageId}', 'PageApiController@update');
    Route::delete('/pages/{pageId}', 'PageApiController@destroy');
    Route::post('/pages/{pageId}/follow', 'PageApiController@toggleFollow');

    // 7. Groups
    Route::get('/groups', 'GroupApiController@index');
    Route::post('/groups', 'GroupApiController@store');
    Route::get('/groups/{idOrSlug}', 'GroupApiController@show');
    Route::post('/groups/{groupId}/update', 'GroupApiController@update');
    Route::put('/groups/{groupId}', 'GroupApiController@update');
    Route::delete('/groups/{groupId}', 'GroupApiController@destroy');
    Route::post('/groups/{groupId}/join', 'GroupApiController@join');
    Route::post('/groups/{groupId}/leave', 'GroupApiController@leave');
    Route::post('/groups/{groupId}/requests/{memberUserId}', 'GroupApiController@respondMemberRequest');
    Route::post('/groups/{groupId}/members/{memberUserId}', 'GroupApiController@manageMember');

    // 8. Notifications
    Route::get('/notifications', 'NotificationApiController@index');
    Route::post('/notifications/read-all', 'NotificationApiController@markAllRead');
    Route::post('/notifications/{notificationId}/read', 'NotificationApiController@markRead');

    // 9. Search
    Route::get('/search', 'SearchApiController@search');

    // 10. Real-Time Sync & Presence
    Route::get('/realtime/sync', 'RealtimeSyncApiController@sync');
});
