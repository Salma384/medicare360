
# MISSION — Finalisation complète du microservice Pharmacy de MediCare360

## 1. Contexte général

Je suis l'étudiant E3 du projet collaboratif MediCare360, réalisé par une équipe de quatre étudiants.

Je souhaite maintenant terminer intégralement les fonctionnalités suivantes :

- F-16 : délivrance d'une ordonnance selon FEFO.
- F-17 : alertes de seuil minimal et de péremption.
- F-18 : historique des mouvements de stock.
- RM-04 : règles métier obligatoires de gestion du stock.

La fonctionnalité F-15 est déjà implémentée, testée et validée.

Tu as mon autorisation pour réaliser toutes les phases de cette mission dans une seule intervention, sans demander d'autorisation intermédiaire, tant que tu respectes strictement le périmètre autorisé.

### Environnement technique

- Projet : MediCare360.
- Dépôt : `C:\Users\pc\Desktop\4TH\medicare360`.
- Branche actuelle : `feature/F-15-catalogue`.
- Module : `services/pharmacy-service`.
- Package : `ma.upf.medicare.pharmacy`.
- Java : Eclipse Temurin 21.
- Spring Boot : 3.5.8.
- PostgreSQL : 16.16.
- Base de données : pharmacy_db.
- PostgreSQL local : localhost:15432.
- Port HTTP local temporaire : 8080.
- Maven Wrapper.
- Spring Data JPA.
- Jakarta Validation.
- JUnit 5.
- Mockito.
- MockMvc.
- Testcontainers.
- Springdoc OpenAPI.
- Swagger UI.
- Postman et Newman.
- Docker Desktop.
- ActiveMQ Artemis pour JMS.

Ne pas remplacer les technologies existantes.

Ne pas effectuer de mise à niveau générale des dépendances sans justification.

## 2. Consultation obligatoire du cahier des charges

Consulter le PDF officiel disponible à l'un des emplacements suivants :

`C:\Users\pc\Downloads\Projet_01_MediCare360.pdf`

ou :

`C:\Users\pc\Desktop\4TH\medicare360\docs\Projet_01_MediCare360.pdf`

Vérifier notamment :

- Page 4 : acteurs, rôles et responsabilités du pharmacien.
- Page 5, section 5.4 : F-15, F-16, F-17 et F-18.
- Page 6 : exigences relatives aux tests des règles métier.
- Page 7, section 6 : RM-04.
- Section 7 : exigences techniques.
- Section 8 : exigences de sécurité applicables.
- Page 13 : répartition des responsabilités E1, E2, E3 et E4.

### Exigences fonctionnelles officielles

F-16 :

Délivrance d'une ordonnance selon FEFO : le lot qui expire le premier sort en premier.

F-17 :

Alertes de seuil minimal et de péremption à moins de 30 jours.

F-18 :

Historique des mouvements de stock : entrées, sorties et ajustements.

RM-04 :

Une sortie de stock qui fait passer un médicament sous son seuil minimal déclenche une alerte et une proposition de commande fournisseur égale à deux fois le seuil.

Un lot périmé ne peut jamais être délivré.

Technologie attendue pour RM-04 : microservice pharmacie et JMS ou RabbitMQ.

Le projet utilise déjà ActiveMQ Artemis. Privilégier JMS.

Créer obligatoirement un test nommé `RM04Test`.

### Vérification du périmètre E3

Confirmer que toutes les tâches de cette mission appartiennent effectivement à E3.

Ne pas réaliser les responsabilités attribuées à :

- E1 : cœur Jakarta EE, consultation, création et modification des ordonnances.
- E2 : interfaces Web, JSP, Servlets, WebSocket et tableau de bord.
- E4 : Keycloak, sécurité globale, infrastructure Docker et CI/CD.

La pharmacie peut consommer une ordonnance, mais ne doit pas modifier la prescription médicale.

Si une fonctionnalité dépend d'un autre étudiant, définir et documenter le contrat d'intégration sans implémenter son composant à sa place.

Si le PDF officiel est inaccessible, suspendre l'implémentation et signaler le blocage.

Distinguer les exigences officielles des choix techniques proposés dans ce prompt.

## 3. État actuel de F-15

Consulter obligatoirement :

- `services/pharmacy-service/docs/F15_FINAL_REPORT.md`
- `services/pharmacy-service/docs/F15_PROGRESS.md`
- `services/pharmacy-service/README.md`

Derniers résultats connus :

- Maven clean verify : BUILD SUCCESS.
- Surefire : 130/130.
- Failsafe : 6/6.
- Total : 136/136 tests réussis.
- Aucun échec.
- Aucun test ignoré.
- 11 endpoints REST.
- 38 requêtes Postman réussies.
- 38 assertions Newman réussies.
- PostgreSQL opérationnel.
- Swagger UI fonctionnel.
- Actuator Health UP.
- Nettoyage des données de test confirmé.

Composants existants :

- Medicament.
- Lot.
- MedicamentRepository.
- LotRepository.
- MedicamentService.
- LotService.
- MedicamentController.
- LotController.
- DTO Request et Response.
- Mappers.
- PageResponse.
- ApiError.
- GlobalExceptionHandler.
- Exceptions métier.
- Tests unitaires.
- Tests MockMvc.
- Tests d'intégration PostgreSQL.
- Configuration OpenAPI.
- Collection Postman.

Inspecter les fichiers réels avant toute modification.

Ne pas recréer F-15.

Ne pas casser les contrats REST déjà validés.

Les adaptations de F-15 nécessaires à la traçabilité des mouvements et à la protection contre les accès concurrents sont autorisées, à condition de préserver son comportement fonctionnel et de documenter chaque modification.

## 4. Contraintes Git absolues

Avant toute intervention :

```powershell
git branch --show-current
git status --short
git diff --stat
git ls-files
```

Rester sur la branche actuelle `feature/F-15-catalogue`.

Si la branche réelle est différente, signaler le problème avant toute modification.

Attention : les fichiers non suivis peuvent contenir l'intégralité du travail F-15.

Ne pas les supprimer.

Commandes Git autorisées : consultation uniquement.

Il est strictement interdit d'exécuter :

- git add.
- git commit.
- git push.
- git pull.
- git fetch.
- git merge.
- git rebase.
- git reset.
- git clean.
- git stash.
- git checkout.
- git switch.
- Création ou suppression de branche.
- Création de Pull Request.

Je gérerai personnellement les opérations Git.

## 5. Méthode de travail

Pour éviter les interruptions déjà rencontrées avec l'agent :

1. Auditer le projet existant.
2. Créer une checklist des tâches.
3. Concevoir le modèle de données commun aux trois fonctionnalités.
4. Implémenter le mécanisme de mouvements de stock.
5. Implémenter F-16.
6. Implémenter F-17 et RM-04.
7. Finaliser les endpoints F-18.
8. Exécuter les tests ciblés après chaque étape.
9. Exécuter les tests d'intégration et de non-régression.
10. Finaliser Swagger, Postman et la documentation.

Créer un fichier de progression :

`services/pharmacy-service/docs/F16_F17_F18_PROGRESS.md`

Le mettre à jour après chaque phase avec :

- Travail terminé.
- Fichiers concernés.
- Résultats réels des tests.
- Problèmes rencontrés.
- Prochaine étape.

Si une interruption survient, reprendre à partir de ce fichier.

Ne pas recommencer les étapes déjà validées.

Ne pas t'arrêter après chaque fonctionnalité pour demander une nouvelle autorisation.

## 6. Configuration Java et validation initiale

Configurer Java 21 :

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

Depuis `services/pharmacy-service` :

```powershell
java -version
.\mvnw.cmd -v
.\mvnw.cmd clean verify
```

Vérifier réellement la non-régression initiale de F-15.

Vérifier Docker :

```powershell
docker version
docker info
docker ps
```

Ne pas modifier Docker Compose.

Ne pas arrêter les conteneurs des autres projets.

Ne supprimer aucun volume.

Si Pharmacy fonctionne déjà sur le port 8080, identifier le processus avant de démarrer une nouvelle instance.

Utiliser un autre port temporaire si nécessaire.

Ne pas arrêter un processus qui ne t'appartient pas.

# PARTIE A — Architecture commune et persistance

## 7. Concevoir le modèle de données

Réutiliser les entités Medicament et Lot existantes.

Créer les entités nécessaires aux trois fonctionnalités.

Modèle proposé, à adapter aux conventions réelles du projet :

