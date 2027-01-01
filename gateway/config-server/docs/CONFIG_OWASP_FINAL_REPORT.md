# Rapport Final OWASP — Spring Cloud Config Server (`feature/config-boot4-migration`)

**Date** : 1er janvier 2027  
**Worktree** : `C:\Users\pc\Desktop\4TH\medicare360-config-boot4`  
**Branche** : `feature/config-boot4-migration`  
**Périmètre** : `gateway/config-server/` (E3 — Configuration centralisée, PDF pages 9 & 13)

---

## 1. Tableau des 5 CVE analysées

| CVE | Composant vulnérable | Version avant | Première version corrigée | Source officielle | Version retenue (`2025.1.5`) |
|---|---|---|---|---|---|
| `CVE-2026-47837` (CVSS 9.8) | `spring-cloud-config-server` | `5.0.4` | `5.0.5` | Spring Security Advisories / NVD | `5.0.7` |
| `CVE-2026-47836` | `spring-cloud-config-server` | `5.0.4` | `5.0.5+` | Spring Security Advisories | `5.0.7` |
| `CVE-2026-47894` | `spring-cloud-config-server` | `5.0.4` | `5.0.5+` | Spring Security Advisories | `5.0.7` |
| `CVE-2026-59315` | `spring-cloud-config-server` | `5.0.4` | `5.0.5+` | Spring Security Advisories | `5.0.7` |
| `CVE-2026-59284` | `spring-cloud-commons` / `spring-cloud-context` | `5.0.2` | `5.0.3` | Spring Security Advisories / CVE.org | `5.0.5` |

---

## 2. Correction durable appliquée

- Mise à jour du BOM Spring Cloud dans `gateway/config-server/pom.xml` : `2025.1.2` -> **`2025.1.5`** (compatible avec Spring Boot `4.1.4`, sans désactiver le `CompositeCompatibilityVerifier`).
- Aucune suppression OWASP ajoutée, aucun downgrade, aucune modification du seuil CVSS (`9.0`).
- **Arbre final (`org.springframework.cloud:*`)** :
  - `spring-cloud-config-server:5.0.7`
  - `spring-cloud-config-client:5.0.7`
  - `spring-cloud-starter:5.0.5`
  - `spring-cloud-context:5.0.5`
  - `spring-cloud-commons:5.0.5`

---

## 3. Validation Maven & Git

- **2 exécutions `mvn clean verify` (Java 21)** : `BUILD SUCCESS` (Surefire 1/1 + Failsafe 1/1 à chaque exécution).
- **JaCoCo (`0.8.14`)** : `target/site/jacoco/index.html` et `target/site/jacoco/jacoco.xml` générés (`LINE` 1/3, `CLASS` 1/1).
- **Scan OWASP local** : non exécuté faute de `NVD_API_KEY` ; la validation définitive s'effectuera sur GitHub Actions après push.
- **`git diff --check`** : `0`.

---

## 4. Recommandation pour API Gateway & intégration E3

- Utiliser directement **`spring-cloud.version` = `2025.1.5`** (avec Spring Boot `4.1.4`) pour `api-gateway` et la future branche d'intégration E3 afin d'éviter ces 5 CVE dès le départ.

---

## 5. Commandes Git manuelles

```powershell
cd C:\Users\pc\Desktop\4TH\medicare360-config-boot4
git status
git add gateway/config-server/ gateway/config-repository/
git commit -m "fix(config): upgrade Spring Cloud BOM to 2025.1.5 to resolve OWASP CVEs"
git push -u origin feature/config-boot4-migration
```
