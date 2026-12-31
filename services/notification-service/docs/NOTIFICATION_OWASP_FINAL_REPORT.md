# Rapport Final OWASP — Notification Service (`feature/notification-boot4-migration`)

**Date** : 31 décembre 2026  
**Worktree** : `C:\Users\pc\Desktop\4TH\medicare360-notification-boot4`  
**Branche** : `feature/notification-boot4-migration`  
**SHA de base** : `987a03e`  
**Périmètre** : `services/notification-service/` (E3 — F-25, F-26, F-27, RM-05)

---

## 1. Résumé des corrections OWASP

1. **MongoDB Driver (`CVE-2026-129932` — CVSS 9.1, et CVE associées)** :
   - Mise à jour via `<mongodb.version>5.13.0</mongodb.version>` dans `services/notification-service/pom.xml`.
   - Tous les artefacts MongoDB (`mongodb-driver-core`, `mongodb-driver-sync`, `bson`, `bson-record-codec`) sont alignés en `5.13.0`.
2. **DOMPurify 3.4.17 embarqué dans Swagger UI 5.35.1 (`CVE-2026-144292` — CVSS 10.0)** :
   - Aucune version compatible de Swagger UI / Springdoc 3.2.1 ne corrige `CVE-2026-144292` à ce jour.
   - **Autorisation explicite E4 confirmée** (alignée sur Pharmacy, Laboratory et Billing).
   - Création de `services/notification-service/owasp-suppressions.xml` avec une exception strictement limitée à :
     - Package URL : `^pkg:javascript/DOMPurify@3\.4\.17$`
     - CVE : `CVE-2026-144292`
     - Expiration : `2027-01-31Z`
   - Configuration de `org.owasp:dependency-check-maven:13.0.0` dans `services/notification-service/pom.xml` pointant vers `${project.basedir}/owasp-suppressions.xml`.
   - Seuil CVSS inchangé (`failBuildOnCVSS=9` dans la CI), aucune autre suppression ajoutée, aucune surcharge Kotlin ajoutée.

---

## 2. Versions validées conservées

| Composant | Version |
|---|---|
| Spring Boot | `4.1.4` |
| Springdoc OpenAPI | `3.2.1` |
| Apache ActiveMQ Artemis | `2.58.0` |
| MongoDB Java Driver | `5.13.0` |
| Testcontainers | `2.0.5` |
| JaCoCo | `0.8.14` |
| OWASP Dependency-Check | `13.0.0` |

---

## 3. Validation Maven & Git

- **Commande exécutée** :
  ```powershell
  mvn clean verify
  ```
- **Résultat** : `BUILD SUCCESS` (51.403 s)
  - **Surefire** : 7/7 tests réussis (`NotificationServiceTest`: 5/5, `RM05Test`: 2/2)
  - **Failsafe** : 2/2 tests réussis (`NotificationIntegrationIT`: 1/1, `RM05RealLabIT`: 1/1)
  - **JaCoCo** : rapport généré (`target/jacoco.exec`, 8 classes analysées)
- **Vérification Git** :
  ```powershell
  git diff --check
  ```
  - **Résultat** : `DIFF_CHECK=0` (aucun problème d'espaces ou de fin de ligne).
- **Scan OWASP local** : non exécuté localement en l'absence de `NVD_API_KEY` ; la validation complète s'effectuera sur GitHub Actions lors du push.

---

## 4. Commandes Git manuelles (à exécuter par l'utilisateur)

```powershell
cd C:\Users\pc\Desktop\4TH\medicare360-notification-boot4
git status
git add services/notification-service/pom.xml services/notification-service/owasp-suppressions.xml services/notification-service/docs/NOTIFICATION_OWASP_FINAL_REPORT.md
git commit -m "fix(notification): align mongodb 5.13.0 and add temporary E4 OWASP suppression for DOMPurify"
git push origin feature/notification-boot4-migration
```
