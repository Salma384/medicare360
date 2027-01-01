# Discovery Server (`discovery-server`) — MediCare360

Serveur de découverte de services **Netflix Eureka** pour l'architecture microservices **MediCare360** (périmètre E3).

## 1. Versions et Stack

| Composant | Version |
|---|---|
| Java | `21` (Temurin 21.0.13.1) |
| Spring Boot | `4.1.4` |
| Spring Cloud | `2025.1.2` |
| Spring Cloud Netflix Eureka Server | `5.0.2` |
| Spring Boot Actuator | `4.1.4` |
| JaCoCo | `0.8.14` |

## 2. Variables d'environnement

| Variable | Défaut | Description |
|---|---|---|
| `SERVER_PORT` | `8761` | Port HTTP du serveur Eureka |
| `EUREKA_HOSTNAME` | `localhost` | Nom d'hôte annoncé par le serveur |
| `EUREKA_PREFER_IP` | `false` | Préférer l'adresse IP |
| `EUREKA_URL` | `http://${eureka.instance.hostname}:${server.port}/eureka/` | URL de zone par défaut |

## 3. Compilation, tests et démarrage

```powershell
# Compilation et tests (unitaires + intégration + JaCoCo)
mvn clean verify

# Démarrage local
java -jar target/discovery-server-0.0.1-SNAPSHOT.jar
```

## 4. Endpoints principaux

- Dashboard Eureka : `GET http://localhost:8761/`
- Santé Actuator : `GET http://localhost:8761/actuator/health`
- Registre Eureka : `GET http://localhost:8761/eureka/apps`

## 5. Contrats des microservices MediCare360

| Service | `spring.application.name` | Port local par défaut |
|---|---|---|
| `pharmacy-service` | `pharmacy-service` | `8080` (`SERVER_PORT`) |
| `lab-service` | `lab-service` | `8082` |
| `billing-service` | `billing-service` | `8083` |
| `notification-service` | `notification-service` | `8084` |
| `discovery-server` | `discovery-server` | `8761` |

### Exemple de configuration Eureka Client (pour future branche d'intégration E3)

```yaml
eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_URL:http://discovery-server:8761/eureka/}
  instance:
    prefer-ip-address: true
```

Route dynamique API Gateway attendue : `lb://pharmacy-service`, `lb://lab-service`, `lb://billing-service`, `lb://notification-service`.

## 6. Limites actuelles et besoins E4

- Les 4 microservices métier déjà mergés dans `develop` n'ont pas encore `spring-cloud-starter-netflix-eureka-client` activé ; leur raccordement se fera dans une branche d'intégration dédiée.
- **Besoins E4 (Docker / Sécurité)** : ajout du service `discovery-server` dans `docker-compose.yml` sur le réseau `backend` avec healthcheck sur `/actuator/health` et exposition du port `8761`.
