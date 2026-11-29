<?php

use Illuminate\Support\Facades\Route;

Auth::routes();

Route::get('/download/setifbook-lite.apk', 'AppController@downloadApk')->name('download.apk');
Route::get('/download', 'AppController@downloadApk');

// Allow Guests (visitors without login) to browse the Website & Medical Portal freely
Route::get('{any}', 'AppController@index')
    ->where('any', '.*')
    ->name('home');
