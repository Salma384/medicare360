# Rapport Final — Composants Transversaux E3 (`gateway/`)

## A. Résumé exécutif
- **Branche** : `feature/F-16-delivrance-fefo` (aucune commande Git d'écriture exécutée).
- **Modules validés (`mvnw.cmd clean verify` avec Java 21)** :
  - `gateway/discovery-server` (port `8761`) : **1/1 test réussi** (`BUILD SUCCESS`).
  - `gateway/config-server` (port `8888`) : **1/1 test réussi** (`BUILD SUCCESS`).
  - `gateway` / `api-gateway` (port `8086`) : **1/1 test réussi** (`BUILD SUCCESS`, 4 routes vérifiées).

## B. Routes API Gateway (`gateway/src/main/resources/application.yaml`)
| Route ID | Predicate | Filtre | Cible par défaut |
| :--- | :--- | :--- | :--- |
| `pharmacy-service` | `Path=/pharmacy/**` | `StripPrefix=1` | `${PHARMACY_SERVICE_URL:http://localhost:8081}` |
| `lab-service` | `Path=/lab/**` | `StripPrefix=1` | `${LAB_SERVICE_URL:http://localhost:8082}` |
| `billing-service` | `Path=/billing/**` | `StripPrefix=1` | `${BILLING_SERVICE_URL:http://localhost:8083}` |
| `notification-service` | `Path=/notifications/**` | `StripPrefix=1` | `${NOTIFICATION_SERVICE_URL:http://localhost:8084}` |

## C. Configuration centralisée (`gateway/config-repository/`)
- Fichiers créés (sans secrets) : `application.yaml`, `pharmacy-service.yaml`, `lab-service.yaml`, `billing-service.yaml`, `notification-service.yaml`.

## D. Matrice JMS Producteurs / Consommateurs (Audit)
| Événement | Producteur | Destination | Consommateur | Statut / Écart |
| :--- | :--- | :--- | :--- | :--- |
| `StockFaibleDetecte` / `LotPerimeDetecte` | `pharmacy-service` | `stock.alerts` | `notification-service` (`NotificationListener`) | Aligné |
| `DemandeAnalyse` | E1 (Core) | `lab.demandes` | `lab-service` (`DemandeAnalyseListener`) | Contrat prêt (E1 externe) |
| `ResultatCritiqueDetecte` / `ResultatAnalyseValide` | `lab-service` | `medicare.events` | `notification-service` (à abonner sur `medicare.events`) | Abonnement Notification à compléter |
| `FacturationEvent` | E1 / `pharmacy-service` | `medicare.events` | `billing-service` (`FacturationListener`) | Contrat prêt |

## E. Conformité E3 & Dépendances externes
- Périmètre E3 respecté (pages 9 et 13 de `docs/Projet_01_MediCare360.pdf`).
- Dépendances externes restantes : Keycloak/JWT (E4), démarrage runtime simultané de tous les services avec Eureka/Artemis.
