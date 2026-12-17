# EBank : microservices Spring Cloud et agent IA (MCP)

Projet de synthèse du cours Systèmes Distribués.

| Service | Port | Rôle |
|---|---|---|
| discovery-service | 8761 | Annuaire Eureka |
| customer-service | 8056 | Gestion des clients |
| ebank-service | 8057 | Gestion des comptes bancaires |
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