- Delivrance.
- LigneDelivrance.
- AllocationLot.
- MouvementStock.
- AlerteStock.
- PropositionCommandeFournisseur.
- OutboxEvent, si nécessaire pour garantir la publication fiable des événements JMS.

Créer les enums appropriés :

- TypeMouvementStock.
- TypeAlerteStock.
- StatutAlerteStock.
- StatutPropositionCommande.

Ne pas créer d'entités inutiles ou de doublons.

### Delivrance

Représente une délivrance d'ordonnance.

Champs proposés :

- id.
- referenceOrdonnance.
- referencePatient, uniquement si nécessaire.
- dateDelivrance.
- referencePharmacien issue du contexte authentifié lorsqu'il est disponible.
- referenceOperation ou clé d'idempotence.
- montantTotal si nécessaire au contrat de facturation.
- lignes de délivrance.

Ne pas stocker le dossier médical complet du patient.

Ne pas accepter un identifiant de pharmacien fourni par le client comme preuve d'identité.

### LigneDelivrance

Champs proposés :

- id.
- delivrance.
- medicament.
- quantiteDemandee.
- quantiteDelivree.
- prixUnitaireHistorique, si nécessaire.
- montantLigne.
- allocations des lots.

### AllocationLot

Permet de savoir précisément quels lots ont été utilisés.

Champs proposés :

- id.
- ligneDelivrance.
- lot ou référence historique stable.
- numeroLot.
- dateExpiration.
- quantitePrelevee.

Conserver les informations historiques nécessaires même si les données du catalogue évoluent.

### MouvementStock

Champs proposés :

- id.
- medicamentId.
- lotId.
- type.
- quantite.
- stockAvant.
- stockApres.
- dateMouvement.
- motif.
- referenceOperation.
- referenceDelivrance, si applicable.
- auteur ou référence technique fiable.

Le type doit distinguer :

- ENTREE.
- SORTIE.
- AJUSTEMENT.

### AlerteStock

Champs proposés :

- id.
- type.
- medicamentId.
- lotId facultatif.
- message.
- stockActuel.
- seuilMinimal.
- dateExpiration si applicable.
- dateCreation.
- dateDerniereDetection.
- statut.
- dateTraitement.

Types proposés :

- STOCK_FAIBLE.
- PEREMPTION_PROCHE.
- LOT_PERIME, si utile pour distinguer clairement les lots déjà expirés.

### PropositionCommandeFournisseur

Champs proposés :

- id.
- medicamentId.
- alerteId.
- quantiteProposee.
- dateCreation.
- statut.

Une proposition ne doit pas déclencher automatiquement une commande réelle auprès d'un fournisseur.

Ne pas développer un système complet de gestion des fournisseurs si le cahier des charges ne le demande pas.

## 8. Contraintes SQL et évolution du schéma

Ajouter les contraintes nécessaires :

- Quantités non négatives.
- Quantités délivrées strictement positives.
- Clés étrangères.
- Unicité des références de délivrance selon le contrat retenu.
- Unicité des clés d'idempotence.
- Cohérence des quantités avant et après mouvement.
- Prévention des alertes actives dupliquées.
- Prévention des propositions de commande dupliquées.

Ajouter des index pertinents pour :

- Recherche FEFO.
- Historique par médicament.
- Historique par lot.
- Recherche par date.
- Recherche des alertes actives.
- Recherche des délivrances par ordonnance.
- Traitement des événements en attente.

Inspecter la stratégie de migration existante.

Privilégier les migrations versionnées non destructives si elles sont compatibles avec le projet.

Si F-15 utilise encore Hibernate ddl-auto update, documenter précisément la stratégie d'évolution retenue.

Ne jamais appliquer une migration destructive à pharmacy_db.

Ne jamais supprimer les tables existantes.

Tester l'évolution depuis un schéma F-15 contenant des données.

# PARTIE B — F-18 : mécanisme commun de mouvements de stock

## 9. Centraliser les modifications de quantité

Avant d'implémenter FEFO, créer un mécanisme commun permettant de tracer toutes les modifications de stock.

Créer un service adapté, par exemple :

`MouvementStockService`

ou :

`StockService`

Les modifications de stock doivent passer par une logique transactionnelle commune.

Éviter que plusieurs services modifient directement Lot.quantite sans appliquer les mêmes règles.

### Entrée de stock

Exemple :

- Stock initial : 20.
- Entrée : 30.
- Stock final : 50.

Créer un mouvement ENTREE avec les quantités avant et après.

### Sortie de stock

Exemple :

- Stock initial : 50.
- Sortie : 15.
- Stock final : 35.

Créer un mouvement SORTIE.

Les sorties correspondant à une délivrance doivent obligatoirement respecter FEFO et RM-04.

Ne pas permettre un endpoint générique de sortie qui contourne FEFO.

### Ajustement de stock

Exemple :

- Stock initial : 50.
- Quantité réelle constatée : 47.
- Ajustement : -3.
- Stock final : 47.

Exiger un motif pour les ajustements.

Un ajustement ne doit pas produire un stock négatif.

Documenter les ajustements positifs et négatifs.

Ne pas créer de mouvement de quantité nulle inutile.

## 10. Adapter les opérations F-15

Inspecter notamment :

- LotService.ajouterLot.
- LotService.modifierLot.
- LotService.supprimerLot.
- MedicamentService.modifierMedicament.
- MedicamentService.supprimerMedicament.

Comportements attendus :

- Création d'un lot avec quantité positive : mouvement ENTREE.
- Création d'un lot avec quantité zéro : aucun mouvement artificiel.
- Modification de quantité via l'API F-15 : mouvement AJUSTEMENT, avec un motif explicite ou une origine technique documentée.
- Modification d'une métadonnée sans changement de quantité : aucun mouvement de stock.
- Délivrance : mouvement SORTIE pour chaque lot prélevé.

Préserver les endpoints F-15 existants.

Ne pas inventer des mouvements historiques pour les opérations réalisées avant F-18.

Si un stock initial doit être enregistré lors d'une migration, utiliser un mécanisme d'ouverture clairement identifié, documenté et idempotent.

### Protection de l'historique

Les mouvements enregistrés ne doivent pas être modifiables ou supprimables via l'API.

Ne pas créer de endpoints PUT ou DELETE pour les mouvements.

Une correction doit être représentée par un nouveau mouvement.

Empêcher qu'une suppression de médicament ou de lot efface l'historique.

Choisir une stratégie compatible avec F-15 :

- Références historiques indépendantes.
- Archivage logique.
- Ou refus de suppression lorsque l'historique doit être conservé.

Justifier la stratégie choisie.

Ne pas introduire une suppression en cascade des mouvements.

Adapter les tests F-15 uniquement lorsque le nouveau comportement est légitimement nécessaire à F-18, sans affaiblir les assertions existantes.

## 11. Atomicité des mouvements

La mise à jour du stock et l'enregistrement du mouvement doivent appartenir à la même transaction PostgreSQL.

Si l'enregistrement du mouvement échoue, annuler la modification de stock.

Si la modification de stock échoue, ne pas enregistrer de mouvement validé.

Ne pas utiliser une transaction indépendante qui laisserait un historique incohérent après rollback.

Prévoir des tests démontrant cette atomicité.

# PARTIE C — F-16 : délivrance d'une ordonnance selon FEFO

## 12. Objectif fonctionnel

Implémenter la délivrance d'une ordonnance en utilisant la stratégie :

FEFO — First Expired, First Out.

Le lot non périmé dont la date d'expiration est la plus proche doit être utilisé en premier.

Ne pas confondre FEFO et FIFO.

### Exemple de validation

Un médicament possède quatre lots :

| Lot | Date relative | Quantité |
|---|---|---:|
| LOT-EXPIRE | J-5 | 100 |
| LOT-A | J+10 | 20 |
| LOT-B | J+40 | 30 |
| LOT-C | J+90 | 50 |

Une ordonnance demande 35 unités.

Résultat attendu :

- LOT-EXPIRE : aucune unité prélevée.
- LOT-A : 20 unités prélevées.
- LOT-B : 15 unités prélevées.
- LOT-C : aucune unité prélevée.

Stock physique restant : 165 unités.

Stock délivrable restant : 65 unités.

Deux mouvements SORTIE doivent être enregistrés.

## 13. Contrat d'intégration avec les ordonnances E1

Inspecter en lecture seule les contrats disponibles dans le Core Jakarta EE.

Identifier :

- Le format de l'identifiant d'ordonnance.
- Les identifiants des médicaments.
- Les quantités prescrites.
- Les statuts des ordonnances.
- Les conditions permettant leur délivrance.
- Le mécanisme de communication entre Core et Pharmacy.

