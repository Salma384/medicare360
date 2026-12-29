# Rapport Final de Sécurité — Pharmacy Service (Spring Boot 4.1.4)

**Date** : 29 décembre 2026  
**Worktree** : `C:\Users\pc\Desktop\4TH\medicare360-pharmacy-boot4`  
**Branche** : `feature/pharmacy-boot4-migration`  
**SHA initial** : `6faf0d9`  
**État Git final** : `M services/pharmacy-service/pom.xml` + `?? services/pharmacy-service/docs/PHARMACY_BOOT4_SECURITY_FINAL_REPORT.md` (aucun commit/push effectué)  
**PR** : https://github.com/Salma384/medicare360/pull/115

---

## 1. Analyse individuelle des 4 CVE critiques

| CVE | Composant | CVSS | Version avant | Statut après | Version après / Source |
|---|---|---|---|---|---|
| `CVE-2026-67593` | Apache Artemis (OpenWire pre-auth) | 9.1 | `2.53.0` | **CORRIGÉE** | `2.58.0` (avis officiel Apache Artemis) |
| `CVE-2026-57967` | Apache Artemis (CORE `SESSION_REATTACH`) | 9.8 | `2.53.0` | **CORRIGÉE** | `2.58.0` (avis officiel Apache Artemis) |
| `CVE-2026-49364` | Apache Artemis (Cluster discovery credentials) | 9.1 | `2.53.0` | **CORRIGÉE** | `2.58.0` (avis officiel Apache Artemis) |
| `CVE-2026-144292` | DOMPurify embarqué dans `org.webjars:swagger-ui` | 10.0 (NVD) | `5.35.1` (DOMPurify `3.4.17`) | **BLOQUÉE (amont)** | Aucune version `org.webjars:swagger-ui` sur Maven Central n'embarque DOMPurify `>= 3.5.0` (la dernière disponible est `5.36.0`) |

---

## 2. Modifications exactes du `pom.xml`

Dans `services/pharmacy-service/pom.xml` :
```xml
    <properties>
        <java.version>21</java.version>
        <springdoc.version>3.2.1</springdoc.version>
        <artemis.version>2.58.0</artemis.version>
    </properties>
```
Alignement vérifié via `dependency:tree` :
- `org.apache.artemis:artemis-jakarta-client:jar:2.58.0:compile`
- `org.apache.artemis:artemis-core-client:jar:2.58.0:compile`
- `org.apache.artemis:artemis-commons:jar:2.58.0:compile`
- `org.apache.artemis:artemis-selector:jar:2.58.0:compile`

Aucune classe Java, signature REST ou contrat JMS n'a été modifié.

---

## 3. Résultats des tests et validation runtime

- **`mvnw.cmd clean verify` (Java 21)** :
  - **Surefire** : **153/153 réussis** (0 échec, 0 erreur, 0 ignoré).
  - **Failsafe** : **8/8 réussis** (0 échec, 0 erreur, 0 ignoré).
  - **Statut** : `BUILD SUCCESS`.
- **Validation runtime (`java -jar target\pharmacy-service-0.0.1-SNAPSHOT.jar` sur port `8081` avec PostgreSQL 16 + Artemis `e3-test-artemis`)** :
  - `GET /actuator/health` -> `{"groups":["liveness","readiness"],"status":"UP"}`
  - `GET /swagger-ui/index.html` -> HTTP `200`
  - `GET /v3/api-docs` -> `MediCare360 — Pharmacy API`, `20` paths exposés
  - `POST /api/v1/medicaments` -> médicament `1` (`RM04-TEST-01`) créé
  - `POST /api/v1/medicaments/1/lots` -> lot `1` (quantité `3`) créé

---

## 4. OWASP Dependency-Check et blocage restant

- **Scan local** : bloqué par l'absence de clé API NVD (`NVD_API_KEY`) dans l'environnement local.
- **CVE restante pour E4** : `CVE-2026-144292` (DOMPurify `3.4.17` embarqué dans `org.webjars:swagger-ui` `5.35.1` / `5.36.0`). Aucune version WebJar `swagger-ui` embarquant DOMPurify `>= 3.5.0` n'étant publiée sur Maven Central, ce point doit être transmis à E4 pour décision (exception temporaire ciblée ou attente de publication WebJar).

---

## 5. Conformité au périmètre E3

Conforme à `docs/Projet_01_MediCare360.pdf` (pages 5, 7, 9, 13 : F-15 à F-18, RM-04, REST, JMS). Aucune modification hors `services/pharmacy-service/`.

---

## 6. Commandes Git manuelles recommandées

```powershell
cd C:\Users\pc\Desktop\4TH\medicare360-pharmacy-boot4
git status
git add services/pharmacy-service/pom.xml services/pharmacy-service/docs/PHARMACY_BOOT4_SECURITY_FINAL_REPORT.md
git commit -m "chore(pharmacy): upgrade Artemis client to 2.58.0 to fix 3 critical CVEs"
git push
```
