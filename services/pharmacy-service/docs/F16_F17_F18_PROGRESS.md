
## Vérification documentaire terminée

Source consultée : `docs/Projet_01_MediCare360.txt`, extraction textuelle du PDF officiel de 15 pages.

- Page 5, §5.4, lignes d’extraction 269–275 : Pharmacy est `pharmacy-service`. F-16 délivrance FEFO (lot expirant le premier délivré en premier). F-17 alertes seuil minimal et péremption à moins de 30 jours (RM-04). F-18 historique entrées, sorties, ajustements.
- Page 7, tableau RM, lignes 370–375 : RM-04 dit qu’une sortie faisant passer un médicament sous son seuil minimal déclenche une alerte et une proposition de commande fournisseur égale à deux fois le seuil. La suite précise qu’un lot périmé ne peut jamais être délivré. Technologie attendue : microservice pharmacie, JMS ou RabbitMQ.
- Page 9, tableau technique, lignes 492–495 : au moins une queue et un topic, messages persistants et DLQ. Lignes 516–518 : JUnit 5/Mockito, Testcontainers ou Arquillian pour l’intégration, un test par règle métier.
- Page 13, lignes 708–710 : E3 est responsable des microservices et de l’intégration, incluant Pharmacy, F-15 à F-27 et RM-03 à RM-05.
- Verdict : CONFORME AU PÉRIMÈTRE E3. F-16, F-17, F-18 et RM-04 sont attribuées explicitement à E3. Aucune responsabilité E1, E2 ou E4 ne sera implémentée.

Précision : la phrase sur le lot périmé est le dernier paragraphe RM-04 (page 7, ligne 375). Le nom `RM04Test` est une exigence de la mission fournie, tandis que le PDF demande un test par règle métier (page 9, lignes 516–518).

## Couche repository JPA — phase réalisée

Date : 26 décembre 2026. Branche : `feature/F-15-catalogue`.

### Fichiers créés pendant cette phase

- `src/main/java/ma/upf/medicare/pharmacy/repository/DelivranceRepository.java`
- `src/main/java/ma/upf/medicare/pharmacy/repository/MouvementStockRepository.java`
- `src/main/java/ma/upf/medicare/pharmacy/repository/AlerteStockRepository.java`
- `src/main/java/ma/upf/medicare/pharmacy/repository/PropositionCommandeRepository.java`
- `src/main/java/ma/upf/medicare/pharmacy/repository/OutboxEventRepository.java`

### Fichiers modifiés

- `src/main/java/ma/upf/medicare/pharmacy/repository/MedicamentRepository.java` — ajout `findByIdForUpdate(Long)` en verrou pessimiste.
- `src/main/java/ma/upf/medicare/pharmacy/repository/LotRepository.java` — ajout recherche FEFO verrouillée, calcul stock délivrable, recherche péremption, verrouillage par lot/médicament. Les méthodes F-15 sont conservées.

### Contrats principaux ajoutés

- `MedicamentRepository.findByIdForUpdate(Long)` : verrou pessimiste médicament. Les services doivent acquérir les verrous médicament par ID croissant, puis les lots par ID.
- `LotRepository.findLotsDisponiblesForUpdate(Long, LocalDate)` : quantité positive, expiration strictement postérieure à la date de référence, ordre expiration/ID ascendant.
- `LotRepository.calculerStockDisponible(Long, LocalDate)` : somme des lots admissibles, COALESCE à zéro.
- `LotRepository.findLotsProchesPeremption(LocalDate, LocalDate)` : bornes explicites fournies par le service. Le service doit fixer une fenêtre strictement inférieure à 30 jours.
- `DelivranceRepository` : recherche référence ordonnance/idempotence, existence, pages par date/patient, récupération des lignes sans fetch multiple de collections.
- `MouvementStockRepository` : pages par médicament/lot/délivrance/type/période, opération, filtres multicritères ordonnés date et ID décroissants, existences pour protéger suppression.
- `AlerteStockRepository` : recherche et déduplication par statut, avec variante pessimiste. La sérialisation reste nécessaire, et le schéma actuel n’a pas d’unicité conditionnelle pour alertes actives.
- `PropositionCommandeRepository` : recherche par médicament/alerte/statut et existence par alerte. L’entité possède une unicité sur `alerte_id`.
- `OutboxEventRepository` : sélection paginée, triée et verrouillée par statuts. Aucun publisher n’est implémenté à cette étape. Le verrouillage doit être utilisé dans une transaction courte; SKIP LOCKED PostgreSQL reste à considérer si plusieurs publishers sont ajoutés.