Ne pas modifier Core.

Ne pas créer un système concurrent de prescription.

Ne pas permettre au pharmacien de modifier la posologie, la durée ou les médicaments prescrits.

Créer si nécessaire une interface d'intégration, par exemple :

`OrdonnanceProvider`

ou :

`PrescriptionClient`

Si le contrat E1 existe, l'utiliser conformément à ses conventions.

Si le contrat E1 n'existe pas encore :

- Définir un contrat d'intégration proposé.
- Créer un adaptateur de simulation limité aux tests ou au profil local de développement.
- Utiliser des ordonnances fictives.
- Empêcher l'utilisation silencieuse du simulateur en production.
- Signaler que l'intégration réelle avec E1 reste à valider.

Ne pas considérer une ordonnance envoyée arbitrairement par le client comme une prescription médicale authentifiée.

Ne pas inventer un contrat E1 et le présenter comme déjà accepté par l'équipe.

## 14. DTO de délivrance

Créer les DTO nécessaires.

Contrat REST proposé pour une délivrance :

```json
{
  "referenceOrdonnance": "ORD-TEST-001"
}
```

Utiliser une clé d'idempotence adaptée au contrat.

Le service récupère ou vérifie les lignes de l'ordonnance via l'adaptateur d'intégration.

Pour les tests locaux, prévoir une ordonnance fictive comportant par exemple :

```json
{
  "referenceOrdonnance": "ORD-TEST-001",
  "lignes": [
    {
      "medicamentId": 1,
      "quantite": 35
    },
    {
      "medicamentId": 2,
      "quantite": 10
    }
  ]
}
```

La réponse doit permettre de connaître :

- L'identifiant de la délivrance.
- La référence d'ordonnance.
- La date de délivrance.
- Les médicaments délivrés.
- Les quantités.
- Les lots réellement utilisés.
- Les quantités prélevées par lot.
- Le montant, si nécessaire à l'intégration future avec Billing.

Utiliser BigDecimal pour les montants.

Ne pas accepter un prix arbitraire envoyé par le client.

## 15. Repository FEFO

Compléter LotRepository avec les méthodes nécessaires.

La sélection des lots doit respecter :

- Le médicament demandé.
- Une quantité strictement positive.
- Une date d'expiration compatible avec la délivrance.
- Un tri croissant par dateExpiration.
- Un tri secondaire déterministe par id.

Exclure les lots périmés et les lots épuisés.

Définir explicitement la convention applicable à un lot expirant aujourd'hui.

En l'absence de convention officielle, adopter une règle conservatrice, documentée et testée.

Utiliser une horloge injectable `Clock` pour les calculs de dates.

Ne pas dépendre directement de LocalDate.now() dans toute la logique métier.

Prévoir des tests déterministes.

## 16. Algorithme FEFO

Pour chaque ordonnance :

1. Vérifier que l'ordonnance existe.
2. Vérifier qu'elle est délivrable.
3. Vérifier qu'elle n'a pas déjà été intégralement délivrée.
4. Valider toutes les lignes.
5. Vérifier les médicaments.
6. Regrouper ou rejeter explicitement les lignes dupliquées selon le contrat.
7. Verrouiller les ressources nécessaires.
8. Charger les lots délivrables dans l'ordre FEFO.
9. Calculer la quantité disponible.
10. Vérifier que le stock suffit.
11. Prélever les quantités dans les lots successifs.
12. Enregistrer les allocations.
13. Enregistrer les mouvements SORTIE.
14. Mettre à jour les stocks.
15. Enregistrer la délivrance.
16. Évaluer les alertes RM-04.
17. Enregistrer les événements à publier.
18. Valider la transaction.

Si le stock d'un médicament est insuffisant, annuler toute la délivrance.

Ne pas effectuer une délivrance partielle silencieuse.

Si le cahier des charges ou le contrat E1 exige une délivrance partielle, traiter cette exigence explicitement et documenter le comportement.

## 17. Transactions et concurrence

Cette section est critique.

Deux pharmaciens peuvent essayer de délivrer simultanément le même médicament.

Il faut garantir :

- Aucun stock négatif.
- Aucune double délivrance.
- Aucune perte de mise à jour.
- Aucun prélèvement concurrent incohérent.
- Aucun mouvement dupliqué.
- Aucune alerte dupliquée.

Utiliser une stratégie de verrouillage JPA adaptée.

Privilégier une stratégie cohérente avec PostgreSQL, par exemple :

- Verrouillage pessimiste du médicament avant toute modification de ses lots.
- Verrouillage des lots sélectionnés.
- Ordre déterministe d'acquisition des verrous pour les ordonnances contenant plusieurs médicaments.

Le même protocole de verrouillage doit être respecté par :

- Délivrance FEFO.
- Entrées de stock.
- Ajustements.
- Modifications de quantité via F-15.
- Suppressions affectant les stocks.

Ne pas protéger uniquement DelivranceService en laissant LotService contourner les verrous.

Ne pas utiliser synchronized comme unique protection dans une architecture microservices.

Tester la concurrence avec plusieurs transactions PostgreSQL réellement indépendantes.

Gérer les conflits de verrouillage avec des erreurs cohérentes et sans exposer les détails SQL.

## 18. Idempotence

Une requête de délivrance peut être répétée après un timeout réseau.

Implémenter une protection contre la double délivrance.

Utiliser :

- Une clé d'idempotence persistée.
- Une contrainte d'unicité SQL.
- Une référence d'ordonnance selon le contrat métier.
- Une comparaison du contenu de la requête si nécessaire.

Une répétition identique doit retourner le résultat existant ou un comportement documenté sans nouveau prélèvement.

Une réutilisation de la même clé avec une requête différente doit être refusée.

Tester également deux requêtes concurrentes portant la même référence.

## 19. API REST F-16

Endpoints proposés :

| Méthode | URL | Fonction |
|---|---|---|
| POST | `/api/v1/delivrances` | Délivrer une ordonnance |
| GET | `/api/v1/delivrances/{id}` | Consulter une délivrance |
| GET | `/api/v1/delivrances` | Historique paginé |
| GET | `/api/v1/delivrances/ordonnance/{reference}` | Rechercher par ordonnance |
| GET | `/api/v1/medicaments/{id}/stock-disponible` | Consulter le stock délivrable |

Adapter les URLs si les conventions réelles du projet l'exigent.

Documenter les endpoints définitifs.

Prévoir les statuts HTTP :

- 200 : consultation ou répétition idempotente.
- 201 : nouvelle délivrance.
- 400 : données invalides.
- 404 : ordonnance, médicament ou délivrance inexistant.
- 409 : stock insuffisant, ordonnance déjà délivrée ou conflit métier.
- 503 : service d'ordonnance temporairement indisponible, si applicable.

Utiliser les DTO et GlobalExceptionHandler existants.

# PARTIE D — F-17 : alertes de stock et de péremption

## 20. Alertes de stock faible

Implémenter la détection des médicaments dont le stock est inférieur au seuil minimal.

Distinguer :

- Stock physique : somme de tous les lots.
- Stock délivrable : somme des lots non périmés et utilisables.

Conserver le champ stockTotal existant de F-15 avec sa signification actuelle.

Définir et documenter la métrique utilisée pour RM-04.

En l'absence de précision supplémentaire du cahier des charges, privilégier le stock délivrable pour éviter de considérer les médicaments périmés comme disponibles.

### Déclenchement obligatoire RM-04

Exemple :

- Seuil minimal : 20.
- Stock avant délivrance : 25.
- Quantité délivrée : 10.
- Stock après délivrance : 15.

Résultat attendu :

- Création d'une alerte STOCK_FAIBLE.
- Création d'une proposition de commande fournisseur de 40 unités.
- Enregistrement d'un événement métier JMS.

La quantité proposée doit être exactement :

`2 × seuilMinimal`

Ne pas utiliser :

- 2 × stock restant.
- 2 × quantité délivrée.
- 2 × seuil moins le stock restant.

Respecter la règle officielle.

### Cas limites

Tester :

- Stock supérieur au seuil.
- Stock égal au seuil.
- Stock strictement inférieur au seuil.
- Passage de supérieur à inférieur.
- Passage d'égal à inférieur.
- Stock déjà inférieur.
- Seuil égal à zéro.
- Plusieurs sorties successives.
- Modification du seuil.
- Réapprovisionnement.
- Nouvelle rupture après réapprovisionnement.

Éviter la multiplication des alertes actives pour le même médicament.

