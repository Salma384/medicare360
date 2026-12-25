# Rapport final — F-15 Catalogue des médicaments et des lots

Date de validation : 25 décembre 2026. Branche contrôlée : `feature/F-15-catalogue`.

## A. Résumé exécutif

Objectif : finaliser F-15 dans le microservice Pharmacy, uniquement dans le périmètre E3. L’état initial contenait les entités, repositories, DTO, mappers, services, handlers d’erreur et le contrôleur médicaments; le contrôleur des lots et les validations/documentations associées manquaient.

État final : les 11 routes REST sont implémentées et documentées; le contrôleur lots dispose de 40 tests MockMvc; les tests unitaires existants et les nouveaux tests passent. OpenAPI JSON et Swagger UI sont vérifiés dans un contexte de test sans base. Les tests d’intégration PostgreSQL et le test de démarrage ont été ajoutés et sont détectés par Maven, mais ils ont été ignorés parce que le moteur Docker n’était pas accessible. Aucun parcours HTTP contre une vraie instance PostgreSQL n’a été exécuté.

**Verdict : F-15 IMPLÉMENTÉ MAIS VALIDATION INCOMPLÈTE.** `mvnw clean verify` a fini par BUILD SUCCESS; ce résultat ne couvre pas la validation PostgreSQL, qui reste bloquée par l’absence de Docker.

## B. État Git

- Branche initiale et finale : `feature/F-15-catalogue`.
- État initial : fichiers du module Pharmacy non suivis; `git diff --stat` vide. Le PDF fourni était aussi déjà non suivi à la racine (`docs/Projet_01_MediCare360.pdf`).
- État final observé : `??` pour les fichiers du module (`.gitattributes`, `.gitignore`, `.mvn/`, `README.md`, `docs/`, wrappers Maven, `pom.xml`, `src/`) et le PDF racine déjà présent. Aucun fichier supprimé.
- Comme les sources du module étaient déjà non suivies à l’arrivée, Git présente les répertoires en bloc; la distinction ci-dessous est l’inventaire de travail constaté, pas une comparaison de fichiers suivis.
- Fichiers existants modifiés : `pom.xml`; `src/main/java/ma/upf/medicare/pharmacy/controller/MedicamentController.java`; `src/main/java/ma/upf/medicare/pharmacy/dto/request/MedicamentRequest.java`; `src/main/java/ma/upf/medicare/pharmacy/dto/request/LotRequest.java`; `src/main/java/ma/upf/medicare/pharmacy/exception/GlobalExceptionHandler.java`; `src/test/java/ma/upf/medicare/pharmacy/PharmacyServiceApplicationTests.java`; `src/test/java/ma/upf/medicare/pharmacy/controller/MedicamentControllerTest.java`.
- Fichiers créés : `README.md`; `docs/F15_PROGRESS.md`; `docs/F15_FINAL_REPORT.md`; `docs/postman/MediCare360-Pharmacy-F15.postman_collection.json`; `docs/postman/MediCare360-Pharmacy-Local.postman_environment.json`; `src/main/java/ma/upf/medicare/pharmacy/config/OpenApiConfiguration.java`; `src/main/java/ma/upf/medicare/pharmacy/controller/LotController.java`; `src/test/java/ma/upf/medicare/pharmacy/controller/LotControllerTest.java`; `src/test/java/ma/upf/medicare/pharmacy/controller/OpenApiDocumentationTest.java`; `src/test/java/ma/upf/medicare/pharmacy/repository/PharmacyRepositoryIT.java`; `src/test/java/ma/upf/medicare/pharmacy/PharmacyRestIntegrationIT.java`.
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
- Ces contraintes et requêtes sont présentes dans le code, mais les tests qui les forcent dans PostgreSQL n’ont pas tourné. La présence effective des tables/contraintes dans `pharmacy_db` reste non vérifiée.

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
| `PharmacyServiceApplicationTests` | contexte JPA | 1 | 0 | 0 | 0 | 1 |
| `PharmacyRepositoryIT` | PostgreSQL/Testcontainers | 5 | 0 | 0 | 0 | 5 |
| `PharmacyRestIntegrationIT` | REST/PostgreSQL/Testcontainers | 1 | 0 | 0 | 0 | 1 |
| **Total** |  | **136** | **129** | **0** | **0** | **7** |