### Vérification et limites

Vérification statique uniquement par lecture des sources. Conformité des noms de propriétés alignée avec les champs observés. Maven, compilation, tests, PostgreSQL et requêtes JPQL ne sont pas exécutés, conformément à la mission repository. Les méthodes dérivées et JPQL doivent être confirmées au prochain build. Pas de repository séparé pour LigneDelivrance/AllocationLot : l’accès est prévu via l’agrégat Delivrance et ses collections.

### Prochaine phase

Faire compiler ces repositories, corriger toute validation Spring Data, puis démarrer le service transactionnel F-18. Ne pas considérer les requêtes validées à l’exécution tant que le build n’a pas réussi.

## F-18 — StockMovementService (codage réalisé)

Créé `src/main/java/ma/upf/medicare/pharmacy/service/StockMovementService.java`.

Signatures publiques :
- `StockMovementService(MedicamentRepository, LotRepository, MouvementStockRepository)`
- `MouvementStock enregistrerEntree(Long medicamentId, Long lotId, int quantite, String motif, String referenceOperation)`
- `MouvementStock enregistrerAjustement(Long medicamentId, Long lotId, int quantiteFinale, String motif, String referenceOperation)`
- `MouvementStock enregistrerSortieInterne(Long medicamentId, Long lotId, int quantite, String referenceOperation, Delivrance delivrance)`
- `MouvementStock enregistrerStockInitial(Long medicamentId, Long lotId, int quantite, String referenceOperation)`
- `MouvementStock consulterMouvement(Long id)`
- `Page<MouvementStock> rechercherMouvements(Long medicamentId, Long lotId, TypeMouvement type, Instant debut, Instant fin, String referenceOperation, Pageable pageable)`

Les opérations sont transactionnelles. Ordre de verrouillage médicament puis lot via les méthodes pessimistes des repositories. L’entrée vérifie l’addition avec `Math.addExact`. L’ajustement reçoit la quantité finale, exige un motif et ne produit aucun mouvement si elle est inchangée. La sortie vérifie disponibilité et expiration stricte après aujourd’hui (date d’expiration aujourd’hui considérée non délivrable). Aucun mouvement n’est supprimé ou modifié par ce service.

`LotService` est adapté pour verrouiller le médicament avant création, journaliser le stock initial positif et tracer les changements de quantité F-15 par ajustement. Les appels F-15 sans motif utilisent une origine technique explicite. Le mapping existant reste utilisé pour métadonnées et DTO.

### Limites à traiter

- La méthode de sortie est publique Java, bien qu’elle soit nommée `Interne`; pas de controller l’expose. À resserrer via un contrat package/service approprié lors de l’intégration F-16.
- Le mouvement d’entrée du lot est enregistré après `save` dans la même transaction Spring, donc l’atomicité dépend du proxy transactionnel du service appelé.
- L’ajustement à quantité identique retourne `null`; une API ultérieure devra traiter explicitement l’absence de mouvement.
- Le test de concurrence, rollback, compilation et tests unitaires n’ont pas été exécutés selon cette mission.
- Suppression/archivage protégeant les mouvements doit être complété dans une phase dédiée.

Fichiers modifiés : `service/LotService.java`, ce journal. Fichier créé : `service/StockMovementService.java`. Prochaine tâche : tests dédiés et contrôles F-15 suppression/intégrité historique avant poursuite F-16.

## F-16 — service FEFO implémenté, validation non exécutée

Créés/modifiés : `service/DelivranceService.java`, `entity/LigneDelivrance.java` (méthode `ajouterAllocation`).

`DelivranceService` constructeur public : `DelivranceService(OrdonnanceProvider, DelivranceRepository, MedicamentRepository, LotRepository, StockMovementService)`. Méthodes publiques : `Delivrance delivrerOrdonnance(String referenceOrdonnance, String cleIdempotence)`, `Delivrance consulter(Long id)`, `Delivrance rechercherParOrdonnance(String reference)`, `Page<Delivrance> lister(Pageable pageable)`, `long calculerStockDisponible(Long medicamentId)`. Horloge UTC injectable par constructeur package-private.

