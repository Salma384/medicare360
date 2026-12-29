# Rapport Final OWASP — Laboratory Service (MediCare360 E3)

**Date** : 29 décembre 2026
**Worktree** : `C:\Users\pc\Desktop\4TH\medicare360-lab-boot4`
**Branche** : `feature/lab-boot4-migration`
**SHA initial** : `f1c5bb4`
**État Git final** : `M services/lab-service/pom.xml`, `?? services/lab-service/owasp-suppressions.xml`, `?? services/lab-service/docs/LAB_OWASP_FINAL_REPORT.md` (aucun commit/push effectué).

---

## 1. Cause du blocage OWASP et autorisation E4

- **CVE bloquante** : `CVE-2026-144292` (DOMPurify `3.4.17` embarqué dans `org.webjars:swagger-ui:5.35.1` via `springdoc-openapi-starter-webmvc-ui:3.2.1`).
- **Vérification amont** : aucune version de `org.webjars:swagger-ui` sur Maven Central n'embarque DOMPurify `>= 3.5.0` (dernière version disponible : `5.36.0`).
- **Alignement E4** : exception temporaire alignée sur Pharmacy (`commit 1dc5bb696ceda0d727051c51e9b06df0e6aa8341`), avec date d'expiration `2027-01-31Z`.

---

## 2. Fichiers créés et modifiés

- **`services/lab-service/owasp-suppressions.xml`** : suppression temporaire ciblée exclusivement sur `^pkg:javascript/DOMPurify@3\.4\.17$` et `CVE-2026-144292` jusqu'au `2027-01-31Z`.
- **`services/lab-service/pom.xml`** : ajout de `org.owasp:dependency-check-maven:13.0.0` configuré avec `<suppressionFile>${project.basedir}/owasp-suppressions.xml</suppressionFile>`, sans modifier le seuil CVSS ni désactiver d'analyseur.

Aucune classe Java, méthode, signature ou contrat REST/JMS n'a été modifié.

---

## 3. Résultats des validations

- **`mvn clean verify` (Java 21)** :
  - **Surefire** : **10/10 réussis** (0 échec, 0 erreur, 0 ignoré).
  - **Failsafe** : **2/2 réussis** (`LabIntegrationIT`, arrêt propre `HikariPool-1 - Shutdown completed.`).
  - **Statut Maven** : `BUILD SUCCESS`.
- **Scan OWASP local** : non exécuté localement faute de `NVD_API_KEY` (à confirmer par le workflow GitHub Actions).
- **`git diff --check`** : `DIFF_CHECK=0` (aucune erreur de whitespace).

---

## 4. Conformité E3 et commandes Git manuelles

Conforme à `docs/Projet_01_MediCare360.pdf` (pages 5, 7, 9, 13 : F-19 à F-21, RM-05, REST, JMS). Aucune modification hors `services/lab-service/`.

```powershell
cd C:\Users\pc\Desktop\4TH\medicare360-lab-boot4
git status
git add services/lab-service/pom.xml services/lab-service/owasp-suppressions.xml services/lab-service/docs/LAB_OWASP_FINAL_REPORT.md
git commit -m "chore(lab): add temporary OWASP suppression for CVE-2026-144292 aligned with pharmacy"
git push
```
