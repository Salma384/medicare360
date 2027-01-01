# API Gateway (`api-gateway`) — MediCare360

Passerelle réactive **Spring Cloud Gateway (WebFlux)** pour l'architecture microservices **MediCare360** (périmètre E3).

## 1. Versions et Stack

| Composant | Version |
|---|---|
| Java | `21` (Temurin 21.0.13.1) |
| Spring Boot | `4.1.4` |
| Spring Cloud | `2025.1.5` (`spring-cloud-starter-gateway-server-webflux:5.0.5`) |
| Resilience4j | `2.3.0` (`spring-cloud-starter-circuitbreaker-reactor-resilience4j:5.0.3`) |
| Kotlin stdlib (aligné) | `2.4.20` |
| JaCoCo | `0.8.14` |

## 2. Routes publiques

| Préfixe public | Destination (`integration` / Eureka) | Destination (`standalone`) | Filtres |
|---|---|---|---|
| `/pharmacy/**` | `lb://pharmacy-service` | `${PHARMACY_SERVICE_URL:http://localhost:8080}` | `StripPrefix=1`, `CircuitBreaker`, `Retry` (`GET,HEAD`) |
| `/lab/**` | `lb://lab-service` | `${LAB_SERVICE_URL:http://localhost:8082}` | `StripPrefix=1`, `CircuitBreaker`, `Retry` (`GET,HEAD`) |
| `/billing/**` | `lb://billing-service` | `${BILLING_SERVICE_URL:http://localhost:8083}` | `StripPrefix=1`, `CircuitBreaker`, `Retry` (`GET,HEAD`) |
| `/notifications/**` | `lb://notification-service` | `${NOTIFICATION_SERVICE_URL:http://localhost:8084}` | `StripPrefix=1`, `CircuitBreaker`, `Retry` (`GET,HEAD`) |

## 3. Profils & Variables d'environnement

- **Profil par défaut (standalone)** : `CONFIG_ENABLED=false`, `EUREKA_ENABLED=false`, URLs configurables.
- **Profil `integration`** : `spring.config.import=configserver:${CONFIG_SERVER_URL:http://localhost:8888}` (`fail-fast: true`), `eureka.client.enabled=true` (`EUREKA_URL=http://localhost:8761/eureka/`).

## 4. Compilation, tests et démarrage

```powershell
mvn -f gateway/pom.xml clean verify
java -jar gateway/target/api-gateway-0.0.1-SNAPSHOT.jar
```