Les 87 tests historiques sont confirmés : 8 + 3 + 15 + 17 + 44 = 87, tous réussis. Les deux tests OpenAPI vérifient `/v3/api-docs`, les 11 routes et `/swagger-ui/index.html` dans un contexte MockMvc sans JPA. La validation PostgreSQL n’est pas passée : Testcontainers a détecté qu’aucun environnement Docker valide n’était disponible. Ces 6 tests sont explicitement visibles comme ignorés dans Failsafe, pas supprimés.

Résultat Maven final : `BUILD SUCCESS` après `clean verify`, avec 7 tests ignorés. Les 38 requêtes Postman n’ont pas été exécutées; aucun test Newman ou parcours HTTP réel n’est revendiqué.

## H. Vérifications techniques

- Java : Eclipse Temurin 21.0.13.1; Maven Wrapper Maven 3.10.2; Spring Boot 3.5.8.
- PostgreSQL demandé : version 16 dans `postgres:16-alpine` Testcontainers et dans le cahier de charges. Version réelle d’un serveur : non vérifiée, Docker indisponible.
- Springdoc : 2.10.2; Testcontainers : 1.21.3 (versions gérées/utilisées dans ce module).
- Dépendances ajoutées : `springdoc-openapi-starter-webmvc-ui`; test `spring-boot-testcontainers`; test `testcontainers:junit-jupiter`; test `testcontainers:postgresql`. Le JDBC PostgreSQL existait déjà.
- Deux repositories JPA sont déclarés. Détection réelle par un contexte connecté à PostgreSQL : non vérifiée.
- Actuator Health du processus réel : non vérifié. Aucun serveur n’a été démarré.
- OpenAPI et Swagger UI : 2/2 contrôles MockMvc passés, mais pas de navigation vers un serveur réel.
- Port HTTP réel, connexion à `pharmacy_db`, tables/contraintes et requêtes HTTP réelles : non vérifiés.
- JAR : `target/pharmacy-service-0.0.1-SNAPSHOT.jar`, 60 093 582 octets (environ 57,3 MiB), produit par `clean verify`; ignoré par `.gitignore`.
- Aucun secret de connexion n’a été écrit dans le code/documents. La configuration utilise des variables d’environnement. Les textes `password=secret` des tests sont des sentinelles de non-divulgation, pas des identifiants réels.

## I. Documentation et Postman

- README : `services/pharmacy-service/README.md`.
- Collection : `services/pharmacy-service/docs/postman/MediCare360-Pharmacy-F15.postman_collection.json` (Postman Collection v2.1; 38 requêtes comptées).
- Environnement : `services/pharmacy-service/docs/postman/MediCare360-Pharmacy-Local.postman_environment.json` (8 variables : `baseUrl`, `medicamentId`, `medicamentCode`, `secondMedicamentId`, `lotId`, `secondLotId`, `numeroLot`, `testRunId`).
- Les deux JSON ont été analysés avec `ConvertFrom-Json`; Newman n’est pas installé/disponible. Requêtes réellement exécutées : 0.
- Import : Postman → Import → choisir les deux JSON → sélectionner `MediCare360 Pharmacy Local` → lancer la collection entière dans l’ordre des dossiers. Le script de prérequête crée un identifiant unique au démarrage du run; les tests enregistrent les IDs de réponse dans les variables. Le dernier dossier remet à zéro puis supprime uniquement les ressources enregistrées par la collection.
- URLs prévues quand le service sera lancé : Swagger `http://localhost:8080/swagger-ui/index.html`; OpenAPI `http://localhost:8080/v3/api-docs`; Health `http://localhost:8080/actuator/health`.
- Vérifications non faites : exécution Postman/Newman, parcours HTTP réel, health du processus lancé et nettoyage d’une base réelle. Aucun enregistrement de test n’a donc été créé dans la base locale par cette intervention.

## J. Problèmes, corrections et décisions

1. Le module ne contenait pas `LotController`. Ajout des 5 routes selon les signatures déjà présentes dans `LotService`; POST renvoie 201/Location et DELETE 204 sans corps.
2. Les tris autorisés de médicaments étaient validés mais les valeurs égales n’avaient pas de départage défini. Ajout d’un ID secondaire pour rendre les pages stables sans changer les paramètres publics; test ajouté.
3. Les tris interdits utilisaient `ResponseStatusException`, dont la réponse par défaut ne suivait pas `ApiError`. Ajout d’un handler dédié; erreurs 405/415 conservent leurs handlers et headers existants.
4. Les exceptions inattendues n’écrivent plus le throwable/stack dans le log applicatif du handler; le log garde seulement le chemin. La réponse 500 reste générique.
5. Springdoc 2.10.2 a été sélectionné pour Spring Boot 3.5.x; les opérations reçoivent tags, résumés et réponses HTTP; les DTO de requête exposent les schémas et exemples.
6. Le test de contexte préexistant nécessitait une base. Il utilise désormais un conteneur PostgreSQL 16 isolé et est signalé ignoré par Testcontainers si Docker manque.
7. Deux classes `*IT` ajoutent des vérifications repository/contrainte et parcours REST complet. Failsafe est configuré dans Maven pour `integration-test` et `verify`.
8. `application.yaml` conserve le comportement de développement et `ddl-auto: update`; aucune migration ou base partagée n’a été altérée.

