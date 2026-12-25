# MediCare360 — Pharmacy

## Présentation et périmètre

Ce microservice Spring Boot gère le catalogue des médicaments et de leurs lots : la fonctionnalité F-15 du cahier des charges. Le PDF attribue Pharmacy, les fonctionnalités F-15 à F-18 et l’intégration à E3 (pages 5 et 13). Ce module ne réalise ici que F-15 : création, consultation, recherche, modification et suppression contrôlée des médicaments et lots. Les contrôleurs REST internes font partie du microservice E3.

Les technologies présentes dans le module sont Java 21, Spring Boot 3.5.8, Spring MVC, Spring Data JPA/Hibernate, Jakarta Validation, PostgreSQL et JUnit 5/Mockito/MockMvc. Springdoc OpenAPI documente l’API. Testcontainers PostgreSQL 16 sert aux tests d’intégration.

## Architecture

- `controller` : contrats HTTP `/api/v1`, validation d’entrée, statuts et headers.
- `service` : règles F-15 et transactions.
- `repository` : accès JPA, contrôles d’existence et calculs de stock groupés.
- `entity` : modèle persistant `Medicament` et `Lot`.
- `dto.request` / `dto.response` : contrats JSON validés; aucune entité n’est renvoyée par REST.
- `mapper` : conversion entre DTO et entités.
- `exception` : erreurs métier et `GlobalExceptionHandler` avec réponse `ApiError`.
- `config` : métadonnées OpenAPI.
- `src/test/java` : tests unitaires, MockMvc et intégration PostgreSQL isolée.

## Modèle de données

`medicaments` contient `id` (Long, identité), `code` (VARCHAR, obligatoire et unique), `nom`, `dosage`, `forme` (obligatoires), `prix_unitaire` (DECIMAL(10,2), BigDecimal, >= 0) et `seuil_alerte` (Integer, >= 0). Le stock n’est pas stocké sur le médicament.

`lots` contient `id`, `numero_lot`, `date_expiration` (LocalDate), `quantite` (Integer >= 0) et `medicament_id`. La relation est ManyToOne obligatoire avec chargement LAZY. Le couple `(medicament_id, numero_lot)` est unique. Il n’y a pas de cascade de suppression du parent vers les lots. Une expiration passée reste enregistrable et est incluse dans le stock physique; la disponibilité FEFO relève de F-16.

`LotRepository.calculerStockTotal` agrège la quantité de tous les lots, expirés inclus. `calculerStocksParMedicaments` groupe les totaux sur une page de médicaments pour éviter un calcul par médicament. L’intégration PostgreSQL qui force le flush est la preuve attendue des contraintes SQL; elle n’a pas pu s’exécuter dans cet environnement sans Docker. `ddl-auto: update` est gardé pour le développement; ce n’est pas une stratégie de migration versionnée et ne doit pas être utilisé comme migration de production.

## Installation et lancement

Depuis PowerShell, à la racine du dépôt :

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
docker compose ps postgres
docker compose up -d postgres
$env:POSTGRES_USER = (docker compose exec -T postgres printenv POSTGRES_USER).Trim()
$env:POSTGRES_PASSWORD = (docker compose exec -T postgres printenv POSTGRES_PASSWORD).Trim()
```

La commande `docker compose up -d postgres` ne démarre que PostgreSQL. Ne recopiez pas les valeurs de variables dans un fichier suivi par Git. Le défaut local est `jdbc:postgresql://localhost:15432/pharmacy_db`; `PHARMACY_DB_URL` peut le remplacer. Le port HTTP par défaut est 8080 et `SERVER_PORT` le remplace temporairement.

Depuis `services/pharmacy-service` :

