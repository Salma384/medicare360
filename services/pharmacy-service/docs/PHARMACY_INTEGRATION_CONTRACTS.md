# Contrats d'Intégration — Pharmacy Service

## 1. Contrat E1 (Core Jakarta EE) — Ordonnances
- **Statut** : PROPOSÉ (non validé avec E1 ; repli `UnverifiedOrdonnanceProvider` actif par défaut).
- **Interface** : `ma.upf.medicare.pharmacy.integration.OrdonnanceProvider`
- **Méthode** : `Optional<Ordonnance> trouverParReference(String reference)`
- **Statuts admissibles** : `VALIDEE`, `VALIDÉE`, `DELIVRABLE`, `APPROUVEE`, `APPROUVÉE`.

## 2. Contrat E2 (Interface Web) — REST API
- **Statut** : CONFIRMÉ côté Pharmacy (`/api/v1/**`, OpenAPI `/v3/api-docs`, Swagger `/swagger-ui/index.html`).
- **Endpoints** :
  - `POST /api/v1/delivrances` (Header `Idempotency-Key` obligatoire)
  - `GET /api/v1/medicaments/{id}/stock-disponible`
  - `POST /api/v1/medicaments/{medicamentId}/lots/{lotId}/entrees`
  - `POST /api/v1/medicaments/{medicamentId}/lots/{lotId}/ajustements`
  - `GET /api/v1/alertes`, `PATCH /api/v1/alertes/{id}/prise-en-compte`
  - `GET /api/v1/propositions-commandes`
  - `GET /api/v1/mouvements-stock`

## 3. Contrat E4 (Sécurité & DevOps)
- **Statut** : DÉPENDANCE EXTERNE (Keycloak / Gateway non configurés dans ce module).
- **Variables d'environnement** : `SERVER_PORT`, `PHARMACY_DB_URL`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `ARTEMIS_BROKER_URL`, `ARTEMIS_USER`, `ARTEMIS_PASSWORD`.

## 4. Contrats Événementiels JMS (Notification & Billing)
- **Destination** : `stock.alerts`
- **Événements** : `StockFaibleDetecte`, `LotPerimeDetecte`
- **Propriétés JMS** : `eventId`, `eventType`, `correlationId`.
