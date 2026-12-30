# Rapport Final — Mutuelle SOAP (`mutuelle-soap`)

## 1. Résumé exécutif
- **Branche** : `feature/F-16-delivrance-fefo` (aucune commande Git d'écriture exécutée).
- **Statut** : **IMPLÉMENTÉ ET VALIDÉ** (compilation Java 21, tests unitaires + test réseau SOAP HTTP/WSDL réel, persistance fichier).
- **Build Maven (`mvnw.cmd clean verify`)** : **3 tests exécutés, 0 échec, 0 erreur, 0 ignoré** (`BUILD SUCCESS` en 10.353 s).

## 2. Défauts corrigés
1. **Sérialisation JAXB** : `RemboursementResultat` était un `record` Java (sans constructeur par défaut ni setters), ce qui produisait une réponse XML SOAP vide. Converti en classe JAXB compatible dans `MutuelleSoapService.java`.
2. **Persistance après redémarrage** : ajout de `chargerEtat()` / `sauvegarderEtat()` dans `MutuelleSoapServiceImpl.java` (`data/mutuelle-state.properties`) pour conserver `consommeParPatient` et `operationsIdempotentes`.
3. **Validation des entrées** : rejet des montants négatifs/nuls et des références patient vides.

## 3. Contrat SOAP & WSDL
- **URL WSDL** : `http://localhost:8085/ws/mutuelle?wsdl`
- **TargetNamespace** : `http://mutuelle.medicare.upf.ma/`
- **Opération** : `calculerRemboursement(referencePatient, regime, montantPrestation, referenceOperation)`

## 4. Conformité E3
Périmètre E3 respecté (pages 6, 7 RM-03, 9 JAX-WS, 13 de `docs/Projet_01_MediCare360.pdf`). Aucun fichier hors `mutuelle-soap` n'a été modifié.
