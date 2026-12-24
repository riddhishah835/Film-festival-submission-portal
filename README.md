# Film Festival Submission Portal — Spring Boot Lab 02

A REST API with a directory of filmmakers (`FilmmakerProfile`) and the draft film entries they manage (`FilmEntry`). One profile can own many film entries, and every entry must belong to an existing profile.

- Base package: `edu.sst.filmfestivalsubmissionportal`
- Entry point: `FilmFestivalSubmissionPortalApplication`
- Stack: Java 21, Spring Boot 4, Spring Web MVC, Spring Data JPA, Bean Validation, H2 (file mode)

## Project layout

```
filmfestivalsubmissionportal/src/main/java/edu/sst/filmfestivalsubmissionportal/
├── FilmFestivalSubmissionPortalApplication.java
├── controller/   FilmmakerProfileController, FilmEntryController
├── service/      FilmmakerProfileService, FilmEntryService
├── repository/   FilmmakerProfileRepository, FilmEntryRepository
├── entity/       FilmmakerProfile, FilmEntry
└── dto/          *CreateRequest, *ReplaceRequest, *PatchRequest, *Response
```

## Setup and database

Requirements: JDK 21. You don't need to install Maven because the project includes the Maven wrapper.

```bash
cd filmfestivalsubmissionportal
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
# or
./mvnw package && java -jar target/filmfestivalsubmissionportal-0.0.1-SNAPSHOT.jar
```

The API runs on `http://localhost:8080`.

**Database:** H2 in **file mode**, configured in `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:h2:file:./data/festivaldb
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=update
```

- The database file is `filmfestivalsubmissionportal/data/festivaldb.mv.db`. It is created on the first run and is git-ignored.
- `ddl-auto=update` creates the tables (`filmmaker_profiles`, `profile_tags`, `film_entries`, `entry_tags`) and keeps existing rows, so data survives a restart.
- To start with an empty database, stop the app and delete the `data/` folder.
- To use another relational database (for example MySQL or PostgreSQL), add its JDBC driver to `pom.xml` and change the three `spring.datasource.*` properties.

## Data model

| Entity | Fields | Notes |
|---|---|---|
| `FilmmakerProfile` | `id` (Long, generated), `name`, `email` (unique), `bio`, `tags` (Set<String>) | Email is saved trimmed and in lowercase. A unique constraint and a case-insensitive check prevent duplicate emails. |
| `FilmEntry` | `id` (Long, generated), `title`, `synopsis`, `tags` (Set<String>), `owner` (`@ManyToOne FilmmakerProfile`) | The JPA relationship is stored in the `owner_id` foreign key column. The API shows it as `ownerId`. |

Tags are stored with `@ElementCollection`.

## Endpoints

### Profiles: `/api/profiles`

| HTTP | Path | Method | Success |
|---|---|---|---|
| POST | `/api/profiles` | `create` | 201 |
| GET | `/api/profiles` | `findAll` | 200 |
| GET | `/api/profiles/{id}` | `findById` | 200 |
| PUT | `/api/profiles/{id}` | `replace` | 200 |
| PATCH | `/api/profiles/{id}` | `patch` | 200 |
| GET | `/api/profiles/search?tag=…` | `searchByTag` | 200 |

### Listings (film entries): `/api/listings`

| HTTP | Path | Method | Success |
|---|---|---|---|
| POST | `/api/listings` | `create` | 201 |
| GET | `/api/listings` | `findAll` | 200 |
| GET | `/api/listings/{id}` | `findById` | 200 |
| PUT | `/api/listings/{id}` | `replace` | 200 |
| PATCH | `/api/listings/{id}` | `patch` | 200 |
| GET | `/api/listings/search?tag=…` | `searchByTag` | 200 |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200 |

### Error codes

| Status | When |
|---|---|
| 400 | Bean Validation fails, the JSON is malformed, `tag` is missing or blank in a search, or an ID is not a number |
| 404 | The profile or listing ID does not exist, or the `ownerId` does not exist (on create, replace, patch or by-owner) |
| 409 | The email already belongs to another profile (compared case-insensitively) |

A search or list with no matches returns `[]` with status 200.

### Examples (the sample walk-through)

