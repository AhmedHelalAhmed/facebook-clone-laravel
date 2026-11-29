<?php

namespace App;

use Illuminate\Database\Eloquent\Model;

class Post extends Model
{
    protected $fillable = [
        'user_id',
        'body',
        'image',
        'media_image',
        'media_video',
        'visibility',
        'shared_post_id',
        'page_id',
        'group_id',
        'edited_at',
        'moderation_status',
        'is_pinned',
        'comments_locked',
    ];

    protected $casts = [
        'edited_at' => 'datetime',
        'is_pinned' => 'boolean',
        'comments_locked' => 'boolean',
    ];

    public function user()
    {
        return $this->belongsTo(User::class);
    }

    public function page()
    {
        return $this->belongsTo(Page::class);
    }

    public function group()
    {
        return $this->belongsTo(Group::class);
    }

    public function sharedPost()
    {
        return $this->belongsTo(Post::class, 'shared_post_id');
    }

    public function shares()
    {
        return $this->hasMany(Post::class, 'shared_post_id');
    }

    public function likes()
    {
        return $this->hasMany(PostLike::class);
    }

    public function comments()
    {
        return $this->hasMany(Comment::class);
    }

    public function savedBy()
    {
        return $this->hasMany(SavedPost::class);
    }

    public function resolvedImage(): ?string
    {
        return $this->media_image ?: $this->image ?: null;
    }
}
