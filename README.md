# DevConnect API — Group B (Lab 01)

Complete Spring Boot + JPA/PostgreSQL implementation of the **Developer** and **Project** modules using request/response DTOs at the API boundary, service-layer entity mapping, derived Spring Data queries, and custom JPQL queries.

- **Group**: Group B (`https://github.com/ayushsharmasst/DevConnectGroupB`)
- **Stack**: Java 17, Spring Boot 4.1.2, Spring Web MVC, Spring Data JPA (Hibernate), PostgreSQL

---

## Setup & Database Instructions

1. Create a local PostgreSQL database and user (e.g., `devconnectB`):
   ```sql
   CREATE DATABASE devconnectB;
   CREATE USER devconnect_b WITH PASSWORD 'your_local_password';
   GRANT ALL PRIVILEGES ON DATABASE devconnectB TO devconnect_b;
   ```
2. Configure credentials locally **without committing passwords** using either:
   - Environment variables:
     ```powershell
     $env:DB_URL="jdbc:postgresql://localhost:5432/devconnectB"
     $env:DB_USERNAME="devconnect_b"
     $env:DB_PASSWORD="your_local_password"
     .\mvnw.cmd spring-boot:run
     ```
   - Or a gitignored `src/main/resources/application-local.properties` file:
     ```properties
     spring.datasource.url=jdbc:postgresql://localhost:5432/devconnectB
     spring.datasource.username=devconnect_b
     spring.datasource.password=your_local_password
     ```
3. Run the automated test suite (uses H2 in PostgreSQL compatibility mode under the `test` profile):
   ```powershell
   .\mvnw.cmd test
   ```

---

## API Endpoints

### Developer Module (`/api/v1/developers`)
| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create developer | `201`, `400`, `409` |
| `GET` | `/api/v1/developers` | List all developers | `200` |
| `GET` | `/api/v1/developers/{id}` | Get developer by ID | `200`, `404` |
| `PUT` | `/api/v1/developers/{id}` | Full update of developer | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/v1/developers/{id}` | Delete developer | `204`, `404` |
| `GET` | `/api/v1/developers/search?skill=...&name=...&count=...` | Skill-based developer search | `200`, `400` |

### Project Module (`/api/v1/projects`)
| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create project | `201`, `400`, `404`, `409` |
| `GET` | `/api/v1/projects` | List all projects (or filter by `?developerId=`) | `200`, `404` |
| `GET` | `/api/v1/projects/{id}` | Get project by ID | `200`, `404` |
| `GET` | `/api/v1/projects/developer/{developerId}` | Projects where developer is owner or member | `200`, `404` |
| `GET` | `/api/v1/projects/search?skill=...` | Skill-based project search | `200`, `400` |
| `PUT` | `/api/v1/projects/{id}` | Full update of project | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of project | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/v1/projects/{id}` | Delete project | `204`, `404` |

---

## Request / Response DTO Contracts

### Developer DTOs
- **`CreateDeveloperRequestDTO`** / **`UpdateDeveloperRequestDTO`**:
  - Required: `name`, `email`, `phoneNumber`, `bio`
  - Optional: `city`, `yearsOfExperience` (0–60), `gitHubUrl`, `linkedInUrl`, `skills` (`List<String>` skill names, resolved/created in `skills` table)
  - Full update (`PUT`) replaces all mutable fields; omitted optional fields are cleared.
- **`PatchDeveloperRequestDTO`**:
  - All fields optional. Omitted fields and explicit `null` values stay unchanged; non-null blank strings for `name`/`email`/`phoneNumber`/`bio` return `400 Bad Request`; passing `"skills": []` clears skills.
- **`DeveloperResponseDTO`**:
  - Returns `developerId`, `name`, `email`, `bio`, `city`, `skills` (`List<String>`), `linkedInURL`, `githubInURL`, `yearsOfExperience`, `ownedProjectIds` (`List<Long>`), `createdAt`, `updatedAt`.
  - Excludes `phoneNumber` and avoids nested entity graphs.

### Project DTOs
- **`CreateProjectRequestDTO`** / **`UpdateProjectRequestDTO`**:
  - Required: `title`, `description`, `ownerId` (`status` optional on create defaulting to `OPEN`; required on `PUT`: `OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`).
  - Optional: `skills` (`List<String>`), `members` (`List<{ developerId, memberRole }>` where `memberRole` is `OWNER`, `ADMIN`, `MENTOR`, or `CONTRIBUTOR`).
  - Full update (`PUT`) replaces all fields and clears omitted `skills`/`members`.
- **`PatchProjectRequestDTO`**:
  - All fields optional. Omitted fields and explicit `null` values remain unchanged; passing `[]` for `skills` or `members` clears that collection.
- **`ProjectResponseDTO`**:
  - Returns `projectId`, `title`, `description`, `status`, `ownerId`, `ownerName`, `skills` (`List<String>`), `members` (`List<ProjectMemberSummaryDTO>`), `createdAt`, `updatedAt`.

---

## Verification Checklist
- Automated integration tests in `DevConnectApiIntegrationTest` verify:
  - Developer & Project create, list all, retrieve by ID, full `PUT`, partial `PATCH` (confirming omitted fields and explicit `null` values stay unchanged while `[]` clears collections), and `DELETE` (including cascading deletes for project members and owned projects).
  - Skill-based search on both modules (including `name` and `count` filters on developers) with matching, non-matching, and blank/missing `skill` query parameter handling without duplicate results.
  - Projects-by-developer lookup across both `owner` and `members` relationships (including `/api/v1/projects?developerId=` and `/api/v1/projects/developer/{developerId}`) without duplicates even when a developer is both owner and member.
  - `404 Not Found` on unknown IDs and `409 Conflict` on duplicate email/phone/linkedIn/github or duplicate `(title, ownerId)`.
- Postman collection included in `DevConnect_GroupB.postman_collection.json` (ordered sequentially across `01 - Developers`, `02 - Projects`, and `03 - Cleanup (Deletes)`).
- No incomplete work.
