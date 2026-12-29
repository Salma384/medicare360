# Architecture du Microservice Pharmacy (`pharmacy-service`)

## 1. Architecture générale

```mermaid
flowchart LR
    Client[API Gateway / Client] --> Controllers[REST Controllers /api/v1]
    Controllers --> Services[Services Métier @Transactional]
    Services --> Repos[Spring Data JPA Repositories]
    Repos --> PG[(PostgreSQL 16)]
    Services --> Outbox[(OutboxEvent Table)]
    OutboxPub[OutboxPublisher @Scheduled] --> Outbox
    OutboxPub --> Artemis[ActiveMQ Artemis]
    Services --> E1[OrdonnanceProvider E1]
```

## 2. Séquence de délivrance FEFO (F-16) & RM-04

```mermaid
sequenceDiagram
    participant C as DelivranceController
    participant S as DelivranceService
    participant E1 as OrdonnanceProvider
    participant DB as PostgreSQL
    participant A as AlerteService
    C->>S: delivrerOrdonnance(ref, idempotencyKey)
    S->>DB: Vérifier idempotence & ordonnance
    S->>E1: trouverParReference(ref)
    S->>DB: Verrouiller Médicaments (ordre ID croissant) + Lots FEFO
    S->>DB: Enregistrer Delivrance, Lignes, Allocations, Mouvements SORTIE
    S->>A: detecterFranchissementSeuil(id, stockAvant, stockApres, ref)
    A->>DB: Créer/Réutiliser AlerteStock + PropositionCommandeFournisseur (2x seuil) + OutboxEvent
```

## 3. Cycle de vie des alertes (F-17)

```mermaid
stateDiagram-v2
    [*] --> ACTIVE : Seuil franchi / Péremption détectée
    ACTIVE --> PRISE_EN_COMPTE : PATCH /api/v1/alertes/{id}/prise-en-compte
    ACTIVE --> RESOLUE : Réapprovisionnement >= seuil
    PRISE_EN_COMPTE --> RESOLUE : Réapprovisionnement >= seuil
```