Documenter le cycle de vie d'une alerte.

## 21. Alertes de péremption

Implémenter la détection des lots expirant dans moins de 30 jours.

Utiliser une horloge injectable.

Tester précisément :

- Lot expirant dans 31 jours : aucune alerte de péremption proche.
- Lot expirant dans exactement 30 jours : aucune alerte de péremption proche selon le libellé strict du PDF.
- Lot expirant dans 29 jours : alerte.
- Lot expirant demain : alerte.
- Lot expirant aujourd'hui : traitement selon la convention documentée.
- Lot déjà périmé : ne jamais le rendre délivrable.
- Lot sans stock : ne pas créer d'alerte opérationnelle inutile.

Distinguer les lots proches de l'expiration des lots déjà périmés.

Ne pas supprimer automatiquement les lots périmés.

Ne pas diminuer automatiquement leur quantité physique sans mouvement de stock.

## 22. Planification automatique

Créer un ordonnanceur adapté à Spring Boot.

Utiliser par exemple :

- `@EnableScheduling`.
- `@Scheduled`.

Créer un service dédié à la détection périodique.

La fréquence doit être configurable.

Prévoir :

- Une fréquence de production raisonnable.
- Une fréquence adaptée aux tests.
- La possibilité de désactiver la planification automatique pendant les tests unitaires.

Détecter :

- Les nouveaux lots proches de la péremption.
- Les lots devenus périmés.
- Les médicaments sous le seuil.
- Les alertes devenues obsolètes.

Les alertes déclenchées directement par une délivrance ne doivent pas attendre uniquement le prochain passage du scheduler.

Le scheduler doit compléter la détection, pas remplacer RM-04.

Éviter les doublons lorsque plusieurs instances de Pharmacy exécutent le scheduler.

Utiliser les contraintes SQL et une stratégie transactionnelle adaptée.

## 23. Cycle de vie des alertes

Définir des statuts cohérents, par exemple :

- ACTIVE.
- PRISE_EN_COMPTE.
- RESOLUE.

Une alerte peut être prise en compte par le pharmacien.

La résolution doit correspondre à une situation métier justifiée.

Un simple acquittement ne doit pas rendre un lot périmé délivrable.

Prévoir une résolution automatique lorsque la condition n'est plus présente, si cela correspond au type d'alerte.

Conserver l'historique des alertes.

Ne pas confondre le traitement d'une alerte Pharmacy avec le statut lu/non lu des notifications F-27.

## 24. Proposition de commande fournisseur

Créer automatiquement une proposition lorsqu'une sortie fait passer le stock sous le seuil.

La proposition doit contenir :

- Le médicament concerné.
- Le seuil au moment du déclenchement.
- Le stock constaté.
- La quantité proposée.
- La date.
- La référence de l'alerte.
- Le statut.

Quantité proposée = 2 × seuil.

Éviter les propositions dupliquées pour une même alerte active.

Prévoir la consultation et, si nécessaire, la prise en compte de la proposition.

Ne pas envoyer une commande réelle à un fournisseur.

Ne pas ajouter de gestion complète des achats ou de paiement fournisseur.

## 25. API REST F-17

Endpoints proposés :

| Méthode | URL | Fonction |
|---|---|---|
| GET | `/api/v1/alertes` | Liste paginée des alertes |
| GET | `/api/v1/alertes/{id}` | Détail d'une alerte |
| PATCH | `/api/v1/alertes/{id}/prise-en-compte` | Prendre en compte une alerte |
| GET | `/api/v1/propositions-commandes` | Liste des propositions |
| GET | `/api/v1/propositions-commandes/{id}` | Détail d'une proposition |

Filtres proposés :

- Type.
- Statut.
- MedicamentId.
- LotId.
- DateDebut.
- DateFin.
- Page.
- Size.

Ne pas exposer une API permettant de modifier arbitrairement les seuils historiques ou les quantités des propositions.

Les endpoints doivent respecter les responsabilités du pharmacien.

# PARTIE E — Intégration JMS et événements métier

## 26. ActiveMQ Artemis

Inspecter en lecture seule la configuration Artemis existante.

Identifier :

- URL du broker.
- Port.
- Variables d'environnement.
- Identifiants configurés.
- Queues et topics existants.
- Conventions de nommage.
- Configuration réseau.

Ne pas modifier Docker Compose ou les fichiers d'infrastructure E4.

Ne pas coder les identifiants JMS en dur.

Ajouter uniquement les dépendances nécessaires au module Pharmacy, compatibles avec Spring Boot 3.5.8.

Privilégier Spring JMS et ActiveMQ Artemis.

Si le broker n'est pas accessible depuis le service local, utiliser un broker Artemis isolé pour les tests d'intégration et documenter le contrat nécessaire avec E4.

Ne pas remplacer la preuve d'une publication JMS réelle par un simple mock.

## 27. Événements métier

Préparer au minimum les événements nécessaires aux futures intégrations :

- StockFaibleDetecte.
- PeremptionProcheDetectee.
- DelivranceTerminee.

Le premier événement couvre RM-04 et prépare F-25.

Le dernier prépare la facturation automatique F-22.

Ne pas implémenter Billing ou Notification dans cette mission.

Vérifier les contrats JMS déjà définis par l'équipe avant de choisir les noms des destinations.

Structure JSON proposée :

```json
{
  "eventId": "UUID",
  "eventType": "STOCK_FAIBLE_DETECTE",
  "eventVersion": 1,
  "occurredAt": "2026-12-26T10:00:00Z",
  "source": "pharmacy-service",
  "correlationId": "UUID",
  "payload": {
    "medicamentId": 1,
    "codeMedicament": "MED-001",
    "stockActuel": 15,
    "seuilMinimal": 20,
    "quantiteCommandeProposee": 40
  }
}
```

Adapter ce contrat aux conventions réelles.

Documenter :

- Destination JMS.
- Type d'événement.
- Version.
- Producteur.
- Consommateurs attendus.
- Payload.
- Identifiant d'événement.
- Correlation ID.
- Stratégie de déduplication.

Ne pas inclure de données médicales sensibles inutiles.

Ne pas utiliser la sérialisation Java ObjectMessage pour transmettre les DTO entre services.

## 28. Fiabilité de la publication JMS

Un événement ne doit pas être publié pour une transaction de stock annulée.

Éviter le problème suivant :

- Le message JMS est publié.
- La transaction PostgreSQL échoue.
- Le consommateur reçoit un événement qui ne correspond à aucune opération validée.

Privilégier un mécanisme Transactional Outbox local au module Pharmacy si nécessaire.

Le principe :

1. Mettre à jour le stock.
2. Enregistrer le mouvement.
3. Enregistrer la délivrance ou l'alerte.
4. Enregistrer l'événement Outbox dans la même transaction.
5. Valider PostgreSQL.
6. Publier l'événement JMS.
7. Marquer l'événement comme publié.

Prévoir :

- Retry configurable.
- Conservation des événements en attente.
- Gestion des échecs de publication.
- Identifiant unique par événement.
- Protection contre les traitements concurrents.
- Reprise après redémarrage.
- Logs sans données sensibles.

Ne pas prétendre garantir une livraison exactement une fois si la stratégie garantit seulement une livraison au moins une fois.

Documenter l'obligation de déduplication côté futurs consommateurs.

Si le broker est indisponible, les événements ne doivent pas être perdus silencieusement.

Tester la reprise après indisponibilité du broker.

# PARTIE F — Finalisation de l'API F-18

## 29. Endpoints des mouvements de stock

Créer les controllers nécessaires.

Endpoints proposés :

| Méthode | URL | Fonction |
|---|---|---|
| GET | `/api/v1/mouvements-stock` | Historique global paginé |
| GET | `/api/v1/mouvements-stock/{id}` | Détail d'un mouvement |
| GET | `/api/v1/medicaments/{id}/mouvements-stock` | Historique d'un médicament |
| GET | `/api/v1/medicaments/{medicamentId}/lots/{lotId}/mouvements-stock` | Historique d'un lot |
| POST | `/api/v1/medicaments/{medicamentId}/lots/{lotId}/entrees` | Entrée de stock |
| POST | `/api/v1/medicaments/{medicamentId}/lots/{lotId}/ajustements` | Ajustement justifié |

Adapter les endpoints aux conventions existantes.

Ne pas exposer de sortie de stock permettant de contourner FEFO.

### Filtres

Prévoir :

- MedicamentId.
- LotId.
- Type.
- DateDebut.
- DateFin.
- ReferenceOperation.
- Page.
- Size.
- Tri.

