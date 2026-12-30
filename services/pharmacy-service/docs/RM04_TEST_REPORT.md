# Rapport de préparation des tests RM-04

État Git final relevé pendant cette mission et comptage statique des annotations

```text
services/pharmacy-service/src/test/java/ma/upf/medicare/pharmacy/service\RM04Test.java:13
services/pharmacy-service/src/test/java/ma/upf/medicare/pharmacy/service\LotServiceTest.java:17
services/pharmacy-service/src/test/java/ma/upf/medicare/pharmacy/service\MedicamentServiceTest.java:15
 M services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/PharmacyServiceApplication.java
 M services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/repository/LotRepository.java
 M services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/repository/MedicamentRepository.java
 M services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/service/LotService.java
 M services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/service/MedicamentService.java
 M services/pharmacy-service/src/main/resources/application.yaml
 M services/pharmacy-service/src/test/java/ma/upf/medicare/pharmacy/service/LotServiceTest.java
 M services/pharmacy-service/src/test/java/ma/upf/medicare/pharmacy/service/MedicamentServiceTest.java
?? docs/Projet_01_MediCare360.txt
?? services/pharmacy-service/docs/F16_F17_F18_PROGRESS.md
?? services/pharmacy-service/docs/PHARMACY_MISSION.md
?? services/pharmacy-service/docs/RM04_TEST_REPORT.md
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/entity/AlerteStock.java
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/entity/AllocationLot.java
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/entity/Delivrance.java
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/entity/LigneDelivrance.java
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/entity/MouvementStock.java
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/entity/OutboxEvent.java
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/entity/PropositionCommandeFournisseur.java
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/enums/
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/integration/
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/repository/AlerteStockRepository.java
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/repository/DelivranceRepository.java
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/repository/MouvementStockRepository.java
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/repository/OutboxEventRepository.java
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/repository/PropositionCommandeRepository.java
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/scheduler/
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/service/AlerteService.java
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/service/DelivranceService.java
?? services/pharmacy-service/src/main/java/ma/upf/medicare/pharmacy/service/StockMovementService.java
?? services/pharmacy-service/src/test/java/ma/upf/medicare/pharmacy/service/RM04Test.java
```

## Résultat de cette mission

IMPLÉMENTÉ MAIS NON VALIDÉ. Treize tests JUnit 5 sont écrits dans `src/test/java/ma/upf/medicare/pharmacy/service/RM04Test.java`, package `ma.upf.medicare.pharmacy.service`. Aucun compilateur, Maven, Docker, Python ou test n’a été exécuté. Aucun résultat de réussite n’est revendiqué.

La branche contrôlée est `feature/F-15-catalogue`. Les modifications de cette mission sont exclusivement les deux fichiers de tests F-15 ci-dessous, le nouveau test RM-04, ce rapport et le journal. Les nombreux autres fichiers modifiés/non suivis étaient déjà présents avant cette mission, ainsi que le TXT du cahier des charges hors module. Aucune opération Git de publication, aucune suppression de fichier et aucune modification de code métier pendant cette mission.

## Inventaire exact

Créés pendant cette mission
- `src/test/java/ma/upf/medicare/pharmacy/service/RM04Test.java`
- `docs/RM04_TEST_REPORT.md`

Modifiés pendant cette mission
- `src/test/java/ma/upf/medicare/pharmacy/service/LotServiceTest.java`
- `src/test/java/ma/upf/medicare/pharmacy/service/MedicamentServiceTest.java`
- `docs/F16_F17_F18_PROGRESS.md`

## Scénarios et signatures exactes

Toutes les méthodes suivantes sont package-private, annotées `@Test`, sans argument. Les types de retour sont `void`.