La délivrance récupère l’ordonnance avant tout verrou de stock, exige un statut VALIDEE/VALIDÉE/DELIVRABLE/APPROUVEE/APPROUVÉE, agrège les demandes dans un TreeMap par médicament (ordre ID croissant), verrouille chaque médicament puis recherche les lots verrouillés par FEFO avec date expiration strictement postérieure à aujourd’hui. Le stock de toutes les lignes est vérifié avant le premier prélèvement. Chaque allocation appelle `StockMovementService.enregistrerSortieInterne`; les lignes, allocations, lots et mouvements restent dans la transaction. Le prix catalogue est copié en BigDecimal sur les lignes.

Idempotence : une clé existante pour la même ordonnance retourne la délivrance chargée avec lignes; clé réutilisée pour autre ordonnance et ordonnance déjà délivrée déclenchent BusinessException. Une contrainte concurrente lors de `saveAndFlush` est convertie en conflit métier. Le point d’extension F-17/RM-04 est après chaque sortie dans la transaction de délivrance, avec stock avant/après à calculer autour du mouvement; aucun service d’alerte n’est encore appelé.

Limites : le provider E1 est une interface sans implémentation, donc aucune ordonnance n’est délivrable tant qu’un adaptateur n’est pas fourni. La structure Delivrance ne possède pas de montant total ni statut métier; prix par ligne conservé seulement. La comparaison de clé identique ne peut comparer le contenu original complet, uniquement ordonnance. Les appels de sortie acquièrent à nouveau le verrou du médicament déjà détenu. La politique exacte des statuts E1 reste à valider avec E1. Compilation et tests non exécutés selon la mission.

## F-17 / RM-04 — implementation partielle (non exécutée)

Créé `service/AlerteService.java` avec constructeur public et méthodes `detecterFranchissementSeuil(Long,long,long,String)`, `reevaluerStock(Long)`, `detecterAlertesPeremption()`, `prendreEnCompte(Long)`, `resoudre(Long)`, `lister(Pageable)`, `consulter(Long)`. RM-04 détecte la transition stock avant >= seuil vers après < seuil, crée une proposition `2 * seuil`, puis un Outbox `StockFaibleDetecte` dans la transaction. Le seuil zéro est ignoré. Une alerte ouverte empêche une autre proposition pendant le même épisode; retour au seuil résout l’alerte.

La détection temporelle crée `PEREMPTION_PROCHE` pour expiration dans [demain, J+29], et `LOT_PERIME` pour expiration <= aujourd’hui et quantité positive. Elle résout l’alerte proche lors du passage en périmé. Créé `scheduler/AlerteScheduler.java`, délai configurable `pharmacy.alertes.fixed-delay` (défaut 3 600 000 ms), activation locale par `@EnableScheduling` dans l’application Pharmacy.

Modifié `DelivranceService` : dépend désormais de `AlerteService`, capture le stock délivrable avant, exécute les sorties, puis détecte le franchissement par médicament avant la fin de la transaction. Outbox reste en base, aucun envoi JMS effectué.

Limites : `detecterAlertesPeremption()` balaie actuellement globalement et conserve un verrou transactionnel potentiellement long; à découper en lots. Les alertes n’ont pas de contrainte unique conditionnelle empêchant un doublon concurrent entre instances; le verrou de médicament sérialise le flux normal, mais doit être testé. Le scheduler ne réévalue pas encore les alertes de stock faible de tous les médicaments. `reevaluerStock` ne crée pas de proposition RM-04 hors franchissement par sortie. Aucun controller/DTO, publisher JMS ni test ajouté/exécuté. Les protections de suppression F-18 restent non implémentées. Compilation et tests non exécutés conformément à la mission.

Fichiers créés : `service/AlerteService.java`, `scheduler/AlerteScheduler.java`. Fichiers modifiés : `service/DelivranceService.java`, `PharmacyServiceApplication.java`, ce journal. Prochaine étape : tests RM04Test, réévaluation après entrées/modifications seuil/expiration, protections suppressions et découpage scheduler.

## Corrections F-18 — suppression protégée des lots

