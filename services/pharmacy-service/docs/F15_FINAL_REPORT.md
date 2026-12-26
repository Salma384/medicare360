# Rapport final — F-15 Catalogue des médicaments et des lots

Date de validation : 26 décembre 2026. Branche contrôlée : `feature/F-15-catalogue`.

## A. Résumé exécutif

Cette validation porte uniquement sur le catalogue et les lots F-15 de `services/pharmacy-service` (E3). Les fonctionnalités étaient déjà implémentées au début de cette reprise.

Le 26 décembre 2026, `mvnw clean verify` a produit `BUILD SUCCESS`. Les 136 tests ont réussi (130 Surefire et 6 Failsafe), dont les 87 historiques et les 7 précédemment ignorés. Aucun échec, aucune erreur, aucun test ignoré. Newman 6.2.3 a exécuté les 38 requêtes et les 38 assertions sans échec sur le JAR local connecté à PostgreSQL 16.16.

**F-15 TERMINÉ ET VALIDÉ.**

## B. État Git

- Branche initiale et finale : `feature/F-15-catalogue`.
- Avant la reprise, `git status --short` ne renvoyait aucune ligne.
- Après validation, `git status --short` depuis la racine donne exactement les quatre modifications suivantes, hors index.

```text
 M services/pharmacy-service/README.md
 M services/pharmacy-service/docs/F15_FINAL_REPORT.md
 M services/pharmacy-service/docs/F15_PROGRESS.md
 M services/pharmacy-service/src/test/java/ma/upf/medicare/pharmacy/repository/PharmacyRepositoryIT.java
```

Aucun ajout ni suppression dans les sources. Les sorties locales ignorées sous `target/` incluent le JAR, les rapports Maven et l’environnement Newman exporté dans `f15-run.json`. Les évolutions applicatives décrites plus bas précèdent cette reprise.
- Aucun fichier hors `services/pharmacy-service/` n’a été modifié; le PDF officiel à la racine n’a pas été modifié.
- Aucun `git add`, commit, push, pull, fetch, merge, rebase, reset, clean, stash, switch, checkout ni Pull Request n’a été effectué.

## C. Architecture finale

```text
services/pharmacy-service/
├── .gitattributes
├── .gitignore
├── .mvn/wrapper/maven-wrapper.properties
├── mvnw
├── mvnw.cmd
├── pom.xml
├── README.md
├── docs/
│   ├── F15_PROGRESS.md
│   ├── F15_FINAL_REPORT.md
│   └── postman/
│       ├── MediCare360-Pharmacy-F15.postman_collection.json
│       └── MediCare360-Pharmacy-Local.postman_environment.json
└── src/
    ├── main/
    │   ├── java/ma/upf/medicare/pharmacy/
    │   │   ├── PharmacyServiceApplication.java
    │   │   ├── config/OpenApiConfiguration.java
    │   │   ├── controller/MedicamentController.java
    │   │   ├── controller/LotController.java
    │   │   ├── dto/request/{MedicamentRequest,LotRequest}.java
    │   │   ├── dto/response/{MedicamentResponse,LotResponse,PageResponse}.java
    │   │   ├── entity/{Medicament,Lot}.java
    │   │   ├── exception/{ApiError,BusinessException,DuplicateResourceException,GlobalExceptionHandler,ResourceNotFoundException}.java
    │   │   ├── mapper/{MedicamentMapper,LotMapper}.java
    │   │   ├── repository/{MedicamentRepository,LotRepository}.java
    │   │   └── service/{MedicamentService,LotService}.java
    │   └── resources/application.yaml
    └── test/java/ma/upf/medicare/pharmacy/
        ├── PharmacyServiceApplicationTests.java
        ├── PharmacyRestIntegrationIT.java
        ├── controller/{LotControllerTest,MedicamentControllerTest,OpenApiDocumentationTest}.java
        ├── dto/DtoValidationTest.java
        ├── mapper/MapperTest.java
        ├── repository/PharmacyRepositoryIT.java
        └── service/{LotServiceTest,MedicamentServiceTest}.java
```

`target/` n’est pas inclus dans cette arborescence; il contient les rapports Maven et le JAR ignoré par Git.

