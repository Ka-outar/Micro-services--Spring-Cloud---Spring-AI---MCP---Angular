# Captures d'écran à produire

Enregistrez chaque capture dans ce dossier avec **exactement** ce nom : elles s'afficheront dans le README principal.
Utilisez des données fictives (comptes `client1`, `client2`, `conseiller1`).

| Fichier | Ce qu'il faut montrer |
|---|---|
| `01-keycloak-realm-utilisateurs.png` | Console Keycloak : realm `ebank`, liste des 3 utilisateurs et leurs rôles |
| `02-angular-depot-reference.png` | Angular, `client1` : récapitulatif puis message « Demande enregistrée » avec la référence |
| `03-angular-association-telegram.png` | Page Telegram avec le code `/link ...` puis « Compte Telegram associé » |
| `04-telegram-depot-confirmation.png` | Conversation Telegram : montant, durée, récapitulatif, « oui », référence renvoyée |
| `05-client-mes-demandes-deux-canaux.png` | *Mes demandes* de `client1` : une demande « Application web » et une « Telegram » |
| `06-conseiller-liste-demandes.png` | Page *Demandes* du conseiller avec les deux demandes de `client1` |
| `07-conseiller-decision-telegram.png` | Traitement de la demande Telegram (motif saisi) |
| `08-conseiller-dashboard.png` | Tableau de bord après la décision (compteurs, délai moyen, répartition par canal) ; idéalement une seconde capture avec le filtre de période |
| `09-client-statut-mis-a-jour.png` | *Mes demandes* de `client1` : statut et motif mis à jour |
| `10-droits-autre-client-403.png` | Postman ou script : `client2` lit la demande de `client1` -> 403 |
| `11-droits-dashboard-decision-403.png` | Postman ou script : un client sur `/dashboard` et `/accept` -> 403 |
| `12-telegram-interrompu-aucune-demande.png` | Conversation Telegram interrompue avant « oui », puis *Mes demandes* sans nouvelle ligne |
| `13-kafka-ui-messages.png` | Kafka UI : topic `credit.request.decided`, message avec sa clé (la référence) |
| `14-notification-apres-redemarrage.png` | `notification-service` arrêté, décision prise, redémarrage, puis notification visible dans Angular |
| `15-rejeu-aucun-doublon.png` | Après « Rejouer l'événement » : une seule notification pour la référence (et le log du service : « deja traite ») |
| `16-extension-suivi-telegram.png` | Telegram : « Où en sont mes demandes ? » avec la liste de ses propres demandes |
| `17-script-scenarios-pass.png` | Sortie du script `.\scripts\demo-scenario.ps1` avec tous les `[PASS]` |

Ordre conseillé : suivre les scénarios de la section 5 du README, une capture par étape.
