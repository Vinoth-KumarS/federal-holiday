# Federal Holidays API

A RESTful API to add, update and list the federal holidays of a country, plus a file upload
endpoint for loading holidays in bulk. Canada and the United States ship with the application;
adding another country is a data change, not a code change.

Built with Spring Boot 3.3 on Java 17, backed by PostgreSQL 16, orchestrated with Docker Compose.

---

## Quick start

The only prerequisite is Docker. From the `federal-holiday` directory:

```bash
docker compose up --build
```

That builds the application, starts PostgreSQL, applies the Flyway migrations and serves the API.
Give it a minute on the first run while Maven downloads its dependencies.

Then open:

| What | Where |
| --- | --- |
| Swagger UI | <http://localhost:8080/swagger-ui.html> |
| OpenAPI specification | <http://localhost:8080/v3/api-docs> |
| Health check | <http://localhost:8080/actuator/health> |

A quick check that everything is up:

```bash
curl http://localhost:8080/api/v1/countries
# [{"code":"CA","name":"Canada"},{"code":"US","name":"United States"}]
```

To stop and discard the database:

```bash
docker compose down -v
```

### Running the application outside Docker

Useful when you want to attach a debugger. Start only the database in Docker and run the
application with the bundled Maven wrapper (no local Maven installation needed):

```bash
docker compose up -d database
./mvnw spring-boot:run
```

The defaults in `application.yml` point at `localhost:5432`, so no extra configuration is
required. Every setting can be overridden with the `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` and
`SERVER_PORT` environment variables.

---

## Tests and coverage

```bash
./mvnw verify
```

The test suite runs against an in-memory H2 database in PostgreSQL compatibility mode, using the
same Flyway migrations as production, so no Docker is needed to run the tests.

`verify` fails the build if line or branch coverage drops below 85%. Current coverage:

| Counter | Covered | Gate |
| --- | --- | --- |
| Line | 99.7% | 85% |
| Branch | 91.9% | 85% |

The HTML report is written to `target/site/jacoco/index.html`.

---

## API

All endpoints are under `/api/v1`. The country code is an ISO 3166-1 alpha-2 code and is
case-insensitive.

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/countries` | List the countries the API supports |
| `GET` | `/countries/{countryCode}/holidays` | List holidays, filtered and paged |
| `GET` | `/countries/{countryCode}/holidays/{id}` | Fetch one holiday |
| `POST` | `/countries/{countryCode}/holidays` | Add a holiday |
| `PUT` | `/countries/{countryCode}/holidays/{id}` | Replace a holiday |
| `DELETE` | `/countries/{countryCode}/holidays/{id}` | Remove a holiday |
| `POST` | `/countries/{countryCode}/holidays/upload` | Upload a file of holidays |
| `GET` | `/countries/{countryCode}/holidays/upload/formats` | List the accepted file formats |

### Listing

`GET /api/v1/countries/CA/holidays` accepts:

| Parameter | Meaning |
| --- | --- |
| `year` | Restrict to a calendar year |
| `from`, `to` | Inclusive date range, `yyyy-MM-dd` |
| `name` | Case-insensitive partial match on the holiday name |
| `page`, `size` | Pagination, defaulting to page 0 and 20 per page |
| `sort` | For example `sort=name,desc`; defaults to `date,asc` |

`year` and `from`/`to` are two ways of saying the same thing, so combining them is rejected with
a 400 rather than silently resolved.

```bash
curl "http://localhost:8080/api/v1/countries/CA/holidays?year=2025&name=day&size=5"
```

```json
{
  "content": [
    {
      "id": 1,
      "countryCode": "CA",
      "countryName": "Canada",
      "name": "Canada Day",
      "date": "2025-07-01",
      "description": "Anniversary of Confederation",
      "createdAt": "2025-08-05T09:12:44.512Z",
      "updatedAt": "2025-08-05T09:12:44.512Z"
    }
  ],
  "page": 0,
  "size": 5,
  "totalElements": 1,
  "totalPages": 1,
  "last": true
}
```

### Adding and updating

```bash
curl -X POST http://localhost:8080/api/v1/countries/CA/holidays \
  -H 'Content-Type: application/json' \
  -d '{"name": "Canada Day", "date": "2025-07-01", "description": "Anniversary of Confederation"}'
```

Responds `201 Created` with a `Location` header. `PUT` replaces the name, date and description
of an existing holiday and responds `200 OK`.

### Uploading a file

```bash
curl -X POST http://localhost:8080/api/v1/countries/CA/holidays/upload \
  -F 'file=@samples/holidays-ca-2025.csv'
```

```json
{
  "countryCode": "CA",
  "filename": "holidays-ca-2025.csv",
  "totalRows": 9,
  "created": 9,
  "updated": 0,
  "failed": 0,
  "errors": []
}
```

CSV files need a header containing at least `name` and `date`; `description` is optional and
column order does not matter. JSON files are an array of objects with the same three fields.
Sample files live in `samples/`, including `holidays-partially-invalid.csv`, which demonstrates
that the readable rows are applied while the unreadable ones come back in `errors`:

```json
{
  "totalRows": 4,
  "created": 2,
  "updated": 0,
  "failed": 2,
  "errors": [
    { "row": 2, "message": "'the fourth Thursday' is not a valid date, expected yyyy-MM-dd" },
    { "row": 3, "message": "name is required" }
  ]
}
```

### Errors

Every error is an RFC 7807 problem document:

```json
{
  "type": "about:blank",
  "title": "Resource not found",
  "status": 404,
  "detail": "Country 'MX' is not supported"
}
```

| Status | When |
| --- | --- |
| `400` | Invalid body, malformed date, or `year` combined with `from`/`to` |
| `404` | Unknown country, or a holiday that does not belong to that country |
| `409` | The country already has a holiday with that name on that date |
| `413` | The uploaded file exceeds 5 MB |
| `415` | No parser handles the uploaded file type |

Validation failures add an `errors` object naming each rejected field.

---

## API collection

`postman/Federal-Holidays-API.postman_collection.json` is a Postman v2.1 collection covering
every endpoint plus the error cases. Import it and run it against `http://localhost:8080`; the
`baseUrl`, `countryCode` and `holidayId` variables are defined inside the collection, so there is
no separate environment to import.

