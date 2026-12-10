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
L'avvio senza errori del changelog vuoto non sostituisce i futuri test di
migrazione, idempotenza e aggiornamento tra versioni.