Réutiliser PageResponse.

Limiter la taille maximale des pages.

Utiliser une liste blanche pour les champs de tri.

Tri par défaut :

- Date du mouvement décroissante.
- ID décroissant comme critère secondaire.

Valider les plages de dates.

### Exemple de réponse

```json
{
  "id": 1,
  "medicamentId": 1,
  "lotId": 3,
  "type": "SORTIE",
  "quantite": 20,
  "stockAvant": 20,
  "stockApres": 0,
  "motif": "Délivrance FEFO",
  "referenceOperation": "DEL-001",
  "dateMouvement": "2026-12-26T10:00:00Z"
}
```

Documenter précisément la signification de stockAvant et stockApres : quantité du lot ou quantité globale du médicament.

Ne pas mélanger ces deux concepts dans les réponses.

# PARTIE G — Validation, erreurs et sécurité

## 30. Gestion centralisée des erreurs

Réutiliser :

- ResourceNotFoundException.
- DuplicateResourceException.
- BusinessException.
- ApiError.
- GlobalExceptionHandler.

Créer de nouvelles exceptions métier uniquement lorsque cela apporte une distinction utile.

Gérer correctement :

- Ordonnance inexistante.
- Ordonnance non délivrable.
- Médicament inexistant.
- Lot inexistant.
- Stock insuffisant.
- Lot périmé.
- Quantité invalide.
- Ajustement sans motif.
- Stock négatif.
- Double délivrance.
- Conflit d'idempotence.
- Conflit concurrent.
- Alerte inexistante.
- Proposition inexistante.
- Pagination invalide.
- Filtre invalide.
- Service externe indisponible.

Préserver les corrections F-15 concernant HTTP 405 et 415.

Ne pas transformer les erreurs métier attendues en HTTP 500.

Ne pas exposer les stack traces ou les secrets.

## 31. Respect de la sécurité E4

Le pharmacien doit pouvoir :

- Gérer le stock.
- Délivrer une ordonnance.
- Consulter et traiter les alertes.
- Consulter les mouvements.

Il ne doit pas modifier une prescription médicale.

Inspecter les conventions de sécurité existantes.

Ne pas désactiver l'authentification.

Ne pas ajouter de configuration permitAll globale.

Ne pas introduire un faux système JWT.

Ne pas modifier Keycloak ou les fichiers E4.

Si la sécurité OAuth2 du microservice n'est pas encore intégrée, documenter précisément :

- Les endpoints à protéger.
- Les rôles nécessaires.
- Les claims nécessaires.
- L'origine de l'identité du pharmacien.
- Les contrats d'authentification interservices.
- Les vérifications restant à effectuer avec E4.

Ne pas déclarer les tests de sécurité réussis si l'intégration réelle n'existe pas encore.

# PARTIE H — Tests complets

## 32. Tests unitaires F-16

Créer les classes de tests nécessaires.

Tester au minimum :

- Délivrance avec un seul lot.
- Délivrance répartie sur plusieurs lots.
- Ordre FEFO.
- Deux lots ayant la même date d'expiration.
- Exclusion des lots périmés.
- Exclusion des lots épuisés.
- Cas d'un lot expirant aujourd'hui.
- Stock insuffisant.
- Médicament inexistant.
- Ordonnance inexistante.
- Ordonnance invalide.
- Ordonnance comportant plusieurs médicaments.
- Quantité nulle.
- Quantité négative.
- Ligne dupliquée.
- Double délivrance.
- Idempotence.
- Calcul des montants.
- Création des allocations.
- Création des mouvements.
- Déclenchement des alertes.

## 33. Tests unitaires F-17

Tester :

- Stock au-dessus du seuil.
- Stock égal au seuil.
- Stock sous le seuil.
- Franchissement du seuil après une sortie.
- Proposition égale à deux fois le seuil.
- Absence de doublon d'alerte.
- Absence de doublon de proposition.
- Réapprovisionnement.
- Nouvelle alerte après résolution.
- Péremption à J+31.
- Péremption à J+30.
- Péremption à J+29.
- Péremption à J+1.
- Lot expirant aujourd'hui.
- Lot déjà périmé.
- Lot épuisé.
- Scheduler.
- Horloge injectable.
- Prise en compte des alertes.
- Résolution des alertes.
- Création des événements JMS.

## 34. Test obligatoire RM04Test

Créer une classe exactement nommée :

`RM04Test.java`

Cette classe doit vérifier les trois obligations principales :

1. Une sortie faisant passer le stock sous le seuil déclenche une alerte.
2. La proposition de commande est exactement égale à deux fois le seuil.
3. Un lot périmé ne peut jamais être délivré.

Prévoir un scénario intégré démontrant la règle complète.

Exemple :

- Seuil : 20.
- Stock délivrable avant : 25.
- Stock périmé : 100.
- Délivrance : 10.
- Stock délivrable après : 15.
- Alerte créée.
- Proposition : 40.
- Aucun prélèvement sur le lot périmé.
- Mouvements enregistrés.
- Événement JMS enregistré puis publié.

Le test doit être réellement exécuté par Maven.

## 35. Tests unitaires F-18

Tester :

- Entrée de stock.
- Sortie liée à une délivrance.
- Ajustement positif.
- Ajustement négatif.
- Ajustement sans motif.
- Ajustement conduisant à un stock négatif.
- Modification sans changement de quantité.
- Création d'un lot avec stock initial.
- Création d'un lot vide.
- Historique par médicament.
- Historique par lot.
- Historique paginé.
- Filtres par type et date.
- Conservation des références historiques.
- Protection contre la suppression de l'historique.

## 36. Tests MockMvc

Créer les tests des nouveaux controllers.

Utiliser les conventions existantes :

- JUnit 5.
- MockMvc.
- Mockito.
- @WebMvcTest.
- @MockitoBean.
- ObjectMapper.

Vérifier :

- Endpoints valides.
- Statuts HTTP.
- Header Location.
- Structure JSON.
- Pagination.
- Tri.
- Validation des DTO.
- Identifiants invalides.
- Ressources inexistantes.
- Conflits métier.
- JSON mal formé.
- Méthode non autorisée.
- Content-Type non supporté.
- Format ApiError.

Vérifier qu'une requête invalide ne déclenche pas d'opération métier.

## 37. Tests d'intégration PostgreSQL

Réutiliser Testcontainers existant.

Utiliser une base PostgreSQL isolée.

Ne pas effectuer de tests destructifs sur pharmacy_db.

Vérifier réellement :

- Persistance des délivrances.
- Persistance des allocations.
- Requêtes FEFO.
- Ordre des lots.
- Contraintes SQL.
- Persistance des mouvements.
- Persistance des alertes.
- Persistance des propositions.
- Unicité des références.
- Idempotence.
- Calcul du stock physique.
- Calcul du stock délivrable.
- Rollback complet en cas de stock insuffisant.
- Rollback en cas d'échec d'enregistrement du mouvement.
- Absence de délivrance partielle après échec.
- Conservation de l'historique.
- Évolution du schéma depuis F-15.

## 38. Tests de concurrence obligatoires

Utiliser de vraies transactions PostgreSQL indépendantes.

### Scénario 1

Stock disponible : 10 unités.

Deux demandes concurrentes :

- Délivrance A : 8 unités.
- Délivrance B : 8 unités.

Résultat attendu :

- Une seule délivrance réussit.
- L'autre est refusée.
- Stock final : 2.
- Aucun stock négatif.
- Aucun mouvement de sortie supplémentaire.

### Scénario 2

Deux demandes concurrentes avec la même clé d'idempotence.

Résultat attendu :

- Une seule opération métier.
- Un seul prélèvement.
- Aucun doublon de mouvement.

### Scénario 3

Une délivrance FEFO et un ajustement concurrent du même lot.

Résultat attendu :

- Aucun écrasement de mise à jour.
- Quantités cohérentes.
- Historique cohérent.

### Scénario 4

Deux opérations franchissant le seuil de stock simultanément.

Résultat attendu :

- Pas de doublon d'alerte active.
- Pas de doublon de proposition fournisseur.

### Scénario 5

Deux ordonnances contenant les mêmes médicaments dans des ordres différents.

Vérifier que la stratégie d'acquisition des verrous évite les interblocages prévisibles.

Ne pas remplacer ces tests par des mocks.

## 39. Tests d'intégration JMS

Utiliser Artemis réel ou un broker isolé compatible avec Testcontainers.

Tester :

