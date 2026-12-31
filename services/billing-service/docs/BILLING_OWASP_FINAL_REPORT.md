# Rapport Final OWASP — Billing Service (PR #119, MediCare360 E3)

**Date** : 31 décembre 2026
**Worktree** : `C:\Users\pc\Desktop\4TH\medicare360-billing-boot4`
**Branche** : `feature/billing-boot4-migration`
**SHA initial** : `e406e6f`
**État Git final** : `M services/billing-service/pom.xml`, `?? services/billing-service/owasp-suppressions.xml`, `?? services/billing-service/docs/BILLING_OWASP_FINAL_REPORT.md` (aucun commit/push effectué).

---

## 1. Cause exacte des deux CVE bloquantes

1. **`CVE-2026-53914` (CVSS 9.8 — Kotlin `2.3.21`)** :
   - **Origine** : dépendance transitive introduite par `io.github.resilience4j:resilience4j-circuitbreaker:2.3.0` -> `resilience4j-core:2.3.0` -> `org.jetbrains.kotlin:kotlin-stdlib-jdk8:2.3.21` (gérée par le BOM Spring Boot `4.1.4`), `kotlin-stdlib:2.3.21` et `kotlin-stdlib-jdk7:2.3.21`.
   - **Correctif appliqué** : mise à jour ciblée via `<kotlin.version>2.4.20</kotlin.version>` dans `services/billing-service/pom.xml` (première version officiellement corrigée selon les avis Kotlin/GitHub).
   - **Arbre après correction (`mvn dependency:tree -Dincludes=org.jetbrains.kotlin:*`)** : `kotlin-stdlib-jdk8:2.4.20`, `kotlin-stdlib:2.4.20`, `kotlin-stdlib-jdk7:2.4.20` (aucune suppression OWASP ajoutée pour Kotlin).
2. **`CVE-2026-144292` (CVSS 10.0 — DOMPurify `3.4.17` dans `swagger-ui:5.35.1`)** :
   - **Origine** : WebJar `org.webjars:swagger-ui:5.35.1` embarqué par `springdoc-openapi-starter-webmvc-ui:3.2.1`. Aucune version WebJar sur Maven Central n'embarque DOMPurify `>= 3.5.0`.
   - **Exception temporaire E4** : création de `services/billing-service/owasp-suppressions.xml` alignée sur Pharmacy et Laboratory, ciblant exclusivement `^pkg:javascript/DOMPurify@3\.4\.17$` et `CVE-2026-144292` jusqu'au `2027-01-31Z`, et ajout de `org.owasp:dependency-check-maven:13.0.0` dans `pom.xml`. `CVE-2026-140391` n'a pas été supprimée.

---

## 2. Résultats des deux builds `mvn clean verify` (Java 21)

- **Build 1 (`RUN1=0`)** et **Build 2 (`RUN2=0`)** : `BUILD SUCCESS`.
  - **Surefire** : **9/9 réussis** (`CircuitBreakerAndPdfTest`: 2/2, `FacturePdfServiceTest`: 1/1, `RM03Test`: 6/6).
  - **Failsafe** : **2/2 réussis** (`BillingIntegrationIT`: 1/1, `RM03RealSoapIT`: 1/1).
- **`git diff --check`** : `DIFF_CHECK=0`.
- **Scan OWASP local** : non exécuté localement faute de `NVD_API_KEY` (à confirmer par GitHub Actions sur la PR #119).

---

## 3. Conformité E3 et commandes Git manuelles

Aucune classe Java, signature ou contrat REST/JMS/JAX-WS n'a été modifié. Conforme à `docs/Projet_01_MediCare360.pdf` (pages 6, 7, 9, 13 : F-22, F-23, F-24, RM-03).

```powershell
cd C:\Users\pc\Desktop\4TH\medicare360-billing-boot4
git status
git add services/billing-service/pom.xml services/billing-service/owasp-suppressions.xml services/billing-service/docs/BILLING_OWASP_FINAL_REPORT.md
git commit -m "chore(billing): upgrade Kotlin to 2.4.20 and add temporary OWASP suppression for CVE-2026-144292"
git push
```
