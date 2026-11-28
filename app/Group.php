<?php

namespace App;

use Illuminate\Database\Eloquent\Model;

class Group extends Model
{
    protected $fillable = [
        'owner_id',
        'name',
        'slug',
        'privacy',
        'description',
        'avatar',
        'cover',
        'status',
        'require_post_approval',
    ];

    protected $casts = [
        'require_post_approval' => 'boolean',
    ];

    public function owner()
    {
        return $this->belongsTo(User::class, 'owner_id');
    }

    public function members()
    {
        return $this->hasMany(GroupMember::class);
    }

    public function admins()
    {
        return $this->hasMany(GroupAdmin::class);
    }

    public function bans()
    {
        return $this->hasMany(GroupBan::class);
    }

    public function posts()
    {
        return $this->hasMany(Post::class);
    }

    public function groupPosts()
    {
        return $this->hasMany(GroupPost::class);
    }
}
