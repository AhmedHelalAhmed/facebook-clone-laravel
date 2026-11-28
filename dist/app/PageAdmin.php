<?php

namespace App;

use Illuminate\Database\Eloquent\Model;

class PageAdmin extends Model
{
    protected $fillable = ['page_id', 'user_id', 'role', 'permissions', 'assigned_by'];

    protected $casts = [
        'permissions' => 'array',
    ];

    public function page()
    {
        return $this->belongsTo(Page::class);
    }

    public function user()
    {
        return $this->belongsTo(User::class);
    }
}
