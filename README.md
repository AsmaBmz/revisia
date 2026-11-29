# RévisIA

> **L'IA propose, l'enseignant décide.**
> Application full stack qui transforme un cours PDF en quiz grâce à l'IA (Google Gemini). L'enseignant relit, corrige et publie les questions, puis les étudiants s'entraînent dessus.

Projet du module *Ingénierie Web* (sujet 1).

| Exigence | Réalisation |
|---|---|
| Microservices : ≥ 3 techniques + ≥ 4 métier | 3 techniques (config, discovery, gateway) + **5 métier** (auth, course, quiz, attempt, ai) |
| Backend Spring | Spring Boot 3.5, Spring Cloud 2025 (Config, Eureka, Gateway, LoadBalancer) |
| Base de données + ≥ 30 étudiants aléatoires | H2 (une base par service) ; **40 étudiants** générés avec Datafaker, plus des tentatives aléatoires |
| REST, GraphQL, gRPC | REST pour le CRUD, **GraphQL** pour le tableau de bord, **gRPC** pour quiz-service → ai-service |
| Angular + ≥ 4 composants web | Angular 20 + Angular Material ; 8 composants réutilisables (voir plus bas) |
| Modèle d'IA | Google Gemini (`gemini-2.5-flash`) : génération JSON et explication en streaming |
| Multimédia | Couverture de cours (uploadée, sinon générée en PNG), PDF consultable, illustrations SVG |

---

## Architecture

```mermaid
flowchart LR
    subgraph Client
        A["Angular 20<br/>+ Angular Material<br/>:4200"]
    end

    subgraph Technique["Services techniques"]
        GW["gateway-service :8080<br/>Spring Cloud Gateway<br/>routage + vérification JWT + CORS"]
        EU["discovery-service :8761<br/>Eureka"]
        CF["config-service :8888<br/>Spring Cloud Config"]
    end

    subgraph Metier["Services métier"]
        AU["auth-service :8081<br/>comptes, JWT"]
        CO["course-service :8082<br/>PDF, PDFBox, images"]
        QZ["quiz-service :8083<br/>génération @Async,<br/>relecture, publication"]
        AT["attempt-service :8084<br/>correction, stats"]
        AI["ai-service :8085<br/>gRPC :9095"]
    end

    GEM(("Google Gemini API"))

    A -- "REST / JSON" --> GW
    A -- "GraphQL (stats)" --> GW
    A -- "SSE (explication)" --> GW
    GW --> AU & CO & QZ & AT & AI

    QZ -- "REST interne" --> CO
    QZ == "gRPC GenerateQuiz" ==> AI
    AT -- "REST interne" --> QZ
    AI -- "REST interne" --> AT
    AI -- "HTTPS" --> GEM

    AU -.-> DB1[("H2 auth-db")]
    CO -.-> DB2[("H2 course-db<br/>+ fichiers")]
    QZ -.-> DB3[("H2 quiz-db")]
    AT -.-> DB4[("H2 attempt-db")]
```

Tous les services s'enregistrent dans **Eureka** et récupèrent leur configuration auprès du **Config Server**. Ils s'appellent entre eux par leur nom (`http://quiz-service/...`, `lb://...`).

### Pourquoi chaque technologie, et où ?

| Techno | Où | Pourquoi ici |
|---|---|---|
| **REST** | Toutes les API utilisées par Angular (`/api/auth`, `/api/courses`, `/api/quizzes`, `/api/attempts`) et les appels internes `/internal/**` | C'est simple, universel, et adapté aux opérations CRUD et à l'upload multipart. |
| **gRPC** | `quiz-service` → `ai-service` (`grpc-api/src/main/proto/quiz_generator.proto`) | Appel interne entre services, avec un contrat typé Protobuf et un échange binaire rapide. Il n'est pas exposé au navigateur. |
| **GraphQL** | `attempt-service` `/api/stats/graphql` (schéma : `attempt-service/src/main/resources/graphql/schema.graphqls`) | Le tableau de bord choisit les statistiques dont il a besoin (moyenne, répartition, questions ratées, dernières tentatives) pour plusieurs quiz, en **une seule requête**. |
| **SSE** | `ai-service` `/api/ai/explain` | Permet d'afficher l'explication de l'IA « au fil de l'eau, mot après mot ». |

### Les deux scénarios

**Enseignant**
1. **Dépôt** : `POST /api/courses` (multipart : PDF + couverture facultative). Le texte est extrait avec PDFBox ; sans image fournie, une couverture PNG est générée.
2. **Génération en arrière-plan** : `POST /api/quizzes/generate` répond **202 Accepted** immédiatement, avec le statut `GENERATING`. Une méthode `@Async` appelle ensuite l'IA en gRPC. Quand le brouillon est prêt, le statut passe à `DRAFT`, et Angular interroge `/api/quizzes/notifications` toutes les 5 s pour afficher une notification.
3. **Relecture** : l'enseignant corrige, ajoute ou supprime des questions (`PUT` / `POST` / `DELETE /api/quizzes/{id}/questions`). Chaque question indique si elle a été proposée par l'IA ou vérifiée par l'enseignant.
4. **Publication** : `POST /api/quizzes/{id}/publish`. C'est seulement à ce moment que le quiz devient visible, et il n'est plus modifiable ensuite.
5. **Suivi** : un tableau de bord alimenté en GraphQL.

