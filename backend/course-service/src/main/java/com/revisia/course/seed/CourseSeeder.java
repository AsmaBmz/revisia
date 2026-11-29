package com.revisia.course.seed;

import com.revisia.course.repository.CourseRepository;
import com.revisia.course.service.CourseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Cours de démonstration (ids 1 à 5) créés au premier démarrage : un vrai PDF est généré
 * pour chacun, son texte est extrait, et une image de couverture est dessinée.
 * Les ids d'enseignants correspondent au seed d'auth-service (1 = prof@revisia.dz).
 */
@Component
public class CourseSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CourseSeeder.class);

    private final CourseRepository courses;
    private final CourseService service;

    public CourseSeeder(CourseRepository courses, CourseService service) {
        this.courses = courses;
        this.service = service;
    }

    @Override
    public void run(String... args) throws Exception {
        if (courses.count() > 0) {
            return;
        }
        service.createDemo("Introduction à Angular", "Composants, data binding, services et routage.", ANGULAR, 1L, "Karim Benali");
        service.createDemo("Spring Boot et microservices", "Spring Boot, Eureka, Gateway, Config Server.", SPRING, 1L, "Karim Benali");
        service.createDemo("Services web : REST, GraphQL et gRPC", "Comparer les trois styles d'API.", WEB_SERVICES, 2L, "Nadia Haddad");
        service.createDemo("Bases de données relationnelles et SQL", "Modèle relationnel, requêtes, jointures, transactions.", SQL, 3L, "Yacine Meziane");
        service.createDemo("Protocole HTTP et sécurité web", "Méthodes HTTP, codes de statut, cookies, JWT, CORS.", HTTP, 1L, "Karim Benali");
        log.info("Seed course-service : {} cours créés", courses.count());
    }

    private static final String ANGULAR = """
            Angular est un framework open source développé par Google pour construire des applications web monopage (SPA). Il est écrit en TypeScript, un sur-ensemble typé de JavaScript qui est compilé en JavaScript exécutable par le navigateur.
            Une application Angular est organisée en composants. Un composant associe une classe TypeScript, un template HTML et des styles CSS. Il est déclaré avec le décorateur @Component, qui précise notamment son sélecteur, c'est-à-dire la balise HTML utilisée pour l'insérer dans un autre template. Depuis Angular 17, les composants sont autonomes (standalone) par défaut et déclarent eux-mêmes leurs dépendances dans la propriété imports.
            Le data binding relie la classe et le template. L'interpolation {{ valeur }} affiche une donnée. Le property binding [propriete]="expression" passe une valeur à un attribut ou à un composant enfant. L'event binding (click)="methode()" réagit à un événement utilisateur. Le two-way binding [(ngModel)] synchronise un champ de formulaire et une propriété dans les deux sens.
            Les composants communiquent entre eux : un parent transmet des données à un enfant via des entrées (input), et l'enfant prévient le parent via des sorties (output) qui émettent des événements.
            Les services contiennent la logique réutilisable, comme les appels HTTP. Ils sont annotés avec @Injectable et fournis par l'injection de dépendances : Angular crée une instance unique (singleton) lorsque le service est fourni dans root, puis l'injecte dans les composants qui en ont besoin, par le constructeur ou avec la fonction inject().
            Le module HttpClient permet d'appeler une API REST. Ses méthodes get, post, put et delete renvoient des Observables de la bibliothèque RxJS. Un Observable ne déclenche la requête que lorsqu'on s'y abonne avec subscribe. Les intercepteurs HTTP permettent d'ajouter automatiquement un en-tête, par exemple le jeton d'authentification, à toutes les requêtes.
            Le routeur Angular associe des URL à des composants. Les routes sont déclarées dans un tableau, et la balise router-outlet indique où afficher le composant de la route active. Les guards, comme canActivate, autorisent ou refusent l'accès à une route, par exemple si l'utilisateur n'est pas connecté.
            Les signals, introduits dans Angular 16, sont des valeurs réactives : signal() crée une valeur modifiable, computed() calcule une valeur dérivée, et le template se met à jour automatiquement quand un signal change.
            La nouvelle syntaxe de contrôle de flux remplace les directives structurelles : @if affiche un bloc sous condition, @for répète un bloc pour chaque élément d'une liste et exige une expression track pour identifier les éléments.
            """;

    private static final String SPRING = """
            Spring Boot simplifie la création d'applications Java basées sur le framework Spring. Il repose sur l'auto-configuration : en fonction des dépendances présentes (les starters), Spring Boot configure automatiquement les composants nécessaires, par exemple un serveur Tomcat embarqué pour spring-boot-starter-web.
            Le cœur de Spring est le conteneur d'inversion de contrôle (IoC). Les objets gérés par Spring sont appelés des beans. Les annotations @Component, @Service, @Repository et @RestController déclarent des beans, et Spring les injecte là où ils sont nécessaires, de préférence par le constructeur.
            Spring Data JPA permet d'accéder à une base de données relationnelle sans écrire d'implémentation : il suffit de déclarer une interface qui étend JpaRepository. Les méthodes comme findByEmail sont générées automatiquement à partir de leur nom. Les entités sont des classes annotées @Entity, avec un identifiant @Id.
            Une architecture en microservices découpe une application en petits services indépendants, chacun responsable d'un domaine métier et possédant sa propre base de données. Chaque service peut être développé, déployé et mis à l'échelle séparément. En contrepartie, le système devient distribué : il faut gérer la communication réseau, la découverte des services et la configuration.
            Spring Cloud fournit les briques techniques d'une architecture microservices. Le serveur Eureka est un annuaire de services : chaque microservice s'y enregistre au démarrage avec son nom et son adresse, et les autres le retrouvent par son nom plutôt que par une adresse fixe.
            Spring Cloud Gateway est la passerelle d'API : c'est le point d'entrée unique du système. Elle reçoit toutes les requêtes du client et les route vers le bon microservice selon le chemin de l'URL. C'est aussi l'endroit idéal pour la sécurité transverse, comme la vérification des jetons JWT, ou pour la configuration CORS.
            Spring Cloud Config Server centralise la configuration : les fichiers de propriétés de tous les services sont stockés à un seul endroit (un dépôt Git ou un dossier local), et chaque service les récupère au démarrage.
            L'équilibrage de charge côté client, avec Spring Cloud LoadBalancer, répartit les appels entre plusieurs instances d'un même service. Dans le gateway, une URI de la forme lb://nom-du-service active cette résolution par l'annuaire.
            L'annotation @Async permet d'exécuter une méthode dans un autre thread : l'appelant reçoit une réponse immédiate pendant que le traitement long continue en arrière-plan. Elle nécessite @EnableAsync sur une classe de configuration.
            """;

    private static final String WEB_SERVICES = """
            Un service web permet à deux applications de communiquer à travers le réseau. Trois styles dominent aujourd'hui : REST, GraphQL et gRPC.
            REST (Representational State Transfer) est un style d'architecture défini par Roy Fielding. Les données sont des ressources identifiées par des URL, et on agit sur elles avec les méthodes HTTP : GET pour lire, POST pour créer, PUT pour remplacer, PATCH pour modifier partiellement et DELETE pour supprimer. Une API REST est sans état : chaque requête contient toutes les informations nécessaires à son traitement. Le format d'échange le plus courant est JSON. Les codes de statut HTTP indiquent le résultat : 200 OK, 201 Created, 204 No Content, 400 Bad Request, 401 Unauthorized, 403 Forbidden, 404 Not Found.
            GraphQL est un langage de requête pour API créé par Facebook. Il expose un seul point d'accès, généralement /graphql. Le serveur publie un schéma typé qui décrit les types et les opérations disponibles. Le client écrit une requête qui précise exactement les champs qu'il veut recevoir : il évite ainsi le sur-chargement (recevoir trop de données) et le sous-chargement (devoir faire plusieurs appels). Les lectures sont des queries, les écritures des mutations, et les subscriptions permettent de recevoir des mises à jour en temps réel. GraphQL est particulièrement adapté aux tableaux de bord qui agrègent des données variées.
            gRPC est un framework d'appel de procédure à distance (RPC) créé par Google. Le contrat est écrit dans un fichier .proto avec le langage Protocol Buffers, qui décrit les services et les messages. Un compilateur, protoc, génère le code client et serveur dans plusieurs langages. Les messages sont sérialisés en binaire, ce qui est plus compact et plus rapide que JSON, et gRPC fonctionne sur HTTP/2, qui permet le multiplexage et le streaming bidirectionnel. gRPC est surtout utilisé pour la communication interne entre microservices, car les navigateurs ne le supportent pas directement.
            Choisir la bonne technologie dépend du besoin : REST pour une API publique simple et universelle, GraphQL quand le client a besoin de flexibilité dans les données demandées, gRPC pour des échanges internes performants et fortement typés.
            Server-Sent Events (SSE) est une technique standard où le serveur envoie un flux continu d'événements texte au client sur une connexion HTTP qui reste ouverte. Le type de contenu est text/event-stream. C'est la technique utilisée pour afficher progressivement les réponses des modèles d'IA.
            """;

    private static final String SQL = """
            Une base de données relationnelle organise les données en tables composées de lignes et de colonnes. Chaque table possède une clé primaire, une colonne ou un groupe de colonnes dont la valeur identifie chaque ligne de manière unique. Une clé étrangère est une colonne qui fait référence à la clé primaire d'une autre table : elle matérialise une relation et garantit l'intégrité référentielle.
            SQL (Structured Query Language) est le langage standard pour manipuler ces bases. Le langage de définition des données (LDD) contient CREATE TABLE, ALTER TABLE et DROP TABLE. Le langage de manipulation des données (LMD) contient SELECT, INSERT, UPDATE et DELETE.
            La requête SELECT lit des données. La clause WHERE filtre les lignes, ORDER BY trie le résultat, et LIMIT restreint le nombre de lignes renvoyées. Les fonctions d'agrégation COUNT, SUM, AVG, MIN et MAX calculent une valeur sur un ensemble de lignes. GROUP BY regroupe les lignes qui partagent une même valeur, et HAVING filtre les groupes après l'agrégation, alors que WHERE filtre les lignes avant.
            Les jointures combinent plusieurs tables. INNER JOIN ne garde que les lignes qui ont une correspondance dans les deux tables. LEFT JOIN garde toutes les lignes de la table de gauche, avec des valeurs NULL quand il n'y a pas de correspondance à droite.
            La normalisation réduit la redondance. La première forme normale impose des valeurs atomiques dans chaque colonne. La deuxième forme normale impose que chaque attribut non clé dépende de toute la clé primaire. La troisième forme normale interdit les dépendances transitives entre attributs non clés.
            Une transaction regroupe plusieurs opérations qui doivent réussir ou échouer ensemble. Elle respecte les propriétés ACID : Atomicité (tout ou rien), Cohérence (la base reste valide), Isolation (les transactions concurrentes ne se perturbent pas) et Durabilité (une transaction validée par COMMIT est conservée même après une panne). ROLLBACK annule une transaction en cours.
            Un index accélère les recherches sur une colonne, au prix d'un espace disque supplémentaire et d'écritures un peu plus lentes. Les clés primaires sont indexées automatiquement.
            Les ORM (Object-Relational Mapping) comme Hibernate, utilisé par JPA, font le lien entre les objets d'un programme et les tables de la base. Une base embarquée comme H2 est pratique pour le développement et les tests.
            """;

    private static final String HTTP = """
            HTTP (HyperText Transfer Protocol) est le protocole de communication du Web. Il suit le modèle client-serveur : le client, souvent un navigateur, envoie une requête, et le serveur renvoie une réponse. HTTP est un protocole sans état : le serveur ne garde pas de mémoire des requêtes précédentes.
            Une requête HTTP contient une méthode, une URL, des en-têtes et éventuellement un corps. Les méthodes principales sont GET, POST, PUT, PATCH et DELETE. Les méthodes GET, PUT et DELETE sont idempotentes : les répéter produit le même effet qu'une seule exécution. GET est aussi une méthode sûre, car elle ne modifie pas l'état du serveur.
            Une réponse contient un code de statut. Les codes 2xx indiquent un succès, les codes 3xx une redirection, les codes 4xx une erreur du client et les codes 5xx une erreur du serveur. Par exemple 401 signifie que l'utilisateur n'est pas authentifié, tandis que 403 signifie qu'il est authentifié mais n'a pas le droit d'accéder à la ressource.
            HTTPS est la version sécurisée d'HTTP : les échanges sont chiffrés avec TLS, ce qui garantit la confidentialité et l'intégrité des données et authentifie le serveur grâce à un certificat.
            Comme HTTP est sans état, l'authentification repose sur un élément transmis à chaque requête. Avec les sessions, le serveur stocke l'état et le client conserve un identifiant de session dans un cookie. Avec un jeton JWT (JSON Web Token), l'état est porté par le client : le jeton contient trois parties encodées en Base64URL, l'en-tête, la charge utile (les claims, comme l'identifiant et le rôle de l'utilisateur) et la signature. Le serveur vérifie la signature avec sa clé secrète sans consulter de base de données. Le jeton est envoyé dans l'en-tête Authorization avec le préfixe Bearer.
            La politique de même origine (Same-Origin Policy) empêche un script d'une page de lire les réponses d'un autre domaine. CORS (Cross-Origin Resource Sharing) permet au serveur d'autoriser explicitement certaines origines grâce à l'en-tête Access-Control-Allow-Origin. Pour les requêtes non simples, le navigateur envoie d'abord une requête préliminaire OPTIONS (preflight).
            Les mots de passe ne doivent jamais être stockés en clair : on stocke une empreinte calculée par une fonction de hachage lente et salée comme BCrypt.
            """;
}