État : TERMINÉE (code écrit, non compilé). `LotService.supprimerLot(Long medicamentId, Long lotId)` acquiert le verrou médicament puis le verrou lot, et refuse la suppression si quantité positive ou existence de mouvement, allocation ou alerte historique. Méthodes utilisées : `MouvementStockRepository.existsByLotId(Long)`, `DelivranceRepository.existsAllocationForLot(Long)`, `AlerteStockRepository.existsByLotId(Long)`. Une suppression d'un lot à zéro sans historique reste possible. Les clés étrangères restent protection complémentaire. Aucune donnée historique n'est supprimée.

## Reprise des tâches de finalisation F-17 / F-18

- Protection de suppression des médicaments : code ajouté dans `MedicamentService.supprimerMedicament(Long)`. Verrou `findByIdForUpdate`, refus si lot, mouvement, ligne de délivrance, alerte ou proposition existe. Les suppressions sans références restent permises. Méthodes repository utilisées : `LotRepository.existsByMedicamentId`, `MouvementStockRepository.existsByMedicamentId`, `DelivranceRepository.existsLigneForMedicament`, `AlerteStockRepository.existsByMedicamentId`, `PropositionCommandeRepository.existsByMedicamentId`.
- Modification du seuil : `modifierMedicament` conserve le verrou et appelle `AlerteService.reevaluerStock(id)` si le seuil change. Cela ne crée pas de proposition RM-04.
- Mission encore partielle : réévaluation depuis StockMovementService/LotService pas branchée; scheduler non paginé; RM04Test non créé; aucun test ni build exécuté selon consigne.
- Attention à valider le constructeur élargi de MedicamentService et LotService, car les tests existants peuvent instancier leurs signatures antérieures.

## Raccordement LotService aux alertes — phase réalisée

- Constructeur `LotService(LotRepository, MedicamentRepository, LotMapper, StockMovementService, MouvementStockRepository, AlerteStockRepository, DelivranceRepository, AlerteService)`.
- `ajouterLot(Long, LotRequest)` : lot positif passe par le mouvement d'ouverture; StockMovementService réévalue stock et échéance. Lot initial nul appelle directement `reevaluerStock(Long)` et `reevaluerAlertesLot(Long)`, sans mouvement artificiel.
- `modifierLot(Long, Long, LotRequest)` : verrou médicament puis lot. Les métadonnées (dont expiration) sont appliquées avant une éventuelle correction de quantité. Si la quantité change, l’unique appel StockMovementService effectue mouvement puis réévaluation sur l’état final du lot. Si seule l’expiration change, LotService réévalue stock disponible et alertes du lot directement.
- `supprimerLot(Long, Long)` : conserve les protections historiques. Après suppression autorisée, appelle seulement `reevaluerStock(medicamentId)` et n’utilise plus l’identifiant du lot supprimé.
- Aucun chemin simple n’appelle RM-04 ni ne crée de proposition fournisseur; seul DelivranceService appelle `detecterFranchissementSeuil`.
- Transactions conservées, sans REQUIRES_NEW. Appels inter-services suivent les proxies Spring, sans dépendance circulaire (AlerteService ne dépend pas de LotService ni StockMovementService).

Fichiers modifiés pour ce raccordement : `service/LotService.java` et ce journal. Tests/build non exécutés conformément à la demande. Les tests existants peuvent nécessiter adaptation de leurs constructeurs directs, à vérifier lors d'une mission autorisant les tests. Conformité : E3 confirmé par pages 5 §5.4, 7 RM-04, 9 exigences techniques et 13 attribution Pharmacy à E3.

## Scheduler alertes par curseur — code réalisé, non validé

`MedicamentRepository.findIdsAfter(Long afterId, Pageable pageable)` retourne les IDs strictement croissants après le curseur, sans charger les entités/catalogue complet.

`AlerteService.traiterMedicamentPourScheduler(Long medicamentId)` est transactionnelle et traite un médicament : verrou médicament, alerte stock, puis alertes de ses lots. Le scheduler appelle ce bean séparé pour chaque ID, donc une transaction courte par médicament, sans auto-invocation transactionnelle. Une exception est journalisée avec l’ID et le traitement continue.

