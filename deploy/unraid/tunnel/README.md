# Cloudflare Tunnel naar Central

Brengt alleen `/api/registration`, `/api/highscores`, `/worlds.js`, `/jav_config.ws` en
`/worldslist.ws` van Central naar buiten, voor het forum en de client. Er hoeft geen poort open op
de router.

1. Cloudflare-dashboard, Zero Trust, Networks, Tunnels: maak een tunnel `dodian-central` van het
   type Cloudflared en kopieer het token. Het token is een geheim.
2. Zet `docker-compose.yml` in `/mnt/user/appdata/dodian-tunnel`, kopieer `env.example` naar `.env`,
   vul het token in en start:

   ```bash
   chmod 600 .env
   docker compose up -d
   docker logs dodian-tunnel
   ```

3. Voeg bij de tunnel één public hostname toe:

   | Veld | Waarde |
   |---|---|
   | Subdomain | `api` |
   | Path | zie hieronder |
   | Service | `HTTP`, `dodian-central:8080` |

   ```text
   ^/(api/registration|api/highscores|jav_config\.ws|worldslist\.ws|worlds\.js)(/|$)
   ```

   Laat Path nooit leeg: dan staat heel Central open, ook `/api/admin`.
4. Controleer van buiten het thuisnetwerk:

   | Adres | Verwacht |
   |---|---|
   | `/api/highscores/skills` | een lijst met skills |
   | `/worlds.js` | de worlds met het aantal spelers |
   | `/api/admin` | 404 |
   | `/health` | 404 |
   | `/` | 404 |

De tunnelcontainer kan alles in het netwerk `dodian` bereiken, dus wie in het Cloudflare-account kan,
kan de tunnel ook naar Postgres laten wijzen. Zet daar tweestapsverificatie aan.