- Publication d'une alerte de stock.
- Publication d'une alerte de péremption.
- Publication d'une délivrance terminée.
- Format JSON.
- Event ID.
- Correlation ID.
- Absence de publication pour une transaction annulée.
- Indisponibilité temporaire du broker.
- Conservation de l'événement en attente.
- Reprise de la publication.
- Déduplication ou comportement documenté en cas de répétition.

Ne pas considérer un appel Mockito à JmsTemplate comme preuve suffisante du fonctionnement réel de JMS.

Si le broker partagé n'est pas accessible, utiliser une instance de test isolée et signaler que l'intégration avec l'infrastructure commune reste à vérifier.

## 40. Non-régression F-15

Les 136 tests historiques doivent continuer de couvrir leurs comportements initiaux.

Ne pas supprimer les tests.

Ne pas désactiver les assertions.

Ne pas remplacer un test d'intégration par un test mocké pour obtenir BUILD SUCCESS.

Si un test doit être adapté à F-18, expliquer :

- Son comportement initial.
- Le nouveau comportement.
- La raison fonctionnelle.
- Les assertions préservées.
- Les nouvelles assertions ajoutées.

Réexécuter également les 38 requêtes de la collection Postman F-15.

# PARTIE I — Swagger, Postman et validation réelle

## 41. Swagger et OpenAPI

Compléter la configuration OpenAPI existante.

Conserver la documentation des 11 endpoints F-15.

Ajouter des tags :

- Médicaments.
- Lots.
- Délivrances FEFO.
- Alertes de stock.
- Alertes de péremption.
- Propositions de commande.
- Mouvements de stock.

Documenter tous les nouveaux endpoints.

Documenter :

- DTO.
- Paramètres.
- Contraintes.
- Exemples JSON.
- Réponses HTTP.
- Erreurs métier.
- Pagination.
- Filtres.
- Idempotence.
- Stock physique et stock délivrable.
- Règles FEFO.
- Gestion des alertes.

Vérifier réellement :

- `/swagger-ui/index.html`
- `/v3/api-docs`

Vérifier que tous les endpoints sont présents.

## 42. Collection Postman complète

Conserver la collection F-15 existante.

Créer une nouvelle collection :

`docs/postman/MediCare360-Pharmacy-F16-F17-F18.postman_collection.json`

Créer ou compléter un environnement local sans secrets.

Organiser la collection en dossiers :

### 00 — Health et documentation

- Actuator Health.
- OpenAPI.

### 01 — Préparation des données

- Création des médicaments de test.
- Création des lots.
- Lot expiré.
- Lot expirant prochainement.
- Lot expirant plus tard.
- Stock initial.
- Seuil minimal.

### 02 — Délivrance FEFO

- Délivrance simple.
- Délivrance multi-lots.
- Vérification de l'ordre FEFO.
- Vérification du stock restant.
- Stock insuffisant.
- Ordonnance multi-médicaments.
- Lot périmé exclu.
- Double délivrance.
- Idempotence.

### 03 — Alertes RM-04

- Sortie faisant franchir le seuil.
- Consultation de l'alerte.
- Vérification du stock.
- Vérification du seuil.
- Consultation de la proposition.
- Vérification de la quantité égale à deux fois le seuil.
- Absence de doublon.
- Prise en compte de l'alerte.

### 04 — Péremption

- Détection d'un lot proche de l'expiration.
- Vérification de la limite de 30 jours.
- Consultation des alertes.
- Vérification de l'exclusion des lots expirés.

### 05 — Mouvements de stock

- Consultation des entrées.
- Consultation des sorties.
- Création d'un ajustement.
- Vérification du stock avant et après.
- Historique par médicament.
- Historique par lot.
- Filtres.
- Pagination.
- Tri.

### 06 — Erreurs et validations

- Identifiants invalides.
- Quantités invalides.
- Motif manquant.
- Stock insuffisant.
- Ressource inexistante.
- Conflit d'idempotence.
- Méthode HTTP invalide.
- Content-Type invalide.

### 07 — Nettoyage

Utiliser une base de démonstration isolée pour les parcours qui créent des historiques persistants.

Ne pas créer d'endpoint de suppression des mouvements pour faciliter les tests.

Ne pas supprimer les historiques de production.

Ne pas supprimer les données préexistantes.

Utiliser des références uniques par exécution.

Ajouter des scripts Postman vérifiant réellement les statuts HTTP et les valeurs métier.

Exécuter la collection avec Newman.

Fournir :

- Nombre de requêtes.
- Nombre de requêtes exécutées.
- Nombre d'assertions.
- Nombre de réussites.
- Nombre d'échecs.

Ne pas inventer les résultats.

## 43. Démarrage réel du microservice

Vérifier Docker et PostgreSQL.

Depuis la racine du dépôt :

```powershell
docker compose ps postgres
docker compose ps artemis
```

Démarrer uniquement les services nécessaires si leur configuration existante le permet.

Ne pas modifier l'infrastructure partagée.

Récupérer les variables PostgreSQL sans afficher leurs valeurs :

```powershell
$env:POSTGRES_USER = (docker compose exec -T postgres printenv POSTGRES_USER).Trim()
$env:POSTGRES_PASSWORD = (docker compose exec -T postgres printenv POSTGRES_PASSWORD).Trim()
```

Configurer JMS à partir des variables d'environnement existantes.

Ne pas afficher les secrets.

Depuis Pharmacy :

```powershell
.\mvnw.cmd spring-boot:run
```

Vérifier :

- Démarrage Java 21.
- Connexion PostgreSQL.
- Initialisation Hibernate.
- Détection des repositories.
- Initialisation des services.
- Initialisation des controllers.
- Initialisation du scheduler.
- Connexion Artemis lorsque disponible.
- Publication JMS.
- Actuator Health UP.
- Swagger UI.
- OpenAPI.
- Fonctionnement réel des endpoints.

Si un profil de démonstration utilise des ordonnances fictives, le préciser dans les résultats.

## 44. Scénario de démonstration complet

Préparer un scénario reproductible permettant de démontrer les quatre fonctionnalités Pharmacy pendant la soutenance.

### Étape 1

Créer un médicament avec un seuil minimal de 20.

### Étape 2

Créer les lots :

- Lot expiré : 100 unités.
- Lot A, expiration J+10 : 20 unités.
- Lot B, expiration J+40 : 30 unités.
- Lot C, expiration J+90 : 50 unités.

Stock physique : 200.

Stock délivrable : 100.

### Étape 3

Délivrer une ordonnance de 35 unités.

Résultat attendu :

- Lot A : 0.
- Lot B : 15.
- Lot C : 50.
- Lot expiré : 100.
- Stock physique : 165.
- Stock délivrable : 65.
- Deux mouvements SORTIE.

### Étape 4

Délivrer une deuxième ordonnance de 50 unités.

Résultat attendu :

- Lot B : 0.
- Lot C : 15.
- Lot expiré : 100.
- Stock physique : 115.
- Stock délivrable : 15.
- Deux nouveaux mouvements SORTIE.

### Étape 5

Vérifier RM-04 :

- Seuil : 20.
- Stock délivrable : 15.
- Alerte STOCK_FAIBLE.
- Proposition de commande : 40.
- Événement JMS correspondant.

### Étape 6

Vérifier que les 100 unités périmées ne peuvent pas être délivrées.

### Étape 7

Créer un nouveau lot de 40 unités non périmées.

Résultat attendu :

- Stock délivrable : 55.
- Mouvement ENTREE.
- Résolution de l'alerte de stock selon la politique définie.

### Étape 8

Effectuer un ajustement justifié de -5 unités sur le nouveau lot.

Résultat attendu :

- Stock délivrable : 50.
- Mouvement AJUSTEMENT.
- Historique complet et cohérent.

### Étape 9

Vérifier une alerte de péremption pour un lot non épuisé expirant dans 29 jours.

### Étape 10

Afficher l'historique des délivrances, des alertes, des propositions et des mouvements.

Utiliser des données fictives et une base isolée pour cette démonstration.

# PARTIE J — Documentation et livraison finale

## 45. Documentation technique

Mettre à jour :

`services/pharmacy-service/README.md`

Documenter :

- F-15.
- F-16.
- F-17.
- F-18.
- RM-04.
- Architecture finale.
- Modèle de données.
- Relations entre les entités.
- Algorithme FEFO.
- Gestion des transactions.
- Stratégie de verrouillage.
- Idempotence.
- Calcul du stock physique.
- Calcul du stock délivrable.
- Cycle de vie des alertes.
- Proposition de commande fournisseur.
- Scheduler.
- Mouvements de stock.
- Publication JMS.
- Transactional Outbox si utilisée.
- Contrats REST.
- Contrats JMS.
- Swagger.
- Postman.
- Tests.
- Installation.
- Démarrage.
- Configuration.
- Limites.
- Dépendances avec les autres étudiants.

