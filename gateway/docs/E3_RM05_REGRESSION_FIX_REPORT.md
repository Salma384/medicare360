# RM05RealLabIT — échec après une exécution ciblée

## Diagnostic et changement

Base 7a5873c, branche feature/e3-global-integration. La base écoutait medicare.events avec la factory Queue par défaut. La phase 3 a déplacé cette écoute sur le Topic durable partagé notification-medicare-events. Le producteur Laboratory utilise toujours JmsTemplate.convertAndSend(destination, payloadJson) en mode Queue. Le JAR réellement lancé contient medicare.events et convertAndSend. Il ne publie pas ce résultat sur lab.resultats.critiques. La différence de routage est établie dans le code. Son rôle comme cause unique de l’échec n’est pas établi.

NotificationListener.java rétablit une écoute Queue supplémentaire sur medicare.events dans public void onMedicareMessage(Object payload). La Queue lab.resultats.critiques conserve la factory par défaut. Le contexte a démarré avec la référence explicite à jmsListenerContainerFactory. Le bean topicListenerFactory(ConnectionFactory, MessageConverter) conserve pubSubDomain, subscriptionShared, subscriptionDurable et sessionTransacted à true. Les propriétés des conteneurs et les compteurs Artemis n’ont pas été capturés en exécution.

NotificationJmsConfig.java préexistait comme fichier non suivi. NotificationServiceApplication.java conserve le convertisseur Jackson TEXT avec propriété de type _type. Le producteur sérialise une String JSON par ce convertisseur. Le header et le corps JMS sur le fil n’ont pas été capturés. La branche TextMessage du listener ne garantit pas la prise en charge d’un message sans _type si la conversion échoue en amont. Aucun échec de conversion prouvé. Les différences POM et YAML concernent notamment Spring Cloud, Eureka et Config Server. Aucun changement de dépendance dans cette intervention.

## Vérification

Fichiers de cette mission : NotificationListener.java et RM05RealLabIT.java dans notification-service, et ce rapport. Dans void rm05_veritableLaboratoryVersNotificationEtMailHog() throws Exception, le test conserve l’assertion initiale et cherche spécifiquement le résultat critique, le médecin et la demande. Il trace l’Outbox et prévoit une mesure monotone depuis la soumission du résultat. Le JAR Laboratory et son code sont restés intacts.

Commande Java 21 : mvn -f services/notification-service/pom.xml "-Dit.test=RM05RealLabIT" verify. Une exécution, BUILD FAILURE, code 1, 48,257 s. Surefire : 7 réussis. Failsafe : 0 réussi, 1 échec, 0 erreur, 0 ignoré ; classe 34,47 s, méthode 19,86 s. Avant intervention : échec ligne 188. Après intervention : même assertion ligne 196, « Expecting actual not to be null ».

Les appels HTTP de prélèvement, démarrage, saisie et validation ont passé leurs assertions. La lecture directe dans PostgreSQL a retourné deux événements PUBLIE sur medicare.events, dont le payload métier réel ci-dessous.

~~~json
{"eventType":"ResultatCritiqueDetecte","referenceDemande":"DEM-E2E-536b9525-c4b3-4a8b-a120-544e29bb0969","referenceMedecin":"MED-E2E-1","codeParametre":"POTASSIUM","valeur":6.8,"niveau":"CRITIQUE_HAUT"}
~~~

La publication est attestée côté producteur. La réception broker et listener, la désérialisation et la sélection du médecin côté consommateur restent sans trace indépendante. La cause immédiate de l’échec est l’absence de document correspondant après les 40 interrogations. Le test ne fournit pas le contenu des éventuels documents non correspondants. Le point exact de perte après publication reste indéterminé. L’appel explicite du test à envoyerEmail pour med-e2e-1@medicare360.test n’a pas été atteint. Aucun délai de livraison ni email observé. Même en cas de succès ce test seul ne prouverait pas un envoi automatique par le service.

Les quatre identifiants des conteneurs isolés de cette exécution sont absents de docker ps -a après Maven. Le bloc finally arrête le processus Laboratory et attend sa terminaison. Aucun arrêt de ressource partagée. Rapport Failsafe : services/notification-service/target/failsafe-reports/ma.upf.medicare.notification.RM05RealLabIT.txt.

## Conformité et état du dépôt

PDF officiel relu : page 7, RM-05 exige temps réel et email au prescripteur en moins d’une minute ; page 9, Queue, Topic, persistance et DLQ ; page 13, notifications, JMS et RM-05 appartiennent à E3. Périmètre respecté, conformité fonctionnelle non validée. Spring Boot 4.1.4 reste soumis à validation académique, la référence page 9 est Spring Boot 3 ou Quarkus.

git diff --check sans erreur. Modifications préexistantes conservées. Aucun staging ni commit. État final :
~~~
 M gateway/discovery-server/pom.xml
 M gateway/pom.xml
 M services/billing-service/pom.xml
 M services/billing-service/src/main/java/ma/upf/medicare/billing/messaging/FacturationListener.java
 M services/billing-service/src/main/resources/application.yaml
 M services/billing-service/src/test/java/ma/upf/medicare/billing/RM03RealSoapIT.java
 M services/lab-service/pom.xml
 M services/lab-service/src/main/resources/application.yaml
 M services/notification-service/pom.xml
 M services/notification-service/src/main/java/ma/upf/medicare/notification/messaging/NotificationListener.java
 M services/notification-service/src/main/resources/application.yaml
 M services/notification-service/src/test/java/ma/upf/medicare/notification/NotificationIntegrationIT.java
 M services/notification-service/src/test/java/ma/upf/medicare/notification/RM05RealLabIT.java
 M services/pharmacy-service/pom.xml
 M services/pharmacy-service/src/main/resources/application.yaml
?? gateway/config-repository/api-gateway.yaml
?? gateway/docs/E3_GLOBAL_INTEGRATION_AUDIT.md
?? gateway/docs/E3_PHASE2_INTEGRATION_REPORT.md
?? gateway/docs/E3_PHASE3_BUSINESS_INTEGRATION_REPORT.md
?? gateway/docs/E3_RM05_REGRESSION_FIX_REPORT.md
?? gateway/src/test/java/ma/upf/medicare/gateway/E3BusinessIntegrationIT.java
?? gateway/src/test/java/ma/upf/medicare/gateway/E3GlobalRoutingIT.java
?? services/billing-service/src/main/java/ma/upf/medicare/billing/config/
?? services/notification-service/src/main/java/ma/upf/medicare/notification/config/
~~~
