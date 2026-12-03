# TP5 : Sécuriser une architecture microservices Spring / Angular avec Keycloak (OAuth2 / OIDC)

**Auteure :** Laila Nineflas
**Projet :** `tp5-Oauth2-OIDC-Keycloak-laila-nineflas-bdcc`

Ce projet protège deux microservices Spring Boot (inventaire de produits et commandes) ainsi qu'un frontend Angular, grâce à **Keycloak**, qui authentifie les utilisateurs et délivre des jetons **JWT**. Les services Spring vérifient ces jetons, et Angular les envoie automatiquement à chaque requête.

> **Données sensibles :** les mots de passe, tokens et secrets réels sont remplacés par des marqueurs (`<MOT_DE_PASSE>`, `<ACCESS_TOKEN>`, `<CLIENT_SECRET>`). Ne publiez jamais ces valeurs : un access token copié reste utilisable jusqu'à son expiration.

---

## Sommaire

1. [Architecture](#1-architecture)
2. [Technologies](#2-technologies)
3. [Prérequis et lancement](#3-prérequis-et-lancement)
4. [Partie 1 : Keycloak](#4-partie-1--keycloak)
5. [Partie 2 : inventory-service et Angular](#5-partie-2--inventory-service-et-frontend-angular)
6. [Partie 3 : order-service](#6-partie-3--order-service)
7. [Difficultés rencontrées](#7-difficultés-rencontrées-et-solutions)
8. [Points à retenir](#8-points-à-retenir)
9. [Pour la suite](#9-pour-la-suite)

---

## 1. Architecture

![Architecture du projet](images/43.png)
![Flux d'authentification](images/44.png)

| Composant | Port | Rôle |
|---|---|---|
| **Keycloak** (realm `enset-bdcc-realme`) | 8180 | Authentification, utilisateurs, rôles, délivrance des tokens |
| **inventory-service** | 8087 | Gestion des produits, protégé par JWT |
| **order-service** | 8088 | Gestion des commandes, appelle l'inventaire via OpenFeign, protégé par JWT |
| **Frontend Angular** | 4200 | Redirection vers Keycloak pour la connexion, puis appels aux deux services avec le token |

Keycloak tourne sur le port `8180` car le port `8080` était déjà occupé par Jenkins.

**Flux :** Angular → Keycloak (login) → JWT → Angular → `order-service` (Bearer token) → `inventory-service` (même token transmis par Feign).

## 2. Technologies

- **Backend :** Java 21, Spring Boot 3.2.x, Spring Web, Spring Data JPA, H2, Lombok, OAuth2 Resource Server, OpenFeign, springdoc (Swagger), Eureka Client, Config Client
- **Frontend :** Angular (NgModule, sans SSR), Bootstrap, bootstrap-icons, `keycloak-angular`, `keycloak-js`
- **Sécurité :** Keycloak 26.8.2, OAuth2, OpenID Connect, JWT (RS256)
- **Outils de test :** Postman, éditeur HTTP d'IntelliJ, jwt.io

## 3. Prérequis et lancement

Ordre de démarrage :

```bash
# 1. Keycloak (depuis le dossier bin)
kc.bat start-dev --http-port=8180      # Windows
./kc.sh start-dev --http-port=8180     # Linux / macOS

# 2. inventory-service  (8087)
# 3. order-service      (8088)

# 4. Frontend Angular
cd frontend
npm install
ng serve                               # http://localhost:4200
```

Configuration clé des services (`application.properties`) :

```properties
spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8180/realms/enset-bdcc-realme/protocol/openid-connect/certs
```

Cette adresse doit correspondre exactement au realm et au port de Keycloak.

---

## 4. Partie 1 : Keycloak

### 4.1 Téléchargement et démarrage

Keycloak se télécharge depuis le site officiel (distribution ZIP), puis s'extrait. Le mode `start-dev` utilise une base H2 en fichier : suffisant pour le développement, pas pour la production.

![Téléchargement de Keycloak](images/1.png)

![Démarrage de Keycloak](images/2.png)

![Keycloak démarré](images/3.png)

### 4.2 Administrateur et console

Avec Keycloak 26, l'administrateur initial se définit par variables d'environnement avant le premier démarrage (`KC_BOOTSTRAP_ADMIN_USERNAME` et `KC_BOOTSTRAP_ADMIN_PASSWORD`). La console d'administration donne accès à toutes les fonctions de gestion.

![Création de l'administrateur](images/7.png)

![Connexion à la console](images/8.png)

![Console d'administration Keycloak](images/9.png)

### 4.3 Realm

Un **realm** regroupe les utilisateurs, rôles et clients qui partagent la même identité. Le realm créé s'appelle `enset-bdcc-realme`.

![Création du realm](images/10.png)

![Realm enset-bdcc-realme](images/11.png)

### 4.4 Client

Un **client** représente une application qui s'appuie sur Keycloak. Un client `app-test` a été créé pour les tests. Pour un frontend, il faut renseigner les **Valid redirect URIs** et les **Web origins** avec `http://localhost:4200`, sans quoi les appels sont bloqués.

![Création du client app-test](images/12.png)

![Paramètres du client](images/13.png)

![Capacités du client](images/14.png)

![Client créé](images/15.png)

### 4.5 Rôles

Deux rôles de royaume (**Realm roles**) sont créés : `USER` et `ADMIN`, en majuscules, car ils seront lus tels quels dans le token.

![Création du rôle USER](images/16.png)

![Création du rôle ADMIN](images/17.png)

![Liste des rôles](images/18.png)

### 4.6 Utilisateurs

Deux utilisateurs de test sont créés : `user1` et `user2`. Le mot de passe est défini dans l'onglet **Credentials**, avec **Temporary** désactivé.

![Création d'un utilisateur](images/19.png)

![Utilisateur créé](images/21.png)

![Définition du mot de passe](images/22.png)

![Liste des utilisateurs](images/23.png)

### 4.7 Affectation des rôles

| Utilisateur | Rôles | Accès |
|---|---|---|
| `user1` | `USER` | Commandes, clients |
| `user2` | `USER` + `ADMIN` | Commandes, clients et produits |

![Role mapping](images/24.png)

![Affectation du rôle USER](images/25.png)

![Affectation des rôles à user2](images/26.png)

![Rôles de user2](images/27.png)

### 4.8 Grant `password`

Une requête `POST` en `application/x-www-form-urlencoded` vers le **token endpoint** contient `grant_type=password`, `username`, `password` et `client_id`. L'adresse du token endpoint est indiquée dans **Realm settings > Endpoints**.

![Endpoints du realm](images/28.png)

![Requête Postman](images/29.png)

![Requête de token dans Postman](images/30.png)

![Paramètres du body](images/31.png)

Le grant `password` exige l'option **Direct access grants** sur le client, sinon Keycloak répond `unauthorized_client`.

![Direct access grants](images/32.png)

La réponse contient un `access_token` (valide 300 s) et un `refresh_token` (valide 1800 s).

![Réponse avec les tokens](images/33.png)

Le contenu de l'access token se lit sur **jwt.io** : expiration (`exp`), identifiant (`sub`), rôles dans `realm_access.roles`, informations de profil. La signature utilise RS256 ; le refresh token est signé en HMAC et ne contient ni rôles ni profil.

![Décodage du JWT](images/34.png)

![Claims du token](images/35.png)

![Rôles dans le token](images/36.png)

### 4.9 Grant `refresh_token`

Quand l'access token expire, on envoie le `refresh_token` avec `grant_type=refresh_token` : Keycloak renvoie un nouvel access token et un nouveau refresh token, sans redemander le mot de passe.

![Renouvellement du token](images/37.png)

### 4.10 Grant `client_credentials`

Ce grant sert à la communication **entre services**, sans utilisateur. Il faut activer **Client authentication** et **Service accounts roles**, puis récupérer le **Client secret** dans l'onglet **Credentials**.

![Client authentication](images/38.png)

![Credentials du client](images/39.png)

![Service accounts roles](images/40.png)

Une fois **Client authentication** activé, le grant `password` exige aussi le `client_secret`.

![Requête avec client_secret](images/41.png)

### 4.11 Options du realm

**Realm settings > Login** permet d'activer l'inscription, la réinitialisation du mot de passe, *Remember me*, la connexion par e-mail et la vérification de l'e-mail. Les **User Federation** délèguent les identités à LDAP / Active Directory, et les **Identity Providers** à GitHub, Google ou Facebook.

![Options du realm](images/42.png)

---

## 5. Partie 2 : inventory-service et frontend Angular

### 5.1 inventory-service

Entité `Product` (identifiant, nom, prix, quantité), `ProductRepository` (`JpaRepository`) et `ProductController` exposant `/api/products` et `/api/products/{id}`. Sans configuration, Spring Security protège toutes les routes (401).

![Accès refusé sans token](images/49.png)

La console H2 (`/h2-console`) doit être autorisée explicitement, avec les frames activées.

![Console H2](images/48.png)

### 5.2 Codes d'erreur

| Code | Signification |
|---|---|
| **401** | Non authentifié : pas de token, token invalide ou expiré |
| **403** | Authentifié, mais sans le droit demandé (rôle insuffisant) |

La protection CSRF est désactivée, car l'authentification est *stateless* (JWT) : sans cela, les `POST` recevraient un 403.

### 5.3 CORS

Le navigateur bloque les appels d'Angular (4200) vers Spring (8087) sans autorisation explicite.

![Erreur CORS](images/54.png)

`@CrossOrigin(origins = "*")` fonctionne sur une route publique mais ne suffit pas pour les routes protégées.

![CrossOrigin sur une route publique](images/55.png)

La bonne solution est un bean `CorsConfigurationSource`, utilisé avec `http.cors(Customizer.withDefaults())`. Les produits s'affichent alors dans Angular.

![Produits affichés dans Angular](images/56.png)

### 5.4 Frontend Angular

Projet généré avec `ng new` (NgModule, sans SSR), avec Bootstrap et bootstrap-icons déclarés dans `angular.json`.

![Création du projet Angular](images/45.png)

![Application Angular de départ](images/46.png)

![Installation de Bootstrap](images/47.png)

Une barre de navigation Bootstrap et un `<router-outlet>` affichent les pages, avec les composants `products` et `customers`.

![Barre de navigation](images/50.png)

![Composants générés](images/51.png)

Au départ, les pages s'affichent sans données.

![Page customers](images/52.png)

![Page products](images/53.png)

Pour le frontend, un client **public** `ecom-client-ang` est créé dans Keycloak : pas de **Client authentication**, car un secret serait visible par tout le monde dans le navigateur.

![Création du client Angular](images/57.png)

![Configuration du client Angular](images/58.png)

### 5.5 Tests des tokens depuis IntelliJ

Dans l'éditeur HTTP d'IntelliJ, on demande un token avec le grant `password`, puis avec le `refresh_token`.

![Grant password dans IntelliJ](images/59.png)

![Grant refresh_token dans IntelliJ](images/60.png)

Pour `client_credentials`, le client secret est récupéré dans les paramètres du client.

![Récupération du secret](images/61.png)

![Grant client_credentials dans IntelliJ](images/62.png)

La combinaison du refresh token et du client secret est aussi acceptée.

![Refresh token avec secret](images/63.png)

### 5.6 Sécurisation du backend avec JWT

`oauth2ResourceServer` est ajouté à la configuration, avec le `jwk-set-uri` qui indique où récupérer la clé publique de Keycloak. Sans token, `/api/products` répond 401 ; avec `Authorization: Bearer <ACCESS_TOKEN>`, la requête passe.

![Configuration du resource server](images/64.png)

![401 sans token](images/65.png)

![Accès avec token](images/66.png)

Un endpoint de test `/api/auth` renvoie l'objet `Authentication` pour vérifier les autorités réelles de l'utilisateur.

![Endpoint /api/auth](images/67.png)

### 5.7 Rôles et autorisations

Spring lit par défaut les autorités dans le claim `scope`, alors que Keycloak place les rôles dans `realm_access.roles` : un convertisseur personnalisé (`JwtAuthConverter`) est nécessaire.

![Règle sur le rôle ADMIN](images/68.png)

![Autorités affichées par /api/auth](images/69.png)

Avec `user1`, qui n'a pas le rôle `ADMIN`, l'accès à la liste des produits est refusé (403).

![403 pour user1](images/70.png)

```java
@GetMapping("/products")
@PreAuthorize("hasAuthority('ADMIN')")
public List<Product> productList() { /* ... */ }

@GetMapping("/products/{id}")
@PreAuthorize("hasAuthority('USER')")
public Product productById(@PathVariable String id) { /* ... */ }
```

Avec `@EnableMethodSecurity(prePostEnabled = true)` dans la configuration. Les rôles sont sensibles à la casse : `admin` ne correspond pas à `ADMIN`.

### 5.8 Keycloak côté Angular

`keycloak-angular` est initialisé avant le démarrage de l'application via `APP_INITIALIZER`. Le fichier `silent-check-sso.html` est placé dans `src/assets/`.

![Initialisation de Keycloak](images/72.png)

```ts
function initializeKeycloak(keycloak: KeycloakService) {
  return () =>
    keycloak.init({
      config: {
        url: 'http://localhost:8180',
        realm: 'enset-bdcc-realme',
        clientId: 'ecom-client-ang',
      },
      initOptions: {
        onLoad: 'check-sso',
        checkLoginIframe: false,
        silentCheckSsoRedirectUri: window.location.origin + '/assets/silent-check-sso.html',
      },
      enableBearerInterceptor: true,
    });
}
```

`enableBearerInterceptor: true` ajoute automatiquement le header `Authorization` à chaque requête HTTP.

### 5.9 Guard et routes protégées

Un `AuthGuard` (qui étend `KeycloakAuthGuard`) vérifie que l'utilisateur est connecté et qu'il possède les rôles demandés. Sinon, il est redirigé vers Keycloak.

![AuthGuard](images/73.png)

```ts
const routes: Routes = [
  { path: 'products',  component: Products,  canActivate: [AuthGuard], data: { roles: ['ADMIN'] } },
  { path: 'customers', component: Customers, canActivate: [AuthGuard], data: { roles: ['USER'] } },
  { path: 'orders',    component: Orders,    canActivate: [AuthGuard], data: { roles: ['USER'] } },
];
```

Une erreur 403 apparaît si le client Keycloak est configuré avec un secret : le client Angular doit rester public.

![403 avec un client confidentiel](images/74.png)

Un utilisateur non connecté qui ouvre une route protégée est redirigé vers la page de connexion Keycloak :

![Page de connexion Keycloak](images/75.png)

Une fois connecté avec un compte `ADMIN`, la liste des produits s'affiche :

![Liste des produits](images/76.png)

### 5.10 Navigation selon les rôles

La barre de navigation n'affiche que les liens autorisés (`keycloak.isUserInRole(...)`). C'est une aide d'interface : la vraie sécurité reste côté backend.

Avec `user2` (`USER` + `ADMIN`), les liens `products` et `customers` apparaissent :

![Navigation de user2](images/77.png)

Avec `user1` (`USER` seul), le lien `products` n'apparaît pas :

![Navigation de user1](images/78.png)

### 5.11 Formulaire de connexion, rôle par défaut et OTP

Dans **Realm settings > Login**, on active l'inscription, le mot de passe oublié, *Remember me* et la connexion par e-mail.

![Options de connexion](images/79.png)

![Options activées](images/80.png)

Le formulaire affiche alors les liens correspondants, et un nouvel utilisateur peut s'inscrire.

![Formulaire d'inscription](images/81.png)

Le rôle `USER` est défini comme rôle par défaut du realm : les nouveaux inscrits le reçoivent automatiquement.

![Rôle par défaut](images/82.png)

![Rôle du nouvel utilisateur](images/83.png)

**Double authentification (OTP) :** l'action requise **Configure OTP** affiche un QR code à scanner avec Google Authenticator. Keycloak et l'application calculent le même code à partir de la clé partagée et de l'heure (30 s par défaut).

![Action requise Configure OTP](images/84.png)

![QR code OTP](images/85.png)

La politique de mots de passe se règle dans **Authentication > Policies > Password policy**.

![Politique de mots de passe](images/86.png)

Les thèmes permettent de personnaliser la page de connexion.

![Thèmes](images/87.png)

### 5.12 Tests du frontend

| Test | Résultat attendu |
|---|---|
| Ouvrir `localhost:4200` sans être connecté | Interface visible, bouton Login |
| Cliquer sur `products` sans être connecté | Redirection vers Keycloak |
| Se connecter avec `user1` | Lien `customers` visible, pas `products` |
| Accéder à `/products` avec `user1` | Refus (rôle `ADMIN` requis) |
| Se connecter avec `user2` | Liens `products` et `customers` visibles |
| Afficher les produits avec `user2` | Liste affichée (token envoyé automatiquement) |
| Cliquer sur Logout | Déconnexion |

---

## 6. Partie 3 : order-service

### 6.1 Création du microservice

`order-service` (port 8088, base H2 `order-db`) reprend les conventions de l'inventaire et ajoute **OpenFeign** et **Swagger** (springdoc).

![Création de order-service](images/88.png)

### 6.2 Modèle de données

- `Order` : identifiant, date, état (`PENDING`, `CONFIRMED`, `CANCELLED`) et lignes de commande. La table s'appelle `orders`, car `order` est un mot réservé SQL.
- `ProductItem` : identifiant du produit, prix, quantité, référence vers la commande. L'attribut `product` est `@Transient` : il sert à afficher le détail récupéré dans l'inventaire.
- Relation bidirectionnelle, avec `@JsonProperty(access = WRITE_ONLY)` côté commande pour éviter une boucle JSON infinie.

Un `CommandLineRunner` crée cinq commandes contenant chacune les produits `P01`, `P02` et `P03`.

![Tables dans la console H2](images/89.png)

![Données de test](images/90.png)

### 6.3 Consultation des commandes

Les endpoints `/api/orders` et `/api/orders/{id}` renvoient les commandes. Au début, la réponse ne contient que les `productId`.

![Liste des commandes (JSON)](images/91.png)

![Détail d'une commande (JSON)](images/92.png)

Swagger permet aussi de tester les endpoints, à condition d'autoriser `/swagger-ui/**` et `/v3/api-docs/**`.

![Swagger UI](images/93.png)

### 6.4 Enrichissement avec les produits de l'inventaire

```java
@GetMapping("/orders")
public List<Order> findAllOrders() {
    List<Order> allOrders = orderRepository.findAll();
    allOrders.forEach(o -> o.getProductItems().forEach(pi ->
            pi.setProduct(inventoryRestClient.findProductById(pi.getProductId()))));
    return allOrders;
}
```

![Commandes avec produits](images/94.png)

![Détail avec produits](images/95.png)

![Détail dans Swagger](images/96.png)

### 6.5 Sécurisation de order-service

L'appel direct à `http://localhost:8088/api/orders` renvoie 401 : le navigateur n'envoie pas de token depuis la barre d'adresse.

![401 sur order-service](images/97.png)

Avec `Authorization: Bearer <ACCESS_TOKEN>`, la liste des commandes avec leurs produits est renvoyée.

![Obtention du token](images/98.png)

![Appel avec le token](images/99.png)

### 6.6 Transmission du token à inventory-service (Feign)

`order-service` doit transmettre le même token à `inventory-service`, sinon l'inventaire répond 401. Un intercepteur Feign s'en charge :

```java
@Component
public class FeignInterceptor implements RequestInterceptor {
    @Override
    public void apply(RequestTemplate template) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            template.header("Authorization", "Bearer " + jwtAuth.getToken().getTokenValue());
        }
    }
}
```

Le test `instanceof` évite une `ClassCastException` quand la requête entrante est anonyme.

### 6.7 Frontend : liste et détail des commandes

Le composant `orders` est protégé par le même guard (rôle `USER`).

![Composant orders](images/100.png)

Sans l'intercepteur qui transmet le token, la requête vers `http://localhost:8088/api/orders` échoue avec 401.

![401 sans token](images/103.png)

Une fois l'intercepteur Keycloak en place, la liste s'affiche avec le nombre de produits de chaque commande.

![Liste des commandes](images/101.png)

Les produits s'affichent aussi, car l'appel vers l'inventaire transmet le token.

![Produits des commandes](images/102.png)

Le bouton **Order Details** ouvre `/order-details/:id`, également protégé : date, état, produits, prix, quantités et total.

![Page de détail](images/104.png)

![Boutons Order Details](images/105.png)

![Détail d'une commande](images/106.png)

---

## 7. Difficultés rencontrées et solutions

| Erreur observée | Cause réelle | Solution |
|---|---|---|
| `Address already in use: 8080` | Jenkins occupe le port 8080 | Lancer Keycloak sur `8180` avec `--http-port=8180` |
| `unauthorized_client` dans Postman | Direct access grants désactivé | Cocher **Direct access grants** sur le client |
| `Failed to fetch` / CORS sur `/token` | Origine `localhost:4200` absente de **Web origins** | Renseigner Web origins et Valid redirect URIs |
| `401` sur `/api/products` avec un token | Token expiré (5 min) ou `jwk-set-uri` incorrect | Redemander un token ; vérifier port et realm |
| `403` avec un token valide | Casse des rôles (`ADMIN` vs `admin`) | Utiliser les rôles en majuscules dans `hasAuthority` |
| Liste produits vide après un clic | Mise à jour hors de la zone Angular | Utiliser `NgZone.run(...)` |
| `Table "ORDER" not found` | `order` est un mot réservé SQL | `@Table(name = "orders")` |
| `401` au démarrage d'order-service | Appel de l'inventaire au démarrage, sans token | Identifiants fixes `P01`, `P02`, `P03`, pas d'appel au démarrage |
| `Produit introuvable : P01` | Produits de l'inventaire avec des UUID aléatoires | Créer les produits avec des identifiants fixes |
| `ClassCastException: AnonymousAuthenticationToken` | Route en `permitAll()`, requête anonyme | Retirer la route de `permitAll()` ; `instanceof` dans l'intercepteur |
| `500` sur `/api/orders` | Feign reçoit un 403 de l'inventaire | Corriger la casse des rôles dans l'inventaire |
| `Can't configure anyRequest after itself` | Deux blocs `authorizeHttpRequests` avec `anyRequest()` | Un seul bloc, `anyRequest()` en dernier |
| `401` dans Angular sur `/api/orders` | Token non transmis (Angular ou Feign) | Vérifier `enableBearerInterceptor` et l'intercepteur Feign |

## 8. Points à retenir

- **Le token est la clé de tout.** Keycloak délivre le JWT, les services le vérifient avec la clé publique, et chaque appel entre services doit transmettre ce même token.
- **401 ≠ 403.** 401 : « je ne sais pas qui vous êtes ». 403 : « je sais qui vous êtes, mais vous n'avez pas le droit ».
- **Les rôles sont sensibles à la casse** (`ADMIN`, `USER`).
- **La sécurité côté frontend est une aide, pas une protection.** Seul le backend fait autorité.
- **Les routes publiques doivent être volontaires.** Chaque `permitAll()` doit être vérifié.
- **Tokens et secrets ne se partagent pas.** Les secrets de client restent côté serveur, jamais dans Angular.

## 9. Pour la suite

- Ajouter une couche **service** et des **DTO** pour séparer les entités des réponses JSON
- Ajouter **Spring Cloud Gateway**, **Eureka Discovery** et **Config Server**
- Remplacer les URL écrites en dur (`localhost:8087`) par le nom des services dans Feign
- Personnaliser le thème de la page de connexion Keycloak
- Configurer des identity providers (Google, GitHub, Facebook)

---

**Authour :** Laila Nineflas