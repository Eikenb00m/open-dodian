#!/bin/sh
set -eu

# Without this check the server would generate a new key, and no existing client could log in.
for file in game.yml .data/game.key; do
    if [ ! -f "$file" ] || [ ! -r "$file" ]; then
        echo "Missing or unreadable: /app/$file (see deploy/unraid/README.md)" >&2
        exit 1
    fi
done

exec java $JAVA_OPTS -jar server.jar
