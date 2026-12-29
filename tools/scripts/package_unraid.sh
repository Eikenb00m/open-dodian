#!/usr/bin/env bash
# Collects the Docker build context for the Unraid server in build/unraid/dodian-game.tar.gz,
# and the forum drop list container in build/unraid/dodian-droplist.tar.gz.
# Run :server:app:shadowJar first. Secrets (game.key, game.yml, .env) are deliberately left out.
set -euo pipefail
cd "$(dirname "$0")/../.."

refuse_secrets() {
    if find "$1" -name '*.key' -o -name game.yml -o -name .env | grep -q .; then
        echo "Refusing to package: a secret ended up in $1" >&2
        exit 1
    fi
}

jar=server/app/build/libs/server.jar
for path in "$jar" .data/cache/LIVE .data/cache/SERVER .data/gamevals .data/gamevals-binary; do
    [ -e "$path" ] || { echo "Missing $path" >&2; exit 1; }
done

out=build/unraid/dodian-game
rm -rf "$out"
mkdir -p "$out/data/cache"
cp deploy/unraid/{Dockerfile,entrypoint.sh,docker-compose.yml,env.example,game.unraid.yml} "$jar" "$out/"
# A Windows checkout can carry CRLF, which sh and compose do not accept.
sed -i 's/\r$//' "$out"/{Dockerfile,entrypoint.sh,docker-compose.yml,env.example,game.unraid.yml}
cp -r .data/cache/LIVE .data/cache/SERVER "$out/data/cache/"
cp -r .data/gamevals .data/gamevals-binary "$out/data/"
[ ! -d .data/world-spawns ] || cp -r .data/world-spawns "$out/data/"

refuse_secrets "$out"

tar -C build/unraid -czf build/unraid/dodian-game.tar.gz dodian-game
echo "Wrote build/unraid/dodian-game.tar.gz ($(git rev-parse --short HEAD))"

./gradlew :or-cache:exportDropList
out=build/unraid/dodian-droplist
rm -rf "$out"
mkdir -p "$out/public"
cp deploy/unraid/droplist/{docker-compose.yml,nginx.conf} "$out/"
sed -i 's/\r$//' "$out"/{docker-compose.yml,nginx.conf}
cp -r or-cache/build/droplist "$out/public/droplist"
refuse_secrets "$out"
tar -C build/unraid -czf build/unraid/dodian-droplist.tar.gz dodian-droplist
echo "Wrote build/unraid/dodian-droplist.tar.gz ($(git rev-parse --short HEAD))"