| Méthode | Actions et assertions |
|---|---|
| franchissement65Vers15Propose40() | Délivrance réelle de 50 sur 65. Quantité finale 15, mouvement SORTIE 65→15, alerte ACTIVE STOCK_FAIBLE, proposition 40 associée au médicament. |
| stockEgalAuSeuilSansProposition() | Délivrance 45 sur 65. Disponible 20. Aucune proposition ni Outbox. |
| nouvelleSortieSousSeuilSansDoublon() | Après le premier épisode, sortie interne 5 puis évaluation 15→10. Une seule proposition et un événement, quantité finale 10. |
| reapprovisionnementResoutAlerteSansProposition() | Alerte générale sur 15, entrée réelle 40. Stock 55, ancienne alerte RESOLUE, aucune proposition. |
| nouveauFranchissementCreeNouvelEpisode() | Première délivrance, entrée 40, seconde sortie 40. Ancienne alerte résolue, deux propositions associées à des épisodes distincts, stock 15. |
| lotsPerimesEtExpirantAujourdHuiRefuses() | Sorties sur J−1 et J+0 refusées avec BusinessException mentionnant la péremption. Stocks inchangés, aucun mouvement ni proposition. |
| seuilNulSansProposition() | Délivrance jusqu’à zéro, seuil zéro. Aucun achat proposé. |
| delivranceInsuffisanteSansSortieNiProposition() | Demande 11 pour 10. Exception, quantité inchangée, aucune sauvegarde délivrance/mouvement/alerte RM-04/proposition/Outbox. |
| plusieursAllocationsUneSeuleProposition() | Lots J+10 de 20 et J+40 de 45, demande 50. Lots finaux 0 et 15, deux allocations, deux mouvements, une proposition de 40. |
| outboxPayloadMetierSansDoublonPourEpisode() throws Exception | Épisode puis nouvelle évaluation sous seuil. Un événement EN_ATTENTE, UUID valide, type StockFaibleDetecte, destination stock.alerts, corrélation ORD. JSON analysé avec Jackson et valeurs médicament 1, stock 15, seuil 20, proposition 40. |
| ajustementSousSeuilAlerteGeneraleSansProposition() | Ajustement réel 55→10. Alerte générale STOCK_FAIBLE et aucune proposition. |
| schedulerStockFaibleSansProposition() | Scheduler réel, page contenant le médicament 1 sans lots. Alerte stock zéro, aucun mouvement ni proposition. |
| repetitionMemeFranchissementNeDupliquePasEpisode() | Répétition exacte de 65→15 avec la même référence. Exige un seul épisode, une proposition et un Outbox. La lecture du service indique que ce contrat est actuellement violé. |

## Montage de test

Horloge fixe `2026-12-26T12:00:00Z`, UTC. AlerteService, StockMovementService, DelivranceService et AlerteScheduler sont de vraies instances. Seuls les repositories et le fournisseur E1 sont simulés par Mockito. Les listes en mémoire conservent les lots, épisodes, propositions et événements. La somme disponible est calculée à partir des quantités réellement modifiées par les services.

Les requêtes FEFO simulées reproduisent le filtre date strictement après aujourd’hui et l’ordre expiration/ID. Cette simulation ne valide pas la requête JPQL. Les refus de lots périmés sont également exercés directement dans StockMovementService.

Les scénarios avec sortie positionnent explicitement le marqueur de transaction Spring, nettoyé après chaque test. Cela permet de traverser la garde du service dans un test unitaire. Aucun proxy transactionnel, commit, rollback ou verrou PostgreSQL n’est simulé par ce marqueur.

## Préparation de la non-régression F-15

Les 17 tests LotServiceTest et les 15 tests MedicamentServiceTest sont conservés. Leurs assertions métier existantes n’ont pas été supprimées ou modifiées.

Les constructeurs reçoivent maintenant les mocks des repositories historiques, AlerteService et StockMovementService. Les réponses des mocks suivent les recherches verrouillées réellement utilisées. Pour un lot d’un autre médicament, la recherche combinée retourne vide, conformément au contrat repository. Dans le test de modification, le mock de StockMovementService applique la quantité finale demandée au lot pour représenter la délégation de LotService.

Les tests de lecture s’alignent sur les signatures actuelles, mais cela ne valide pas l’utilisation d’un verrou en transaction readOnly. Cette anomalie est consignée ci-dessous. Les autres classes F-15 ne construisent pas directement ces services selon la recherche statique effectuée.

## Défauts identifiés sans correction du métier

- AlerteService.detecterFranchissementSeuil crée systématiquement une nouvelle alerte lors d’un franchissement admissible, sans rechercher un épisode déjà ouvert. Le treizième test matérialise ce défaut. Il n’a pas été exécuté et son échec attendu résulte de la lecture du code.
- LotService crée le lot avec sa quantité initiale, puis enregistrerStockInitial appelle enregistrerEntree et ajoute encore la même quantité. Le parcours réel peut doubler le stock initial. Le test unitaire isolé de LotService utilise un service de mouvements simulé et ne couvre pas cette intégration.
- obtenirLot et obtenirMedicament utilisent des verrous pessimistes dans des transactions déclarées readOnly. À vérifier et corriger avant PostgreSQL.
- modifierMedicament charge actuellement via findById, sans verrou préalable, contrairement à une précédente déclaration du journal.
- MouvementStockRepository.findByDelivranceId vise un attribut absent de MouvementStock, qui ne contient que referenceDelivrance (String). La création du contexte Spring Data risque d’échouer.
- Delivrance ne possède qu’une unicité composée ordonnance/clé. Deux clés pour la même ordonnance ou une même clé sur deux ordonnances ne sont pas empêchées par des unicités individuelles. Les vérifications préalables ne suffisent pas en concurrence.
- OrdonnanceProvider n’a pas d’implémentation bean. Le démarrage Spring complet reste à traiter. Les statuts VALIDEE/VALIDÉE/DELIVRABLE/APPROUVEE/APPROUVÉE sont provisoires.
- Les horodatages internes de certaines entités utilisent Instant.now(), indépendamment du Clock des services. Les tests figent les dates métier de péremption, sans revendiquer des horodatages d’événement déterministes.
- reevaluationAlertesLot ne crée pas d’événement Outbox. Les présents tests vérifient uniquement l’Outbox de stock faible RM-04.
- git diff --check signale une ligne vide finale préexistante dans MedicamentService.java. Ce fichier métier n’a pas été modifié dans cette mission.