Écarts/limitations : Docker n’étant pas disponible, les parties PostgreSQL, démarrage réel, Swagger/health sur port, et Postman en HTTP réel n’ont pas été validées. La suppression physique et l’édition directe de quantité restent des règles temporaires de F-15, documentées comme dépendances de F-18. La concurrence de mise à jour quantité n’a pas de verrou optimiste (`@Version`) dans le modèle actuel; les contraintes uniques protègent les doublons mais ne résolvent pas les conflits de stock concurrents de F-16/F-18.

Les exigences fonctionnelles F-15 (catalogue, lots, expiration, quantités) et les contrats REST sont celles du cahier des charges. Le contrôle secondaire ID, le pattern de test Testcontainers et la suppression physique encadrée pour lots épuisés sont des choix de réalisation dans le modèle existant.

## K. Conformité au périmètre E3

- Cahier consulté : `Projet_01_MediCare360.pdf`, fourni à `C:\Users\pc\Downloads\Projet_01_MediCare360.pdf`.
- Références vérifiées : page 3 (architecture cœur Jakarta EE + microservices, Pharmacy en Spring Boot/Quarkus); page 5, §5.4 (F-15 = catalogue de médicaments, lots, dates de péremption et quantités; F-16/F-17/F-18 distincts); page 9 (contrat REST, DTO, erreurs centralisées, OpenAPI/Swagger, version `/api/v1`); page 13, §10 (E3 = microservices et intégration; Pharmacy F-15 à F-18).

| Exigence F-15 / attribution | Réalisation | Fichiers |
|---|---|---|
| Catalogue médicaments | 6 endpoints et service/repository déjà présents; validations et tri contrôlés | `MedicamentController`, `MedicamentService`, DTO, repositories |
| Lots, dates, quantités | 5 endpoints ajoutés; quantités >= 0; expiration passée conservée | `LotController`, `LotService`, `Lot`, `LotRequest` |
| API documentée et versionnée | `/api/v1`, OpenAPI/Swagger et 11 opérations contrôlées | `OpenApiConfiguration`, contrôleurs, DTO, `pom.xml` |
| DTO au lieu d’entités; erreurs centralisées | Contrats Request/Response existants; ApiError maintenu/complété | `dto/**`, `GlobalExceptionHandler` |
| Tests et documentation E3 | Unitaires, MockMvc, IT configurés, README et collection | `src/test/**`, `README.md`, `docs/**` |
| Isolation des responsabilités | Aucun fichier de core, Web E2, sécurité/infra E4 ou autre service changé | inventaire Git final |

Les contrôleurs Spring MVC sont les contrôleurs REST internes de Pharmacy (service Spring Boot indiqué dans l’état projet); ils ne constituent pas l’interface Web JSP/Servlet E2. Aucune délivrance FEFO, alerte, mouvement de stock, Gateway, Discovery, SOAP/JMS, Keycloak, infrastructure ou CI/CD n’a été implémenté.

Les contrats à coordonner ensuite sont la consommation éventuelle du catalogue par le cœur E1, le routage Gateway/Discovery et les contrôles Keycloak relevant d’E4, ainsi que la présentation Web relevant d’E2. Aucun contrat inter-service direct n’était spécifié pour terminer F-15.

**Verdict de périmètre : CONFORME AU PÉRIMÈTRE E3.** La conformité de périmètre est vérifiée par les pages 5 et 13 et par l’inventaire des fichiers. Elle ne signifie pas que les critères d’intégration PostgreSQL sont tous validés.

## L. Checklist d’acceptation finale

