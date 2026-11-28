<?php

namespace App;

use Illuminate\Database\Eloquent\Model;

class AppNotification extends Model
{
    protected $table = 'notifications';

    protected $fillable = [
        'user_id',
        'actor_id',
        'type',
        'target_type',
        'target_id',
        'data',
        'read_at',
    ];

    protected $casts = [
        'read_at' => 'datetime',
    ];

    public function user()
    {
        return $this->belongsTo(User::class, 'user_id');
    }

    public function actor()
    {
        return $this->belongsTo(User::class, 'actor_id');
    }

    public function decodedData(): array
    {
        if (!$this->data) {
            return [];
        }
        $decoded = json_decode($this->data, true);
        return is_array($decoded) ? $decoded : [];
    }
}
