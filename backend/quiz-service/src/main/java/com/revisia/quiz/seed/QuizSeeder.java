package com.revisia.quiz.seed;

import com.revisia.quiz.model.Difficulty;
import com.revisia.quiz.model.Question;
import com.revisia.quiz.model.Quiz;
import com.revisia.quiz.model.QuizStatus;
import com.revisia.quiz.repository.QuizRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Quiz de démonstration (ids 1 à 5) liés aux cours 1 à 5 de course-service :
 * 4 quiz publiés + 1 brouillon "proposé par l'IA" à relire par prof@revisia.dz.
 */
@Component
public class QuizSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(QuizSeeder.class);
    private final QuizRepository quizzes;

    public QuizSeeder(QuizRepository quizzes) {
        this.quizzes = quizzes;
    }

    @Override
    public void run(String... args) {
        if (quizzes.count() > 0) {
            return;
        }

        quiz(1L, "Introduction à Angular", "Les bases d'Angular", 1L, "Karim Benali", Difficulty.FACILE, QuizStatus.PUBLISHED, 20, List.of(
                q("Quel langage est utilisé pour écrire une application Angular ?", 1,
                        "Angular est écrit en TypeScript, un sur-ensemble typé de JavaScript compilé en JavaScript.",
                        "Java", "TypeScript", "Python", "PHP"),
                q("Quelle syntaxe correspond au two-way binding ?", 2,
                        "[(ngModel)] combine property binding [] et event binding () : la donnée circule dans les deux sens.",
                        "{{ valeur }}", "(click)=\"m()\"", "[(ngModel)]=\"valeur\"", "[value]=\"valeur\""),
                q("Quel décorateur déclare un service injectable ?", 0,
                        "@Injectable permet à Angular de créer le service et de l'injecter là où il est demandé.",
                        "@Injectable", "@Component", "@Input", "@NgModule"),
                q("Que renvoient les méthodes de HttpClient ?", 3,
                        "HttpClient renvoie des Observables RxJS ; la requête part seulement lors du subscribe.",
                        "Des Promises déjà résolues", "Des chaînes JSON", "Des objets Response", "Des Observables"),
                q("Quelle balise affiche le composant de la route active ?", 1,
                        "router-outlet est l'emplacement où le routeur insère le composant correspondant à l'URL.",
                        "<app-root>", "<router-outlet>", "<ng-content>", "<route-view>"),
                q("Quelle fonction crée une valeur dérivée d'autres signals ?", 2,
                        "computed() recalcule automatiquement sa valeur quand un signal dont elle dépend change.",
                        "signal()", "effect()", "computed()", "inject()")
        ));

        quiz(2L, "Spring Boot et microservices", "Spring Cloud en pratique", 1L, "Karim Benali", Difficulty.MOYEN, QuizStatus.PUBLISHED, 15, List.of(
                q("Quel est le rôle du serveur Eureka ?", 0,
                        "Eureka est un annuaire : chaque service s'y enregistre et les autres le retrouvent par son nom.",
                        "Annuaire de découverte des services", "Base de données centrale", "Serveur de fichiers", "Gestionnaire de transactions"),
                q("Quel composant est le point d'entrée unique d'une architecture microservices ?", 2,
                        "La passerelle d'API (Spring Cloud Gateway) reçoit toutes les requêtes et les route vers les services.",
                        "Config Server", "Eureka", "API Gateway", "Hibernate"),
                q("Que signifie l'URI lb://quiz-service dans le gateway ?", 1,
                        "Le préfixe lb:// demande au LoadBalancer de résoudre le nom du service via l'annuaire.",
                        "Un service local sur le port 80", "Un appel résolu par l'annuaire avec équilibrage de charge",
                        "Une connexion à une base de données", "Un lien vers un fichier de logs"),
                q("Quelle annotation exécute une méthode en arrière-plan ?", 3,
                        "@Async exécute la méthode dans un autre thread ; il faut activer @EnableAsync.",
                        "@Transactional", "@Scheduled", "@Bean", "@Async"),
                q("Comment Spring Data JPA implémente-t-il findByEmail ?", 1,
                        "Spring Data génère la requête à partir du nom de la méthode déclarée dans l'interface.",
                        "Il faut écrire la requête SQL à la main", "Il la génère à partir du nom de la méthode",
                        "Il utilise un fichier XML obligatoire", "Il appelle un autre microservice"),
                q("Quel est un inconvénient des microservices ?", 0,
                        "Le système devient distribué : réseau, découverte et configuration sont plus complexes.",
                        "La complexité d'un système distribué", "Impossible de déployer séparément",
                        "Une seule base de données partagée obligatoire", "Un seul langage autorisé")
        ));

        quiz(3L, "Services web : REST, GraphQL et gRPC", "REST, GraphQL ou gRPC ?", 2L, "Nadia Haddad", Difficulty.MOYEN, QuizStatus.PUBLISHED, 10, List.of(
                q("Quelle méthode HTTP est utilisée pour créer une ressource en REST ?", 1,
                        "POST crée une nouvelle ressource ; PUT remplace une ressource existante.",
                        "GET", "POST", "DELETE", "HEAD"),
                q("Combien de points d'accès expose généralement une API GraphQL ?", 0,
                        "GraphQL expose un seul endpoint (souvent /graphql) ; le client décrit les données voulues.",
                        "Un seul", "Un par ressource", "Un par méthode HTTP", "Aucun"),
                q("Dans quel fichier décrit-on un contrat gRPC ?", 2,
                        "Le contrat gRPC est écrit en Protocol Buffers dans un fichier .proto, compilé par protoc.",
                        "Un fichier .json", "Un fichier .yml", "Un fichier .proto", "Un fichier .wsdl"),
                q("Sur quelle version d'HTTP gRPC fonctionne-t-il ?", 3,
                        "gRPC s'appuie sur HTTP/2, qui permet le multiplexage et le streaming bidirectionnel.",
                        "HTTP/0.9", "HTTP/1.0", "HTTP/1.1 uniquement", "HTTP/2"),
                q("Quel code de statut signifie qu'une ressource a été créée ?", 1,
                        "201 Created confirme la création ; 200 OK est un succès générique.",
                        "200", "201", "204", "302"),
                q("Quel type de contenu utilise Server-Sent Events ?", 0,
                        "SSE utilise text/event-stream : le serveur envoie un flux d'événements sur une connexion ouverte.",
                        "text/event-stream", "application/grpc", "multipart/form-data", "application/xml")
        ));

        quiz(4L, "Bases de données relationnelles et SQL", "SQL : requêtes et transactions", 3L, "Yacine Meziane", Difficulty.DIFFICILE, QuizStatus.PUBLISHED, 5, List.of(
                q("Quelle clause filtre les groupes après une agrégation ?", 2,
                        "HAVING filtre après GROUP BY ; WHERE filtre les lignes avant l'agrégation.",
                        "WHERE", "ORDER BY", "HAVING", "LIMIT"),
                q("Que garde un LEFT JOIN ?", 0,
                        "LEFT JOIN garde toutes les lignes de gauche, avec NULL quand il n'y a pas de correspondance.",
                        "Toutes les lignes de la table de gauche", "Seulement les lignes communes",
                        "Toutes les lignes de la table de droite", "Le produit cartésien"),
                q("Que signifie le A de ACID ?", 1,
                        "Atomicité : la transaction s'exécute entièrement ou pas du tout.",
                        "Authentification", "Atomicité", "Agrégation", "Accessibilité"),
                q("Quelle commande annule une transaction en cours ?", 3,
                        "ROLLBACK annule les modifications de la transaction ; COMMIT les valide.",
                        "COMMIT", "DELETE", "DROP", "ROLLBACK"),
                q("Quelle forme normale interdit les dépendances transitives ?", 2,
                        "La 3FN interdit qu'un attribut non clé dépende d'un autre attribut non clé.",
                        "1FN", "2FN", "3FN", "Aucune"),
                q("Quel est le coût d'un index ?", 1,
                        "Un index accélère les lectures mais occupe de l'espace et ralentit un peu les écritures.",
                        "Il ralentit toutes les lectures", "Espace disque et écritures plus lentes",
                        "Il supprime les doublons", "Il empêche les jointures")
        ));

        // Brouillon "proposé par l'IA" : à relire, corriger puis publier par l'enseignant
        Quiz draft = quiz(5L, "Protocole HTTP et sécurité web", "HTTP, JWT et CORS", 1L, "Karim Benali", Difficulty.MOYEN, QuizStatus.DRAFT, 0, List.of(
                q("Quel code de statut indique qu'un utilisateur authentifié n'a pas les droits ?", 1,
                        "403 Forbidden : l'utilisateur est connu mais n'a pas l'autorisation. 401 signifie non authentifié.",
                        "401", "403", "404", "500"),
                q("Combien de parties contient un jeton JWT ?", 2,
                        "Un JWT contient l'en-tête, la charge utile (claims) et la signature, séparés par des points.",
                        "Une", "Deux", "Trois", "Quatre"),
                q("Quelle méthode HTTP est sûre (ne modifie pas l'état du serveur) ?", 0,
                        "GET est une méthode sûre : elle sert uniquement à lire une ressource.",
                        "GET", "POST", "PUT", "DELETE"),
                q("Quelle requête le navigateur envoie-t-il avant une requête CORS non simple ?", 3,
                        "Le navigateur envoie une requête preflight OPTIONS pour vérifier que l'origine est autorisée.",
                        "HEAD", "TRACE", "CONNECT", "OPTIONS"),
                q("Comment doit-on stocker les mots de passe ?", 1,
                        "On stocke une empreinte calculée par une fonction lente et salée comme BCrypt, jamais le mot de passe.",
                        "En clair dans la base", "Sous forme d'empreinte BCrypt", "Encodés en Base64", "Dans le jeton JWT")
        ));
        draft.setAiModel("gemini-2.5-flash");
        quizzes.save(draft);

        log.info("Seed quiz-service : {} quiz créés", quizzes.count());
    }

    private Quiz quiz(Long courseId, String courseTitle, String title, Long teacherId, String teacherName,
                      Difficulty difficulty, QuizStatus status, int daysAgo, List<Question> questions) {
        Quiz quiz = new Quiz();
        quiz.setCourseId(courseId);
        quiz.setCourseTitle(courseTitle);
        quiz.setTitle(title);
        quiz.setTeacherId(teacherId);
        quiz.setTeacherName(teacherName);
        quiz.setDifficulty(difficulty);
        quiz.setRequestedCount(questions.size());
        quiz.setStatus(status);
        quiz.setAiModel("gemini-2.5-flash");
        quiz.setCreatedAt(LocalDateTime.now().minusDays(daysAgo + 1));
        if (status == QuizStatus.PUBLISHED) {
            quiz.setPublishedAt(LocalDateTime.now().minusDays(daysAgo));
        }
        questions.forEach(quiz::addQuestion);
        return quizzes.save(quiz);
    }

    private static Question q(String text, int correct, String explanation, String... options) {
        return new Question(text, List.of(options), correct, explanation);
    }
}
