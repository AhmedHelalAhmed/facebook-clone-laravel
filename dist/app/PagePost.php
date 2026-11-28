<?php

namespace App;

use Illuminate\Database\Eloquent\Model;

class PagePost extends Model
{
    protected $fillable = ['page_id', 'post_id', 'posted_by_user_id', 'is_pinned'];

    protected $casts = [
        'is_pinned' => 'boolean',
    ];
}