**Étudiant**
1. Il choisit un quiz dans `GET /api/quizzes/published`. Les bonnes réponses **ne sont jamais envoyées** au navigateur.
2. Il répond, puis valide avec `POST /api/attempts`. La correction se fait **côté serveur** : attempt-service récupère le corrigé auprès de quiz-service.
3. Il reçoit immédiatement sa note sur 20 et le détail de ses réponses.
4. Sur une question ratée, il peut demander une explication via `POST /api/ai/explain`. Elle arrive en flux SSE et s'affiche mot après mot.

### Sécurité
- `auth-service` signe un **JWT** (HS256). Le **gateway** vérifie ce jeton une seule fois, puis transmet l'identité aux services via les en-têtes `X-User-Id`, `X-User-Role` et `X-User-Name`. Il supprime aussi ces en-têtes s'ils sont envoyés par le client, pour empêcher l'usurpation.
- Les rôles sont vérifiés dans chaque service (`Roles.requireTeacher`). La route `/api/stats/**` est réservée aux enseignants dès le gateway.
- Les mots de passe sont hachés avec **BCrypt**.
- Les routes `/internal/**` ne sont pas exposées par le gateway.

---

## Structure du projet

```
revisia/
├── backend/                     (projet Maven multi-modules)
│   ├── revisia-common/          exceptions + gestion d'erreurs JSON + rôles (partagé)
│   ├── grpc-api/                contrat .proto → code Java généré (partagé)
│   ├── config-service/          [technique] Config Server (resources/configs/*.yml)
│   ├── discovery-service/       [technique] Eureka
│   ├── gateway-service/         [technique] Gateway + filtre JWT
│   ├── auth-service/            [métier] utilisateurs, inscription, JWT, seed 40 étudiants
│   ├── course-service/          [métier] cours PDF, extraction de texte, couvertures
│   ├── quiz-service/            [métier] quiz, génération @Async, client gRPC, relecture
│   ├── attempt-service/         [métier] tentatives, correction, API GraphQL
│   └── ai-service/              [métier] Gemini, serveur gRPC, explication SSE
├── frontend/                    Angular 20
│   └── src/app/
│       ├── core/                services (API, auth, IA/SSE, notifications), guards, interceptor
│       ├── shared/              composants réutilisables
│       ├── layout/              barre de navigation
│       └── pages/               auth/, teacher/, student/
├── start-backend.ps1 / stop-backend.ps1
└── .vscode/                     tâches et configurations de lancement VS Code
```

**Composants Angular réutilisables** (`frontend/src/app/shared`) : `QuizCard`, `StatusChip`, `FileDrop` (glisser-déposer avec aperçu), `QuestionEditor`, `ScoreRing` (jauge SVG), `BarChart`, `StreamingText` (texte de l'IA en direct), `ConfirmDialog`.

---

## Lancer le projet

### Prérequis
- Java 21 et Maven 3.9 ;
- Node.js 22 ou 24 (Angular 20) ;
- facultatif : une clé Gemini gratuite sur <https://aistudio.google.com/apikey>.

### 1. Clé Gemini (facultatif)
```powershell
Copy-Item backend\.env.example backend\.env
```
Collez ensuite la clé dans `backend\.env` (`GEMINI_API_KEY=...`).
**Sans clé**, l'application fonctionne en **mode démo** : le quiz est généré à partir de phrases du cours, et l'explication est construite localement. Tout le reste du système est identique.

### 2. Backend
```powershell
.\start-backend.ps1
```
Le script compile, puis démarre les services dans l'ordre (config → discovery → métier → gateway). Les logs sont écrits dans `backend\logs\`.
Patientez environ 30 s, le temps que les services s'enregistrent dans Eureka (<http://localhost:8761>).

Pour tout arrêter :
```powershell
.\stop-backend.ps1
```

### 3. Frontend
```powershell
cd frontend; npm install; npm start
```
Ouvrez ensuite <http://localhost:4200>.

**Dans VS Code** : *Terminal → Exécuter la tâche… → « Tout démarrer »*. Le fichier `launch.json` permet aussi de lancer et déboguer chaque service séparément.

### Comptes de démonstration (mot de passe : `password`)
| Rôle | E-mail |
|---|---|
| Enseignant | `prof@revisia.dz` |
| Étudiant | `etudiant@revisia.dz` |
| 39 autres étudiants | `prenom.nomN@etu.revisia.dz` (voir la console H2 d'auth-service) |

### Outils utiles
- Eureka : <http://localhost:8761>
- GraphiQL, pour tester l'API GraphQL : <http://localhost:8084/graphiql>, avec par exemple la requête suivante :
  ```graphql
  { quizStats(quizId: 1) { attemptsCount averageScore successRate mostMissed(limit: 3) { position missRate questionText } } }
  ```
- Consoles H2 : `http://localhost:808X/h2-console` (JDBC URL `jdbc:h2:file:./data/<service>-db`, utilisateur `sa`)

### Réinitialiser les données
Arrêtez le backend, supprimez `backend\data\`, puis redémarrez : les données de test sont régénérées.
