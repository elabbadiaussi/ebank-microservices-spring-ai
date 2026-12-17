# EBank : microservices Spring Cloud et agent IA (MCP)

Projet de synthèse du cours Systèmes Distribués.

| Service | Port | Rôle |
|---|---|---|
| discovery-service | 8761 | Annuaire Eureka |
| customer-service | 8056 | Gestion des clients |
| ebank-service | 8057 | Gestion des comptes bancaires |
| ebank-bot | 8058 | Agent IA (Spring AI) |
| credit-service | 8059 | Demandes de crédit, événements Kafka, outils MCP |
| notification-service | 8060 | Notifications des décisions, sans doublon |
| gateway-service | 9999 | Point d'entrée unique |

Via la gateway, l'adresse commence par le nom du service enregistré dans Eureka :
`http://localhost:9999/CUSTOMER-SERVICE/customers`, `http://localhost:9999/EBANK-SERVICE/accounts`.

## Démarrage

Java 21 et Maven sont nécessaires.

```
mvn package
java -jar discovery-service/target/discovery-service-1.0.0.jar
```

Démarrer ensuite de la même façon les autres services, chacun dans son terminal.

- Eureka : http://localhost:8761
- Swagger-UI : http://localhost:8056/swagger-ui.html et http://localhost:8057/swagger-ui.html

### Agent IA

`ebank-bot` utilise OpenAI. La clé se lit dans la variable d'environnement `OPENAI_API_KEY` ; elle ne doit
jamais être écrite dans le code ni commitée. Sans clé, le profil `ollama` utilise un modèle local :

```
java -jar ebank-bot/target/ebank-bot-1.0.0.jar --spring.profiles.active=ollama
```

Test : http://localhost:8058/chat?query=Bonjour

### Telegram et Discord

Définir les variables d'environnement `TELEGRAM_BOT_TOKEN` et `DISCORD_BOT_TOKEN` avant de démarrer `ebank-bot`.
Un client sans token n'est pas démarré. Côté Discord, activer « Message Content Intent » dans la page du bot.

### Frontend Angular

Le dossier `angular-front` contient les pages Comptes, Clients et Chatbot. Une fois tous les services démarrés :

```
cd angular-front
npm install
npx ng serve
```

### Tests REST

Importer `postman/EBank.postman_collection.json` dans Postman. Les requêtes passent par la gateway.
