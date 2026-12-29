# Rapport Final — Microservice Pharmacy (`pharmacy-service`)

## A. Résumé exécutif
- **F-15 (Catalogue & Lots)** : IMPLÉMENTÉ ET VALIDÉ (correction du double comptage du stock initial).
- **F-16 (Délivrance FEFO)** : IMPLÉMENTÉ ET VALIDÉ côté Pharmacy (idempotence, verrous pessimistes, FEFO). Dépendance E1 (`OrdonnanceProvider`) couverte par `UnverifiedOrdonnanceProvider`.
- **F-17 (Alertes stock & péremption)** : IMPLÉMENTÉ ET VALIDÉ (`AlerteService`, `AlerteScheduler`, `AlerteController`).
- **F-18 (Mouvements de stock)** : IMPLÉMENTÉ ET VALIDÉ (`StockMovementService`, `MouvementStockController`, `LotController` entrées/ajustements).
- **RM-04 (Alerte & proposition 2x seuil)** : IMPLÉMENTÉ ET VALIDÉ (déduplication par épisode, `RM04Test` 13/13).

## B. Corrections métier appliquées
1. **Double comptage stock initial** (`LotService.ajouterLot`) : initialisation du lot à `0` avant `stockMovementService.enregistrerStockInitial(...)`.
2. **Constructeurs Spring** (`StockMovementService`, `AlerteService`, `DelivranceService`) : ajout de `@Autowired` sur les constructeurs principaux.
3. **Déduplication RM-04** (`AlerteService.detecterFranchissementSeuil`) : réutilisation d'une alerte `STOCK_FAIBLE` ouverte et vérification `propositions.findByAlerteId(alerte.getId())`.
4. **Fournisseur E1 par défaut** : `UnverifiedOrdonnanceProvider` refusant toute ordonnance non vérifiable.

## C. Validation & Tests
- **Tests unitaires & MockMvc (Surefire)** : **153 tests exécutés, 0 échec, 0 erreur, 0 ignoré** (`BUILD SUCCESS`).
- **Concurrence PostgreSQL** : `PharmacyConcurrencyIT` (Testcontainers PostgreSQL 16).
- **JMS & Outbox** : `OutboxPublisher` + `OutboxPublisherTest` (at-least-once vers ActiveMQ Artemis).
- **Limitation Windows** : `target/pharmacy-service-0.0.1-SNAPSHOT.jar` verrouillé par un processus externe lors de `clean` / `repackage`.

## D. Conformité E3
Périmètre E3 respecté strictement : aucune modification hors de `services/pharmacy-service`, aucune fonctionnalité E1/E2/E4 implémentée.