## D. Modèle de données

### Entités

- `Medicament`: `Long id` (`@Id`, `IDENTITY`), `String code` (not blank, non-null, unique), `String nom`, `String dosage`, `String forme` (not blank, non-null), `BigDecimal prixUnitaire` (`DECIMAL(10,2)`, not null, >= 0), `Integer seuilAlerte` (not null, >= 0).
- `Lot`: `Long id` (`IDENTITY`), `String numeroLot` (not blank, non-null), `LocalDate dateExpiration` (not null), `Integer quantite` (not null, >= 0), `Medicament medicament` (`ManyToOne`, LAZY, optional=false, FK non-null).
- `lots` déclare `uk_lots_medicament_numero` sur `(medicament_id, numero_lot)`. Pas de cascade de suppression parent→lots. Le prix reste en `BigDecimal`.
- Les annotations de contrainte sont dans `Medicament.java` et `Lot.java`; la validation des requêtes REST est également portée par les records DTO.

### Repositories et requêtes

- `MedicamentRepository extends JpaRepository<Medicament, Long>` : `findByCode(String)`, `existsByCode(String)`, `existsByCodeAndIdNot(String, Long)`, `findByNomContainingIgnoreCase(String, Pageable)`.
- `LotRepository extends JpaRepository<Lot, Long>` : `findByMedicamentId(Long)`, `findByMedicamentIdAndNumeroLot(Long, String)`, `existsByMedicamentIdAndNumeroLot(Long, String)`, `existsByMedicamentIdAndNumeroLotAndIdNot(Long, String, Long)`, `existsByMedicamentId(Long)`, `calculerStockTotal(Long)`, `calculerStocksParMedicaments(List<Long>)`.
- `calculerStockTotal` utilise `COALESCE(SUM(l.quantite), 0)` sans filtre d’expiration. `calculerStocksParMedicaments` fait un `GROUP BY` sur les IDs d’une page, évitant une requête par médicament. Le service ajoute 0 pour les médicaments absents du résultat agrégé.
- Lecture SQL de `pharmacy_db` sur PostgreSQL 16.16 confirmant les deux tables `medicaments` et `lots`, chacune avec PK `id`, toutes les colonnes `NOT NULL`, `UNIQUE(code)`, `UNIQUE(medicament_id, numero_lot)` et la FK `lots.medicament_id → medicaments.id`. Aucun `CHECK` de non-négativité en base. Ces bornes sont contrôlées en Java. Les tests isolés reproduisent les violations SQL `23505` et `23503`.

## E. Contrats métier

Signatures publiques existantes conservées :

```java
MedicamentResponse creerMedicament(MedicamentRequest request)
MedicamentResponse obtenirMedicament(Long id)
MedicamentResponse obtenirMedicamentParCode(String code)
Page<MedicamentResponse> listerMedicaments(String recherche, Pageable pageable)
MedicamentResponse modifierMedicament(Long id, MedicamentRequest request)
void supprimerMedicament(Long id)

LotResponse ajouterLot(Long medicamentId, LotRequest request)
LotResponse obtenirLot(Long medicamentId, Long lotId)
List<LotResponse> listerLots(Long medicamentId)
LotResponse modifierLot(Long medicamentId, Long lotId, LotRequest request)
void supprimerLot(Long medicamentId, Long lotId)
```

Les services utilisent des transactions : créations, modifications et suppressions en transaction d’écriture; lectures `readOnly=true`. Les doublons sont vérifiés dans les services puis protégés par les contraintes SQL en cas de concurrence. Un lot n’est accessible sous un médicament que si sa FK correspond; sinon le service retourne 404. La suppression d’un médicament ayant des lots et celle d’un lot de quantité positive retournent un conflit métier 409. Les dates d’expiration passées sont admises; la quantité zéro est valide.

Les exceptions métier sont `ResourceNotFoundException` (404), `DuplicateResourceException` (409), `BusinessException` (409). `DataIntegrityViolationException` est traduit en conflit générique ou message de doublon connu. Le handler transforme également les erreurs de validation, JSON illisible, conversion de paramètres, méthode/content type, et `ResponseStatusException` en `ApiError`. Le header `Allow` est conservé sur 405.

