<?php

namespace App;

use Illuminate\Database\Eloquent\Model;

class Page extends Model
{
    protected $fillable = [
        'owner_id',
        'name',
        'slug',
        'category',
        'description',
        'avatar',
        'cover',
        'status',
        'contact_email',
        'contact_phone',
        'website',
    ];

    public function owner()
    {
        return $this->belongsTo(User::class, 'owner_id');
    }

    public function followers()
    {
        return $this->hasMany(PageFollower::class);
    }

    public function followerUsers()
    {
        return $this->belongsToMany(User::class, 'page_followers', 'page_id', 'user_id')->withTimestamps();
    }

    public function admins()
    {
        return $this->hasMany(PageAdmin::class);
    }

    public function blockedUsers()
    {
        return $this->hasMany(PageBlockedUser::class);
    }

    public function posts()
    {
        return $this->hasMany(Post::class);
    }
}
