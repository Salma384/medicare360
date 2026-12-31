# Diagnostic ciblé — HTTP 500 Laboratory dans `RM05RealLabIT`

**Date** : 31 décembre 2026
**Worktree** : `C:\Users\pc\Desktop\4TH\medicare360-notification-boot4`
**Branche** : `feature/notification-boot4-migration`
**SHA** : `5344c37`
**Statut Git** : modifications exclusives dans `services/notification-service/` (aucune modification dans `services/lab-service/`, aucun commit/push).

---

## 1. Cause exacte du HTTP 500

Le HTTP 500 retourné par `lab-service` sur `GET /api/v1/analyses`, `GET /api/v1/analyses/{id}` et `GET /api/v1/analyses/patient/{referencePatient}` provient du **code `lab-service`** (et non du test `RM05RealLabIT`) :

1. `LabController` (`services/lab-service/src/main/java/ma/upf/medicare/lab/controller/LabController.java`) expose directement l'entité JPA `DemandeAnalyse` (ou `Page<DemandeAnalyse>`) au lieu de DTO REST.
2. `DemandeAnalyse` (`services/lab-service/src/main/java/ma/upf/medicare/lab/entity/DemandeAnalyse.java`, ligne 35) déclare :
   ```java
   @OneToMany(mappedBy = "demande", cascade = CascadeType.ALL, orphanRemoval = true)
   private List<ResultatAnalyse> resultats = new ArrayList<>();
   ```
   (`FetchType.LAZY` par défaut).
3. `services/lab-service/src/main/resources/application.yaml` configure `spring.jpa.open-in-view: false`.
4. Lorsque Jackson sérialise `DemandeAnalyse` en JSON après la sortie de la méthode `@Transactional` du service/repository, l'accès à `getResultats()` en dehors de la session Hibernate lève une `org.hibernate.LazyInitializationException` (`no Session`), produisant le HTTP 500 (`Internal Server Error`).
5. De plus, `ResultatAnalyse.demande` (`@ManyToOne(fetch = FetchType.LAZY)`) ne possède pas `@JsonIgnore`, ce qui exposerait également à une référence circulaire / `LazyInitializationException`.

---

## 2. Fichiers, classes et méthodes concernés (dans `lab-service`, non modifiés)

- `services/lab-service/src/main/java/ma/upf/medicare/lab/controller/LabController.java` :
  - `lister(Pageable pageable)`
  - `consulter(@PathVariable Long id)`
  - `listerParPatient(@PathVariable String referencePatient, Pageable pageable)`
- `services/lab-service/src/main/java/ma/upf/medicare/lab/entity/DemandeAnalyse.java` : `getResultats()`
- `services/lab-service/src/main/java/ma/upf/medicare/lab/entity/ResultatAnalyse.java` : `demande`

---

## 3. Correctif proposé (pour une future branche dédiée `fix/lab-dto-serialization`)

- Introduire des DTO de réponse (`DemandeAnalyseResponse`, `ResultatAnalyseResponse`) mappés **à l'intérieur** de la transaction `@Transactional(readOnly = true)` dans `AnalyseService` (ou ajouter `@JsonIgnore` / `@EntityGraph` si les entités restent exposées temporairement).
- Une fois ce correctif intégré dans `develop`, retirer `@Disabled` de `RM05RealLabIT.rm05_veritableLaboratoryVersNotificationEtMailHog`.

---

## 4. Statut final et conformité E3

- **Statut `RM05RealLabIT`** : reste `@Disabled` avec justification documentée dans `feature/notification-boot4-migration`.
- **Conformité E3** : `docs/Projet_01_MediCare360.pdf` (pages 5, 6, 7, 9, 13 : F-19 à F-21, F-25 à F-27, RM-05). Aucune modification effectuée hors `services/notification-service/`.
