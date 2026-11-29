FROM composer:2 AS composer_bin
FROM php:8.0-apache

COPY --from=ghcr.io/mlocati/php-extension-installer:2.13.4 /usr/bin/install-php-extensions /usr/local/bin/
COPY --from=composer_bin /usr/bin/composer /usr/bin/composer

RUN install-php-extensions mysqli pdo_mysql pgsql pdo_pgsql zip opcache && \
    a2enmod rewrite headers deflate && \
    printf "upload_max_filesize=32M\npost_max_size=36M\nmemory_limit=256M\nopcache.enable=1\nopcache.memory_consumption=128\nopcache.interned_strings_buffer=16\nopcache.max_accelerated_files=10000\nopcache.validate_timestamps=0\nrealpath_cache_size=4096K\nrealpath_cache_ttl=600\n" > /usr/local/etc/php/conf.d/setifbook-performance.ini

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
