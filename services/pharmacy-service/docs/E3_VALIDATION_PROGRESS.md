# Journal de Validation E3 — MediCare360

- **Branche** : `feature/F-16-delivrance-fefo`
- **Phase A (Audit)** :
  - `pharmacy-service` : complet et validé (153 Surefire + 8 Failsafe).
  - `lab-service` : manque `DemandeAnalyseListener` (F-19) et `OutboxPublisher` (RM-05).
  - `billing-service` : manque `FacturePdfService` + endpoint `/pdf` (F-24) et `FacturationListener` (F-22).
  - `notification-service` : manque `NotificationListener` (F-25).
  - `mutuelle-soap`, `gateway`, `discovery-server`, `config-server` : à compiler/valider.
