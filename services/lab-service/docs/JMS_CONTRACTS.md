# Contrats JMS — Laboratory Service (`lab-service`)

- **Queue entrante (F-19)** : `lab.demandes` (`DemandeAnalyseListener`)
- **Topic sortant (F-21 / RM-05)** : `medicare.events` (`ResultatCritiqueDetecte`, `ResultatAnalyseValide`) via `LabOutboxPublisher` (intervalle `5s`).