Créer également :

`docs/PHARMACY_ARCHITECTURE.md`

Inclure des diagrammes Mermaid lisibles :

- Diagramme de classes.
- Diagramme de séquence FEFO.
- Diagramme de séquence RM-04.
- Diagramme du cycle de vie des alertes.
- Diagramme de publication JMS.
- Diagramme des transactions et mouvements de stock.

Ne pas documenter une architecture différente du code réellement implémenté.

## 46. Contrats d'intégration avec les autres modules

Créer :

`docs/PHARMACY_INTEGRATION_CONTRACTS.md`

Documenter :

### Core E1

- Contrat de récupération d'une ordonnance.
- Identifiants.
- Quantités prescrites.
- Statuts.
- Validation de la délivrabilité.
- Retour d'information après délivrance.
- Gestion des erreurs.

### Web E2

- Endpoints disponibles.
- DTO.
- Pagination.
- Filtres.
- Gestion des erreurs.
- Données nécessaires à l'interface pharmacien.

Ne pas créer les JSP ou Servlets E2.

### Sécurité et infrastructure E4

- Rôles.
- Authentification.
- Configuration PostgreSQL.
- Configuration Artemis.
- Variables d'environnement.
- Ports.
- Contraintes de déploiement.

### Futur Billing F-22

- Événement DelivranceTerminee.
- Identifiant de délivrance.
- Référence ordonnance.
- Référence patient minimale si nécessaire.
- Montants.
- Idempotence.

### Futur Notification F-25

- Événements de stock faible.
- Événements de péremption.
- Informations nécessaires aux notifications.
- Destinations JMS.
- Déduplication.

Ne pas implémenter Billing ou Notification maintenant.

## 47. Validation Maven finale

Exécuter :

```powershell
.\mvnw.cmd -v
.\mvnw.cmd clean verify
```

Vérifier :

- Compilation Java 21.
- Compilation des tests.
- Tests unitaires.
- Tests MockMvc.
- RM04Test.
- Tests PostgreSQL.
- Tests de concurrence.
- Tests JMS.
- Tests de rollback.
- Tests d'idempotence.
- Tests de non-régression F-15.
- Packaging JAR.
- BUILD SUCCESS.

Vérifier que Surefire et Failsafe exécutent réellement toutes les classes prévues.

Ne pas utiliser `-DskipTests`.

Ne pas désactiver silencieusement les tests Testcontainers.

Fournir les résultats réels par classe.

Le nombre total final de tests ne doit pas être inventé ou fixé arbitrairement.

## 48. Audit final de qualité

Vérifier :

- Architecture propre.
- Injection par constructeur.
- Séparation Controller, Service et Repository.
- DTO correctement validés.
- Absence d'exposition directe des entités JPA.
- Transactions cohérentes.
- Absence de stock négatif.
- Absence de double délivrance.
- Respect de FEFO.
- Exclusion absolue des lots périmés.
- Historique complet.
- Absence de modification directe non tracée du stock.
- Alertes sans doublons.
- Propositions correctes.
- Publication JMS fiable.
- Absence de secrets.
- Absence de données sensibles inutiles.
- Absence de requêtes SQL non paramétrées.
- Absence de configuration de sécurité permissive.
- Absence de dépendances inutiles.
- Documentation cohérente.
- Tests reproductibles.

Ne pas effectuer de refactoring général hors périmètre.

## 49. Périmètre des fichiers autorisés

Les modifications doivent rester exclusivement dans :

`services/pharmacy-service/`

Ne pas modifier :

- core/.
- gateway/.
- mutuelle-soap/.
- services/lab-service/.
- services/billing-service/.
- services/notification-service/.
- infra/.
- .github/.
- docker-compose.yml.
- .env.
- Keycloak.
- README global.
- Cahier des charges officiel.

Ne pas implémenter :

- F-19 à F-21.
- F-22 à F-24.
- F-25 à F-27.
- API Gateway.
- Service Discovery.
- Interfaces Web.
- Gestion des prescriptions.
- Journal d'audit médical RM-08.
- CI/CD.
- Infrastructure partagée.

Les événements produits par Pharmacy et les contrats d'intégration nécessaires sont autorisés.

## 50. Critères d'acceptation finale

### F-15 — Non-régression

- [ ] Les 11 endpoints restent fonctionnels.
- [ ] Les comportements couverts par les 136 tests historiques sont préservés.
- [ ] Les 38 requêtes Postman historiques réussissent.

### F-16

- [ ] Délivrance d'une ordonnance.
- [ ] Ordre FEFO correct.
- [ ] Délivrance multi-lots.
- [ ] Délivrance multi-médicaments.
- [ ] Lots périmés exclus.
- [ ] Stock insuffisant correctement géré.
- [ ] Transactions atomiques.
- [ ] Concurrence maîtrisée.
- [ ] Idempotence fonctionnelle.
- [ ] Historique des délivrances.
- [ ] Événement DelivranceTerminee.

### F-17

- [ ] Alertes de stock faible.
- [ ] Alertes de péremption à moins de 30 jours.
- [ ] Scheduler fonctionnel.
- [ ] Détection immédiate après une sortie.
- [ ] Absence de doublons.
- [ ] Consultation des alertes.
- [ ] Traitement des alertes.
- [ ] Propositions de commande fournisseur.
- [ ] Publication JMS.

### F-18

- [ ] Historique des entrées.
- [ ] Historique des sorties.
- [ ] Historique des ajustements.
- [ ] Traçabilité par médicament.
- [ ] Traçabilité par lot.
- [ ] Quantités avant et après.
- [ ] Motif des ajustements.
- [ ] Date et référence d'opération.
- [ ] Historique protégé.
- [ ] Pagination et filtres.
- [ ] Atomicité entre stock et mouvement.

### RM-04

- [ ] Franchissement du seuil détecté.
- [ ] Proposition exactement égale à deux fois le seuil.
- [ ] Aucun lot périmé délivré.
- [ ] RM04Test réellement exécuté.
- [ ] Événement JMS réellement testé.

### Validation technique

- [ ] PostgreSQL réel testé.
- [ ] Concurrence réelle testée.
- [ ] Artemis réel testé.
- [ ] Rollback testé.
- [ ] Swagger fonctionnel.
- [ ] OpenAPI complet.
- [ ] Collection Postman exécutée.
- [ ] Newman sans échec.
- [ ] Maven clean verify réussi.
- [ ] JAR généré.
- [ ] Documentation complète.
- [ ] Aucun secret exposé.
- [ ] Aucun fichier hors Pharmacy modifié.
- [ ] Aucune opération Git interdite.

Pour chaque critère, fournir :

- VALIDÉ.
- NON VALIDÉ.
- BLOQUÉ.
- NON APPLICABLE avec justification.

Distinguer la validation locale de l'intégration réelle avec les autres modules.

# PARTIE K — Rapport obligatoire à transmettre à ChatGPT

## 51. Rapport final complet

Créer :

`services/pharmacy-service/docs/PHARMACY_FINAL_REPORT.md`

Le rapport doit être autonome et suffisamment détaillé pour permettre à ChatGPT de vérifier le travail et de préparer les prochaines fonctionnalités E3.

### A. Résumé exécutif

- État initial.
- État final.
- F-15.
- F-16.
- F-17.
- F-18.
- RM-04.
- Fonctionnalités terminées.
- Fonctionnalités restantes.
- Blocages.
- Verdict final.

### B. État Git

- Branche actuelle.
- Git status initial.
- Git status final.
- Liste exacte des fichiers créés.
- Liste exacte des fichiers modifiés.
- Liste des fichiers supprimés.
- Confirmation de l'absence de modification hors Pharmacy.
- Confirmation de l'absence de commit, push, pull, fetch, merge et Pull Request.

### C. Architecture finale

- Arborescence réelle.
- Packages.
- Classes.
- Responsabilités.
- Dépendances.
- Versions utilisées.

### D. Modèle de données

Pour chaque entité :

- Champs exacts.
- Types Java.
- Annotations JPA.
- Relations.
- Contraintes SQL.
- Index.
- Stratégie de migration.

### E. Contrats métier

Fournir les signatures publiques exactes :

