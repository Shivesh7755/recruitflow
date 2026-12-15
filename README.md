# RecruitFlow – C2C Recruitment Management System

Java Development Internship assignment for **JP IT STAFFING LLC**.
A Spring Boot REST application that manages candidates and LinkedIn-style job posts, finds relevant C2C
opportunities, detects duplicate posts, extracts recruiter details, and generates (simulated) outreach e-mails.

> **Data note:** the job posts in `src/main/resources/sample-data/jobs.json` are **made-up sample posts** in a
> LinkedIn style. There is **no LinkedIn scraping** and nothing in this project is live LinkedIn data.
> **E-mails are simulated:** drafts are generated and "sent" e-mails are only stored in a table; nothing is delivered.

## Tech stack
Java 21 · Spring Boot 3.5 · Maven · Spring Data JPA / Hibernate · MySQL 8 · REST/JSON · JUnit 5 + Mockito ·
plain HTML/CSS/JavaScript frontend. No Lombok, no Python, no microservices.

## Verification status (please read)
The code was written in an environment that **could not download Maven dependencies**, so **`mvn compile` and
`mvn test` have NOT been run on the full project**. What was actually checked:

| Check | Result |
|---|---|
| Plain-Java logic (filter, location matcher, duplicate detector, recruiter extractor, e-mail templates, DTOs, entities) compiled with `javac` against stub annotations | OK |
| 41 unit tests for that logic, executed with a small JUnit-compatible runner | 41 passed |
| Sample JSON pushed through the real filter / duplicate / extractor classes | Matches the numbers in the demo script |
| Service layer type-checked against hand-written stubs | OK |
| Frontend loaded in a headless browser with a mocked API | No script errors |
| **Controllers, exception handler, JPA/MySQL wiring, Mockito service tests, MockMvc controller tests, real JUnit 5 run** | **Not executed – run `mvn clean test` on your machine** |

If `mvn clean test` shows a failure, send me the output and I will fix it.

## Architecture
`Controller → Service → Repository → Database`

| Package | Contents |
|---|---|
| `controller` | REST controllers (GET/POST/PUT/DELETE) |
| `service` | Business logic. `JobFilter`, `DuplicateDetector`, `RecruiterExtractor`, `UsLocationMatcher` and the e-mail templates are plain Java classes (no Spring annotations) so they are easy to test and explain |
| `repository` | Spring Data JPA interfaces |
| `entity` | JPA entities: `Candidate`, `JobPost`, `OutreachLog` |
| `dto` | Request/response records – entities are never exposed |
| `exception` | Custom exceptions + `@RestControllerAdvice` global handler |
| `config` | Bean registration (`AppConfig`) and optional sample-data loader |

Where each internship skill is demonstrated:

| Skill | Where |
|---|---|
| Encapsulation | Entities with private fields + getters/setters |
| Abstraction / polymorphism | `OutreachTemplate` interface → `AbstractOutreachTemplate` → `IntroductionTemplate`, `FollowUpTemplate`; `OutreachService` only uses the interface |
| Collections | `Set` (skills, duplicate IDs), `List` (results), `Map` (templates by type, grouped statistics) |
| Streams API | Filtering (`JobFilter`), grouping (`Collectors.groupingBy` in `countRejections`, `JobSearchService.stats`), duplicate handling (`DuplicateDetector.uniquePosts`) |
| Custom exceptions | `ResourceNotFoundException`, `DuplicateResourceException`, `InvalidRequestException` |
| Constructor injection | Every service/controller |
| Validation | `@Valid` + Bean Validation annotations on request DTOs |
| Global error handling | `GlobalExceptionHandler` – one JSON error shape for every failure |
| Regex | `RecruiterExtractor`, `JobFilter`, `UsLocationMatcher` |

## Setup on Windows (CMD)

**Prerequisites:** JDK 21, Maven 3.9+, MySQL 8 running locally.
Check: `java -version`, `mvn -version`, `mysql --version`.

```bat
:: 1. Create the database and user (asks for the MySQL root password)
cd recruitflow
mysql -u root -p < docs\mysql-setup.sql

:: 2. (Optional) use your own credentials instead of the defaults recruitflow / recruitflow_pass
set DB_USERNAME=recruitflow
set DB_PASSWORD=recruitflow_pass
set DB_URL=jdbc:mysql://localhost:3306/recruitflow?allowPublicKeyRetrieval=true

:: 3. Compile and run all tests
mvn clean test

:: 4. Start the app and load the sample candidates + sample posts
mvn spring-boot:run "-Dspring-boot.run.arguments=--recruitflow.seed.enabled=true"
```

Open **http://localhost:8080** for the demo UI. The API lives under `/api`.

