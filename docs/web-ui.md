# Interface progressive

Depuis core/ui, lancer npm ci, npm test et npm run build avant mvn -f core/pom.xml clean verify à la racine. Le build Docker compile automatiquement le client. Maven embarque ui/dist sous assets/ui/dist. Sans compilation frontend, seules les JSP et le JavaScript classique sont disponibles.

React 19 et TypeScript enrichissent les JSP et le tag layout. Les données du graphique proviennent de dashboard/data via TanStack Query. Les pages restent routées par Servlet, le chat utilise le client WebSocket natif existant. La projection JSON et les exports sont calculés côté serveur. Les scripts et styles sont servis localement. Le thème seul est conservé dans le stockage local.