## Contrats utiles pour les prochains DTO et controllers

Signatures des services utilisés par ces tests
```java
Optional<AlerteStock> detecterFranchissementSeuil(Long medicamentId, long stockAvant, long stockApres, String reference);
void reevaluerStock(Long medicamentId);
void reevaluerAlertesLot(Long lotId);
void traiterMedicamentPourScheduler(Long medicamentId);
AlerteStock prendreEnCompte(Long id);
AlerteStock resoudre(Long id);
Page<AlerteStock> lister(Pageable pageable);
AlerteStock consulter(Long id);
Delivrance delivrerOrdonnance(String referenceOrdonnance, String cleIdempotence);
Delivrance consulter(Long id);
Delivrance rechercherParOrdonnance(String reference);
Page<Delivrance> lister(Pageable pageable);
long calculerStockDisponible(Long medicamentId);
MouvementStock enregistrerEntree(Long medicamentId, Long lotId, int quantite, String motif, String referenceOperation);
MouvementStock enregistrerAjustement(Long medicamentId, Long lotId, int quantiteFinale, String motif, String referenceOperation);
MouvementStock enregistrerSortieInterne(Long medicamentId, Long lotId, int quantite, String referenceOperation, Delivrance delivrance);
MouvementStock consulterMouvement(Long id);
Page<MouvementStock> rechercherMouvements(Long medicamentId, Long lotId, TypeMouvement type, Instant debut, Instant fin, String referenceOperation, Pageable pageable);
Optional<OrdonnanceProvider.Ordonnance> trouverParReference(String reference);
```

Les méthodes renvoient actuellement des entités. Les futurs controllers devront passer par des DTO et traiter le chargement LAZY. Aucun endpoint, mapper, contrat E1 définitif ou code JMS n’est ajouté ici.

## Validation à réaliser ultérieurement

Compilation de toutes les classes, lancement des tests unitaires, validation JPQL et schéma réel, transactions et rollback atomique stock/mouvements/alertes/Outbox, concurrence FEFO, déduplication multi-instance, unicités d’idempotence, protections de suppression et non-régression HTTP F-15. Les captures Mockito attestent les appels attendus dans le test, jamais leur persistance en base.

## Conformité

CONFORME AU PÉRIMÈTRE E3 pour les modifications de tests et documentation. Source officielle consultée via son extraction TXT et les preuves du journal. Page 5 §5.4 couvre Pharmacy F-15 à F-18. Page 6 §6 exige explicitement un test nommé RMxxTest par règle, ce qui corrige l’ancienne note du journal attribuant cette convention uniquement à la mission. Page 7 contient RM-04. Page 9 fixe les outils et exigences techniques des tests. Page 13 attribue Pharmacy et RM-04 à E3. Aucun travail E1, E2 ou E4 effectué.


## Correction ciblée du repository de mouvements

Ancienne signature invalide : `Page<MouvementStock> findByDelivranceId(Long delivranceId, Pageable pageable)`. `MouvementStock` n'a pas de relation `delivrance` ni de propriété `delivranceId`.

Nouvelle signature : `Page<MouvementStock> findByReferenceDelivrance(String referenceDelivrance, Pageable pageable)`. La propriété correspond à `MouvementStock.referenceDelivrance` de type String et à la colonne `reference_delivrance`.

Recherche statique dans le module : aucun appel Java, service ou mock de l'ancienne méthode. DelivranceService transmet `d.getReferenceOrdonnance()` à `StockMovementService.enregistrerSortieInterne`, qui enregistre cette même référence d'ordonnance dans MouvementStock.referenceDelivrance. Le contrat repository filtre donc par référence d'ordonnance, pas par identifiant numérique de délivrance.

Compilation et tests non exécutés conformément à la demande. La validité de dérivation Spring Data reste à confirmer lors du prochain build.
