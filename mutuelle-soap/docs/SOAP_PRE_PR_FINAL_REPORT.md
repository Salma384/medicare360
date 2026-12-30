# Rapport Final Pré-PR — Mutuelle SOAP (MediCare360 E3)

**Date** : 30 décembre 2026
**Worktree** : `C:\Users\pc\Desktop\4TH\medicare360-mutuelle-soap`
**Branche** : `feature/mutuelle-soap-finalization`
**SHA de base** : `eb86885` (`Merge pull request #117 from Salma384/feature/lab-boot4-migration`)
**État Git final** : fichiers récupérés depuis `origin/feature/F-23-mutuelle-soap` + `MutuelleSoapTest.java` enrichi (8/8 tests) + `SOAP_PRE_PR_FINAL_REPORT.md` (aucun commit/push effectué).

---

## 1. Architecture, versions Maven et origine des paramètres

- **Java** : 21
- **JAX-WS** : `jakarta.xml.ws:jakarta.xml.ws-api:4.0.2`, `com.sun.xml.ws:jaxws-rt:4.0.2`
- **Tests** : `org.junit.jupiter:junit-jupiter:5.12.0`
- **Paramètres de simulation** : taux `PREMIUM = 0.80`, `STANDARD = 0.70`, défaut `= 0.50`, plafond annuel `= 5000.00` DH. Ces valeurs sont des paramètres de simulation du module (non imposés par le PDF officiel, à confirmer pédagogiquement si nécessaire).

---

## 2. Contrat SOAP pour Billing Service

- **URL** : `http://0.0.0.0:8085/ws/mutuelle` (WSDL : `http://localhost:8085/ws/mutuelle?wsdl`)
- **Namespace** : `http://mutuelle.medicare.upf.ma/`
- **Opération** : `calculerRemboursement(String referencePatient, String regime, BigDecimal montantPrestation, String referenceOperation)`
- **Réponse (`RemboursementResultat`)** : `eligible`, `tauxApplique`, `plafondAnnuel`, `plafondRestant`, `partMutuelle`, `partPatient`, `referencePriseEnCharge`.

---

## 3. Scénarios testés (`MutuelleSoapTest.java` — 8/8 réussis)

| Méthode de test | Scénario couvert | Résultat |
|---|---|---|
| `calculerRemboursement_respectePlafondEtIdempotence` | Rejeu idempotent + redémarrage simulé sur fichier d'état | **PASS** |
| `montantInvalide_leveException` | Montant négatif rejeté (`IllegalArgumentException`) | **PASS** |
| `endpointSoapReseau_exposeWsdlEtRepondAuxRequetesXml` | Publication HTTP `Endpoint`, WSDL 200 et requête SOAP XML | **PASS** |
| `plafondAnnuel_partielPuisEpuise_troisPrestations` | 6000 DH -> 4800 DH (restant 200), 1000 DH -> 200 DH (restant 0), 3e -> 0 DH | **PASS** |
| `idempotence_collisionReferenceNeProvoquePasDoubleConsommation` | Rejeu et collision `referenceOperation` sans double consommation ni impact sur autre patient | **PASS** |
| `validationEntrees_etIsolationPatients_etRegimeDefaut` | Patient `null`/vide, montant `null`/0, régime inconnu (`0.50`), isolation entre patients | **PASS** |
| `concurrence_plafondJamaisDepasseEtEtatNonCorrompu` | 12 requêtes concurrentes sur 8 threads -> somme exacte `5000.00` DH + rechargement intact | **PASS** |
| `clientJaxWsReel_deserialiseReponseSoapViaWsdl` | Client JAX-WS `Service.create(wsdlUrl, qname)` et désérialisation JAXB | **PASS** |

---

## 4. Résultats `mvn clean verify` (Java 21)

- **Exécution 1 (`RUN1=0`)** : `BUILD SUCCESS` — **8/8** tests réussis (0 échec, 0 erreur, 0 ignoré).
- **Exécution 2 (`RUN2=0`)** : `BUILD SUCCESS` — **8/8** tests réussis (0 échec, 0 erreur, 0 ignoré).
- **`git diff --check`** : `DIFF_CHECK=0`.
- **OWASP** : non exécuté localement faute de `NVD_API_KEY` (à confirmer dans GitHub Actions).

---

## 5. Conformité E3, limitations et commandes Git

Conforme à `docs/Projet_01_MediCare360.pdf` (pages 6, 7, 9, 13 : F-23, RM-03, JAX-WS). L'intégration complète RM-03 avec Billing Service reste à valider dans le module `services/billing-service`.

```powershell
cd C:\Users\pc\Desktop\4TH\medicare360-mutuelle-soap
git status
git add mutuelle-soap/
git commit -m "test(mutuelle-soap): add comprehensive plafond, idempotence, concurrency, and JAX-WS tests"
git push -u origin feature/mutuelle-soap-finalization
```
