<?php

namespace App;

use Illuminate\Database\Eloquent\Model;

class GroupBan extends Model
{
    protected $fillable = ['group_id', 'user_id', 'banned_by', 'reason'];

    public function user()
    {
        return $this->belongsTo(User::class);
    }
}
