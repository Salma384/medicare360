# Rapport de Validation Runtime E3 — MediCare360

## 1. État de l'environnement observé
- **Branche** : `feature/F-16-delivrance-fefo` (aucune commande Git d'écriture exécutée).
- **Java** : `openjdk version "21.0.13.1" 2026-11-17 LTS`
- **Conteneurs Docker lancés** :
  - `medicare360-postgres-1` (`127.0.0.1:15432->5432/tcp`)
  - `e3-test-mongo` (`27017:27017`)
  - `e3-test-mailhog` (`1025:1025`, UI `18025:8025`)
  - `e3-test-artemis` (`61616:61616`, UI `18161:8161`)

## 2. Services & Validation
| Composant / Règle | Statut | Preuves |
| :--- | :--- | :--- |
| `pharmacy-service` (F-15, F-17, F-18, RM-04) | VALIDÉ EN RUNTIME (Testcontainers) | 153 Surefire + 8 Failsafe (`PharmacyRestIntegrationIT`, `PharmacyConcurrencyIT`, `PharmacyRepositoryIT`) |
| `pharmacy-service` (F-16) | BLOQUÉ PAR UNE DÉPENDANCE | Dépend d'E1 (`OrdonnanceProvider` réel) |
| `config-server` (`8888`), `api-gateway` (`8086`) | VALIDÉ EN RUNTIME | `/actuator/health` → `UP` |
| `lab-service` (F-19..F-21, RM-05) | VALIDÉ UNIQUEMENT PAR TEST UNITAIRE | `RM05Test` (3/3) |
| `mutuelle-soap` (`8085`) | VALIDÉ UNIQUEMENT PAR TEST UNITAIRE | `MutuelleSoapTest` (1/1) |
| `billing-service` (F-22..F-24, RM-03) | VALIDÉ UNIQUEMENT PAR TEST UNITAIRE | `RM03Test` (2/2) |
| `notification-service` (F-25..F-27) | VALIDÉ UNIQUEMENT PAR TEST UNITAIRE | `NotificationServiceTest` (1/1) |

## 3. Conformité E3
Périmètre E3 respecté (pages 5, 6, 7, 9, 13 de `docs/Projet_01_MediCare360.pdf`). Aucun fichier `core/`, `infra/` ou `.github/` modifié.
