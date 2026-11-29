<?php

use Illuminate\Support\Facades\Route;

Auth::routes();

Route::get('/download/setifbook-lite.apk', 'AppController@downloadApk')->name('download.apk');
Route::get('/download', 'AppController@downloadApk');

Route::get('{any}', 'AppController@index')
    ->where('any', '.*')
    ->middleware('auth')
    ->name('home');