`AlerteScheduler(AlerteService, MedicamentRepository, int batchSize)` utilise une pagination à curseur stable avec `PageRequest.of(0,batchSize)`. Configuration dans `application.yaml` : `pharmacy.alertes.scheduler.enabled` (défaut true), `fixed-delay` (300000 ms), `initial-delay` (30000 ms), `batch-size` (100). Variables facultatives correspondantes `PHARMACY_ALERT_SCHEDULER_ENABLED`, `PHARMACY_ALERT_SCHEDULER_DELAY`, `PHARMACY_ALERT_SCHEDULER_INITIAL_DELAY`, `PHARMACY_ALERT_SCHEDULER_BATCH_SIZE`.

Les médicaments sans lot sont traités pour leur seuil. RM-04 n’est pas déclenché par le scheduler. Déduplication applicative repose sur verrou médicament puis verrou d’alerte; pas de contrainte SQL partielle unique pour alertes non résolues, donc la garantie multi-instance dépend de la transaction PostgreSQL/verrou et reste à valider par tests concurrents.

Fichiers créés : aucun. Fichiers modifiés : `repository/MedicamentRepository.java`, `service/AlerteService.java`, `scheduler/AlerteScheduler.java`, `src/main/resources/application.yaml`, ce journal. Tests/compilation non exécutés conformément à la mission. Contrat à tester ensuite : pagination curseur sans répétition, échec isolé d’un ID, plusieurs instances, fenêtres J+31/J+30/J+29/J+1/J+0 et lot quantité zéro.

## Mission RM04Test et préparation de la non-régression

TERMINÉE pour l’écriture demandée, IMPLÉMENTÉ MAIS NON VALIDÉ pour l’exécution.

Treize tests JUnit sont créés dans src/test/java/ma/upf/medicare/pharmacy/service/RM04Test.java. Ils couvrent les douze scénarios demandés et une répétition exacte de franchissement révélant un défaut de déduplication à corriger ultérieurement. Les services AlerteService, StockMovementService, DelivranceService et AlerteScheduler sont réels, avec Clock fixe et repositories Mockito.

LotServiceTest et MedicamentServiceTest sont adaptés aux nouveaux constructeurs et signatures repository, sans suppression de test ni affaiblissement des assertions historiques. Aucun fichier métier modifié. Aucun test désactivé.

Le rapport détaillé docs/RM04_TEST_REPORT.md contient l’inventaire, les 13 signatures, les scénarios/assertions, les adaptations F-15, les limites Mockito et les contrats pour les prochains DTO/controllers.

Défauts constatés par lecture, sans exécution et sans correction métier dans cette mission
- Franchissement admissible répété créant des épisodes et Outbox dupliqués.
- Risque de double addition du stock initial.
- Verrous pessimistes en lecture readOnly.
- Recherche repository de mouvement par delivrance inexistante dans l’entité.
- Unicités ordonnance/idempotence insuffisantes en concurrence.
- OrdonnanceProvider sans bean d’implémentation.
- Contrat de statuts E1 provisoire.

Correction documentaire de la note initiale du journal
La page 6 §6 de l’extraction officielle demande explicitement un test nommé RMxxTest pour chaque règle métier. La convention RM04Test provient donc aussi du cahier des charges. Conformité E3 confirmée par pages 5 §5.4, 6 §6, 7 RM-04, 9 et 13.

Compilation et tests NON EXÉCUTÉS conformément à la mission. Aucun résultat Surefire/Failsafe nouveau. Aucun commit, push ou changement de branche. La prochaine phase doit corriger les défauts identifiés puis compiler et tester quand cela sera autorisé.

## Correction repository ciblée — mouvements par délivrance

Corrigé `repository/MouvementStockRepository.java` : suppression de `findByDelivranceId(Long, Pageable)` et remplacement par `findByReferenceDelivrance(String, Pageable)`, alignée avec le champ String réellement persisté sur MouvementStock. Recherche rg dans Pharmacy : aucun appel Java ou mock à adapter. DelivranceService transmet la référence d'ordonnance, que StockMovementService stocke dans `referenceDelivrance`.

E3 : conforme, cahier des charges officiel pages 5 §5.4 (F-18), 9 (REST/tests) et 13 (Pharmacy attribué à E3). Aucun fichier hors Pharmacy modifié. Tests et compilation non exécutés selon instruction.
