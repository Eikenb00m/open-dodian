# Back-up van de database

`backup.sh` bewaart in `/mnt/disk1/backups/dodian`:

- `dodian_central-<datum>.dump`: de hele database, met accounts, karakters en instellingen van Central;
- `settings-<datum>.tar.gz`: de instellingen en sleutels uit de mappen `dodian-*` in appdata.

De laatste 30 van elk blijven staan. De eerste back-up van elke maand komt ook in de map `maandelijks`;
daarvan blijven er 24 staan, dus twee jaar. Oude back-ups gaan pas weg als de nieuwe is gelukt. Mislukt er
iets, dan geeft Unraid een melding. De database van het forum staat bij de webhost en zit hier niet
bij.

**De back-ups bevatten geheimen.** Deel ze niet en zet ze niet op een openbare share.

## Installeren

1. Zet `backup.sh` in `/mnt/user/appdata/dodian-backup/`.
2. Maak een back-up en test het terugzetten:

   ```bash
   bash /mnt/user/appdata/dodian-backup/backup.sh
   bash /mnt/user/appdata/dodian-backup/backup.sh test
   ```

   De test gebruikt een tijdelijke database en verandert niets aan de echte.
3. Installeer zo nodig de plugin User Scripts (Apps). Maak een script `dodian-backup` met:

   ```bash
   #!/bin/bash
   bash /mnt/user/appdata/dodian-backup/backup.sh
   ```

   Kies Custom met `0 5 * * *` en klik op Apply. Dan draait hij elke nacht om 05:00.

## Tweede kopie

Maak naast `backup.sh` een bestand `backup.env` met de schijf waar ook een kopie op moet:

```bash
COPY_DISK=/mnt/disks/WD_Elements_DISK
```

Elke back-up komt dan ook in de map `dodian-backups` op die schijf, met dezelfde 30 stuks en
maandback-ups. Is de schijf
er niet, dan blijft de back-up op de server gewoon staan en geeft Unraid een melding. Een USB-schijf
heeft vaak geen toegangsrechten: wie de schijf heeft, kan de geheimen lezen.

## Terugzetten

Alles van na de back-up is daarna weg uit het spel. De huidige database blijft bewaard als
`dodian_central_oud`. Vul bij de tweede opdracht de naam van de back-up in.

```bash
docker exec dodian-postgres createdb -U dodian dodian_central_nieuw
docker exec -i dodian-postgres pg_restore -U dodian -d dodian_central_nieuw --exit-on-error < /mnt/disk1/backups/dodian/BESTAND.dump
```

Geeft dat een fout, stop dan: er is nog niets veranderd. Ging het goed, wissel de databases dan om:

```bash
docker stop dodian-game
docker stop dodian-central
docker exec dodian-postgres psql -U dodian -d postgres -c "alter database dodian_central rename to dodian_central_oud"
docker exec dodian-postgres psql -U dodian -d postgres -c "alter database dodian_central_nieuw rename to dodian_central"
docker start dodian-central
docker start dodian-game
```

Werkt alles, dan kan de oude weg met `docker exec dodian-postgres dropdb -U dodian dodian_central_oud`.
Bestaat `dodian_central_oud` nog van een vorige keer, verwijder die dan eerst.
