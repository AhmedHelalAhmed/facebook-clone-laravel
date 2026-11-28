FROM composer:2 AS composer_bin

FROM php:8.0-apache

RUN (apt-get update -yqq || ( \
      printf "deb http://archive.debian.org/debian bullseye main\ndeb http://archive.debian.org/debian-security bullseye-security main\n" > /etc/apt/sources.list && \
      apt-get -o Acquire::Check-Valid-Until=false update -yqq \
    )) && \
    apt-get -o Acquire::Check-Valid-Until=false install -y --no-install-recommends \
      zip unzip git libzip-dev libpq-dev libsqlite3-dev && \
    a2enmod rewrite headers && \
    docker-php-ext-install mysqli pdo pdo_mysql pgsql pdo_pgsql zip && \
    rm -rf /var/lib/apt/lists/*

COPY --from=composer_bin /usr/bin/composer /usr/bin/composer

WORKDIR /var/www/app

COPY default.conf /etc/apache2/sites-enabled/000-default.conf
COPY dist/ /var/www/app/
COPY docker-entrypoint.sh /usr/local/bin/docker-entrypoint.sh

RUN chmod +x /usr/local/bin/docker-entrypoint.sh /var/www/app/artisan && \
    mkdir -p storage/app/public storage/framework/cache/data storage/framework/sessions storage/framework/testing storage/framework/views storage/logs bootstrap/cache database && \
    php artisan package:discover --ansi && \
    chown -R www-data:www-data /var/www/app/storage /var/www/app/bootstrap/cache /var/www/app/database

EXPOSE 80

ENTRYPOINT ["/usr/local/bin/docker-entrypoint.sh"]
