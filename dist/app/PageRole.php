<?php

namespace App;

use Illuminate\Database\Eloquent\Model;

class PageRole extends Model
{
    protected $fillable = ['slug', 'name', 'permissions'];

    protected $casts = [
        'permissions' => 'array',
    ];
}
