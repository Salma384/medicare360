# Rapport E2E RM03 — Billing Service & Véritable Mutuelle SOAP (MediCare360 E3)

**Date** : 30 décembre 2026
**Worktree** : `C:\Users\pc\Desktop\4TH\medicare360-billing-boot4`
**Branche** : `feature/billing-boot4-migration`
**SHA de base** : `342d8b6` (`Merge pull request #118 from Salma384/feature/mutuelle-soap-finalization`)
**État Git final** : modifications exclusives dans `services/billing-service/` (aucun commit/push effectué).

---

## 1. Preuve d'utilisation du véritable simulateur Mutuelle SOAP

Dans `services/billing-service/src/test/java/ma/upf/medicare/billing/RM03RealSoapIT.java`, le test démarre le véritable processus Java `ma.upf.medicare.mutuelle.MutuelleSoapApplication` depuis `mutuelle-soap/target/classes` sur `http://127.0.0.1:18090/ws/mutuelle` avec un fichier d'état temporaire isolé (`-Dmutuelle.storage.path=<tempDir>/mutuelle-state.properties`), sans modifier les sources de `mutuelle-soap/`.

---

## 2. Scénarios RM03 validés de bout en bout

1. **Remboursement nominal** (`PAT-REAL-1`, `PREMIUM`, `1000.00` DH, `OP-REAL-1`) -> `partMutuelle = 800.00`, `partPatient = 200.00`.
2. **Plafond partiellement disponible** (`PAT-REAL-1`, `PREMIUM`, `6000.00` DH, `OP-REAL-2`) -> `partMutuelle = 4200.00` (plafond 5000.00 épuisé), `partPatient = 1800.00`.
3. **Plafond épuisé** (`PAT-REAL-1`, `PREMIUM`, `500.00` DH, `OP-REAL-3`) -> `partMutuelle = 0.00`, `partPatient = 500.00`.
4. **Panne réelle & reprise automatique** :
   - Arrêt du processus `MutuelleSoapApplication`, envoi JMS `medicare.events` (`OP-AUTO-...`, `STANDARD`, `1000.00` DH) -> facture créée en PostgreSQL avec statut `EN_ATTENTE_MUTUELLE`.
   - Redémarrage de `MutuelleSoapApplication` avec le même fichier d'état -> le scheduler `MutuelleRetryScheduler.recalculerFacturesEnAttente()` (`billing.mutuelle.retry-delay=1000`, **sans aucun appel manuel**) régularise automatiquement la facture vers `EMISE` (`partMutuelle = 700.00`, `partPatient = 300.00`) en moins de 15 s.
5. **Paiements concurrents** :
   - Verrou pessimiste ajouté sur `FactureRepository.findByIdForUpdate` (`@Lock(LockModeType.PESSIMISTIC_WRITE)`) utilisé par `FactureService.enregistrerPaiement`.
   - 8 threads tentent simultanément de payer `100.00` DH sur un reste de `300.00` DH -> exactement **3 succès**, statut final `PAYEE`, `montantPaye = 300.00` (aucun surpaiement).

---

## 3. Résultats des deux builds `mvn clean verify` (Java 21)

- **Build 1 (`RUN1=0`)** et **Build 2 (`RUN2=0`)** : `BUILD SUCCESS`.
  - **Surefire** : **9/9 réussis** (`CircuitBreakerAndPdfTest`: 2/2, `FacturePdfServiceTest`: 1/1, `RM03Test`: 6/6).
  - **Failsafe** : **2/2 réussis** (`BillingIntegrationIT`: 1/1, `RM03RealSoapIT`: 1/1).
  - **Arrêt** : `HikariPool-2 - Shutdown completed.` sans erreur.
- **`git diff --check`** : `DIFF_CHECK=0`.
- **Portabilité CI (Windows / Linux)** : `RM03RealSoapIT` compile automatiquement `mutuelle-soap` si `target/classes` ou `target/cp.txt` est absent (`mvn.cmd` sous Windows, `mvn` sous Linux) et utilise `File.pathSeparator`. Validé après suppression complète de `mutuelle-soap/target` (`BUILD SUCCESS`, 9/9 Surefire + 2/2 Failsafe).
- **OWASP** : non exécuté localement faute de `NVD_API_KEY` (à confirmer sur GitHub Actions).

---

## 4. Conformité E3 et commandes Git manuelles

Conforme à `docs/Projet_01_MediCare360.pdf` (pages 6, 7, 9, 13 : F-22, F-23, F-24, RM-03, REST, JMS, JAX-WS, Circuit Breaker). Aucune modification hors `services/billing-service/`.

```powershell
cd C:\Users\pc\Desktop\4TH\medicare360-billing-boot4
git status
git add services/billing-service/
git commit -m "test(billing): validate RM03 end-to-end with real MutuelleSoapApplication and pessimistic payment lock"
git push -u origin feature/billing-boot4-migration
```
