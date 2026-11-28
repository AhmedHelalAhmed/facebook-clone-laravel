<?php

namespace App;

use Illuminate\Database\Eloquent\Model;

class ConversationMember extends Model
{
    protected $fillable = [
        'conversation_id',
        'user_id',
        'last_read_at',
        'deleted_at',
    ];

    protected $casts = [
        'last_read_at' => 'datetime',
        'deleted_at' => 'datetime',
    ];

    public function conversation()
    {
        return $this->belongsTo(Conversation::class);
    }

    public function user()
    {
        return $this->belongsTo(User::class);
    }
}
