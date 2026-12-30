# Rapport Final — Billing Service (`billing-service`)

## A. Résumé exécutif
- **Branche** : `feature/F-16-delivrance-fefo` (aucune commande Git d'écriture exécutée).
- **Module** : `services/billing-service` (port `8083`, base PostgreSQL `billing_db`).
- **Build Maven (`mvnw.cmd clean verify` avec Java 21)** : **BUILD SUCCESS** (1m39s, JAR packagé).

## B. Fonctionnalités implémentées (F-22, F-23, F-24, RM-03)
- **F-22 (Facturation automatique)** : `FacturationListener` (`@JmsListener` sur `medicare.events`) + `FactureService.genererFacture` (idempotence par `referenceOperation` avec contrainte unique `uk_facture_ref_op`).
- **F-23 (Intégration SOAP Mutuelle)** : `SoapMutuelleClient` appelant `http://localhost:8085/ws/mutuelle` en XML SOAP avec timeouts (3s connexion, 5s lecture).
- **RM-03 (Plafond & reprise)** : passage en `EN_ATTENTE_MUTUELLE` si SOAP est indisponible, puis recalcul automatique via `MutuelleRetryScheduler`.
- **F-24 (PDF & Paiements)** : `FacturePdfService` (OpenPDF, `application/pdf` sur `GET /api/v1/factures/{id}/pdf`), paiements partiels et totaux avec contrôle anti-surpaiement.

## C. Tests
- `RM03Test` : 6 scénarios (remboursement normal, SOAP indisponible, reprise automatique, paiement partiel/total, surpaiement, idempotence).
- `FacturePdfServiceTest` : génération et validation d'en-tête `%PDF`.

## D. Conformité E3 & Dépendances externes
- Périmètre E3 respecté (pages 6, 7 RM-03, 9, 13 de `docs/Projet_01_MediCare360.pdf`). Aucun fichier hors `services/billing-service` modifié.
- Dépendances externes restantes : événements `ConsultationCloturee` (E1), `DelivranceTerminee` (Pharmacy), Keycloak/JWT (E4).
