<?php

namespace App\Services;

use Illuminate\Http\Request;
use Illuminate\Support\Str;
use Illuminate\Validation\ValidationException;

class MediaService
{
    public static function resolveImageInput(Request $request, string $fieldName): ?string
    {
        if ($request->hasFile($fieldName)) {
            $file = $request->file($fieldName);
            if (!$file->isValid()) {
                throw ValidationException::withMessages([$fieldName => ['Invalid image upload.']]);
            }
            $mime = $file->getMimeType();
            if (strpos((string) $mime, 'image/') !== 0) {
                throw ValidationException::withMessages([$fieldName => ['File must be an image.']]);
            }
            if ($file->getSize() > 8 * 1024 * 1024) {
                throw ValidationException::withMessages([$fieldName => ['Image must be under 8MB.']]);
            }
            $raw = file_get_contents($file->getRealPath());
            return 'data:' . $mime . ';base64,' . base64_encode($raw);
        }

        $val = $request->input($fieldName);
        if (!is_string($val) || trim($val) === '') {
            return null;
        }

        $val = trim($val);
        if (strpos($val, 'data:image/') === 0 || strpos($val, 'http://') === 0 || strpos($val, 'https://') === 0 || strpos($val, '/uploads/') === 0) {
            if (strlen($val) > 10 * 1024 * 1024) {
                throw ValidationException::withMessages([$fieldName => ['Image payload is too large.']]);
            }
            return $val;
        }

        return null;
    }

    public static function resolveVideoInput(Request $request, string $fieldName = 'video'): ?string
    {
        if ($request->hasFile($fieldName)) {
            $file = $request->file($fieldName);
            if (!$file->isValid()) {
                throw ValidationException::withMessages([$fieldName => ['Invalid video upload.']]);
            }
            $mime = (string) $file->getMimeType();
            if (strpos($mime, 'video/') !== 0) {
                throw ValidationException::withMessages([$fieldName => ['File must be a video.']]);
            }
            if ($file->getSize() > 25 * 1024 * 1024) {
                throw ValidationException::withMessages([$fieldName => ['Video must be under 25MB.']]);
            }

            $uploadDir = public_path('uploads/videos');
            if (!is_dir($uploadDir)) {
                mkdir($uploadDir, 0775, true);
            }
            $ext = $file->getClientOriginalExtension() ?: 'mp4';
            $safeExt = preg_replace('/[^a-zA-Z0-9]/', '', $ext) ?: 'mp4';
            $filename = date('YmdHis') . '_' . Str::random(12) . '.' . strtolower($safeExt);
            $file->move($uploadDir, $filename);

            return '/uploads/videos/' . $filename;
        }

        $val = $request->input($fieldName);
        if (!is_string($val) || trim($val) === '') {
            return null;
        }

        $val = trim($val);
        if (strpos($val, 'data:video/') === 0 || strpos($val, 'http://') === 0 || strpos($val, 'https://') === 0 || strpos($val, '/uploads/videos/') === 0) {
            return $val;
        }

        return null;
    }
}
