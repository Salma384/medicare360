# Rapport de Correction des Vulnérabilités F-15 (`feature/F-15-catalogue`)

## A. Branche, Worktree & État Git
- **Branche** : `feature/F-15-catalogue` (SHA initial : `866ba60`)
- **Worktree isolé** : `..\medicare360-f15-security`
- **État Git** : `services/pharmacy-service/pom.xml` modifié, `services/pharmacy-service/docs/F15_SECURITY_FIX_REPORT.md` ajouté (aucun commit/push effectué).

## B. Cause exacte de l'échec CI
- `org.owasp:dependency-check-maven:13.0.0:check` (`failBuildOnCVSS=9`) échouait sur `spring-boot-starter-parent` `3.5.8` (Spring Core `6.2.14`, Tomcat `10.1.49`, Jackson `2.19.4`, PostgreSQL `42.7.8`).
- `services/pharmacy-service/pom.xml` contenait également une ligne vide avant `<?xml version="1.0" encoding="UTF-8"?>`.

## C. Versions effectives avant / après correction (`dependency:tree`)
| Dépendance | Avant (`3.5.8`) | Après (`3.5.16`) |
| :--- | :--- | :--- |
| `spring-boot-starter-parent` | `3.5.8` | `3.5.16` |
| `org.springframework:spring-core` | `6.2.14` | `6.2.19` |
| `org.apache.tomcat.embed:tomcat-embed-core` | `10.1.49` | `10.1.55` |
| `com.fasterxml.jackson.core:jackson-databind` | `2.19.4` | `2.21.4` |
| `org.postgresql:postgresql` | `42.7.8` | `42.7.11` |
| `org.springdoc:springdoc-openapi-starter-webmvc-ui` | `2.10.2` | `2.10.2` |
| `org.webjars:swagger-ui` | `5.36.0` | `5.36.0` |

## D. Résultats réels Maven & OWASP
- **`mvnw.cmd clean verify`** (Java 21.0.13.1) : **BUILD SUCCESS** en `01:07 min` (Failsafe : **6/6 réussis**, 0 échec, 0 erreur, 0 ignoré).
- **`mvnw.cmd org.owasp:dependency-check-maven:13.0.0:check "-DfailBuildOnCVSS=9"`** : échoué localement en `19.449 s` faute de clé API NVD configurée sur le poste (`NvdApiException: Invalid API Key, length of 0`). Le scan complet sera exécuté par GitHub Actions avec le secret NVD du dépôt.

## E. Commandes manuelles de commit et push
```powershell
cd ..\medicare360-f15-security
git add services/pharmacy-service/pom.xml services/pharmacy-service/docs/F15_SECURITY_FIX_REPORT.md
git commit -m "fix(pharmacy): upgrade vulnerable dependencies to pass OWASP security checks"
git push origin feature/F-15-catalogue
```

## F. Conformité E3 & Verdict
- Périmètre E3 respecté (pages 5, 9, 13 de `docs/Projet_01_MediCare360.pdf`).
- **Verdict** : **Prêt pour commit et push** sur `feature/F-15-catalogue` afin de déclencher la validation OWASP sur GitHub Actions.
