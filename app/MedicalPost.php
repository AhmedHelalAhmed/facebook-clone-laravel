<?php

namespace App;

use Illuminate\Database\Eloquent\Model;

class MedicalPost extends Model
{
    protected $table = 'medical_posts';

    protected $fillable = [
        'doctor_id',
        'post_id',
        'specialty',
        'title_fr',
        'summary_fr',
        'key_points_fr',
        'original_title',
        'original_language',
        'source_name',
        'source_url',
        'journal',
        'authors',
        'doi',
        'published_at_source',
        'ai_model',
        'views_count',
    ];

    protected $casts = [
        'views_count' => 'integer',
    ];

    public function doctor()
    {
        return $this->belongsTo(User::class, 'doctor_id');
    }

    public function post()
    {
        return $this->belongsTo(Post::class, 'post_id');
    }

    public function decodedKeyPoints(): array
    {
        if (!$this->key_points_fr) {
            return [];
        }
        $arr = json_decode($this->key_points_fr, true);
        return is_array($arr) ? array_values(array_filter($arr, 'is_string')) : [];
    }
}
