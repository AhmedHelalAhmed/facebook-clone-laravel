<?php

namespace App;

use Illuminate\Database\Eloquent\Model;

class ModerationAction extends Model
{
    protected $fillable = [
        'actor_id',
        'report_id',
        'target_type',
        'target_id',
        'scope',
        'action_type',
        'reason',
        'notes',
    ];

    public function actor()
    {
        return $this->belongsTo(User::class, 'actor_id');
    }
}
