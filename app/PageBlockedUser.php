<?php

namespace App;

use Illuminate\Database\Eloquent\Model;

class PageBlockedUser extends Model
{
    protected $fillable = ['page_id', 'user_id', 'blocked_by', 'reason'];

    public function user()
    {
        return $this->belongsTo(User::class);
    }
}
