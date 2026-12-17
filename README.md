# EBank : microservices Spring Cloud et agent IA (MCP)

Projet de synthèse du cours Systèmes Distribués : gestion de clients et de comptes bancaires, chatbot IA,
et parcours sécurisé de demande de crédit depuis Angular ou Telegram.

**Schéma d'architecture : [docs/architecture.md](docs/architecture.md)**

| Service | Port | Rôle |
|---|---|---|
| discovery-service | 8761 | Annuaire Eureka |
| customer-service | 8056 | Gestion des clients, outils MCP |
| ebank-service | 8057 | Gestion des comptes bancaires, outils MCP |
| ebank-bot | 8058 | Agent IA (Spring AI), clients Telegram et Discord |
| credit-service | 8059 | Demandes de crédit, événements Kafka, outils MCP |
| notification-service | 8060 | Notifications des décisions, sans doublon |
| gateway-service | 9999 | Point d'entrée unique |
| angular-front | 4200 | Interface web |
| Keycloak | 8180 | Connexion et rôles |
| Kafka | 9092 | Événements de crédit |

## Lancement

Il faut Java 21 (`JAVA_HOME` défini), Docker et Node.js 22 ou plus récent. Les commandes sont pour PowerShell, à la racine du projet.
Maven n'a pas besoin d'être installé : `mvnw` le télécharge.

**1. Kafka et Keycloak**

```powershell
docker compose up -d
```

**2. Compilation et tests**

```powershell
.\mvnw package
```

**3. Services**, chacun dans sa fenêtre :

```powershell
foreach ($s in 'discovery-service','customer-service','ebank-service','credit-service','notification-service','gateway-service') { Start-Process java "-jar $s/target/$s-1.0.0.jar" }
```

**4. Chatbot**, quand les clients et les comptes apparaissent dans http://localhost:8761 :

```powershell
# avec OpenAI : la variable d'environnement OPENAI_API_KEY doit être définie
Start-Process java "-jar ebank-bot/target/ebank-bot-1.0.0.jar"
# ou sans clé, avec un modèle local (ollama pull qwen2.5:7b)
Start-Process java "-jar ebank-bot/target/ebank-bot-1.0.0.jar --spring.profiles.active=ollama"
```

**5. Interface web**

```powershell
cd angular-front
npm install
npx ng serve
```

Ouvrir http://localhost:4200. Il faut attendre environ une minute après le démarrage des services
pour que la gateway les trouve tous.

### Variables d'environnement

Aucun secret ne doit être écrit dans le code ni commité.

| Variable | Utilité |
|---|---|
| `OPENAI_API_KEY` | Chatbot avec OpenAI |
| `TELEGRAM_BOT_TOKEN` | Active le bot Telegram (token donné par @BotFather) |
| `DISCORD_BOT_TOKEN` | Active le bot Discord (cocher « Message Content Intent » dans la page du bot) |
| `EBANK_BOT_SECRET` | Secret du chatbot dans Keycloak, à définir pour Docker et pour `ebank-bot` |

## Comptes de démonstration

Créés au démarrage de Keycloak à partir de [keycloak/ebank-realm.json](keycloak/ebank-realm.json).
Ils servent seulement en développement.

| Utilisateur | Mot de passe | Rôle | Droits |
|---|---|---|---|
| mohamed | mohamed | CLIENT | Dépose des demandes, voit seulement les siennes |
| imane | imane | CLIENT | Idem |
| conseiller | conseiller | CONSEILLER | Traite les demandes, tableau de bord, clients, comptes, chatbot |

Console d'administration de Keycloak : http://localhost:8180 (admin / admin).
Le chatbot a son propre compte technique, de rôle `BOT`, seul autorisé à appeler les outils MCP de crédit.

## Configuration de Kafka

Kafka est lancé par [docker-compose.yml](docker-compose.yml) et écoute sur `localhost:9092`.
Une autre adresse se règle avec la variable `KAFKA_SERVERS`.

| Élément | Valeur |
|---|---|
| Topic | `credit-events`, créé au démarrage de `credit-service` |
| Clé | Référence de la demande, ce qui garde l'ordre de ses événements |
| Événements | `DEMANDE_CREEE`, `DEMANDE_TRAITEE` |
| Producteur | `credit-service` |
| Consommateur | `notification-service`, groupe `notification-service` |