`Add holiday` writes the new id into the `holidayId` variable, so `Get`, `Update` and `Delete`
work immediately afterwards without editing anything. The two upload requests need a file picked
in the `file` field, because Postman does not carry file contents inside an exported collection —
choose one of the files in `samples/`.

## Swagger specification

The specification is generated from the code by springdoc-openapi and served live at
`/v3/api-docs` (YAML at `/v3/api-docs.yaml`), with Swagger UI at `/swagger-ui.html`.

A snapshot is committed at `docs/openapi.yaml` so the specification can be read without starting
the application. `OpenApiSnapshotTest` rewrites that file on every `./mvnw verify`, so a change to
a controller that is not reflected in the committed specification shows up as a dirty working
tree rather than as documentation that quietly went stale.

---

## How the code is organised

```
web/         Controllers, request and response DTOs, the RFC 7807 exception handler
service/     Business rules: HolidayService, CountryService, HolidayImportService
importer/    The file upload strategy: HolidayFileParser and its implementations
repository/  Spring Data repositories and the composable query specifications
domain/      The Country and Holiday JPA entities
```

Controllers do HTTP, services own the rules, repositories own persistence. DTOs are Java records
and never leak entities to callers.

### Extending it to another country

Countries are rows in the `country` table, not an enum. Supporting Mexico is one migration:

```sql
INSERT INTO country (code, name) VALUES ('MX', 'Mexico');
```

Every endpoint then works for `MX` immediately. Because `CountryService.requireByCode` validates
against that table, the API stays closed to unknown codes without hard-coding the known ones.

### Extending it to another file format

`HolidayFileParser` has three methods: the format label, whether it supports a given upload, and
how to read it. `HolidayFileParserRegistry` receives every implementation Spring finds and picks
the first one that claims the file:

```java
@Component
public class XmlHolidayFileParser implements HolidayFileParser {
    public String format() { return "xml"; }
    public boolean supports(String filename, String contentType) { ... }
    public List<HolidayImportRow> parse(InputStream inputStream) { ... }
}
```

Adding that class is the whole change. No existing class needs to be edited, and the new format
shows up in `GET /holidays/upload/formats` on its own.

---

## Assumptions

These were the open questions in the brief, and the decisions taken.

1. **Countries are reference data, not code.** The brief asked for Canada and the USA but wanted
   extensibility, so countries are seeded rows keyed by ISO 3166-1 alpha-2 codes. An enum would
   have forced a release for every new country.
2. **A holiday is unique per country, date and name**, matched case-insensitively. Two different
   holidays may share a date, and the same holiday name may recur in different years. The
   constraint is enforced in the database as well as in the service.
3. **Only federal scope is modelled.** Provincial and state holidays, and the distinction between
   a holiday's actual date and its observed date, are out of scope. A holiday moved to a Monday is
   recorded as its own row, as `samples/` shows.
4. **`PUT` is a full replacement** of name, date and description, which is what `PUT` means. There
   is no `PATCH`.
5. **An upload applies to the country in the URL.** Upload files carry no country column, which
   keeps them consistent with the rest of the API and avoids a file quietly writing to a country
   the caller did not name.
6. **Uploads are upserts.** A row whose country, date and name already exist updates that holiday
   instead of failing, so re-uploading a corrected file is safe to repeat.
7. **A bad row does not fail the upload.** Unreadable rows are reported individually in `errors`
   and the remaining rows are committed. Structural problems — an empty file, a missing header, a
   file type with no parser — do fail the whole request, because nothing sensible can be applied.
8. **No authentication or authorisation.** The brief did not mention it and adding a half-designed
   scheme would have been worse than leaving the seam clean.
9. **Dates are ISO-8601 `yyyy-MM-dd`; audit timestamps are UTC instants.** The API neither reads
   nor writes local time zones.
10. **No holiday calculation.** The API stores the dates it is given; it does not derive "the third
    Monday in January". That belongs in a calendar library, not in a CRUD service.
11. **Uploads are capped at 5 MB** and processed synchronously, which is comfortable for national
    holiday lists. A larger feed would want an asynchronous job.
12. **`DELETE` was added** although the brief only asked for add, update and list. Without it a
    mistyped holiday could never be removed.

## Notes

- Tests run on H2 in PostgreSQL mode against the same Flyway migrations, so the schema is
  exercised by the test suite. Swapping the tests onto Testcontainers and a real PostgreSQL image
  would close the last gap, at the cost of requiring Docker to run `./mvnw verify`.
- Only the two country rows are seeded. Holidays are left to the reviewer to add, either through
  the API or by uploading a file from `samples/`, so the upload endpoint is exercised rather than
  bypassed.
- `spring.jpa.hibernate.ddl-auto` is `validate`. Hibernate never changes the schema; Flyway owns
  it, and a mismatch between the entities and the migrations fails at startup rather than in
  production.
- With more time the next things on the list would be optimistic locking with ETags on `PUT`,
  an asynchronous path for large uploads, and observability beyond the actuator health endpoint.