Les quantités sont modifiables directement en F-15. Les commentaires du service indiquent déjà que la traçabilité devra basculer vers F-18. Les suppressions physiques d’un lot épuisé ou médicament sans lots devront également être revues lorsqu’un historique de mouvements existera.

## F. Contrats REST

Toutes les routes sont sous `/api/v1`. Les identifiants doivent être strictement positifs; `LotRequest` et `MedicamentRequest` sont validés avec `@Valid`.

| HTTP | URL | DTO / retour | Succès | Erreurs attendues | Service appelé |
|---|---|---|---:|---|---|
| POST | `/api/v1/medicaments` | `MedicamentRequest` → `MedicamentResponse` | 201 + `Location` | 400, 405, 409, 415 | `creerMedicament` |
| GET | `/api/v1/medicaments` | params recherche/page/size/sortBy/direction → `PageResponse<MedicamentResponse>` | 200 | 400 | `listerMedicaments` |
| GET | `/api/v1/medicaments/{id}` | → `MedicamentResponse` | 200 | 400, 404 | `obtenirMedicament` |
| GET | `/api/v1/medicaments/code/{code}` | → `MedicamentResponse` | 200 | 400, 404 | `obtenirMedicamentParCode` |
| PUT | `/api/v1/medicaments/{id}` | `MedicamentRequest` → `MedicamentResponse` | 200 | 400, 404, 409, 415 | `modifierMedicament` |
| DELETE | `/api/v1/medicaments/{id}` | aucun corps | 204 sans corps | 400, 404, 409 | `supprimerMedicament` |
| POST | `/api/v1/medicaments/{medicamentId}/lots` | `LotRequest` → `LotResponse` | 201 + `Location` | 400, 404, 409, 415 | `ajouterLot` |
| GET | `/api/v1/medicaments/{medicamentId}/lots` | → `LotResponse[]` | 200, liste vide permise | 400, 404 | `listerLots` |
| GET | `/api/v1/medicaments/{medicamentId}/lots/{lotId}` | → `LotResponse` | 200 | 400, 404 | `obtenirLot` |
| PUT | `/api/v1/medicaments/{medicamentId}/lots/{lotId}` | `LotRequest` → `LotResponse` | 200 | 400, 404, 409, 415 | `modifierLot` |
| DELETE | `/api/v1/medicaments/{medicamentId}/lots/{lotId}` | aucun corps | 204 sans corps | 400, 404, 409 | `supprimerLot` |

La pagination est `recherche` facultative, `page=0`, `size=20` avec taille 1–100, `sortBy=id`, `direction=asc`. Les propriétés autorisées sont `id`, `code`, `nom`, `dosage`, `forme`, `prixUnitaire`, `seuilAlerte`. Pour tout tri sauf `id`, l’ID est ajouté comme critère secondaire avec la même direction.

Les dates JSON utilisent ISO `yyyy-MM-dd`. `PageResponse` expose exactement `content`, `page`, `size`, `totalElements`, `totalPages`. `ApiError` expose `timestamp`, `status`, `error`, `message`, `path`, `fieldErrors`. Les réponses 500 ne renvoient pas l’exception ou sa stack trace. Les réponses de création ont une URI `Location`; les suppressions ont un corps vide.

## G. Résultats des tests

Rapports générés par le `clean verify` final :

| Classe | Type | Exécutés | Réussis | Échecs | Erreurs | Ignorés |
|---|---|---:|---:|---:|---:|---:|
| `DtoValidationTest` | unitaire validation | 8 | 8 | 0 | 0 | 0 |
| `MapperTest` | unitaire | 3 | 3 | 0 | 0 | 0 |
| `MedicamentServiceTest` | unitaire | 15 | 15 | 0 | 0 | 0 |
| `LotServiceTest` | unitaire | 17 | 17 | 0 | 0 | 0 |
| `MedicamentControllerTest` | MockMvc | 44 | 44 | 0 | 0 | 0 |
| `LotControllerTest` | MockMvc | 40 | 40 | 0 | 0 | 0 |
| `OpenApiDocumentationTest` | OpenAPI/Swagger MockMvc | 2 | 2 | 0 | 0 | 0 |
| `PharmacyServiceApplicationTests` | contexte JPA | 1 | 1 | 0 | 0 | 0 |
| `PharmacyRepositoryIT` | PostgreSQL/Testcontainers | 5 | 5 | 0 | 0 | 0 |
| `PharmacyRestIntegrationIT` | REST/PostgreSQL/Testcontainers | 1 | 1 | 0 | 0 | 0 |
| **Total** |  | **136** | **136** | **0** | **0** | **0** |

