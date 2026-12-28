#!/bin/bash
# Nightly backup of the Central database and the server settings. See README.md.
#   backup.sh        make a backup
#   backup.sh test   restore the newest backup into a temporary database and drop that again
set -euo pipefail
umask 077

SETTINGS_FILE="$(dirname "${BASH_SOURCE[0]}")/backup.env"
[ ! -f "$SETTINGS_FILE" ] || . "$SETTINGS_FILE"

CONTAINER="${CONTAINER:-dodian-postgres}"
DB_USER="${DB_USER:-dodian}"
DB_NAME="${DB_NAME:-dodian_central}"
DISK="${DISK:-/mnt/disk1}"
TARGET="${TARGET:-$DISK/backups/dodian}"
APPDATA="${APPDATA:-/mnt/user/appdata}"
KEEP="${KEEP:-30}"
KEEP_MONTHS="${KEEP_MONTHS:-24}"
# Optional second disk, such as /mnt/disks/USB_DISK. The copy goes in its folder dodian-backups.
COPY_DISK="${COPY_DISK:-}"
TEST_DB="dodian_backup_test"
NOTIFY="/usr/local/emhttp/webGui/scripts/notify"

message="Back-up mislukt"
finish() {
    local code=$?
    rm -f "$TARGET"/*.partial "$TARGET"/maandelijks/*.partial 2>/dev/null || true
    if [ "$code" -ne 0 ]; then
        echo "FOUT: $message" >&2
        [ -x "$NOTIFY" ] && "$NOTIFY" -i alert -s "Dodian back-up" -d "$message" || true
    fi
    exit "$code"
}
trap finish EXIT

newest() { find "$TARGET" -maxdepth 1 -type f -name "$1" | sort | tail -n 1; }

prune() {
    find "$1" -maxdepth 1 -type f -name "$2" | sort | head -n "-$3" |
        while IFS= read -r old; do rm -f -- "$old"; done
}

psql_run() { docker exec -e PGOPTIONS="-c client_min_messages=warning" "$CONTAINER" psql -v ON_ERROR_STOP=1 -U "$DB_USER" -d "$1" -Atqc "$2"; }

copy_file() {
    local name
    name="$(basename "$1")"
    cp -- "$1" "$2/$name.partial" && cmp -s -- "$1" "$2/$name.partial" && mv -- "$2/$name.partial" "$2/$name"
}

# Keeps the first backup of every month in the subfolder "maandelijks".
keep_monthly() {
    local folder="$1/maandelijks" month="${stamp:0:7}"
    mkdir -p "$folder"
    compgen -G "$folder/$DB_NAME-$month-*.dump" >/dev/null || copy_file "$dump" "$folder" || return 1
    compgen -G "$folder/settings-$month-*.tar.gz" >/dev/null || copy_file "$settings" "$folder" || return 1
    prune "$folder" "$DB_NAME-*.dump" "$KEEP_MONTHS"
    prune "$folder" "settings-*.tar.gz" "$KEEP_MONTHS"
}

COUNT_TABLES="select count(*) from pg_tables where schemaname not in ('pg_catalog','information_schema')"

restore_test() {
    local dump tables
    dump="$(newest "$DB_NAME-*.dump")"
    message="Geen back-up gevonden in $TARGET"
    [ -n "$dump" ]
    message="Terugzetten van $(basename "$dump") in een tijdelijke database is mislukt"
    psql_run postgres "drop database if exists $TEST_DB"
    psql_run postgres "create database $TEST_DB"
    local ok=0
    docker exec -i "$CONTAINER" pg_restore --exit-on-error --no-owner -U "$DB_USER" -d "$TEST_DB" <"$dump" || ok=1
    tables="$(psql_run "$TEST_DB" "$COUNT_TABLES")" || ok=1
    psql_run postgres "drop database if exists $TEST_DB"
    if [ "$ok" -ne 0 ] || [ "${tables:-0}" -eq 0 ]; then exit 1; fi
    echo "Terugzetten gelukt: $(basename "$dump"), $tables tabellen. De tijdelijke database is weer weg."
}

# On Unraid a path below an unmounted disk is RAM, and is gone after a reboot.
message="$DISK is niet gekoppeld"
mountpoint -q "$DISK"

if [ "${1:-}" = "test" ]; then
    restore_test
    exit 0
fi

mkdir -p "$TARGET"
stamp="$(date +%F-%H%M%S)"

message="De database kon niet worden opgeslagen"
dump="$TARGET/$DB_NAME-$stamp.dump"
docker exec "$CONTAINER" pg_dump -U "$DB_USER" -Fc "$DB_NAME" >"$dump.partial"
message="De back-up van de database is onleesbaar"
docker exec -i "$CONTAINER" pg_restore --list <"$dump.partial" | grep "TABLE DATA" >/dev/null
mv "$dump.partial" "$dump"

message="De instellingen konden niet worden opgeslagen"
settings="$TARGET/settings-$stamp.tar.gz"
cd "$APPDATA"
folders=()
for folder in dodian-game dodian-central dodian-tunnel; do
    [ -d "$folder" ] && folders+=("$folder")
done
message="Geen mappen met instellingen gevonden in $APPDATA"
[ "${#folders[@]}" -gt 0 ]
find "${folders[@]}" -maxdepth 3 -type f -size -1024k \
    \( -name '*.yml' -o -name '*.yaml' -o -name '.env' -o -name '*.key' \) -print0 |
    tar --null -T - -czf "$settings.partial"
tar -tzf "$settings.partial" | grep . >/dev/null
mv "$settings.partial" "$settings"

message="De maandback-up kon niet worden bewaard"
if ! keep_monthly "$TARGET"; then exit 1; fi
prune "$TARGET" "$DB_NAME-*.dump" "$KEEP"
prune "$TARGET" "settings-*.tar.gz" "$KEEP"

echo "Back-up klaar: $dump ($(du -h "$dump" | cut -f1)) en $(basename "$settings")"

if [ -n "$COPY_DISK" ]; then
    copy="$COPY_DISK/dodian-backups"
    message="De back-up op de server is gelukt, maar de tweede schijf $COPY_DISK is niet gekoppeld"
    mountpoint -q "$COPY_DISK"
    message="De back-up op de server is gelukt, maar de kopie naar $copy is mislukt"
    mkdir -p "$copy"
    rm -f "$copy"/*.partial "$copy"/maandelijks/*.partial
    if ! copy_file "$dump" "$copy" || ! copy_file "$settings" "$copy" || ! keep_monthly "$copy"; then exit 1; fi
    prune "$copy" "$DB_NAME-*.dump" "$KEEP"
    prune "$copy" "settings-*.tar.gz" "$KEEP"
    echo "Kopie klaar: $copy"
fi
