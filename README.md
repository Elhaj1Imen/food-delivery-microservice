# 🍽️ Plateforme de livraison de repas : architecture microservices

Plateforme de commande et de livraison de repas (type *Uber Eats* / *Glovo*) construite en **microservices** avec **Spring Boot**, **Spring Cloud** (Eureka + Gateway) et **Apache Kafka** pour la communication asynchrone entre services.

> Projet réalisé dans le cadre d'un projet d'intégration (package `com.pi`).

---

## 📑 Table des matières

1. [Vue d'ensemble](#-vue-densemble)
2. [Architecture](#-architecture)
3. [Stack technique](#-stack-technique)
4. [Structure du dépôt](#-structure-du-dépôt)
5. [Description des services](#-description-des-services)
6. [Communication asynchrone (Kafka)](#-communication-asynchrone-kafka)
7. [Cycle de vie d'une commande](#-cycle-de-vie-dune-commande)
8. [Prérequis](#-prérequis)
9. [Installation et lancement](#-installation-et-lancement)
10. [Référence de l'API REST](#-référence-de-lapi-rest)
11. [Exemples d'utilisation (scénario complet)](#-exemples-dutilisation-scénario-complet)
12. [Gestion des erreurs](#-gestion-des-erreurs)
13. [Configuration](#-configuration)
14. [État d'avancement](#-état-davancement)
15. [Points d'attention et pistes d'amélioration](#-points-dattention-et-pistes-damélioration)

---

## 🔎 Vue d'ensemble

Le système est découpé en services indépendants, chacun avec **sa propre base de données MySQL** (pattern *database per service*) :

| Service | Rôle | Port | Base de données |
|---|---|---|---|
| **RegistryService** | Annuaire de services (Eureka Server) | `8761` | - |
| **Gateway** | Point d'entrée unique (API Gateway) | `9090` | - |
| **OrderService** | Gestion des commandes et de leur cycle de vie | `8081` | `dbOrder` |
| **RestaurantService** | Gestion des restaurants et de leurs menus, validation des commandes | `8084` | `dbRestaurant` |
| **CourtierService** | Gestion des livreurs (courtiers), disponibilité et position GPS | `8085` | `dbCourtier` |
| **KitchenService** | *(prévu)* Gestion des tickets de cuisine | `8082` | - |
| **DeliveryService** | *(prévu)* Gestion des livraisons | `8086` | - |

Les clients ne parlent qu'à la **Gateway** (`http://localhost:9090`), qui redirige les requêtes vers le bon service.

---

## 🏗️ Architecture

```mermaid
flowchart LR
    Client([Client / Postman / Front])

    subgraph Infra[Infrastructure]
        GW[Gateway<br/>:9090]
        EU[RegistryService<br/>Eureka :8761]
        K[(Apache Kafka<br/>:9092)]
    end

    subgraph Services[Services métier]
        OS[OrderService<br/>:8081]
        RS[RestaurantService<br/>:8084]
        CS[CourtierService<br/>:8085]
        KS[KitchenService<br/>:8082 - prévu]
        DS[DeliveryService<br/>:8086 - prévu]
    end

    DB1[(MySQL<br/>dbOrder)]
    DB2[(MySQL<br/>dbRestaurant)]
    DB3[(MySQL<br/>dbCourtier)]

    Client --> GW
    GW -- /orders/** --> OS
    GW -- /restaurants/** --> RS
    GW -- /courtiers/** --> CS
    GW -. /tickets/** .-> KS
    GW -. /deliveries/** .-> DS

    OS -- order-topic --> K
    K -- order-topic --> RS
    RS -- order-result-topic --> K
    K -- order-result-topic --> OS

    OS --- DB1
    RS --- DB2
    CS --- DB3

    OS -.-> EU
    RS -.-> EU
    CS -.-> EU
    GW -.-> EU
```

- **Flèches pleines** : appels HTTP et messages Kafka effectivement implémentés.
- **Flèches pointillées** : enregistrement auprès d'Eureka, et routes déclarées dans la Gateway pour des services pas encore développés.

---

## 🧰 Stack technique

| Domaine | Technologie |
|---|---|
| Langage | **Java 17** |
| Framework | **Spring Boot** (3.5.0 pour Restaurant et Courtier, 4.1.2 pour Order, Gateway et Registry) |
| Cloud | **Spring Cloud** (2025.0.0 / 2025.1.4) : Netflix Eureka, Spring Cloud Gateway Server WebMVC |
| Messagerie | **Apache Kafka** via `spring-kafka` |
| Persistance | **Spring Data JPA** / Hibernate, **MySQL** (`mysql-connector-j`) |
| Validation | Jakarta Bean Validation (`spring-boot-starter-validation`) |
| Productivité | **Lombok** |
| Build | **Maven** (wrapper `mvnw` fourni pour Gateway, Order et Registry) |

---

## 📁 Structure du dépôt

```
microservice/
├── RegistryService/RegistryService/          # Eureka Server
├── Gateway/Gateway/                          # API Gateway
├── OrderService_order-result/OrderService/   # Service des commandes
├── RestaurantService_order-result/RestaurantService/  # Service restaurants & menus
├── CourtierService (1)/CourtierService/      # Service des livreurs
├── KitchenService/KitchenService/            # (vide : projet IDE uniquement)
└── DeliveryService/DeliveryService/          # (vide : projet IDE uniquement)
```

Organisation interne type d'un service (exemple `RestaurantService`) :

```
src/main/java/com/pi/RestaurantService/
├── Restaurant.java, Menu.java                # Entités JPA
├── RestaurantRepository.java, MenuRepository.java
├── RestaurantService.java                    # Logique métier
├── RestaurantController.java                 # API REST
├── RestaurantServiceApplication.java         # Point d'entrée
├── config/                                   # Configuration Kafka (producer/consumer)
├── messaging/                                # Messages et listener Kafka
└── exception/                                # Exceptions métier + GlobalExceptionHandler
```

---

## 🧩 Description des services

### 1. RegistryService (Eureka Server), port `8761`

Annuaire où chaque service s'enregistre au démarrage. Annoté `@EnableEurekaServer`. Il ne s'enregistre pas lui-même (`register-with-eureka: false`, `fetch-registry: false`).

Tableau de bord : <http://localhost:8761>

### 2. Gateway, port `9090`

Point d'entrée unique basé sur **Spring Cloud Gateway Server WebMVC**. Routes configurées dans `application.yaml` :

| Préfixe | Service cible | URI |
|---|---|---|
| `/orders/**` | OrderService | `http://localhost:8081` |
| `/tickets/**` | KitchenService *(prévu)* | `http://localhost:8082` |
| `/restaurants/**` | RestaurantService | `http://localhost:8084` |
| `/courtiers/**` | CourtierService | `http://localhost:8085` |
| `/deliveries/**` | DeliveryService *(prévu)* | `http://localhost:8086` |

### 3. OrderService, port `8081`

Cœur métier du système. Gère la création, la modification, l'annulation et la progression des commandes.

**Modèle de données**

| Entité | Champs principaux |
|---|---|
| `Order` (table `orders`) | `id`, `quantite`, `idMenu`, `status`, `statusReason`, `consumerId`, `restaurantId`, `lineItems`, `deliveryInfo` |
| `OrderLineItems` | `id`, `quantite`, `idMenu` |
| `DeliveryInfo` | `id`, `deliveryTime`, `deliveryAdress` |

Relations : `Order` 1—N `OrderLineItems` (clé étrangère `idOrder`, cascade `ALL`, `orphanRemoval`) et `Order` 1—1 `DeliveryInfo` (cascade `ALL`).

**Statuts** (`OrderStatus`) : `created`, `accepted`, `canceled`, `ready`.

**Rôle Kafka** : producteur sur `order-topic`, consommateur sur `order-result-topic` (groupe `order`).

### 4. RestaurantService, port `8084`

Gère les restaurants et leurs menus, **et valide automatiquement les commandes** reçues via Kafka.

**Modèle de données**

| Entité | Champs | Validations |
|---|---|---|
| `Restaurant` (table `adresse`) | `id`, `numero`, `nom`, `rue`, `cite`, `ville`, `menus` | tous les champs texte obligatoires (`@NotBlank`) |
| `Menu` | `id`, `nom`, `prix`, `restaurant` | `nom` non vide, `prix` non nul et `> 0` |

Règles métier :
- Un restaurant est **unique par couple (nom, ville)**, insensible à la casse.
- Un menu est **unique par nom au sein d'un restaurant**, insensible à la casse.
- Supprimer un restaurant supprime ses menus (cascade + `orphanRemoval`).
- Filtrage possible par `ville` et/ou `cite`.

**Rôle Kafka** : consommateur sur `order-topic` (groupe `restaurant`), producteur sur `order-result-topic`.

### 5. CourtierService, port `8085`

Gère les livreurs (« courtiers »), leur disponibilité et leur position GPS.

**Modèle de données**

| Entité | Champs | Validations |
|---|---|---|
| `Courtier` | `cin` (clé primaire), `nom`, `telephone`, `disponible` (défaut `true`), `location` | CIN : exactement **8 chiffres** ; téléphone : `+?` puis **8 à 15 chiffres** |
| `Location` | `id`, `longitude`, `latitude` | longitude ∈ [-180 ; 180], latitude ∈ [-90 ; 90] |

La position est mise à jour via un endpoint dédié, prévu pour être appelé à chaque nouvelle livraison.

### 6. KitchenService et DeliveryService

Les dossiers existent et les routes Gateway sont déclarées (`/tickets/**` → `8082`, `/deliveries/**` → `8086`), mais **aucun code source n'est présent** pour le moment (voir [État d'avancement](#-état-davancement)).

---

## 📨 Communication asynchrone (Kafka)

Les services `OrderService` et `RestaurantService` dialoguent par événements, sans appel HTTP direct entre eux.

| Topic | Producteur | Consommateur | Groupe |
|---|---|---|---|
| `order-topic` | OrderService | RestaurantService | `restaurant` |
| `order-result-topic` | RestaurantService | OrderService | `order` |

La clé de chaque message Kafka est l'identifiant de la commande (`orderId`). Le format est du **JSON**.

**Message `OrderCreatedEventMessage`** (Order → Restaurant)

```json
{
  "orderId": 1,
  "restaurantId": 3,
  "menuIds": [10, 12],
  "status": "created"
}
```

**Message `OrderResultEventMessage`** (Restaurant → Order)

```json
{
  "orderId": 1,
  "restaurantId": 3,
  "valid": true,
  "reason": "OK",
  "status": "accepted"
}
```

**Règles de validation côté Restaurant** (`OrderEventListener`), appliquées dans cet ordre :

1. Le restaurant doit exister, sinon `Restaurant introuvable : <id>`.
2. La commande doit contenir au moins un menu, sinon `Aucun menu dans la commande`.
3. Chaque menu doit appartenir à ce restaurant, sinon `Menus introuvables dans ce restaurant : [ids]`.

Si tout est valide : `valid = true`, `reason = "OK"`, `status = "accepted"`. Sinon : `valid = false`, `status = "canceled"`.

> ℹ️ Les deux services définissent chacun leur propre classe de message (mêmes champs). Les désérialiseurs sont configurés pour **ignorer le nom de classe Java** présent dans les en-têtes Kafka, ce qui évite d'avoir à partager un module commun.

---

## 🔄 Cycle de vie d'une commande

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant G as Gateway
    participant O as OrderService
    participant K as Kafka
    participant R as RestaurantService

    C->>G: POST /orders
    G->>O: POST /orders
    O->>O: Enregistre la commande (status = created)
    O-->>C: 201 Created (status = created)
    O->>K: order-topic (OrderCreatedEventMessage)
    K->>R: order-topic
    R->>R: Vérifie restaurant + menus
    R->>K: order-result-topic (OrderResultEventMessage)
    K->>O: order-result-topic
    O->>O: status = accepted ou canceled (+ statusReason)
```

**Diagramme d'états**

```mermaid
stateDiagram-v2
    [*] --> created: POST /orders
    created --> accepted: Restaurant valide (Kafka) ou PUT /accept
    created --> canceled: Restaurant refuse (Kafka) ou PUT /cancel
    accepted --> ready: PUT /ready
    accepted --> canceled: PUT /cancel
    ready --> [*]
    canceled --> [*]
```

**Règles de transition** (`OrderService`) :

| Action | Condition | Sinon |
|---|---|---|
| Réponse Restaurant (Kafka) | La commande doit être en `created` (sinon ignorée) | aucun effet |
| `PUT /orders/{id}/accept` | statut `created` | `409 Conflict` |
| `PUT /orders/{id}/ready` | statut `accepted` | `409 Conflict` |
| `PUT /orders/{id}/cancel` | statut différent de `ready` | `409 Conflict` |
| `PUT /orders/{id}` (modification) | statut différent de `canceled` | `409 Conflict` |

> La création enregistre d'abord la commande en base **puis** envoie le message Kafka (pas de `@Transactional` volontairement), pour garantir que la commande existe avant que le restaurant ne réponde.

---

## ✅ Prérequis

- **JDK 17** ou supérieur
- **Maven 3.9+** (ou utiliser le wrapper `./mvnw` quand il est fourni)
- **MySQL 8** accessible sur le port **3307** (utilisateur `root`, mot de passe `root`)
- **Apache Kafka** accessible sur **localhost:9092**
- Un client HTTP (cURL, Postman, Insomnia, etc.)

### Démarrer MySQL et Kafka rapidement avec Docker (suggestion)

Aucun fichier Docker n'est fourni dans le projet ; voici des commandes équivalentes à la configuration attendue :

```bash
# MySQL sur le port 3307 (root / root)
docker run -d --name mysql-pi \
  -p 3307:3306 \
  -e MYSQL_ROOT_PASSWORD=root \
  mysql:8

# Kafka (mode KRaft, un seul nœud) sur le port 9092
docker run -d --name kafka-pi \
  -p 9092:9092 \
  apache/kafka:latest
```

Les bases `dbOrder`, `dbRestaurant` et `dbCourtier` sont créées automatiquement (`createDatabaseIfNotExist=true`) et les tables par Hibernate (`ddl-auto: update`). Les topics Kafka sont créés automatiquement au premier envoi (comportement par défaut du broker).

---

## 🚀 Installation et lancement

### 1. Récupérer le projet

```bash
git clone <url-du-depot>
cd microservice
```

### 2. Ordre de démarrage recommandé

1. MySQL et Kafka
2. **RegistryService**
3. **RestaurantService**, **OrderService**, **CourtierService** (ordre indifférent)
4. **Gateway**

### 3. Lancer chaque service

Depuis le dossier de chaque service :

```bash
# 1. Registry (Eureka)
cd RegistryService/RegistryService
./mvnw spring-boot:run

# 2. Restaurant
cd RestaurantService_order-result/RestaurantService
mvn spring-boot:run

# 3. Order
cd OrderService_order-result/OrderService
./mvnw spring-boot:run

# 4. Courtier
cd "CourtierService (1)/CourtierService"
mvn spring-boot:run

# 5. Gateway
cd Gateway/Gateway
./mvnw spring-boot:run
```

> Sous Windows, utilisez `mvnw.cmd` à la place de `./mvnw`. Les services `RestaurantService` et `CourtierService` ne contiennent pas de wrapper Maven : utilisez `mvn` directement.

Chaque projet peut aussi être ouvert dans **IntelliJ IDEA** (fichiers `.idea` présents) et lancé via sa classe `*Application`.

### 4. Vérifier que tout fonctionne

- Eureka : <http://localhost:8761> → `ORDER-SERVICE`, `RESTAURANTSERVICE`, `COURTIERSERVICE` et `GATEWAY` doivent apparaître.
- Test via la Gateway : `curl http://localhost:9090/restaurants` doit renvoyer `[]`.

### Compiler / empaqueter

```bash
mvn clean package            # dans le dossier d'un service
java -jar target/<NomService>-0.0.1-SNAPSHOT.jar
```

---

## 📚 Référence de l'API REST

Toutes les URL ci-dessous sont à appeler **via la Gateway** : `http://localhost:9090`.

### 🛒 Commandes (`/orders`)

| Méthode | Endpoint | Description | Codes |
|---|---|---|---|
| `POST` | `/orders` | Crée une commande (statut `created`) et déclenche la validation Kafka | `201` |
| `GET` | `/orders` | Liste toutes les commandes | `200` |
| `GET` | `/orders/{id}` | Détail d'une commande | `200`, `404` |
| `PUT` | `/orders/{id}` | Révise la commande (consommateur, restaurant, lignes, livraison) | `200`, `404`, `409` |
| `PUT` | `/orders/{id}/accept` | Accepte manuellement une commande `created` | `200`, `404`, `409` |
| `PUT` | `/orders/{id}/ready` | Marque une commande `accepted` comme prête | `200`, `404`, `409` |
| `PUT` | `/orders/{id}/cancel` | Annule la commande (impossible si `ready`) | `200`, `404`, `409` |

**Corps de `POST /orders`**

```json
{
  "consumerId": 1,
  "restaurantId": 1,
  "lineItems": [
    { "idMenu": 1, "quantite": 2 },
    { "idMenu": 2, "quantite": 1 }
  ],
  "deliveryInfo": {
    "deliveryTime": 30,
    "deliveryAdress": 12
  }
}
```

Les champs `status`, `statusReason` et `id` envoyés par le client sont ignorés à la création (le statut est forcé à `created`).

### 🏪 Restaurants (`/restaurants`)

| Méthode | Endpoint | Description | Codes |
|---|---|---|---|
| `POST` | `/restaurants` | Crée un restaurant (menus optionnels inclus) | `201`, `400`, `409` |
| `GET` | `/restaurants` | Liste ; filtres optionnels `?ville=` et `?cite=` | `200` |
| `GET` | `/restaurants/{id}` | Détail d'un restaurant | `200`, `404` |
| `PUT` | `/restaurants/{id}` | Modifie les informations du restaurant | `200`, `400`, `404`, `409` |
| `DELETE` | `/restaurants/{id}` | Supprime le restaurant et ses menus | `204`, `404` |
| `POST` | `/restaurants/{restaurantId}/menus` | Ajoute un menu | `201`, `400`, `404`, `409` |
| `GET` | `/restaurants/{restaurantId}/menus` | Liste les menus | `200`, `404` |
| `GET` | `/restaurants/{restaurantId}/menus/{menuId}` | Détail d'un menu | `200`, `404` |
| `PUT` | `/restaurants/{restaurantId}/menus/{menuId}` | Modifie un menu | `200`, `400`, `404`, `409` |
| `DELETE` | `/restaurants/{restaurantId}/menus/{menuId}` | Supprime un menu | `204`, `404` |

**Corps de `POST /restaurants`**

```json
{
  "numero": "12",
  "nom": "Chez Ali",
  "rue": "Avenue Habib Bourguiba",
  "cite": "Cité Ennasr",
  "ville": "Tunis",
  "menus": [
    { "nom": "Couscous", "prix": 18.5 }
  ]
}
```

**Corps de `POST /restaurants/{id}/menus`**

```json
{ "nom": "Pizza Margherita", "prix": 12.0 }
```

### 🛵 Courtiers (`/courtiers`)

| Méthode | Endpoint | Description | Codes |
|---|---|---|---|
| `POST` | `/courtiers` | Crée un courtier | `201`, `400`, `409` |
| `GET` | `/courtiers` | Liste ; filtre optionnel `?disponible=true\|false` | `200`, `400` |
| `GET` | `/courtiers/{cin}` | Détail d'un courtier | `200`, `404` |
| `PUT` | `/courtiers/{cin}` | Modifie nom, téléphone, disponibilité (le CIN du corps doit égaler celui de l'URL) | `200`, `400`, `404` |
| `PUT` | `/courtiers/{cin}/location` | Met à jour la position GPS | `200`, `400`, `404` |
| `PUT` | `/courtiers/{cin}/availability?disponible=true` | Change la disponibilité | `200`, `400`, `404` |
| `DELETE` | `/courtiers/{cin}` | Supprime le courtier | `204`, `404` |

**Corps de `POST /courtiers`**

```json
{
  "cin": "12345678",
  "nom": "Mohamed Ben Salah",
  "telephone": "+21620123456",
  "disponible": true,
  "location": { "latitude": 36.8065, "longitude": 10.1815 }
}
```

**Corps de `PUT /courtiers/{cin}/location`**

```json
{ "latitude": 36.8100, "longitude": 10.1700 }
```

---

## 🧪 Exemples d'utilisation (scénario complet)

### Étape 1. Créer un restaurant avec deux menus

```bash
curl -X POST http://localhost:9090/restaurants \
  -H "Content-Type: application/json" \
  -d '{
        "numero": "12", "nom": "Chez Ali", "rue": "Avenue Habib Bourguiba",
        "cite": "Cité Ennasr", "ville": "Tunis",
        "menus": [
          { "nom": "Couscous", "prix": 18.5 },
          { "nom": "Brik", "prix": 4.0 }
        ]
      }'
```

Notez l'`id` du restaurant et les `id` des menus dans la réponse.

### Étape 2. Créer un courtier

```bash
curl -X POST http://localhost:9090/courtiers \
  -H "Content-Type: application/json" \
  -d '{
        "cin": "12345678", "nom": "Mohamed Ben Salah", "telephone": "+21620123456",
        "location": { "latitude": 36.8065, "longitude": 10.1815 }
      }'
```

### Étape 3. Passer une commande valide

```bash
curl -X POST http://localhost:9090/orders \
  -H "Content-Type: application/json" \
  -d '{
        "consumerId": 1, "restaurantId": 1,
        "lineItems": [ { "idMenu": 1, "quantite": 2 }, { "idMenu": 2, "quantite": 1 } ],
        "deliveryInfo": { "deliveryTime": 30, "deliveryAdress": 12 }
      }'
```

La réponse immédiate contient `"status": "created"`.

### Étape 4. Constater la validation asynchrone

Après une seconde environ :

```bash
curl http://localhost:9090/orders/1
```

→ `"status": "accepted"` et `"statusReason": "OK"`.

### Étape 5. Faire avancer la commande

```bash
curl -X PUT http://localhost:9090/orders/1/ready     # accepted → ready
```

### Cas d'échec : menu inexistant

Une commande avec `"idMenu": 999` passe en `canceled` avec :

```json
{ "status": "canceled", "statusReason": "Menus introuvables dans ce restaurant : [999]" }
```

---

## 🚨 Gestion des erreurs

`RestaurantService` et `CourtierService` utilisent un `@RestControllerAdvice` qui renvoie un format JSON uniforme :

```json
{
  "timestamp": "2026-12-19T10:40:00.123Z",
  "status": 404,
  "error": "Not Found",
  "message": "Restaurant introuvable : 42",
  "path": "/restaurants/42"
}
```

Pour les erreurs de validation (`400`), un objet `errors` détaille les champs fautifs :

```json
{
  "status": 400,
  "message": "Données invalides",
  "errors": {
    "cin": "Le CIN doit contenir exactement 8 chiffres",
    "nom": "Le nom est obligatoire"
  }
}
```

| Code | Signification |
|---|---|
| `400` | Données invalides, corps JSON illisible, paramètre de type incorrect, CIN incohérent |
| `404` | Ressource introuvable (restaurant, menu, courtier, commande) |
| `409` | Doublon (restaurant, menu, courtier) ou transition de statut interdite (commande) |
| `500` | Erreur interne inattendue |

`OrderService` possède son propre gestionnaire pour les `ResponseStatusException` (même structure sans le détail des champs).

---

## ⚙️ Configuration

Paramètres principaux (fichiers `application.yml` / `application.yaml` de chaque service) :

| Service | Port | Base MySQL | Kafka | Eureka |
|---|---|---|---|---|
| RegistryService | 8761 | - | - | serveur |
| Gateway | 9090 | - | - | `${EUREKA_URI:http://localhost:8761/eureka}` |
| OrderService | 8081 | `localhost:3307/dbOrder` | `localhost:9092`, groupe `order` | `http://localhost:8761/eureka` |
| RestaurantService | 8084 | `localhost:3307/dbRestaurant` | `localhost:9092`, groupe `restaurant` | `${EUREKA_URI:...}` |
| CourtierService | 8085 | `localhost:3307/dbCourtier` | - | `${EUREKA_URI:...}` |

- Identifiants MySQL par défaut : `root` / `root`. **À changer hors environnement de développement.**
- `spring.jpa.hibernate.ddl-auto: update` : le schéma est créé et mis à jour automatiquement.
- `spring.jpa.show-sql: true` : les requêtes SQL sont affichées dans les logs.
- Pour pointer vers un autre Eureka (Restaurant, Courtier, Gateway) : définir la variable d'environnement `EUREKA_URI`.

---

## 📊 État d'avancement

| Composant | État |
|---|---|
| RegistryService | ✅ Fonctionnel (voir point d'attention sur sa configuration) |
| Gateway | ✅ Fonctionnel pour Order, Restaurant et Courtier |
| OrderService | ✅ CRUD, cycle de vie, Kafka producteur + consommateur |
| RestaurantService | ✅ CRUD restaurants et menus, validation des commandes via Kafka |
| CourtierService | ✅ CRUD, disponibilité, géolocalisation |
| KitchenService | ⏳ Non implémenté (dossier vide, route Gateway prête) |
| DeliveryService | ⏳ Non implémenté (dossier vide, route Gateway prête) |

---

## 🛠️ Points d'attention et pistes d'amélioration

Éléments relevés à la lecture du code, utiles à corriger ou à faire évoluer :

**À corriger**

1. **`RegistryService/application.yml`** : la valeur `defaultZone` contient une faute de frappe et des espaces parasites (`${eureke.instance.hostname} : ${server.port}`). Valeur conseillée : `http://${eureka.instance.hostname}:${server.port}/eureka`.
2. **Noms Eureka hétérogènes** : `OrderService` s'enregistre sous `order-service`, les autres sous `RestaurantService`, `CourtierService`, `Gateway`. Uniformiser faciliterait le routage par nom.
3. **Typo dans le modèle** : `DeliveryInfo.deliveryAdress` (au lieu de `deliveryAddress`) et type `Long` pour une adresse. Changer le nom casserait le contrat JSON existant.
4. **Table `adresse` pour l'entité `Restaurant`** : le nom ne correspond pas à l'entité (`@Table(name = "adresse")`).
5. **Versions de Spring Boot différentes** (3.5.0 vs 4.1.2) : harmoniser les services, notamment pour `JsonSerializer` (Restaurant) et `JacksonJsonSerializer` (Order).

**Améliorations possibles**

- **Gateway** : utiliser `lb://NOM-DU-SERVICE` (load balancing via Eureka) plutôt que des URL `localhost` en dur.
- **Order** : les champs `quantite` et `idMenu` de `Order` coexistent avec `lineItems` ; clarifier le modèle (le message Kafka agrège les deux). Utiliser des DTO plutôt que d'exposer directement les entités JPA.
- **Order** : ajouter une validation (`@Valid`) des entrées, comme dans Restaurant et Courtier.
- **Fiabilité Kafka** : pattern *Outbox*, gestion des erreurs et *Dead Letter Topic*, création explicite des topics (`NewTopic`).
- **Sécurité** : authentification (JWT / Keycloak) au niveau de la Gateway, secrets MySQL externalisés.
- **Conteneurisation** : `Dockerfile` par service et `docker-compose.yml` (MySQL, Kafka, services) pour un démarrage en une commande.
- **Observabilité** : exposer les endpoints Actuator (déjà en dépendance dans Order), logs centralisés, tracing distribué.
- **Tests** : seuls des tests de chargement de contexte vides existent ; ajouter des tests unitaires et d'intégration (Testcontainers pour MySQL et Kafka).
- **Hygiène du dépôt** : retirer les dossiers `.idea/` et `target/` du versionnage (compléter les `.gitignore` absents de Restaurant, Courtier et Registry).
- **Fonctionnel** : implémenter KitchenService (tickets de cuisine) et DeliveryService (affectation d'un courtier disponible le plus proche à partir de sa `Location`).

---

## 📝 Licence

Projet académique. Ajoutez ici la licence de votre choix (MIT, Apache 2.0, etc.) si vous le publiez.