Les cinq premières classes totalisent 87/87 tests historiques. Surefire a réussi 130/130 tests, dont le chargement du contexte JPA avec PostgreSQL. Failsafe a réussi les six autres tests auparavant ignorés sur des conteneurs isolés. Les cinq tests repository couvrent la persistance, la recherche et le stock avec lots expirés, le code unique, le numéro unique par médicament, sa réutilisation pour un autre médicament et la clé étrangère. Le sixième vérifie le parcours REST du catalogue et des lots.

Le 26 décembre 2026, `mvnw clean verify` a produit `BUILD SUCCESS`. Les 136 tests ont réussi (130 Surefire et 6 Failsafe), dont les 87 historiques et les 7 précédemment ignorés. Aucun échec, aucune erreur, aucun test ignoré.

## H. Vérifications techniques

- Java : Eclipse Temurin 21.0.13.1; Maven Wrapper Maven 3.10.2; Spring Boot 3.5.8.
- Docker Desktop 4.94 et Engine 29.8.2 accessibles. PostgreSQL 16.16 (`postgres:16-alpine`) déjà sain sur `127.0.0.1:15432`. Port HTTP 8080 libre avant démarrage.
- Springdoc : 2.10.2; Testcontainers : 1.21.3 (versions gérées/utilisées dans ce module).
- Dépendances ajoutées : `springdoc-openapi-starter-webmvc-ui`; test `spring-boot-testcontainers`; test `testcontainers:junit-jupiter`; test `testcontainers:postgresql`. Le JDBC PostgreSQL existait déjà.
- Le JAR a démarré sans erreur en 13,202 s sur `127.0.0.1:8080`. Hibernate a validé `pharmacy_db` avec `ddl-auto=validate` pour ce lancement. Les deux repositories JPA, les services et les contrôleurs ont fonctionné pendant le parcours HTTP.
- [Actuator](http://127.0.0.1:8080/actuator/health) a renvoyé `UP`. `GET /api/v1/medicaments?page=0&size=20` a renvoyé une page vide avec `totalElements=0` avant création.
- [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) et son bundle JavaScript ont répondu HTTP 200. La configuration pointe sur `/v3/api-docs`.
- [OpenAPI](http://127.0.0.1:8080/v3/api-docs) expose les 11 opérations sur 5 chemins, dont 6 opérations médicaments et 5 opérations lots.
- JAR : `target/pharmacy-service-0.0.1-SNAPSHOT.jar`, 60 093 582 octets (environ 57,3 MiB), produit par `clean verify`; ignoré par `.gitignore`.
- Aucun secret de connexion n’a été écrit dans le code/documents. La configuration utilise des variables d’environnement. Les textes `password=secret` des tests sont des sentinelles de non-divulgation, pas des identifiants réels.

## I. Documentation et Postman

- README : `services/pharmacy-service/README.md`.
- Collection : `services/pharmacy-service/docs/postman/MediCare360-Pharmacy-F15.postman_collection.json` (Postman Collection v2.1; 38 requêtes comptées).
- Environnement : `services/pharmacy-service/docs/postman/MediCare360-Pharmacy-Local.postman_environment.json` (8 variables : `baseUrl`, `medicamentId`, `medicamentCode`, `secondMedicamentId`, `lotId`, `secondLotId`, `numeroLot`, `testRunId`).
- Newman 6.2.3 a exécuté les 38 requêtes et les 38 assertions sans échec sur le JAR local connecté à PostgreSQL 16.16. Une itération en 5,4 s avec `testRunId=1798323250809` et codes horodatés.
- Import : Postman → Import → choisir les deux JSON → sélectionner `MediCare360 Pharmacy Local` → lancer la collection entière dans l’ordre des dossiers. Le script de prérequête crée un identifiant unique au démarrage du run; les tests enregistrent les IDs de réponse dans les variables. Le dernier dossier remet à zéro puis supprime uniquement les ressources enregistrées par la collection.
- Parcours réussi pour création, liste, recherche, pagination, tri, consultation par ID et code, modification, lots, quantités et stock total. Les scénarios négatifs ont confirmé 400 (validation), 404 (ressource absente ou lot d’un autre médicament), 405 (méthode), 409 (doublons, suppression avec stock ou lots) et 415 (format).
- Nettoyage limité aux lots 1 et 2 puis aux médicaments 1 et 2 créés pendant ce parcours. Comptage SQL avant et après dans `pharmacy_db` identique, soit 0 médicament et 0 lot. Aucune donnée préexistante supprimée.

## J. Problèmes, corrections et décisions

1. Le module ne contenait pas `LotController`. Ajout des 5 routes selon les signatures déjà présentes dans `LotService`; POST renvoie 201/Location et DELETE 204 sans corps.
2. Les tris autorisés de médicaments étaient validés mais les valeurs égales n’avaient pas de départage défini. Ajout d’un ID secondaire pour rendre les pages stables sans changer les paramètres publics; test ajouté.
3. Les tris interdits utilisaient `ResponseStatusException`, dont la réponse par défaut ne suivait pas `ApiError`. Ajout d’un handler dédié; erreurs 405/415 conservent leurs handlers et headers existants.
4. Les exceptions inattendues n’écrivent plus le throwable/stack dans le log applicatif du handler; le log garde seulement le chemin. La réponse 500 reste générique.
5. Springdoc 2.10.2 a été sélectionné pour Spring Boot 3.5.x; les opérations reçoivent tags, résumés et réponses HTTP; les DTO de requête exposent les schémas et exemples.
6. Le test de contexte préexistant nécessitait une base. Il utilise désormais un conteneur PostgreSQL 16 isolé et est signalé ignoré par Testcontainers si Docker manque.
7. Deux classes `*IT` ajoutent des vérifications repository/contrainte et parcours REST complet. Failsafe est configuré dans Maven pour `integration-test` et `verify`.
8. `application.yaml` conserve le comportement de développement et `ddl-auto: update`; aucune migration ou base partagée n’a été altérée.

9. Au premier passage avec Docker, le parent nul du test `cleEtrangereDuLotEstObligatoire` déclenchait `@NotNull` avant l’envoi SQL. Le test utilise désormais `getReferenceById(Long.MAX_VALUE)` dans le conteneur isolé et exige `23503` à la racine de l’exception après `saveAndFlush`. Une erreur de compilation transitoire sur des DTO présents ne s’est pas reproduite au `clean verify` complet. Aucun changement du code métier.

La suppression physique et l’édition directe de quantité restent des règles temporaires de F-15, documentées comme dépendances de F-18. La concurrence de mise à jour quantité n’a pas de verrou optimiste (`@Version`) dans le modèle actuel; les contraintes uniques protègent les doublons mais ne résolvent pas les conflits de stock concurrents de F-16/F-18.

Les exigences fonctionnelles F-15 (catalogue, lots, expiration, quantités) et les contrats REST sont celles du cahier des charges. Le contrôle secondaire ID, le pattern de test Testcontainers et la suppression physique encadrée pour lots épuisés sont des choix de réalisation dans le modèle existant.

## K. Conformité au périmètre E3

- Cahier consulté : `Projet_01_MediCare360.pdf`, fourni à `C:\Users\pc\Downloads\Projet_01_MediCare360.pdf`.
- Page 5, §5.4, F-15 couvre le catalogue, les lots, les dates de péremption et les quantités. Page 9, §7 présente les exigences REST, DTO, gestion des erreurs, documentation, versionnement et tests. Page 13, §10 attribue Pharmacy et l’intégration à E3. La vérification se limite à F-15.

| Exigence F-15 / attribution | Réalisation | Fichiers |
|---|---|---|
| Catalogue médicaments | 6 endpoints et service/repository déjà présents; validations et tri contrôlés | `MedicamentController`, `MedicamentService`, DTO, repositories |
| Lots, dates, quantités | 5 endpoints ajoutés; quantités >= 0; expiration passée conservée | `LotController`, `LotService`, `Lot`, `LotRequest` |
| API documentée et versionnée | `/api/v1`, OpenAPI/Swagger et 11 opérations contrôlées | `OpenApiConfiguration`, contrôleurs, DTO, `pom.xml` |
| DTO au lieu d’entités; erreurs centralisées | Contrats Request/Response existants; ApiError maintenu/complété | `dto/**`, `GlobalExceptionHandler` |
| Tests et documentation E3 | Unitaires, MockMvc, IT configurés, README et collection | `src/test/**`, `README.md`, `docs/**` |
| Isolation des responsabilités | Aucun fichier de core, Web E2, sécurité/infra E4 ou autre service changé | inventaire Git final |

Les contrôleurs Spring MVC sont les contrôleurs REST internes de Pharmacy (service Spring Boot indiqué dans l’état projet); ils ne constituent pas l’interface Web JSP/Servlet E2. Aucune délivrance FEFO, alerte, mouvement de stock, Gateway, Discovery, SOAP/JMS, Keycloak, infrastructure ou CI/CD n’a été implémenté.

E3 porte l’intégration et le routage Gateway/Discovery. Les points de coordination concernent le cœur et ses éventuels appels au catalogue avec E1, la présentation Web avec E2 et la sécurité Keycloak et l’infrastructure avec E4. Aucun changement externe requis pour cette validation locale.

**Conforme au périmètre E3.** Les obligations fonctionnelles du §5.4 sont couvertes par Pharmacy. L’inventaire Git confirme que les changements restent dans ce seul module attribué à E3 au §10.

## L. Checklist d’acceptation finale

| Critère | État | Preuve / limite |
|---|---|---|
| Cahier des charges consulté | VALIDÉ | Pages 5, 9 et 13 |
| Périmètre E3 confirmé | VALIDÉ | §5.4 p. 5 et §10 p. 13 |
| Entités JPA fonctionnelles | VALIDÉ | Hibernate en mode validate |
| Tables PostgreSQL vérifiées | VALIDÉ | Lecture SQL des deux tables |
| Contraintes SQL vérifiées | VALIDÉ | PK, FK, NOT NULL et unicités confirmées |
| Repositories fonctionnels | VALIDÉ | 5/5 tests repository |
| DTO et validation fonctionnels | VALIDÉ | `DtoValidationTest` 8/8, MockMvc |
| Mappers fonctionnels | VALIDÉ | `MapperTest` 3/3 |
| Services métier fonctionnels | VALIDÉ | 32 tests service réussis |
| Gestion centralisée des erreurs | VALIDÉ | MockMvc 405/415/400/404/409/500; réponse sans détail secret |
| Six endpoints médicaments | VALIDÉ | contrôleur et tests 44/44 |
| Cinq endpoints lots | VALIDÉ | nouveau contrôleur et tests 40/40 |
| Tests unitaires réussis | VALIDÉ | classes DTO/mapper/services toutes vertes |
| Tests MockMvc réussis | VALIDÉ | 84 tests contrôleurs réussis |
| 87 tests précédents réussis | VALIDÉ | 87/87 confirmés en référence et dans le run final |
| Tests d’intégration PostgreSQL réussis | VALIDÉ | 7/7 avec contexte JPA |
| Swagger fonctionnel | VALIDÉ | HTML et JavaScript HTTP 200 |
| OpenAPI JSON accessible | VALIDÉ | 11 opérations sur le serveur réel |
| Collection Postman complète | VALIDÉ | 38 requêtes, 38 assertions réussies |
| Parcours HTTP réel validé | VALIDÉ | Newman sur le JAR et PostgreSQL |
| Données de test nettoyées | VALIDÉ | 0 médicament et 0 lot avant et après |
| Documentation technique complète | VALIDÉE | README, suivi et rapport final présents |
| Actuator Health UP réel | VALIDÉ | UP sur 8080 |
| Maven `clean verify` | VALIDÉ | BUILD SUCCESS avec 136/136 |
| JAR généré | VALIDÉ | 60 093 582 octets dans `target/` |
| Aucun secret exposé | VALIDÉ | secrets via variables; aucun secret réel dans les fichiers ajoutés |
| Aucun fichier extérieur à Pharmacy modifié | VALIDÉ | statut Git; PDF racine préexistant non modifié |
| Aucun commit/push/pull/merge | VALIDÉ | aucune commande Git de publication exécutée |
| Aucune Pull Request créée | VALIDÉ | aucune PR créée |

## M. Informations utiles à la préparation de F-16

- Réutiliser `MedicamentService.obtenirMedicament`, `MedicamentService.listerMedicaments`, `LotService.listerLots`, `LotService.obtenirLot` et les DTO/Mapper existants.
- Repositories pertinents : `LotRepository.findByMedicamentId`, `findByMedicamentIdAndNumeroLot`, `calculerStockTotal`, `calculerStocksParMedicaments`; ajouter une requête FEFO dédiée avec date, quantité disponible et ID comme départage.
- Modèle lot actuel : date `LocalDate`, quantité `Integer >= 0`, médicament ManyToOne LAZY. Les lots expirés sont conservés et inclus dans le stock physique F-15; la délivrance F-16 devra exclure les expirés selon la date métier convenue.
- Les mutations quantité sont transactionnelles mais sans `@Version` ni verrouillage pessimiste. Avant délivrance concurrente, décider et tester la stratégie de verrouillage/versionnement, le comportement si les lots changent entre sélection et consommation, et l’idempotence de la requête.
- F-17 dépend du seuil `Medicament.seuilAlerte` et des dates d’expiration, mais les alertes ne sont pas présentes.
- F-18 devra enregistrer les entrées/sorties/ajustements et remplacer l’édition directe de quantité comme source durable de vérité; revoir suppression physique des lots/médicaments pour préserver l’historique.
- PostgreSQL confirme les deux contraintes uniques et la FK. Le calcul du stock physique est testé sur PostgreSQL.
- Restent à décider pour une future délivrance la date métier, le traitement du jour d’expiration, la stratégie de verrouillage et la coordination avec la sécurité E4.
- F-16 n’a pas été commencée.

## N. Commandes de validation manuelle

Depuis la racine du dépôt :

```powershell
git branch --show-current
git status --short
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
docker compose ps postgres
# Si nécessaire uniquement, démarrer PostgreSQL avec docker compose up -d postgres
$env:POSTGRES_USER = (docker compose exec -T postgres printenv POSTGRES_USER).Trim()
$env:POSTGRES_PASSWORD = (docker compose exec -T postgres printenv POSTGRES_PASSWORD).Trim()
```

PostgreSQL était déjà démarré. Pour reproduire la validation depuis `services/pharmacy-service`, après vérification de la disponibilité du port 8080, utiliser les variables de la même session.

```powershell
.\mvnw.cmd -v
.\mvnw.cmd clean verify
$env:PHARMACY_DB_URL = 'jdbc:postgresql://localhost:15432/pharmacy_db'
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = 'validate'
$env:SERVER_ADDRESS = '127.0.0.1'
$env:SERVER_PORT = '8080'
java -jar target/pharmacy-service-0.0.1-SNAPSHOT.jar
```

Dans une autre fenêtre :

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/actuator/health"
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/medicaments?page=0&size=20"
```

Depuis le module, sur une base locale dédiée avec les identifiants de test initialement vides, exécuter la collection entière dans l’ordre. Vérifier les comptages avant et après.

```powershell
npx.cmd --yes newman@6 run docs/postman/MediCare360-Pharmacy-F15.postman_collection.json -e docs/postman/MediCare360-Pharmacy-Local.postman_environment.json --env-var baseUrl=http://127.0.0.1:8080
```

## Verdict final obligatoire

**F-15 TERMINÉ ET VALIDÉ.**