- **Publication après l'enregistrement** : la demande et son événement sont écrits dans la même transaction,
  puis l'événement est envoyé à Kafka. Si Kafka est arrêté, il est envoyé plus tard.
- **Pas de doublon** : chaque événement a un `eventId` unique, clé primaire de la table des notifications.
  Un événement déjà traité est ignoré.

Voir les événements :

```powershell
docker exec ebank-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic credit-events --from-beginning --formatter-property print.key=true
```

## Associer Telegram

1. Créer un bot avec @BotFather, définir `TELEGRAM_BOT_TOKEN` puis démarrer `ebank-bot`.
2. Dans Angular, connecté comme client, ouvrir « Mes crédits » et cliquer sur « Créer un code ».
3. Envoyer au bot, en privé, le message affiché : `/start CODE`. Le code sert une seule fois, pendant 10 minutes.

Commandes du bot : `/credit` pour une demande, `/demandes` pour le suivi. Les phrases libres sont aussi
comprises, par exemple « je voudrais 45000 sur 3 ans ».

## Scénarios à tester

| # | Action | Résultat attendu |
|---|---|---|
| 1 | `mohamed` dépose une demande dans Angular et la confirme | Référence affichée, statut « En attente » |
| 2 | Commencer une demande sur Telegram et s'arrêter avant de confirmer | Aucune demande créée |
| 3 | Refaire la demande sur Telegram et confirmer | Référence donnée par le bot |
| 4 | Se connecter comme `conseiller` | Les deux demandes sont visibles, avec leur canal |
| 5 | Fermer la fenêtre de `notification-service`, puis accepter la demande Telegram avec un motif | Le tableau de bord est mis à jour |
| 6 | Se reconnecter comme `mohamed` | Statut « Acceptée » avec le motif |
| 7 | Relancer `notification-service` (commande ci-dessous) | La notification arrive |
| 8 | Rejouer le même événement (commande ci-dessous) | Toujours une seule notification |
| 9 | Se connecter comme `imane` | Aucune demande de `mohamed` n'est visible |
| 10 | Lancer la collection Postman | 403 pour un client sur le tableau de bord et la décision, 409 sur une demande déjà traitée |
| 11 | Extension : envoyer `/demandes` au bot | Statut et motif de chaque demande |

Relancer le consommateur :

```powershell
Start-Process java "-jar notification-service/target/notification-service-1.0.0.jar"
```

Rejouer une décision déjà reçue (une erreur `TimeoutException` s'affiche à la fin de la lecture, c'est normal) :

```powershell
docker exec ebank-kafka sh -c "/opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic credit-events --from-beginning --timeout-ms 8000 --formatter-property print.key=true | grep DEMANDE_TRAITEE | tail -1 | /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic credit-events --reader-property parse.key=true"
```

Le journal de `notification-service` affiche alors « déjà traité, ignoré ».

**Postman** : importer `postman/EBank.postman_collection.json` et lancer d'abord le dossier « Connexion »,
qui garde les jetons pour les autres requêtes.

**Swagger** : http://localhost:8056/swagger-ui.html et http://localhost:8057/swagger-ui.html

## Captures d'écran

| | |
|---|---|
| Connexion avec Keycloak<br>![](docs/captures/01-connexion-keycloak.png) | Confirmation avant le dépôt<br>![](docs/captures/02-confirmation-depot-angular.png) |
| Référence et code Telegram<br>![](docs/captures/03-demande-angular-et-code-telegram.png) | Les deux canaux chez le conseiller<br>![](docs/captures/04-conseiller-deux-canaux.png) |
| Décision avec motif<br>![](docs/captures/05-decision-conseiller.png) | Tableau de bord après la décision<br>![](docs/captures/06-tableau-de-bord.png) |
| Statuts dans l'espace client<br>![](docs/captures/07-statuts-espace-client.png) | Notification reçue<br>![](docs/captures/08-notification-client.png) |
| Comptes<br>![](docs/captures/09-comptes.png) | Clients<br>![](docs/captures/10-clients.png) |
| Chatbot<br>![](docs/captures/11-chatbot.png) | |

## Limite connue

Les clients, les comptes et le chatbot sont protégés par la gateway. Leurs ports directs (8056, 8057, 8058) ne demandent
pas de jeton : ils ne doivent pas être exposés hors de la machine. `credit-service` et `notification-service` vérifient
eux-mêmes le jeton.
