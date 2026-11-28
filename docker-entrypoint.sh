#!/usr/bin/env bash
set -e

cd /var/www/app

# 1. Configure Apache to listen on Render's PORT (defaults to 80)
LISTEN_PORT="${PORT:-80}"
if [ "$LISTEN_PORT" != "80" ]; then
    sed -i "s/^Listen 80$/Listen ${LISTEN_PORT}/g" /etc/apache2/ports.conf
    sed -i "s/<VirtualHost \*:80>/<VirtualHost *:${LISTEN_PORT}>/g" /etc/apache2/sites-enabled/000-default.conf
fi

# 2. Ensure storage and cache directories exist
mkdir -p \
    storage/app/public \
    storage/framework/cache/data \
    storage/framework/sessions \
    storage/framework/testing \
    storage/framework/views \
    storage/logs \
    bootstrap/cache \
    database

# 3. Create .env if missing
if [ ! -f .env ]; then
    cat > .env << 'EOF'
APP_NAME="Facebook Clone"
APP_ENV=production
APP_KEY=
APP_DEBUG=false
LOG_CHANNEL=stderr
CACHE_DRIVER=file
QUEUE_CONNECTION=sync
SESSION_DRIVER=file
SESSION_LIFETIME=120
EOF
fi

# 4. Smart database configuration (supports Neon/Render PostgreSQL DATABASE_URL, Aiven/MySQL, or SQLite fallback)
if [ -n "${DATABASE_URL:-}" ]; then
    # Strip ?options=... query param if present so Laravel 6 ConfigurationUrlParser does not overwrite PDO options array
    CLEAN_DB_URL="$(php -r '
        $u = getenv("DATABASE_URL");
        $u = preg_replace("/([?&])options=[^&]*(&|$)/", "$1", $u);
        $u = rtrim($u, "?&");
        echo $u;
    ')"
    export DATABASE_URL="$CLEAN_DB_URL"

    if [ -z "${DB_CONNECTION:-}" ]; then
        case "$DATABASE_URL" in
            postgres://*|postgresql://*)
                export DB_CONNECTION=pgsql
                ;;
            mysql://*|mysql2://*)
                export DB_CONNECTION=mysql
                ;;
        esac
    fi

    if [ "${DB_CONNECTION:-}" = "mysql" ] && [ -z "${MYSQL_ATTR_SSL_CA:-}" ]; then
        case "$DATABASE_URL" in
            *ssl-mode=*|*sslmode=*|*ssl=*)
                if [ -f /etc/ssl/certs/ca-certificates.crt ]; then
                    export MYSQL_ATTR_SSL_CA=/etc/ssl/certs/ca-certificates.crt
                fi
                ;;
        esac
    fi

    grep -q "^DB_CONNECTION=" .env && sed -i "s|^DB_CONNECTION=.*|DB_CONNECTION=${DB_CONNECTION}|" .env || echo "DB_CONNECTION=${DB_CONNECTION}" >> .env
elif [ -z "${DB_HOST:-}" ] && ! grep -q "^DB_HOST=" .env; then
    export DB_CONNECTION="${DB_CONNECTION:-sqlite}"
    export DB_DATABASE="${DB_DATABASE:-/var/www/app/database/database.sqlite}"
    touch "$DB_DATABASE"
    if ! grep -q "^DB_CONNECTION=" .env; then
        echo "DB_CONNECTION=${DB_CONNECTION}" >> .env
        echo "DB_DATABASE=${DB_DATABASE}" >> .env
    fi
fi

# 5. Generate or normalize APP_KEY (handles Render generateValue 44-char base64 strings too)
if [ -n "${APP_KEY:-}" ]; then
    case "$APP_KEY" in
        base64:*) ;;
        *)
            if [ "${#APP_KEY}" -eq 44 ]; then
                export APP_KEY="base64:${APP_KEY}"
            elif [ "${#APP_KEY}" -ne 32 ]; then
                export APP_KEY="$(php -r 'echo "base64:".base64_encode(hash("sha256", getenv("APP_KEY"), true));')"
            fi
            ;;
    esac
elif ! grep -q "^APP_KEY=base64:" .env; then
    php artisan key:generate --force --ansi
fi

# Persist runtime exports for Apache workers
{
    [ -n "${DATABASE_URL:-}" ] && printf 'export DATABASE_URL=%q\n' "$DATABASE_URL"
    [ -n "${DB_CONNECTION:-}" ] && printf 'export DB_CONNECTION=%q\n' "$DB_CONNECTION"
    [ -n "${MYSQL_ATTR_SSL_CA:-}" ] && printf 'export MYSQL_ATTR_SSL_CA=%q\n' "$MYSQL_ATTR_SSL_CA"
    [ -n "${APP_KEY:-}" ] && printf 'export APP_KEY=%q\n' "$APP_KEY"
} >> /etc/apache2/envvars

# 6. Run package discovery
php artisan package:discover --ansi

# 7. Generate Laravel Passport encryption keys if not present
if [ -z "${PASSPORT_PRIVATE_KEY:-}" ] && { [ ! -f storage/oauth-private.key ] || [ ! -f storage/oauth-public.key ]; }; then
    php artisan passport:keys --force --ansi
fi

if [ -f storage/oauth-private.key ]; then
    chmod 600 storage/oauth-private.key storage/oauth-public.key || true
fi

# 8. Clear stale caches and set proper permissions for Apache (www-data)
php artisan config:clear --ansi || true
php artisan route:clear --ansi || true
php artisan view:clear --ansi || true

chown -R www-data:www-data storage bootstrap/cache database .env || true

# 9. Run database migrations automatically (non-fatal if external DB is not reachable yet)
php artisan migrate --force --ansi || echo "Warning: Database migration could not run yet. Verify database credentials."

chown -R www-data:www-data storage bootstrap/cache database || true

echo "Starting Apache on 0.0.0.0:${LISTEN_PORT}..."
exec apache2-foreground