```bash
# 1. Create Mira Sen
curl -X POST localhost:8080/api/profiles -H "Content-Type: application/json" \
  -d '{"name":"Mira Sen","email":"mira@example.test","bio":"Independent documentary filmmaker","tags":["documentary"]}'
# 201 {"id":1,"name":"Mira Sen","email":"mira@example.test","bio":"Independent documentary filmmaker","tags":["documentary"]}

# 2. Create Night Market under Mira's profile
curl -X POST localhost:8080/api/listings -H "Content-Type: application/json" \
  -d '{"title":"Night Market","synopsis":"Short documentary about an evening market","tags":["short-film"],"ownerId":1}'
# 201 {"id":1,"title":"Night Market","synopsis":"Short documentary about an evening market","tags":["short-film"],"ownerId":1}

# 3. Find each record by tag (case-insensitive)
curl "localhost:8080/api/profiles/search?tag=DocuMentary"
curl "localhost:8080/api/listings/search?tag=SHORT-film"

# 4. Retrieve the listing through its owner
curl localhost:8080/api/listings/by-owner/1
# 200 [{"id":1,"title":"Night Market",...,"ownerId":1}]

# Replace (full state) and patch (only some fields)
curl -X PUT localhost:8080/api/listings/1 -H "Content-Type: application/json" \
  -d '{"title":"Night Market (Director Cut)","synopsis":"Extended cut","tags":["short-film","documentary"],"ownerId":1}'
curl -X PATCH localhost:8080/api/profiles/1 -H "Content-Type: application/json" \
  -d '{"bio":"Documentary and short-form filmmaker"}'
```

## DTO decisions

Each resource has four Java `record` DTOs in `edu.sst.filmfestivalsubmissionportal.dto`. Controllers accept only request DTOs and return only response DTOs. Entities stay inside the service and repository layers.

| DTO | Fields | Validation | Why |
|---|---|---|---|
| `FilmmakerProfileCreateRequest` | name, email, bio, tags | `name` `@NotBlank`; `email` `@NotBlank @Email`; each tag `@NotBlank` | The client never sends `id`; the server generates it. |
| `FilmmakerProfileReplaceRequest` | name, email, bio, tags | Same as create | PUT sends the full editable state, so the required fields stay required. |
| `FilmmakerProfilePatchRequest` | name, email, bio, tags | All optional. Each value that is sent must be non-blank, and `email` must be a valid email. | Only the fields that are sent change. |
| `FilmmakerProfileResponse` | id, name, email, bio, tags | — | A flat view without JPA internals. |
| `FilmEntryCreateRequest` | title, synopsis, tags, ownerId | `title` `@NotBlank`; `ownerId` `@NotNull`; each tag `@NotBlank` | The owner is sent as an ID, and the service turns it into an existing `FilmmakerProfile` (404 if missing). |
| `FilmEntryReplaceRequest` | title, synopsis, tags, ownerId | Same as create | Full editable state. A PUT can move the entry to another existing owner. |
| `FilmEntryPatchRequest` | title, synopsis, tags, ownerId | All optional. A `title` that is sent must be non-blank. | Only the fields that are sent change. |
| `FilmEntryResponse` | id, title, synopsis, tags, ownerId | — | Shows `ownerId` instead of the whole owner, which avoids lazy-loading and recursion problems. |

### Update rules

- **IDs are kept.** The `id` always comes from the path, and the DTOs have no `id` field. The service loads the existing entity, changes its fields and saves it, so the generated ID never changes.
- **PUT (`replace`)** sets every editable field from the request. Leaving out an optional field (`bio`, `synopsis`) clears it, and leaving out `tags` sets an empty set.
- **PATCH (`patch`)** changes only the fields that are not null in the request.
- **Explicit `null` in PATCH:** a field sent as `null` is treated the same as a missing field and is **left unchanged**. For example, `{"bio": null}` does not clear the bio. To clear a value, use PUT, or for tags send an empty list `"tags": []`.
- An email change through PUT or PATCH is checked for duplicates, ignoring the profile's own record. A clash returns 409.
- Text values are trimmed, emails are saved in lowercase, and tags are trimmed.

## Repositories

Both repositories extend `JpaRepository<Entity, Long>` and reuse the inherited `save`, `findById` and `findAll`.

