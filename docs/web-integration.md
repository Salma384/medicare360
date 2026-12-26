# Intégration E2

GET /medicare/dashboard et /medicare/dashboard/data partagent session OIDC, rôles et cache. Paramètres facultatifs clinic et doctor (ID positif), service (libellé), start et end (ISO ensemble, 366 jours inclus maximum), refresh=true et export=pdf ou xlsx. 400 en cas de filtre invalide, 403 si rôle interdit. Les compteurs sont agrégés. Les données restreintes sont omises des exports et du JSON.

F-06 à F-08 permettent le calcul par créneau réservé, date et médecin. Personnel.login est comparé au principal comme dans AgendaService. Aucune relation de Medecin à une clinique ou à un service. La spécialité ne remplace pas le service. Ces deux filtres nécessitent les relations E1/E4. Aucun modèle F-11 ou CIM-10 utilisable. Ne pas compter les RDV comme consultations.

F-28 exige un lien fiable patient / principal et une indication de téléconsultation, absents de Patient et RendezVous. DefaultTeleconsultationAppointmentProvider reste fermé. Pour E1, fournir le statut, le créneau, le login médecin et la propriété patient vérifiée pour findAuthorizedAppointment et findUpcomingForPatient. Le chat F-29 utilise ensuite le rendez-vous actif EN_COURS et vérifie les participants. Aucune session de démonstration.

E3 doit fournir GET /api/v1/billing/revenue?start=…&end=… et GET /api/v1/pharmacy/stock-outs avec client_credentials. Le stock est un état actuel. Les requêtes de périmètre fin restent indisponibles tant que ces API ne garantissent pas les filtres. Configurer les variables des clients REST et du fournisseur de jetons côté serveur uniquement.
