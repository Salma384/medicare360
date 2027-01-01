# Config Server (`config-server`) — MediCare360

Serveur de configuration centralisée **Spring Cloud Config Server** (mode `native`) pour l'architecture microservices **MediCare360** (périmètre E3).

## 1. Versions et Stack

| Composant | Version |
|---|---|
| Java | `21` (Temurin 21.0.13.1) |
| Spring Boot | `4.1.4` |
| Spring Cloud | `2025.1.2` |
| Spring Cloud Config Server | `5.0.4` |
| Spring Boot Actuator | `4.1.4` |
| JaCoCo | `0.8.14` |

## 2. Variables d'environnement

| Variable | Défaut | Description |
|---|---|---|
| `SERVER_PORT` | `8888` | Port HTTP du serveur de configuration |
| `CONFIG_REPOSITORY_LOCATION` | `file:../config-repository,file:./gateway/config-repository` | Emplacement du dépôt `config-repository` |

## 3. Compilation, tests et démarrage

```powershell
# Compilation et tests (unitaires + intégration + JaCoCo)
mvn clean verify

# Démarrage local
java -jar target/config-server-0.0.1-SNAPSHOT.jar
```

## 4. Endpoints principaux

- Santé Actuator : `GET http://localhost:8888/actuator/health`
- Configuration Pharmacy : `GET http://localhost:8888/pharmacy-service/default`
- Configuration Laboratory : `GET http://localhost:8888/lab-service/default`
- Configuration Billing : `GET http://localhost:8888/billing-service/default`
- Configuration Notification : `GET http://localhost:8888/notification-service/default`

## 5. Configuration cliente recommandée (future branche d'intégration E3)

```yaml
spring:
  application:
    name: pharmacy-service
  config:
    import: "configserver:${CONFIG_SERVER_URL:http://config-server:8888}"
```

## 6. Besoins Docker et sécurité (E4)

- Monter `gateway/config-repository` en volume lecture seule dans le conteneur `config-server` (ex. `/config-repository`) et définir `CONFIG_REPOSITORY_LOCATION=file:/config-repository`.
- Ne jamais versionner de secrets dans `config-repository/` ; injecter les identifiants via `.env` / secrets Docker.