| Repository | Method | How it works |
|---|---|---|
| `FilmmakerProfileRepository` | `findByEmailIgnoreCase(String)` | A query derived from the method name, used for the 409 check |
| `FilmmakerProfileRepository` | `findDistinctByTag(String)` | `select distinct p from FilmmakerProfile p join p.tags t where lower(t) = lower(:tag)` |
| `FilmEntryRepository` | `findDistinctByTag(String)` | `select distinct e from FilmEntry e join e.tags t where lower(t) = lower(:tag)` |
| `FilmEntryRepository` | `findByOwner_Id(Long)` | A query derived from the `owner.id` property |

The JPQL queries use a bound parameter (`:tag`). They match the whole tag regardless of case, and `distinct` returns each record once. `findByOwnerId` in the service checks that the profile exists (404 if not) before it loads the listings.

## Verification results

I ran these requests against the packaged jar on 2026-12-24. Run `./mvnw package` first; it also runs the Spring context test, which passed.

| # | Check | Request | Result |
|---|---|---|---|
| 1 | Create profile (sample) | `POST /api/profiles` Mira Sen | **201**, id 1 |
| 2 | Create listing under owner | `POST /api/listings` Night Market, ownerId 1 | **201**, id 1, ownerId 1 |
| 3 | List profiles / listings | `GET /api/profiles`, `GET /api/listings` | **200**, arrays of response DTOs |
| 4 | Retrieve by ID | `GET /api/profiles/1`, `GET /api/listings/1` | **200**, DTO fields only (`id, name, email, bio, tags` / `id, title, synopsis, tags, ownerId`) |
| 5 | Mixed-case tag search (profile) | `GET /api/profiles/search?tag=DocuMentary` | **200**, `[Mira Sen]` |
| 6 | Mixed-case tag search (listing) | `GET /api/listings/search?tag=SHORT-film` | **200**, `[Night Market]` |
| 7 | Search with no results | `GET /api/listings/search?tag=thriller` | **200**, `[]` |
| 8 | Listings of existing owner | `GET /api/listings/by-owner/1` | **200**, `[Night Market]` |
| 9 | Listings of unknown owner | `GET /api/listings/by-owner/999` | **404** |
| 10 | PUT replaces full state | `PUT /api/listings/1` new title, synopsis, tags | **200**, all fields replaced, id still 1 |
| 11 | PATCH one field keeps the rest | `PATCH /api/listings/1 {"title":"Night Market"}` | **200**, title changed; synopsis "Extended cut" and both tags kept |
| 12 | PATCH one profile field | `PATCH /api/profiles/1 {"bio":"…"}` | **200**, only bio changed |
| 13 | Explicit null in PATCH | `PATCH /api/profiles/1 {"bio":null}` | **200**, bio unchanged |
| 14 | Duplicate email (other case) | `POST /api/profiles` with `MIRA@example.test` | **409** |
| 15 | Invalid input | `POST /api/profiles {"name":"","email":"not-an-email"}` | **400** |
| 16 | Blank email in PATCH | `PATCH /api/profiles/1 {"email":""}` | **400** |
| 17 | Missing required field | `POST /api/listings` without title | **400** |
| 18 | Unknown owner on create | `POST /api/listings` ownerId 999 | **404** |
| 19 | Missing record | `GET /api/profiles/999`, `GET /api/listings/999` | **404** |
| 20 | Search without tag | `GET /api/profiles/search` | **400** |
| 21 | Non-numeric ID | `GET /api/profiles/abc` | **400** |
| 22 | Records survive a restart | Stopped the app, started it again on the same H2 file, then `GET /api/profiles` and `GET /api/listings/by-owner/1` | **200**, Mira Sen and Night Market were returned with their last saved values |

## Postman collection

[`Film-Festival-Submission-Portal.postman_collection.json`](Film-Festival-Submission-Portal.postman_collection.json) contains every request above, in order. Import it into Postman. The `baseUrl` variable defaults to `http://localhost:8080`. Run the collection on an empty database (delete `data/` first) so the IDs start at 1. Each request has a test that checks the expected status code.

## Out of scope for Lab 02

Not included in this lab: submission deadlines, screening links, poster uploads, jury assignments, publication, authentication, pagination and a global error handler.
