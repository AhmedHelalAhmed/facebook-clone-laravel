<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

class AddProfessionsAndMedicalPosts extends Migration
{
    public function up()
    {
        if (Schema::hasTable('users')) {
            Schema::table('users', function (Blueprint $table) {
                if (!Schema::hasColumn('users', 'profession')) {
                    $table->string('profession', 50)->default('other')->index();
                }
                if (!Schema::hasColumn('users', 'medical_specialty')) {
                    $table->string('medical_specialty', 80)->nullable()->index();
                }
            });
        }

        if (!Schema::hasTable('medical_posts')) {
            Schema::create('medical_posts', function (Blueprint $table) {
                $table->bigIncrements('id');
                $table->unsignedBigInteger('doctor_id')->index();
                $table->unsignedBigInteger('post_id')->nullable()->index();
                $table->string('specialty', 80)->index();
                $table->string('title_fr', 450);
                $table->text('summary_fr');
                $table->text('key_points_fr')->nullable();
                $table->string('original_title', 500)->nullable();
                $table->string('original_language', 40)->nullable();
                $table->string('source_name', 190)->default('PubMed / NIH');
                $table->string('source_url', 600)->nullable();
                $table->string('journal', 255)->nullable();
                $table->string('authors', 400)->nullable();
                $table->string('doi', 160)->nullable();
                $table->string('published_at_source', 80)->nullable();
                $table->string('ai_model', 160)->nullable();
                $table->unsignedInteger('views_count')->default(0);
                $table->timestamps();

                $table->index(['specialty', 'created_at'], 'idx_med_posts_spec_created');
                $table->foreign('doctor_id')->references('id')->on('users')->onDelete('cascade');
            });
        }
    }

    public function down()
    {
        Schema::dropIfExists('medical_posts');
    }
}