- MedicamentService.
- LotService.
- DelivranceService.
- Services FEFO.
- Services de mouvements.
- Services d'alertes.
- Services de propositions.
- Services JMS.
- Repositories.
- Interfaces d'intégration.

Inclure les requêtes JPQL importantes.

### F. Algorithme FEFO

- Algorithme réellement implémenté.
- Ordre des lots.
- Gestion des dates.
- Gestion du stock insuffisant.
- Gestion des ordonnances multi-médicaments.
- Transactions.
- Verrouillage.
- Idempotence.
- Rollback.
- Résultats des tests de concurrence.

### G. Alertes et RM-04

- Conditions de déclenchement.
- Métrique de stock utilisée.
- Cycle de vie.
- Gestion des doublons.
- Scheduler.
- Calcul des propositions.
- Résultats exacts de RM04Test.
- Cas limites de péremption.

### H. Mouvements de stock

- Types.
- Règles de création.
- Modifications apportées à F-15.
- Protection de l'historique.
- Stratégie de conservation.
- Transactions.
- Exemples de mouvements réels.

### I. Contrats REST

Tableau exhaustif de tous les endpoints Pharmacy :

- Méthode HTTP.
- URL exacte.
- Paramètres.
- DTO Request.
- DTO Response.
- Statuts de succès.
- Statuts d'erreur.
- Service appelé.
- Rôle attendu.
- Header Location.
- Idempotence si applicable.

Fournir les structures JSON exactes.

### J. Contrats JMS

Pour chaque événement :

- Nom.
- Destination.
- Type de destination.
- Version.
- Producteur.
- Consommateur attendu.
- Payload JSON exact.
- Event ID.
- Correlation ID.
- Configuration.
- Retry.
- Déduplication.
- Garanties réelles de livraison.
- Résultats des tests.

### K. Résultats réels des tests

Pour chaque classe :

- Tests exécutés.
- Tests réussis.
- Échecs.
- Erreurs.
- Tests ignorés.

Distinguer :

- Tests F-15.
- Tests F-16.
- Tests F-17.
- Tests F-18.
- RM04Test.
- Tests MockMvc.
- Tests PostgreSQL.
- Tests de concurrence.
- Tests JMS.
- Tests de rollback.
- Tests d'idempotence.

Fournir :

- Total Surefire.
- Total Failsafe.
- Total général.
- Résultat Maven.
- Résultats de non-régression.
- Emplacement du JAR.

### L. Validation réelle

Fournir :

- Versions Java et Maven.
- Version Spring Boot.
- Version PostgreSQL.
- Version Artemis.
- Version Testcontainers.
- Port HTTP.
- Résultat du démarrage.
- Actuator.
- Swagger.
- OpenAPI.
- Tables et contraintes vérifiées.
- Nombre de requêtes Postman.
- Nombre d'assertions Newman.
- Résultats du scénario complet de démonstration.
- Nettoyage ou isolation des données de test.

### M. Problèmes et décisions techniques

Fournir :

- Problèmes rencontrés.
- Causes.
- Corrections.
- Choix techniques.
- Justifications.
- Écarts par rapport au prompt.
- Écarts par rapport au cahier des charges.
- Limitations.
- Dette technique.
- Risques.
- Vérifications non effectuées.

Ne pas masquer les blocages.

### N. CONFORMITÉ AU PÉRIMÈTRE E3

Section obligatoire.

Fournir :

- Nom et emplacement du PDF consulté.
- Pages et sections exactes.
- Exigences officielles F-16.
- Exigences officielles F-17.
- Exigences officielles F-18.
- Exigences officielles RM-04.
- Correspondance entre exigences et fichiers implémentés.
- Correspondance entre exigences et tests.
- Justification de l'appartenance à E3.
- Modules modifiés.
- Fonctionnalités hors périmètre non implémentées.
- Dépendances E1, E2 et E4.
- Contrats nécessitant une validation de l'équipe.

Terminer par un verdict justifié :

- CONFORME AU PÉRIMÈTRE E3.
- PARTIELLEMENT CONFORME.
- NON CONFORME.
- NON VÉRIFIABLE.

### O. Checklist finale

Reprendre tous les critères de la section 50.

Fournir le résultat réel et la preuve associée.

### P. INFORMATIONS NÉCESSAIRES À CHATGPT POUR LA SUITE

Préparer les informations utiles aux prochaines fonctionnalités E3 :

- F-19 à F-21 : Laboratory.
- F-22 à F-24 : Billing.
- F-25 à F-27 : Notification.
- Gateway.
- Service Discovery.
- JMS.
- SOAP.

Fournir notamment :

- Les conventions de packages.
- Les conventions REST.
- Les conventions DTO.
- Le format ApiError.
- Les conventions de pagination.
- Les versions des dépendances.
- La configuration JMS.
- Les destinations existantes.
- Les contrats d'événements.
- Les mécanismes de retry.
- Les mécanismes d'idempotence.
- Les contrats de délivrance.
- Les informations de facturation disponibles.
- Les événements d'alertes.
- Les dépendances avec E1, E2 et E4.
- Les problèmes encore ouverts.
- Les décisions nécessitant une validation.

Ne pas commencer les autres fonctionnalités.

### Q. Procédure de validation manuelle

Fournir les commandes exactes pour :

- Vérifier la branche.
- Configurer Java 21.
- Démarrer PostgreSQL.
- Démarrer Artemis.
- Compiler.
- Exécuter tous les tests.
- Démarrer Pharmacy.
- Ouvrir Swagger.
- Importer Postman.
- Exécuter Newman.
- Démontrer FEFO.
- Démontrer RM-04.
- Consulter les mouvements.
- Vérifier les événements JMS.

Ne pas exécuter d'opération Git de publication.

## 52. Verdict final obligatoire

Fournir un verdict distinct pour chaque fonctionnalité :

- F-15 : VALIDÉ ou RÉGRESSION DÉTECTÉE.
- F-16 : TERMINÉ ET VALIDÉ, VALIDATION INCOMPLÈTE ou BLOQUÉ.
- F-17 : TERMINÉ ET VALIDÉ, VALIDATION INCOMPLÈTE ou BLOQUÉ.
- F-18 : TERMINÉ ET VALIDÉ, VALIDATION INCOMPLÈTE ou BLOQUÉ.
- RM-04 : VALIDÉ, NON VALIDÉ ou BLOQUÉ.

Puis un verdict global :

**PHARMACY F-15 À F-18 ET RM-04 TERMINÉ ET VALIDÉ**

Uniquement si toutes les vérifications obligatoires ont réellement réussi.

Sinon :

**PHARMACY IMPLÉMENTÉ MAIS VALIDATION INCOMPLÈTE**

ou :

**PHARMACY PARTIELLEMENT TERMINÉ**

ou :

**PHARMACY BLOQUÉ**

Une intégration simulée avec E1 ne constitue pas une validation réelle de bout en bout avec E1.

Un BUILD SUCCESS avec des tests obligatoires ignorés ne constitue pas une validation complète.

Ne jamais inventer de résultats.

## 53. Instruction finale

Commence maintenant par :

1. Consulter le cahier des charges.
2. Vérifier le périmètre E3.
3. Lire F15_FINAL_REPORT.md.
4. Vérifier l'état réel du dépôt.
5. Exécuter la validation initiale.
6. Concevoir le modèle commun.
7. Implémenter F-18, F-16, F-17 et RM-04 dans un ordre technique cohérent.
8. Finaliser JMS.
9. Exécuter tous les tests.
10. Valider PostgreSQL et Artemis.
11. Finaliser Swagger et Postman.
12. Exécuter Maven clean verify.
13. Rédiger la documentation.
14. Produire le rapport complet pour ChatGPT.

Tu as mon autorisation pour créer, modifier, compiler et tester les fichiers strictement nécessaires dans pharmacy-service.

Ne t'arrête pas entre les fonctionnalités pour demander une autorisation intermédiaire.

Si un blocage peut être résolu sans dépasser le périmètre autorisé, résous-le.

Si une intervention d'un autre étudiant est indispensable, documente le contrat et le blocage.

Aucun commit.

Aucun push.

Aucun pull.

Aucun fetch.

Aucun merge.

Aucun rebase.

Aucun changement de branche.

Aucune Pull Request.

Ne commence pas Laboratory, Billing ou Notification.

Arrête-toi après la finalisation complète de Pharmacy et la transmission du rapport final à ChatGPT.

Le résultat doit être professionnel, maintenable, testé, documenté et suffisamment clair pour que je puisse expliquer personnellement chaque partie pendant la soutenance.
