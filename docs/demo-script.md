# RecruitFlow – 5 to 7 minute demo script

**Before you start (2 min, not part of the demo):** MySQL running, then
`mvn spring-boot:run "-Dspring-boot.run.arguments=--recruitflow.seed.enabled=true"` on the demo day (posts must be
less than 24 hours old). Open http://localhost:8080 and Postman with the imported collection.
Fresh database assumed, so IDs are: candidates 1–3, jobs 1–10.

---

### 0:00 – Introduction (30 s)
"RecruitFlow helps a staffing team find relevant C2C jobs, avoid duplicates, find the recruiter contact and
prepare outreach. The posts are **sample LinkedIn-style data** – no scraping – and e-mails are **simulated**."
Show the package structure: `controller → service → repository → database`, plus `entity`, `dto`, `exception`, `config`.
Mention: DTOs instead of entities, constructor injection, no Lombok.

### 0:30 – Candidate CRUD (1 min)
Postman → *Candidates*: **Create candidate** (201 + Location header) → **List** → **Update** → **Delete** (204).
Then the errors: **invalid input** (400 – point at the `details` list) → **duplicate e-mail** (send create twice → 409) →
**missing candidate** (404). Say: "all errors use one JSON shape from the `@RestControllerAdvice`."

### 1:30 – Job import and duplicate detection (1.5 min)
Postman → *Jobs* → **Import JSON** (valid + duplicate + invalid): show `imported 1, duplicatesSkipped 1, invalidSkipped 1`.
Point at the start-up log line from the seed run for the full `jobs.json`: **13 received, 10 imported, 2 duplicates, 1 invalid** (or paste the file into the Jobs tab on a fresh database).
Explain `DuplicateDetector`: uses a `Set` of seen activity IDs and normalised URLs; show `SAMPLE-7010`, which is the same
URL as `SAMPLE-7002` with `?utm_source=share` – caught because `UrlNormalizer` strips the query string.
Mention the 3 layers: service check → importer → database unique constraints.
Run **Duplicate check** to show it reports without saving.

### 3:00 – Filtering (1.5 min)
Postman → *Filtering* → **Relevant C2C jobs**: **5 of 10 match**. Show `rejectedByReason`:
3 excluded keyword (W2, full-time, bench/sales), 1 not US (London), 1 outside 24 h.
Then `role=java developer` → 4 (the Python post drops out), then `role=java&location=TX` → 1.
Point out in code (`JobFilter`): streams for filtering and `Collectors.groupingBy` for the rejection counts.
Mention the details: "no W2" is allowed (post `SAMPLE-7011` is a match), "Salesforce" does not trigger "sales".

### 4:30 – Recruiter extraction (1 min)
*Recruiter extraction* → **Extract from stored job 1**: name, company, e-mail, LinkedIn URL.
Then **Extract from pasted text** or the UI's Recruiter Extractor tab. Explain: regex for e-mail and
`linkedin.com/in/…`, rules for name (labels, sign-off, e-mail local part) and company (label, suffix like LLC/Inc, e-mail domain).
Be upfront: "it is rule based, so unusual layouts can be missed – missing values come back as null."

### 5:30 – Outreach (1 min)
*Outreach* → **Draft** (candidate 1, job 1) → show the generated e-mail → switch to `FOLLOW_UP`.
**Simulate send** (201, status `SIMULATED_SENT`) → **Outreach log**.
Errors: send again (409 duplicate), job 10 (400 – no recruiter e-mail).
Explain the design: `OutreachTemplate` interface, `AbstractOutreachTemplate` (template method), two implementations –
polymorphism; adding a template = one new class.

### 6:30 – Tests and wrap-up (30 s)
Run `mvn clean test` (or show a previous run): JUnit 5 for the filter, duplicates and extractor; Mockito for services;
MockMvc for status codes and validation. Close: "Layered architecture, collections, streams, custom exceptions,
validation, JPA with MySQL, and tests – all the internship requirements in one working application."

---
**Likely questions**
* *Why records for DTOs?* Immutable, no boilerplate, work directly with validation and Jackson.
* *Why are filter/extractor classes not `@Service`?* They need no Spring features, so tests create them with `new`; `AppConfig` registers them as beans.
* *How do you prevent duplicates under concurrency?* Unique constraints in MySQL; `DataIntegrityViolationException` is mapped to 409.
* *What would you improve?* Real LinkedIn integration via an official API, pagination, authentication, Flyway migrations, smarter NLP-based extraction.
