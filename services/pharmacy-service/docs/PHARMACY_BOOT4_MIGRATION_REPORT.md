# Rapport de Migration — Pharmacy Service vers Spring Boot 4.1.4

**Date** : 29 décembre 2026  
**Branche** : `feature/pharmacy-boot4-migration` (créée depuis `origin/feature/F-16-delivrance-fefo` `9a6b182`, synchronisée avec `origin/develop`)  
**Worktree** : `C:\Users\pc\Desktop\4TH\medicare360-pharmacy-boot4`  
**Module** : `services/pharmacy-service`  
**Java** : 21 (`C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot`)

---

## 1. Versions effectives (avant / après)

| Composant | Avant (Spring Boot 3.5.8) | Après (Spring Boot 4.1.4) |
|---|---|---|
| `spring-boot-starter-parent` | `3.5.8` | `4.1.4` |
| `springdoc-openapi-starter-webmvc-ui` | `2.10.2` | `3.2.1` |
| `spring-core` | `6.2.14` | `7.0.12` |
| `tomcat-embed-core` | `10.1.49` | `11.0.30` |
| `jackson-databind` | `2.19.4` (`com.fasterxml.jackson.core`) | `3.1.9` (`tools.jackson.core`) |
| `spring-data-jpa` | `3.5.6` | `4.1.4` |
| `postgresql` | `42.7.8` | `42.7.15` |
| `artemis-jakarta-client` | — | `2.53.0` |
| `swagger-ui` (WebJar) | `5.36.0` | `5.35.1` |
| `testcontainers` | `1.x` (`junit-jupiter`, `postgresql`) | `2.0.5` (`testcontainers-junit-jupiter`, `testcontainers-postgresql`) |

---

## 2. Modifications réalisées

### `services/pharmacy-service/pom.xml`
- Mise à jour du parent `spring-boot-starter-parent` : `3.5.8` -> `4.1.4`.
- Mise à jour de `springdoc.version` : `2.10.2` -> `3.2.1`.
- Renommage des artefacts Testcontainers 2.x :
  - `org.testcontainers:junit-jupiter` -> `org.testcontainers:testcontainers-junit-jupiter`
  - `org.testcontainers:postgresql` -> `org.testcontainers:testcontainers-postgresql`
- Ajout des starters de test modulaires Spring Boot 4 (portée `test`) :
  - `spring-boot-starter-webmvc-test`
  - `spring-boot-starter-data-jpa-test`
  - `spring-boot-resttestclient`
  - `spring-boot-starter-restclient`

### Tests adaptés à Spring Boot 4 / Jackson 3
- `AlerteControllerTest.java`, `DelivranceControllerTest.java`, `LotControllerTest.java`, `MedicamentControllerTest.java`, `MouvementStockControllerTest.java` :
  - `org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest` -> `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`
- `LotControllerTest.java`, `MedicamentControllerTest.java`, `RM04Test.java` :
  - `com.fasterxml.jackson.databind.ObjectMapper` -> `tools.jackson.databind.ObjectMapper`
- `OpenApiDocumentationTest.java` :
  - `org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc` -> `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`
  - Mise à jour des classes d'auto-configuration exclues (`org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration`, `org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration`, `org.springframework.boot.data.jpa.autoconfigure.JpaRepositoriesAutoConfiguration`).
- `PharmacyRepositoryIT.java` :
  - `org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest` -> `org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest`
- `PharmacyRestIntegrationIT.java` :
  - `org.springframework.boot.test.web.client.TestRestTemplate` -> `org.springframework.boot.resttestclient.TestRestTemplate` (instancié directement).

---

## 3. Résultats des tests (`mvnw.cmd clean verify`)

- **Compilation** : 63 fichiers sources + 16 fichiers de test compilés avec Java 21 sans erreur.
- **Surefire (tests unitaires)** : **153/153 réussis** (0 échec, 0 erreur, 0 ignoré).
- **Failsafe (tests d'intégration PostgreSQL / Testcontainers)** : **8/8 réussis** (0 échec, 0 erreur, 0 ignoré).
- **Statut Maven** : `BUILD SUCCESS`.

---

## 4. OWASP Dependency-Check

Le scan OWASP local nécessite une clé API NVD (`NVD_API_KEY`) pour éviter le blocage/limitation des téléchargements NVD. Le scan CI GitHub Actions permettra de vérifier les CVE restantes sur Spring Boot `4.1.4` / Spring Core `7.0.12` / Tomcat `11.0.30` / Swagger UI `5.35.1` et de les transmettre à E4 sans suppression préalable.

---

## 5. Commandes Git manuelles recommandées (non exécutées)

```powershell
cd C:\Users\pc\Desktop\4TH\medicare360-pharmacy-boot4
git status
git add services/pharmacy-service/pom.xml services/pharmacy-service/src/test/ services/pharmacy-service/docs/PHARMACY_BOOT4_MIGRATION_REPORT.md
git commit -m "chore(pharmacy): migrate pharmacy-service to Spring Boot 4.1.4 and Springdoc 3.2.1"
git push -u origin feature/pharmacy-boot4-migration
```