```powershell
.\mvnw.cmd -v
.\mvnw.cmd clean test
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

Les tests unitaires et MockMvc n’utilisent pas PostgreSQL. Les classes `*IT` sont reliées à Failsafe et utilisent une base éphémère PostgreSQL 16 via Testcontainers. Sans Docker, JUnit rapporte explicitement ces tests comme ignorés; cela ne valide pas les contraintes réelles. Actuator Health est `/actuator/health`.

## API REST F-15

Base : `/api/v1`. Les dates utilisent le format ISO `yyyy-MM-dd`. Les corps de requête doivent être JSON.

| Méthode | Chemin | Corps / réponse | Succès |
|---|---|---|---:|
| POST | `/api/v1/medicaments` | `MedicamentRequest` → `MedicamentResponse` | 201 + Location |
| GET | `/api/v1/medicaments` | paramètres de recherche/page/tri → `PageResponse<MedicamentResponse>` | 200 |
| GET | `/api/v1/medicaments/{id}` | → `MedicamentResponse` | 200 |
| GET | `/api/v1/medicaments/code/{code}` | → `MedicamentResponse` | 200 |
| PUT | `/api/v1/medicaments/{id}` | `MedicamentRequest` → `MedicamentResponse` | 200 |
| DELETE | `/api/v1/medicaments/{id}` | vide | 204 |
| POST | `/api/v1/medicaments/{medicamentId}/lots` | `LotRequest` → `LotResponse` | 201 + Location |
| GET | `/api/v1/medicaments/{medicamentId}/lots` | → `LotResponse[]` | 200 |
| GET | `/api/v1/medicaments/{medicamentId}/lots/{lotId}` | → `LotResponse` | 200 |
| PUT | `/api/v1/medicaments/{medicamentId}/lots/{lotId}` | `LotRequest` → `LotResponse` | 200 |
| DELETE | `/api/v1/medicaments/{medicamentId}/lots/{lotId}` | vide | 204 |

La liste des médicaments accepte `recherche` facultatif, `page=0`, `size=20` (1 à 100), `sortBy=id` et `direction=asc`. Les champs triables sont `id`, `code`, `nom`, `dosage`, `forme`, `prixUnitaire`, `seuilAlerte`; un ID secondaire rend les tris non-ID déterministes.

Exemple médicament :

```json
{
  "code": "MED-001",
  "nom": "Paracétamol",
  "dosage": "500 mg",
  "forme": "Comprimé",
  "prixUnitaire": 15.00,
  "seuilAlerte": 10
}
```

Réponse liste (champs stables) :

```json
{"content":[],"page":0,"size":20,"totalElements":0,"totalPages":0}
```

Exemple lot :

```json
{"numeroLot":"LOT-001","dateExpiration":"2028-06-30","quantite":12}
```

Les identifiants doivent être positifs. Les champs obligatoires sont contrôlés par Jakarta Validation. Les codes médicaments sont uniques; les numéros de lot sont uniques pour un même médicament. Le prix et la quantité peuvent être nuls mais pas négatifs. La suppression d’un médicament ayant des lots et la suppression d’un lot ayant du stock renvoient 409. Un médicament sans lot peut être supprimé; un lot de quantité zéro peut être supprimé.

Les erreurs utilisent `ApiError` :

```json
{"timestamp":"2026-12-25T12:00:00Z","status":400,"error":"Bad Request","message":"Les données fournies sont invalides.","path":"/api/v1/medicaments","fieldErrors":{"code":"Le code du médicament est obligatoire."}}
```

Les statuts gérés sont 200, 201, 204, 400, 404, 405, 409, 415 et 500. Le header `Allow` est préservé pour 405. Les réponses 500 ne contiennent ni exception ni détail interne. Aucun mécanisme de sécurité E4 n’est configuré ici.

Swagger UI : `http://localhost:8080/swagger-ui/index.html`. OpenAPI JSON : `http://localhost:8080/v3/api-docs`. La documentation des opérations est portée par les annotations OpenAPI des deux contrôleurs.

## Tests et état mesuré

Les tests unitaires couvrent DTO, mappers et services; MockMvc couvre les contrats HTTP sans base. `PharmacyRepositoryIT` vérifie les recherches, contraintes et agrégats avec PostgreSQL 16. `PharmacyRestIntegrationIT` exerce un cycle REST réel sur PostgreSQL isolé.

Résultats au 25/12/2026 : les 87 tests historiques passent. La validation finale `mvnw clean verify` termine avec BUILD SUCCESS : Surefire comptabilise 130 tests (129 réussis, 0 échec, 0 erreur, 1 ignoré) et Failsafe comptabilise 6 tests d’intégration (6 ignorés). Total : 136, 129 réussis et 7 ignorés. Les tests ignorés concernent le contexte JPA et PostgreSQL/Testcontainers; le moteur Docker Desktop était indisponible. Cela ne valide pas la persistance ni les contraintes réelles PostgreSQL.

## Postman

Importer `docs/postman/MediCare360-Pharmacy-F15.postman_collection.json` puis `docs/postman/MediCare360-Pharmacy-Local.postman_environment.json`. Sélectionner l’environnement Local et exécuter les dossiers dans l’ordre; les IDs créés sont conservés dans les variables de collection. Le dernier dossier remet à zéro et supprime uniquement les lots/médicaments créés par cette collection. Aucun secret n’est fourni. Les fichiers sont au format Collection v2.1; aucune exécution Newman n’est revendiquée.

## Limites et intégrations futures

- F-16 ajoutera délivrance et FEFO; le stock actuel est un stock physique, pas un stock délivrable.
- F-17 ajoutera alertes de seuil et péremption.
- F-18 devra tracer les mouvements; les changements directs de quantité et suppressions physiques actuels sont provisoires et devront être raccordés à son journal.
- API Gateway et Service Discovery appartiennent à l’intégration E3, hors de cette mission F-15.
- Authentification Keycloak, règles de sécurité, infrastructure Docker partagée et CI/CD relèvent d’E4.
- Interfaces JSP/Servlets relèvent d’E2.

## Périmètre des changements de cette mission

Les seules modifications de cette mission sont sous `services/pharmacy-service/`. Le cahier des charges à la racine n’est pas modifié. Aucune opération Git de publication n’est exécutée.
