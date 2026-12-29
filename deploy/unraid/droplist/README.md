# Droplijst voor het forum

Een nginx-container die alleen `/droplist/drops.json`, de iconen `/droplist/icons/<id>.png` en de
plaatjes van de monsters `/droplist/monsters/<naam>.png` uitdeelt. De gameserver en Central doen hier
niets voor. Er hoeft geen poort open op de router: de Cloudflare Tunnel (zie `../tunnel/README.md`)
brengt deze adressen naar buiten.

De forumextensie `ext/dodian/droplist` in dodian-forum toont de lijst; zet die pas aan als de
container live is.

## Pakket maken

Op de pc:

```bash
bash tools/scripts/package_unraid.sh droplist
```

`shadowJar` is niet nodig en het gamepakket `build/unraid/dodian-game.tar.gz` blijft zoals het is.

Kopieer `build/unraid/dodian-droplist.tar.gz` naar de server.

## Eerste keer

Start eerst de droplijst en dan pas de tunnel: dit project maakt het netwerk `dodian-droplist`, en
zonder dat netwerk start de tunnel niet.

1. Uitpakken en starten:

   ```bash
   tar -xzf dodian-droplist.tar.gz -C /mnt/user/appdata
   cd /mnt/user/appdata/dodian-droplist
   docker compose up -d
   docker logs dodian-droplist
   ```

2. Zet de nieuwe `docker-compose.yml` van de tunnel in `/mnt/user/appdata/dodian-tunnel` en start
   de tunnel opnieuw. **De webclient en `api.uberon.net` zijn dan even weg.**

   ```bash
   cd /mnt/user/appdata/dodian-tunnel
   docker compose up -d
   ```

3. Voeg bij de tunnel in het Cloudflare-dashboard een public hostname toe:

   | Veld | Waarde |
   |---|---|
   | Subdomain | `api` |
   | Path | `^/droplist/` |
   | Service | `HTTP`, `dodian-droplist:80` |

   Laat Path nooit leeg.

4. Controleer van buiten het thuisnetwerk:

   | Adres | Verwacht |
   |---|---|
   | `/droplist/drops.json` | 200, de lijst |
   | `/droplist/icons/536.png` | 200, een icoon |
   | `/droplist/monsters/cow.png` | 200, een koe |
   | `/droplist/` | 404 |
   | `/api/admin` | nog steeds 404 |

## Bijwerken

Zet de nieuwe map als `public/droplist.new` neer en wissel daarna de mappen om. Herstarten hoeft
niet.

```bash
rm -rf /tmp/droplist
mkdir -p /tmp/droplist
tar -xzf dodian-droplist.tar.gz -C /tmp/droplist
cd /mnt/user/appdata/dodian-droplist
rm -rf public/droplist.new public/droplist.old
cp -r /tmp/droplist/dodian-droplist/public/droplist public/droplist.new
mv public/droplist public/droplist.old
mv public/droplist.new public/droplist
```

Is ook `nginx.conf` of `docker-compose.yml` veranderd, kopieer die dan mee en voer
`docker compose up -d --force-recreate` uit.
