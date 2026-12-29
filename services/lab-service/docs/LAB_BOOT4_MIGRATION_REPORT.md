# Rapport de Migration â€” Laboratory Service vers Spring Boot 4.1.4

**Date** : 29 dÃ©cembre 2026
**Worktree** : `C:\Users\pc\Desktop\4TH\medicare360-lab-boot4`
**Branche** : `feature/lab-boot4-migration`
**SHA initial** : `6dfbe1f` (`Merge pull request #114 from Salma384/fix/fiche-soignant`)
**Ã‰tat Git final** : `services/lab-service/` (21 fichiers rÃ©cupÃ©rÃ©s depuis `origin/feature/F-21-resultats-analyses` `77d4414` + `LAB_BOOT4_MIGRATION_REPORT.md`, aucun commit/push effectuÃ©).

---

## 1. Versions effectives (avant / aprÃ¨s)

| Composant | Avant (Spring Boot 3.5.8) | AprÃ¨s (Spring Boot 4.1.4) |
|---|---|---|
| `spring-boot-starter-parent` | `3.5.8` | `4.1.4` |
| `springdoc-openapi-starter-webmvc-ui` | `2.10.2` | `3.2.1` |
| `artemis-jakarta-client` | `2.x` (Boot 3.5.8) | `2.58.0` |
| `spring-core` | `6.2.14` | `7.0.12` |
| `tomcat-embed-core` | `10.1.49` | `11.0.30` |
| `jackson-databind` | `2.19.4` | `3.1.9` (`tools.jackson.core`) |
| `spring-data-jpa` | `3.5.6` | `4.1.4` |
| `postgresql` | `42.7.8` | `42.7.15` |
| `swagger-ui` (WebJar) | `5.36.0` | `5.35.1` |
| `testcontainers` | `1.x` | `2.0.5` (`testcontainers-junit-jupiter`, `testcontainers-postgresql`) |

---

## 2. Modifications rÃ©alisÃ©es

- **`services/lab-service/pom.xml`** :
  - Parent `spring-boot-starter-parent` : `3.5.8` -> `4.1.4`.
  - `<springdoc.version>3.2.1</springdoc.version>` et `<artemis.version>2.58.0</artemis.version>`.
  - Ajout des starters de test Spring Boot 4 : `spring-boot-starter-webmvc-test`, `spring-boot-starter-data-jpa-test`.
  - Renommage Testcontainers 2.x : `testcontainers-junit-jupiter`, `testcontainers-postgresql`.
- **`services/lab-service/src/test/java/ma/upf/medicare/lab/controller/LabControllerTest.java`** :
  - `org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest` -> `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`.

---

## 3. RÃ©sultats des tests et validation runtime

- **`mvn clean verify` (Java 21)** :
  - **Compilation** : 13 fichiers principaux + 2 fichiers de test compilÃ©s sans erreur.
  - **Surefire** : **10/10 rÃ©ussis** (`LabControllerTest`: 2/2, `RM05Test`: 8/8 ; 0 Ã©chec, 0 erreur, 0 ignorÃ©).
  - **Statut Maven** : `BUILD SUCCESS`.
- **Validation runtime (`java -jar target\lab-service-0.0.1-SNAPSHOT.jar` sur port `8082`, PostgreSQL 16 + Artemis)** :
  - `GET /swagger-ui/index.html` -> HTTP `200`
  - `GET /v3/api-docs` -> `OpenAPI definition`, `8` paths exposÃ©s

---

## 4. OWASP Dependency-Check et conformitÃ© E3

- **Artemis `2.58.0`** : corrige `CVE-2026-67593`, `CVE-2026-57967`, `CVE-2026-49364`.
- **Swagger UI `5.35.1`** : toujours concernÃ© par `CVE-2026-144292` (DOMPurify `3.4.17` embarquÃ©, aucune version WebJar `>= 3.5.0` sur Maven Central). Scan OWASP local non exÃ©cutÃ© faute de `NVD_API_KEY` (Ã  confirmer sur GitHub Actions).
- **ConformitÃ© E3** : `docs/Projet_01_MediCare360.pdf` (pages 5, 7, 9, 13 : F-19, F-20, F-21, RM-05, REST, JMS). Aucune modification hors `services/lab-service/`.

---

## 5. Commandes Git manuelles proposÃ©es

```powershell
cd C:\Users\pc\Desktop\4TH\medicare360-lab-boot4
git status
git add services/lab-service/
git commit -m "chore(lab): migrate lab-service to Spring Boot 4.1.4, Springdoc 3.2.1, and Artemis 2.58.0"
git push -u origin feature/lab-boot4-migration
```
