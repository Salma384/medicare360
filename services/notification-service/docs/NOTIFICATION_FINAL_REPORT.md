# Rapport Final — Notification Service (`notification-service`)

## A. Résumé exécutif
- **Branche** : `feature/F-16-delivrance-fefo` (aucune commande Git d'écriture exécutée).
- **Module** : `services/notification-service` (port `8084`, base MongoDB `notification_db`).
- **Build Maven (`mvnw.cmd clean verify` avec Java 21)** : **5 tests exécutés, 0 échec, 0 erreur, 0 ignoré** (`BUILD SUCCESS` en 8.931 s, JAR packagé).

## B. Fonctionnalités implémentées (F-25, F-26, F-27, contribution RM-05)
- **F-25 (Consommation événements JMS)** : `NotificationListener` (`@JmsListener` sur `stock.alerts`) + déduplication par `eventId` (index unique MongoDB).
- **F-26 (Canaux)** : `EmailNotificationService` (Spring Mail / MailHog) + `SmsSimulationService` (SMS simulé).
- **F-27 (Historique & lecture)** : `NotificationController` (`/api/v1/notifications`, `/non-lues`, `/non-lues/count`, `/{id}/lue`) avec isolation par utilisateur (`SecurityException` si accès non propriétaire).

## C. Tests (`NotificationServiceTest`)
- **5/5 réussis** : refus d'accès autre utilisateur, marquage lu propriétaire, idempotence `eventId`, envoi email via `JavaMailSender`, génération de référence SMS simulée.

## D. Conformité E3 & Dépendances externes
- Périmètre E3 respecté (pages 6, 7 RM-05, 9, 13 de `docs/Projet_01_MediCare360.pdf`). Aucun fichier hors `services/notification-service` modifié.
- Dépendances externes restantes : serveur WebSocket temps réel (E2), Keycloak/JWT (E4), producteurs E1.
