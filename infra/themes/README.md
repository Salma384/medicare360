# Connexion MediCare360

Thème de connexion testé avec Keycloak 26.0.8, parent keycloak. Le formulaire hérité conserve les champs, le traitement des erreurs, les options du realm et l’action OIDC. Le script externe modifie les libellés visibles, sans lire les valeurs des identifiants. La photographie hospitalière a été créée pour ce thème avec OpenAI ImageGen.

Sur une instance dédiée aux essais, utiliser depuis la racine du dépôt les deux fichiers Compose avec le même projet et le fichier d’environnement local.

```sh
docker compose -f docker-compose.yml -f infra/themes/compose.theme.yml up -d --build core
```

Cet exemple suppose les ports habituels libres. La surcharge monte le thème en lecture seule et fixe le thème par défaut de l’instance. Elle est facultative et n’est pas chargée par la commande Compose standard. Pour une instance partagée, demander à E4 de choisir la méthode d’activation ciblée. Ne pas imposer la surcharge à des realms tiers. Les messages de validation serveur, la récupération du mot de passe et l’option de mémorisation restent gouvernés par Keycloak. Aucun nouveau client ni URI de redirection.

Pour compiler hors Docker, lancer npm ci, npm test et npm run build dans core/ui puis mvn -f core/pom.xml clean verify à la racine. Le WAR inclut les ressources locales produites par Vite.
