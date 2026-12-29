# Laboratory Service (`lab-service`)

- **Port** : `8082`
- **Base de données** : PostgreSQL (`lab_db`)
- **Fonctionnalités** : F-19 (réception asynchrone), F-20 (cycle de vie `DEMANDEE → PRELEVEE → EN_ANALYSE → VALIDEE → TRANSMISE`), F-21 (résultats & valeurs de référence), RM-05 (`ResultatCritiqueDetecte` via Outbox/JMS).
