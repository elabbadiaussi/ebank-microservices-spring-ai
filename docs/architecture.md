# Architecture

## Vue d'ensemble

```mermaid
flowchart LR
    U([Client ou conseiller]) --> A[Frontend Angular<br/>4200]
    T([Client sur Telegram]) <--> TG[API Telegram]
    K[Keycloak 8180<br/>comptes et rôles]

    A -- "connexion OIDC + PKCE" --> K
    A -- "REST + jeton" --> G[gateway-service<br/>9999]
    TG <-- "messages" --> B[ebank-bot<br/>8058]
    B -- "jeton du rôle BOT" --> K

    G --> C[credit-service<br/>8059]
    G --> N[notification-service<br/>8060]
    G --> CU[customer-service<br/>8056]
    G --> E[ebank-service<br/>8057]
    G --> B
    E -- OpenFeign --> CU

    B == "MCP + jeton" ==> C
    B == MCP ==> CU
    B == MCP ==> E

    C --> DC[(credit-db)]
    C -- "création et décision" --> KF{{Kafka<br/>credit-events}}
    KF -- "décision" --> N
    N --> DN[(notification-db)]
```

Les services s'enregistrent dans Eureka (`discovery-service`, 8761), que la gateway utilise pour les trouver.
La gateway, `credit-service` et `notification-service` vérifient chacun la signature du jeton avec les clés
publiques de Keycloak.

## Dépôt depuis Angular

```mermaid
sequenceDiagram
    actor Client
    participant A as Angular
    participant K as Keycloak
    participant G as Gateway
    participant C as credit-service
    participant F as Kafka
    Client->>A: ouvre l'application
    A->>K: connexion OIDC (PKCE)
    K-->>A: jeton avec le rôle CLIENT
    Client->>A: montant et durée, puis confirmation
    A->>G: POST /CREDIT-SERVICE/credits + jeton
    G->>C: requête + jeton
    C->>C: vérifie le rôle, enregistre la demande et l'événement
    C-->>A: référence, statut « En attente »
    C->>F: DEMANDE_CREEE (clé = référence)
```

## Dépôt depuis Telegram

```mermaid
sequenceDiagram
    actor Client
    participant A as Angular
    participant B as ebank-bot
    participant K as Keycloak
    participant C as credit-service
    participant F as Kafka
    Client->>A: crée un code (session connectée)
    A->>C: POST /telegram-link/code, via la gateway
    C-->>Client: code valable 10 minutes, une seule fois
    Client->>B: /start CODE
    B->>K: identifiants du compte technique
    K-->>B: jeton avec le rôle BOT
    B->>C: MCP associerTelegram
    Client->>B: « je voudrais 45000 sur 3 ans »
    B-->>Client: récapitulatif, boutons Confirmer et Annuler
    Note over B: brouillon en mémoire : sans confirmation, rien n'est créé
    Client->>B: Confirmer
    B->>C: MCP deposerDemandeCredit
    C->>C: mêmes contrôles que pour Angular, puis enregistrement
    C-->>B: référence
    B-->>Client: référence, statut « En attente »
    C->>F: DEMANDE_CREEE (clé = référence)
```

## Décision et notification

```mermaid
sequenceDiagram
    actor Conseiller
    participant C as credit-service
    participant D as credit-db
    participant F as Kafka
    participant N as notification-service
    actor Client
    Conseiller->>C: accepte ou refuse avec un motif, via la gateway
    C->>D: décision et événement dans la même transaction
    C->>F: DEMANDE_TRAITEE (clé = référence)
    F->>N: événement, même après un arrêt du service
    N->>N: eventId déjà connu ? ignoré, sinon enregistré
    Client->>N: consulte ses notifications, via la gateway
```