Alternative: build a jar and run it.
```bat
mvn clean package
java -jar target\recruitflow-1.0.0.jar --recruitflow.seed.enabled=true
```

Start without sample data by omitting the `--recruitflow.seed.enabled=true` argument, then import the JSON yourself:
```bat
curl.exe -X POST http://localhost:8080/api/jobs/import -H "Content-Type: application/json" --data-binary "@src\main\resources\sample-data\jobs.json"
```

**Important for demos:** posts are stored with timestamps relative to when they were imported (`postedHoursAgo`),
and the filter only returns posts from the last 24 hours. Start the app with the seed flag on the demo day, or
drop the tables (`DROP DATABASE recruitflow;` then re-run `docs\mysql-setup.sql`) to reload fresh data.
Seeding is skipped for candidates that already exist and duplicate posts are skipped, so restarting is safe.

Troubleshooting: *Access denied for user* → re-run `mysql-setup.sql` or fix `DB_USERNAME`/`DB_PASSWORD`;
*Communications link failure* → MySQL is not running (`net start MySQL80`); *port 8080 in use* →
add `--server.port=8081`.

## API reference
All bodies are JSON. Errors always look like:
```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Validation failed",
  "path": "/api/candidates", "details": ["email: email must be a valid e-mail address"] }
```
Status codes: `200` OK · `201` created · `204` deleted · `400` invalid input · `404` not found · `409` duplicate · `500` unexpected.

### Candidates – `/api/candidates`
| Method | Path | Description |
|---|---|---|
| POST | `/api/candidates` | Create (201, `Location` header). Duplicate e-mail → 409 |
| GET | `/api/candidates` | List (sorted by name) |
| GET | `/api/candidates/{id}` | One candidate, 404 if missing |
| PUT | `/api/candidates/{id}` | Replace candidate |
| DELETE | `/api/candidates/{id}` | Delete (204) |

```json
{ "fullName": "Priya Sharma", "email": "priya@example.com", "phone": "+1-555-0101", "primaryRole": "Java Developer",
  "yearsOfExperience": 6, "workAuthorization": "H1B", "currentLocation": "Dallas, TX",
  "skills": ["Java", "Spring Boot", "MySQL"] }
```
Required: `fullName`, `email` (valid format), `primaryRole`, `yearsOfExperience` (0–50).

### Jobs – `/api/jobs`
| Method | Path | Description |
|---|---|---|
| POST | `/api/jobs` | Create (201). Same activity ID or same post URL → 409 |
| GET | `/api/jobs` | List, newest first |
| GET | `/api/jobs/{id}` | One job |
| PUT | `/api/jobs/{id}` | Replace job |
| DELETE | `/api/jobs/{id}` | Delete (204) |
| POST | `/api/jobs/import` | Body = JSON **array** of jobs. Invalid posts and duplicates are skipped and reported |
| POST | `/api/jobs/duplicate-check` | Body = JSON array. Reports duplicates, saves nothing |
| GET | `/api/jobs/filter?role=&location=&hours=` | Relevant C2C jobs (see below) |
| GET | `/api/jobs/stats` | Counts grouped by recruiter company and by location |
| GET | `/api/jobs/{id}/recruiter` | Recruiter details extracted from the stored description |

```json
{ "activityId": "SAMPLE-7001",
  "postUrl": "https://www.linkedin.com/feed/update/urn:li:activity:SAMPLE-7001",
  "title": "Java Spring Boot Developer (C2C)", "location": "Dallas, TX",
  "description": "C2C role...\nRecruiter: John Carter\nEmail: john@example.com",
  "postedHoursAgo": 3 }
```
Use `postedAt` (ISO-8601, e.g. `2026-12-10T08:00:00Z`) **or** `postedHoursAgo`; with neither the post counts as posted now.
Optional `recruiterName`, `recruiterCompany`, `recruiterEmail`, `recruiterLinkedInUrl` override what is extracted.
Unknown JSON fields are rejected with 400 so typos are caught.

**Filter rules** – a post is relevant only if all hold:
1. posted within `hours` (default 24, allowed 1–720);
2. mentions `C2C` or `Corp to Corp` / `Corp-to-Corp`;
3. contains none of the excluded keywords `w2, w-2, bench, sales, full-time, full time, fulltime` (whole words, so
   *Salesforce* is fine; a negated keyword such as *"no W2"* is allowed). Keywords are configurable in `application.properties`;
4. location is in the US (state name, state code like `TX`, or "USA/United States/US"). A bare "Remote" is not treated as US;
5. optional `role`: every word must appear in the title (`java developer` matches "Sr. Java Full Stack Developer", not "JavaScript Developer");
6. optional `location`: matches a city, state name or code (`Texas` and `TX` are equivalent).

