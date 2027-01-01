# Audit Global avant Intégration Finale E3 — MediCare360

**Date** : 1er janvier 2027
**Worktree** : `C:\Users\pc\Desktop\4TH\medicare360-e3-integration`
**Branche** : `feature/e3-global-integration`
**SHA initial** : `7a5873c05ddd043a09da9c08f48b7d53d49b239c`
**Statut Git** : propre (lecture seule, aucune modification de code)

---

## 1. Conformité au PDF officiel (`Projet_01_MediCare360.pdf`)

- **Pages 5-6** : F-15 à F-27 (Pharmacy, Laboratory, Billing, Notification).
- **Page 7** : RM-03 (Mutuelle SOAP + plafond annuel), RM-04 (FEFO + alerte seuil + proposition commande = 2x seuil), RM-05 (résultat critique < 1 min).
- **Page 9** : Microservices (4+ services, 1 base/service, API Gateway, Discovery Eureka, Configuration centralisée, Circuit Breaker & Retry Resilience4j, health checks), JMS (queue + topic + persistance + DLQ), JAX-RS (`/api/v1`, DTO, OpenAPI), JAX-WS (Mutuelle SOAP), JUnit 5 + Testcontainers + JaCoCo >= 60 %.
- **Page 9 (Stack)** : Le PDF mentionne « Spring Boot 3 ou Quarkus » (« Toute autre stack doit être validée par l'enseignant en semaine 1 »). Les 7 modules Spring Boot utilisent **Spring Boot `4.1.4`** + **Spring Cloud `2025.1.5`** (et `2025.1.2` pour Discovery). **À signaler / faire valider par l'enseignant**.
- **Page 13** : Périmètre E3 confirmé (Pharmacie, Laboratoire, Facturation, Notifications, Gateway, Découverte, JMS, SOAP).

---

## 2. Inventaire des 8 modules E3

| Module | `spring.application.name` | Port défaut | Stack principale | Base / Broker | Eureka & Config Client |
|---|---|---|---|---|---|
| `pharmacy-service` | `pharmacy-service` | `8080` | Boot `4.1.4`, Springdoc `3.2.1`, Artemis `2.58.0` | PostgreSQL 16, Artemis | **Absent** |
| `lab-service` | `lab-service` | `8082` | Boot `4.1.4`, Springdoc `3.2.1`, Artemis `2.58.0` | PostgreSQL 16, Artemis | **Absent** |
| `billing-service` | `billing-service` | `8083` | Boot `4.1.4`, Springdoc `3.2.1`, Artemis `2.58.0`, Kotlin `2.4.20` | PostgreSQL 16, Artemis, SOAP | **Absent** |
| `notification-service` | `notification-service` | `8084` | Boot `4.1.4`, Springdoc `3.2.1`, Artemis `2.58.0`, MongoDB `5.13.0` | MongoDB 7, Artemis, MailHog | **Absent** |
| `mutuelle-soap` | N/A (JAX-WS) | `8085` | Java 21, Jakarta JAX-WS `4.0.2` | Fichier JSON | N/A |
| `discovery-server` | `discovery-server` | `8761` | Boot `4.1.4`, Cloud `2025.1.2` | Standalone | Serveur Eureka |
| `config-server` | `config-server` | `8888` | Boot `4.1.4`, Cloud `2025.1.5` | Native (`config-repository`) | Serveur Config |
| `gateway` | `api-gateway` | `8086` | Boot `4.1.4`, Cloud `2025.1.5`, Kotlin `2.4.20` | WebFlux + Resilience4j | **Actif** (profil `integration`) |

---

## 3. Audit Eureka, Config Server & `config-repository`

- **Constat majeur** : `pharmacy-service`, `lab-service`, `billing-service` et `notification-service` ne possèdent **ni** `spring-cloud-starter-netflix-eureka-client`, **ni** `spring-cloud-starter-config`, **ni** `spring-cloud-dependencies` BOM.
- **Incohérence de port** : `pharmacy-service/src/main/resources/application.yaml` utilise `8080` par défaut alors que `config-repository/pharmacy-service.yaml` déclare `8081`.

---

## 4. Audit JMS (Risque critique de compétition)

| Destination | Producteur(s) | Consommateur(s) | Type attendu | Risque détecté |
|---|---|---|---|---|
| `lab.demandes` | E1 (cœur) | `DemandeAnalyseListener` (`lab-service`) | Queue | OK |
| `lab.resultats.critiques` | `LabOutboxPublisher` (`lab-service`) | `NotificationListener` (`notification-service`) | Queue | OK |
| `stock.alerts` | `OutboxPublisher` (`pharmacy-service`) | `NotificationListener` (`notification-service`) | Queue | OK |
| `medicare.events` | E1 / tests IT | `FacturationListener` (`billing-service`) **ET** `NotificationListener` (`notification-service`) | **Topic** | **Compétition entre consommateurs** si `pub-sub-domain` n'est pas configuré en Topic |

---

## 5. Audit OWASP & JaCoCo

- **Suppressions OWASP** : `owasp-suppressions.xml` présent dans les 4 services (`pharmacy`, `lab`, `billing`, `notification`) pour `DOMPurify@3.4.17` (`CVE-2026-144292`, expiration `2027-01-31Z`, autorisation E4). Absent dans `discovery-server`, `config-server` et `gateway` (non nécessaire).
- **Scan OWASP local** : non exécuté faute de `NVD_API_KEY`.
- **JaCoCo (`0.8.14`)** : configuré dans tous les modules.

---

## 6. Dépendances externes (E1, E2, E4)

- **E1** : publication réelle des événements sur `lab.demandes` et `medicare.events`.
- **E2** : interfaces WebSocket temps réel (F-26) et consommation des API Gateway.
- **E4** : validation JWT Keycloak (S-03), RBAC, `docker-compose.yml` pour `discovery-server`, `config-server`, `api-gateway`, et import JaCoCo dans SonarCloud.

---

## 7. Plan d'intégration en 3 phases

1. **Phase 2 — Intégration applicative** : ajouter `spring-cloud-dependencies:2025.1.5`, `eureka-client` et `config` dans les 4 services métier (profil `integration`, `standalone` par défaut), aligner le port Pharmacy (`8081` vs `8080`), vérifier l'enregistrement réel dans `discovery-server` et le routage réel via `api-gateway`.
2. **Phase 3 — Intégration métier** : corriger `medicare.events` en Topic (`pubSubDomain = true` / factory dédiée) pour supprimer la compétition Billing/Notification, valider RM-03, RM-04 (`Pharmacy -> Artemis -> Notification`) et RM-05 en E2E réel.
3. **Phase 4 — Validation finale** : régression complète des 8 modules, OWASP CI, JaCoCo, documentation et PR finale.

*(Fin de la Phase 1 — En attente de validation avant de démarrer la Phase 2.)*
