# Changelog Liquibase — axon-release

Questo servizio gestisce il proprio changelog Liquibase in modo indipendente
dagli altri servizi. Lo schema applicativo previsto è `release`.

## Struttura

```text
db/
├── README.md
└── changelog/
    ├── db.changelog-master.xml
    ├── v1.0.0.xml
    └── v1.0.0/
        └── 001-descrizione.xml
```

Il master include i file di release; ogni file di release include i singoli
changeset nell'ordine previsto. L'esempio sopra mostra la struttura da usare
quando sarà presente un changeset: non aggiungere include verso file
inesistenti.

## Convenzioni

- Un file per changeset, con nome progressivo e descrittivo, ad esempio
  `001-create-project.xml`.
- ID nel formato `release-<numero>-<descrizione>`, ad esempio
  `release-001-create-project`. Gli ID devono essere univoci per il servizio.
- Ogni changeset deve avere un `author` e un commento che ne descriva lo scopo.
- Nomi di tabelle e colonne in `snake_case`.
- Quando un changeset crea oggetti, aggiungere nello stesso changeset i grant
  necessari all'identità applicativa `rlsu`, secondo i privilegi concordati
  con i DBA. Valutare anche i permessi sulle sequenze.
- Non introdurre dipendenze dirette dagli schemi o dai changelog di altri
  servizi.

### Esempio di inclusione

Nel file `v1.0.0.xml`, quando il file indicato esiste:

```xml
<include file="v1.0.0/001-create-project.xml"
         relativeToChangelogFile="true"/>
```

L'elemento va inserito all'interno di `<databaseChangeLog>`. L'esempio non
crea la tabella: i changeset di dominio saranno aggiunti nei vertical slice.

## Regole di manutenzione

- **Non modificare né spostare un changeset già applicato.** Per correggerlo,
  aggiungere un nuovo changeset.
- Progettare le migrazioni per rollout compatibili tra versioni applicative
  contemporanee. Rinviare le operazioni distruttive a una release successiva.
- Usare `tagDatabase` solo per i milestone di release concordati. La baseline
  `v1.0.0-baseline` sarà introdotta in F2-T05.
- In caso di errore, non eseguire rollback automatici: seguire la procedura
  concordata con i DBA.

## Identità e configurazione

L'identità di migrazione prevista è `rlsa`; l'identità applicativa è `rlsu`
e non dispone di privilegi DDL. Le credenziali saranno fornite tramite Secret
distinti, senza valori reali nel repository.

La configurazione delle credenziali, degli schemi e dell'esecuzione delle
migrazioni è trattata nei task successivi di F2.

## Validazione del changelog

La validazione automatica del changelog Liquibase è rimandata a **F2-T06**,
insieme ai test di migrazione su PostgreSQL tramite Dev Services.

Al momento non è configurato un goal Maven separato `liquibase:validate`.


## Verifica manuale di migrazione N → N+1

Questa prova verifica che Liquibase applichi un nuovo changeset a un database
che contiene già la baseline, senza riapplicare o modificare quest'ultima.

Usare una copia di lavoro temporanea e un database PostgreSQL **dedicato alla
prova**. Non eseguire la procedura su database condivisi o contenenti dati reali.
Il changeset di prova non deve essere pubblicato come migrazione applicativa.

1. Avviare il servizio contro il database vuoto e verificare che Liquibase abbia
   applicato il marker `v1.0.0-baseline`. Fermare il servizio mantenendo il
   database per il secondo avvio.

2. Creare temporaneamente
   `src/main/resources/db/changelog/v1.0.0/099-test-col.xml`:

   ```xml
   <?xml version="1.0" encoding="UTF-8"?>
   <databaseChangeLog xmlns="http://www.liquibase.org/xml/ns/dbchangelog"
                      xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                      xsi:schemaLocation="http://www.liquibase.org/xml/ns/dbchangelog http://www.liquibase.org/xml/ns/dbchangelog/dbchangelog-latest.xsd">

       <changeSet id="SERVIZIO-099-test-col" author="test">
           <comment>Prova temporanea di migrazione dalla baseline.</comment>

           <createTable tableName="migrazione_test">
               <column name="id" type="BIGINT">
                   <constraints primaryKey="true" nullable="false"/>
               </column>
           </createTable>

           <addColumn tableName="migrazione_test">
               <column name="colonna_test" type="VARCHAR(100)"/>
           </addColumn>
       </changeSet>
   </databaseChangeLog>
   ```

   Sostituire `SERVIZIO` con `catalog`, `release` oppure `integrations`.
   La tabella e la colonna sono create esclusivamente per questa prova.

3. In `src/main/resources/db/changelog/v1.0.0.xml`, aggiungere dopo l'include
   del marker:

   ```xml
   <include relativeToChangelogFile="true"
            file="v1.0.0/099-test-col.xml"/>
   ```

   Non modificare `001-baseline-marker.xml`.

4. Riavviare il servizio sullo **stesso database**. Nei log, verificare che il
   nuovo changeset venga eseguito e che il marker non venga riapplicato.

5. Verificare il risultato sul database di prova. Le query seguenti assumono
   che Liquibase e la tabella di prova usino lo schema `public`:

   ```sql
   SELECT id, exectype, tag, orderexecuted
   FROM public.databasechangelog
   ORDER BY orderexecuted;

   SELECT column_name, data_type
   FROM information_schema.columns
   WHERE table_schema = 'public'
     AND table_name = 'migrazione_test'
   ORDER BY ordinal_position;

   SELECT locked
   FROM public.databasechangeloglock;
   ```

   Devono risultare il marker originale e il nuovo changeset, le colonne
   `id` e `colonna_test`, e `locked = false`.

6. Terminata la verifica, eliminare le modifiche temporanee dalla copia di
   lavoro e, quando non serve più, eliminare il solo database di prova.

## Realm Keycloak di sviluppo

In locale, Keycloak Dev Services importa
`src/main/resources/dev/realm-axon.json` nel realm `axon`.

Sono disponibili tre utenti di prova:

| Utente | Ruolo realm |
|---|---|
| `dev-developer` | `DEVELOPER` |
| `dev-team-leader` | `TEAM_LEADER` |
| `dev-admin` | `AXON_ADMIN` |

Le password sono valori fittizi **dev-only**, consultabili nel file del realm.
Il client web locale è `axon-web-dev`; il client machine-to-machine è
`axon-m2m-dev`, anch'esso configurato con un secret fittizio dev-only.

**Il realm e tutte le sue credenziali sono esclusivamente per sviluppo locale:
non usarli né promuoverli in ambienti condivisi, collaudo o produzione.**

La copia di riferimento del realm si trova in `docs/dev/realm-axon.json`
nel repository ombrello. Per aggiornarla e sincronizzare le copie nei servizi,
seguire `docs/dev/README.md` dell'ombrello.

Una modifica al file non aggiorna automaticamente un realm già importato:
occorre ricreare il Dev Service e verificare la nuova importazione.
