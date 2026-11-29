<?php

namespace App;

use Illuminate\Database\Eloquent\Model;

class UserBlock extends Model
{
    protected $fillable = ['blocker_id', 'blocked_id'];

    public function blockedUser()
    {
        return $this->belongsTo(User::class, 'blocked_id');
    }
}