The response also contains `rejectedByReason` (counts per rule) which is useful for explaining the filter.

Known limitations: keyword/regex rules are heuristics. A post offering "C2C or W2" is excluded; a state name used as
something else (e.g. country Georgia) would count as US.

**Duplicate detection:** two posts are duplicates when they share an **activity ID** or a **post URL**. URLs are
normalised first (lower case, `https`, no `www.`, no `?query`/`#fragment`, no trailing `/`), so
`http://LinkedIn.com/feed/update/x/?utm_source=share` equals `https://www.linkedin.com/feed/update/x`.
The first post wins. Protection exists in three places: the service checks (409), the importer skips duplicates, and
the database has unique constraints.

### Recruiter extraction
| Method | Path | Body |
|---|---|---|
| POST | `/api/recruiters/extract` | `{ "text": "...job description..." }` |
| GET | `/api/jobs/{id}/recruiter` | – |

Returns `{ "name", "company", "emails": [...], "linkedInUrls": [...] }`. E-mails and LinkedIn `/in/` URLs come from
regex; the name comes from labels (`Recruiter:`, `Contact:`), introductions (`my name is`), sign-offs (`Best regards,`)
or the e-mail address (`john.carter@x.com` → John Carter); the company from `Company:` labels, names ending in
Inc/LLC/Technologies…, or the e-mail domain (free providers such as gmail are ignored). Missing values are `null`.
Creating or importing a job fills blank recruiter fields automatically.

### Outreach (simulated) – `/api/outreach`
| Method | Path | Description |
|---|---|---|
| POST | `/api/outreach/draft` | Preview an e-mail. Nothing saved |
| POST | `/api/outreach/send` | "Send" = store in the log with status `SIMULATED_SENT` (201). Same candidate + job twice → 409 |
| GET | `/api/outreach/log` | All simulated e-mails |

Body: `{ "candidateId": 1, "jobId": 1, "templateType": "INTRODUCTION" }` – `templateType` is optional
(`INTRODUCTION` default, or `FOLLOW_UP`). The job needs a recruiter e-mail, otherwise 400. The signature comes from
`recruitflow.outreach.sender-name` / `sender-company` in `application.properties`.

## Sample data
* `src/main/resources/sample-data/candidates.json` – 3 sample candidates
* `src/main/resources/sample-data/jobs.json` – 13 sample posts designed to exercise every rule: 2 relevant Java posts,
  1 Python post, W2 / full-time / bench-sales posts, a UK post, a 50-hour-old post, 1 duplicate activity ID,
  1 duplicate URL (with tracking parameters), 1 invalid post, 1 post with no e-mail.

Expected import: **received 13, imported 10, duplicates skipped 2, invalid skipped 1.**
Expected filter with defaults: **5 matches (4 when `role=java`), 1 with `role=java&location=TX`**; rejected:
3 excluded keyword, 1 not US, 1 outside time window.

## Tests
`mvn clean test` runs (JUnit 5, Mockito, MockMvc – no database needed):

| Test class | Covers |
|---|---|
| `CandidateServiceTest` | candidate create/update/delete, duplicate e-mail, missing record |
| `JobFilterTest`, `UsLocationMatcherTest` | filtering rules, keywords, US locations, time window |
| `DuplicateDetectorTest` | duplicates by activity ID / URL, in batch and in database |
| `RecruiterExtractorTest` | names, companies, e-mails, LinkedIn URLs |
| `OutreachTemplateTest`, `OutreachServiceTest` | e-mail content, templates, missing data, repeat submission |
| `JobServiceTest` | create, import with invalid + duplicate posts, missing record, future date |
| `CandidateControllerTest`, `JobControllerTest` | status codes 201/400/404/405/409, validation messages, error format |

## Postman
Import `postman/RecruitFlow.postman_collection.json`. It uses a `baseUrl` variable (default `http://localhost:8080`)
and contains the happy-path and error requests (names starting with `ERROR:`). Seed the sample data first so the
IDs in the examples exist.

## Configuration (`src/main/resources/application.properties`)
| Property | Default |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (environment variables) | local `recruitflow` database, user `recruitflow` |
| `recruitflow.filter.default-hours-back` | `24` |
| `recruitflow.filter.excluded-keywords` | `w2,w-2,bench,sales,full-time,full time,fulltime` |
| `recruitflow.outreach.sender-name` / `sender-company` | `Recruitment Team` / `JP IT Staffing LLC` |
| `recruitflow.seed.enabled` | `false` |

`spring.jpa.hibernate.ddl-auto=update` creates the tables automatically – fine for an assignment; use migrations for production.
If Maven cannot find Spring Boot `3.5.7`, change the parent version in `pom.xml` to any available 3.4.x/3.5.x release.