| Critère | État | Preuve / limite |
|---|---|---|
| Cahier des charges consulté | VALIDÉ | PDF, pages 3, 5, 9, 13 consultées |
| Périmètre E3 confirmé | VALIDÉ | §5.4 et §10, page 13 |
| Entités JPA fonctionnelles | PARTIELLEMENT VALIDÉ | Modèle et annotations présents; pas de démarrage PostgreSQL réel |
| Tables PostgreSQL vérifiées | BLOQUÉ | Docker indisponible; aucune requête SQL exécutée |
| Contraintes SQL vérifiées | BLOQUÉ | Tests de contrainte écrits, 5 tests repository ignorés |
| Repositories fonctionnels | PARTIELLEMENT VALIDÉ | Signatures/JPQL audités; intégration DB non exécutée |
| DTO et validation fonctionnels | VALIDÉ | `DtoValidationTest` 8/8, MockMvc |
| Mappers fonctionnels | VALIDÉ | `MapperTest` 3/3 |
| Services métier fonctionnels | VALIDÉ | 32 tests service réussis |
| Gestion centralisée des erreurs | VALIDÉ | MockMvc 405/415/400/404/409/500; réponse sans détail secret |
| Six endpoints médicaments | VALIDÉ | contrôleur et tests 44/44 |
| Cinq endpoints lots | VALIDÉ | nouveau contrôleur et tests 40/40 |
| Tests unitaires réussis | VALIDÉ | classes DTO/mapper/services toutes vertes |
| Tests MockMvc réussis | VALIDÉ | 84 tests contrôleurs réussis |
| 87 tests précédents réussis | VALIDÉ | 87/87 confirmés en référence et dans le run final |
| Tests d’intégration PostgreSQL réussis | BLOQUÉ | 6 ignorés, pas d’environnement Docker valide |
| Swagger fonctionnel | VALIDÉ en MockMvc | `/swagger-ui/index.html` 200 dans test isolé; pas sur serveur réel |
| OpenAPI JSON accessible | VALIDÉ en MockMvc | `/v3/api-docs`, 11 opérations, test passé |
| Collection Postman complète | VALIDÉ syntaxiquement | 38 requêtes, deux JSON valides |
| Parcours HTTP réel validé | BLOQUÉ | aucun serveur lancé, aucune base joignable |
| Données de test nettoyées | NON APPLICABLE | aucun enregistrement réel créé; nettoyage Postman limité aux IDs créés |
| Documentation technique complète | VALIDÉE | README, suivi et rapport final présents |
| Actuator Health UP réel | BLOQUÉ | le processus n’a pas été démarré |
| Maven `clean verify` | VALIDÉ avec réserve | BUILD SUCCESS; 7 tests ignorés |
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
- Les contraintes uniques (code et médicament/numéro lot) sont définies par annotations; leur déploiement dans une base réelle reste à vérifier.
- À vérifier avant F-16 : faire passer tous les IT sur Docker/PostgreSQL 16, valider la contrainte FK/unique et agrégats, décider du verrouillage, clarifier les dates de délivrance/heure et coordonner l’API Gateway/sécurité avec E4. Ne pas considérer ces décisions comme déjà prises.
- Aucun blocage de code n’empêche d’étudier F-16; la preuve d’intégration PostgreSQL est la lacune actuelle.

## N. Commandes de validation manuelle

Depuis la racine du dépôt :

```powershell
git branch --show-current
git status --short
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
docker compose ps postgres
docker compose up -d postgres
$env:POSTGRES_USER = (docker compose exec -T postgres printenv POSTGRES_USER).Trim()
$env:POSTGRES_PASSWORD = (docker compose exec -T postgres printenv POSTGRES_PASSWORD).Trim()
```

Exécuter `docker compose up -d postgres` seulement si ce service est arrêté et que l’utilisateur veut le démarrer; cette intervention ne l’a pas fait. Puis depuis `services/pharmacy-service` :

```powershell
.\mvnw.cmd -v
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

Dans une autre fenêtre :

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/actuator/health"
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/medicaments?page=0&size=20"
```

Ouvrir `http://localhost:8080/swagger-ui/index.html`, vérifier `http://localhost:8080/v3/api-docs`, importer les deux JSON du dossier `docs/postman/`, sélectionner l’environnement local et lancer les dossiers dans l’ordre. Le dernier dossier Postman supprime seulement les données créées par cette exécution; ne lancer ce dossier qu’après la création effective des identifiants de cette collection.

## Verdict final obligatoire

**F-15 IMPLÉMENTÉ MAIS VALIDATION INCOMPLÈTE** — contrôleurs, tests unitaires/MockMvc/OpenAPI, documentation et `clean verify` sont présents; 129 tests passent. Les 7 tests liés à JPA/PostgreSQL restent explicitement ignorés faute de moteur Docker, et le démarrage/HTTP réel n’a donc pas été démontré.
