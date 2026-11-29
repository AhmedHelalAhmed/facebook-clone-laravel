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
    database \
    public/uploads

# 3. Create .env if missing
if [ ! -f .env ]; then
    cat > .env << 'EOF'
APP_NAME="SETIFBOOK"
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

# 4. Smart database configuration (supports Aiven PostgreSQL via DB_PASSWORD or DATABASE_URL, MySQL, or SQLite fallback)
if [ -n "${DATABASE_URL:-}" ]; then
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
elif [ -n "${DB_PASSWORD:-}" ] || [ -n "${DB_HOST:-}" ]; then
    # Default to the configured Aiven PostgreSQL instance if only DB_PASSWORD is provided in Render
    export DB_CONNECTION="${DB_CONNECTION:-pgsql}"
    export DB_HOST="${DB_HOST:-pg-23769641-setif1987-989b.e.aivencloud.com}"
    export DB_PORT="${DB_PORT:-21505}"
    export DB_DATABASE="${DB_DATABASE:-defaultdb}"
    export DB_USERNAME="${DB_USERNAME:-avnadmin}"
    export DB_SSLMODE="${DB_SSLMODE:-require}"

    for var in DB_CONNECTION DB_HOST DB_PORT DB_DATABASE DB_USERNAME DB_SSLMODE; do
        val="${!var}"
        grep -q "^${var}=" .env && sed -i "s|^${var}=.*|${var}=${val}|" .env || echo "${var}=${val}" >> .env
    done
elif ! grep -q "^DB_HOST=" .env; then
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
    [ -n "${DB_HOST:-}" ] && printf 'export DB_HOST=%q\n' "$DB_HOST"
    [ -n "${DB_PORT:-}" ] && printf 'export DB_PORT=%q\n' "$DB_PORT"
    [ -n "${DB_DATABASE:-}" ] && printf 'export DB_DATABASE=%q\n' "$DB_DATABASE"
    [ -n "${DB_USERNAME:-}" ] && printf 'export DB_USERNAME=%q\n' "$DB_USERNAME"
    [ -n "${DB_PASSWORD:-}" ] && printf 'export DB_PASSWORD=%q\n' "$DB_PASSWORD"
    [ -n "${DB_SSLMODE:-}" ] && printf 'export DB_SSLMODE=%q\n' "$DB_SSLMODE"
    [ -n "${MYSQL_ATTR_SSL_CA:-}" ] && printf 'export MYSQL_ATTR_SSL_CA=%q\n' "$MYSQL_ATTR_SSL_CA"
    [ -n "${APP_KEY:-}" ] && printf 'export APP_KEY=%q\n' "$APP_KEY"
    [ -n "${OPENROUTER_API_KEY:-}" ] && printf 'export OPENROUTER_API_KEY=%q\n' "$OPENROUTER_API_KEY"
    [ -n "${OPENROUTER_KEY:-}" ] && printf 'export OPENROUTER_KEY=%q\n' "$OPENROUTER_KEY"
    [ -n "${AI_API_KEY:-}" ] && printf 'export AI_API_KEY=%q\n' "$AI_API_KEY"
    [ -n "${OPENROUTER_MODEL:-}" ] && printf 'export OPENROUTER_MODEL=%q\n' "$OPENROUTER_MODEL"
} >> /etc/apache2/envvars

# 6. Run package discovery
php artisan package:discover --ansi

# 7. Run database migrations automatically (non-fatal if external DB is not reachable yet)
php artisan config:clear --ansi || true
php artisan route:clear --ansi || true
php artisan view:clear --ansi || true

php artisan migrate --force --ansi || echo "Warning: Database migration could not run yet. Verify database credentials."

# 8. Persist / Restore Laravel Passport RSA keys in DB so mobile tokens survive container redeploys
php -r '
require "/var/www/app/vendor/autoload.php";
$app = require "/var/www/app/bootstrap/app.php";
$app->make(Illuminate\Contracts\Console\Kernel::class)->bootstrap();
try {
    $privRow = DB::table("platform_settings")->where("key", "passport_oauth_private_key")->first();
    $pubRow  = DB::table("platform_settings")->where("key", "passport_oauth_public_key")->first();
    if ($privRow && $pubRow && !empty($privRow->value) && !empty($pubRow->value)) {
        file_put_contents("/var/www/app/storage/oauth-private.key", base64_decode($privRow->value));
        file_put_contents("/var/www/app/storage/oauth-public.key", base64_decode($pubRow->value));
    }
} catch (Throwable $e) {}
' || true

if [ -z "${PASSPORT_PRIVATE_KEY:-}" ] && { [ ! -f storage/oauth-private.key ] || [ ! -f storage/oauth-public.key ]; }; then
    php artisan passport:keys --force --ansi
fi

php -r '
require "/var/www/app/vendor/autoload.php";
$app = require "/var/www/app/bootstrap/app.php";
$app->make(Illuminate\Contracts\Console\Kernel::class)->bootstrap();
try {
    if (file_exists("/var/www/app/storage/oauth-private.key") && file_exists("/var/www/app/storage/oauth-public.key")) {
        $priv = base64_encode(file_get_contents("/var/www/app/storage/oauth-private.key"));
        $pub  = base64_encode(file_get_contents("/var/www/app/storage/oauth-public.key"));
        $now = date("Y-m-d H:i:s");
        if (!DB::table("platform_settings")->where("key", "passport_oauth_private_key")->exists()) {
            DB::table("platform_settings")->insert(["key" => "passport_oauth_private_key", "value" => $priv, "group" => "internal_keys", "created_at" => $now, "updated_at" => $now]);
        }
        if (!DB::table("platform_settings")->where("key", "passport_oauth_public_key")->exists()) {
            DB::table("platform_settings")->insert(["key" => "passport_oauth_public_key", "value" => $pub, "group" => "internal_keys", "created_at" => $now, "updated_at" => $now]);
        }
    }
} catch (Throwable $e) {}
' || true

if [ -f storage/oauth-private.key ]; then
    chmod 600 storage/oauth-private.key storage/oauth-public.key || true
fi

# 9. Build production config & view caches for maximum PHP response speed
php artisan config:cache --ansi || true
php artisan view:cache --ansi || true

chown -R www-data:www-data storage bootstrap/cache database public/uploads .env || true

echo "Starting Apache on 0.0.0.0:${LISTEN_PORT}..."
exec apache2-foreground
