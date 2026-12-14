package com.devconnect.DevConnect;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class DevConnectApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void developerCrudSearchAndConflictFlows_workEndToEndWithJpa() throws Exception {
        // Create developer 1
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice",
                                  "email": "alice@devconnect.io",
                                  "phoneNumber": "+919876543210",
                                  "bio": "Backend Engineer",
                                  "city": "Bengaluru",
                                  "yearsOfExperience": 4.0,
                                  "gitHubUrl": "alice-dev",
                                  "linkedInUrl": "https://linkedin.com/in/alice",
                                  "skills": ["Java", "Spring Boot", "java"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.developerId").value(1))
                .andExpect(jsonPath("$.name").value("Alice"))
                .andExpect(jsonPath("$.phoneNumber").doesNotExist())
                .andExpect(jsonPath("$.skills", hasSize(2)))
                .andExpect(jsonPath("$.ownedProjectIds", hasSize(0)));

        // Duplicate email returns 409 Conflict
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice Duplicate",
                                  "email": "ALICE@devconnect.io",
                                  "phoneNumber": "+919999999999",
                                  "bio": "Duplicate email"
                                }
                                """))
                .andExpect(status().isConflict());

        // List all and retrieve by ID
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/developers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alice@devconnect.io"));

        // Skill search (matching & non-matching)
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "spring boot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Alice"));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Partial update (PATCH) leaves untouched fields intact
        mockMvc.perform(patch("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bio": "Senior Java Engineer"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice"))
                .andExpect(jsonPath("$.city").value("Bengaluru"))
                .andExpect(jsonPath("$.bio").value("Senior Java Engineer"))
                .andExpect(jsonPath("$.skills", hasSize(2)));

        // Full update (PUT) replaces optional fields when omitted
        mockMvc.perform(put("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice Updated",
                                  "email": "alice.new@devconnect.io",
                                  "phoneNumber": "+919876543210",
                                  "bio": "Staff Engineer"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Updated"))
                .andExpect(jsonPath("$.city").doesNotExist())
                .andExpect(jsonPath("$.skills", hasSize(0)));

        // Unknown ID returns 404 Not Found
        mockMvc.perform(get("/api/v1/developers/999"))
                .andExpect(status().isNotFound());

        // Search with blank skill or missing skill returns 400 Bad Request
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "  "))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/developers/search"))
                .andExpect(status().isBadRequest());

        // Delete developer removes record and subsequent GET returns 404
        mockMvc.perform(delete("/api/v1/developers/1"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/developers/1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void developerPatchAndSearchFilters_handleExplicitNullsEmptyCollectionsAndConflicts() throws Exception {
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice",
                                  "email": "alice@devconnect.io",
                                  "phoneNumber": "+919876543210",
                                  "bio": "Backend Engineer",
                                  "city": "Bengaluru",
                                  "yearsOfExperience": 4.0,
                                  "gitHubUrl": "alice-dev",
                                  "linkedInUrl": "https://linkedin.com/in/alice",
                                  "skills": ["Java", "Spring Boot"]
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Bob",
                                  "email": "bob@devconnect.io",
                                  "phoneNumber": "+919876543211",
                                  "bio": "Platform Engineer",
                                  "city": "Pune",
                                  "skills": ["Java", "Docker"]
                                }
                                """))
                .andExpect(status().isCreated());

        // Search by skill + name + count
        mockMvc.perform(get("/api/v1/developers/search")
                        .param("skill", "Java")
                        .param("name", "ali"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Alice"));

        mockMvc.perform(get("/api/v1/developers/search")
                        .param("skill", "Java")
                        .param("count", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Explicit nulls in PATCH leave existing values unchanged; empty skills [] clears skills
        mockMvc.perform(patch("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": null,
                                  "city": null,
                                  "skills": []
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice"))
                .andExpect(jsonPath("$.city").value("Bengaluru"))
                .andExpect(jsonPath("$.skills", hasSize(0)));

        // PATCH conflict when changing email to Bob's email returns 409
        mockMvc.perform(patch("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "bob@devconnect.io"
                                }
                                """))
                .andExpect(status().isConflict());

        // PATCH blank required field returns 400
        mockMvc.perform(patch("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   "
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void projectCrudSkillSearchAndProjectsByDeveloper_workEndToEndWithJpa() throws Exception {
        // Seed two developers
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Owner Dev",
                                  "email": "owner@devconnect.io",
                                  "phoneNumber": "+911111111111",
                                  "bio": "Lead dev",
                                  "skills": ["Java"]
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Contributor Dev",
                                  "email": "contrib@devconnect.io",
                                  "phoneNumber": "+912222222222",
                                  "bio": "Contributor",
                                  "skills": ["PostgreSQL"]
                                }
                                """))
                .andExpect(status().isCreated());

        // Create project owned by dev 1 with dev 2 as member
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "DevConnect Platform",
                                  "description": "Developer networking backend",
                                  "status": "IN_PROGRESS",
                                  "ownerId": 1,
                                  "skills": ["Java", "PostgreSQL"],
                                  "members": [
                                    { "developerId": 2, "memberRole": "CONTRIBUTOR" }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").value(1))
                .andExpect(jsonPath("$.ownerId").value(1))
                .andExpect(jsonPath("$.ownerName").value("Owner Dev"))
                .andExpect(jsonPath("$.skills", hasSize(2)))
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].developerId").value(2))
                .andExpect(jsonPath("$.members[0].memberRole").value("CONTRIBUTOR"));

        // Duplicate project title for same owner returns 409 Conflict
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "devconnect platform",
                                  "description": "Duplicate",
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isConflict());

        // List all projects and filter by ?developerId=
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects").param("developerId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].projectId").value(1));

        // Get project by ID
        mockMvc.perform(get("/api/v1/projects/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("DevConnect Platform"))
                .andExpect(jsonPath("$.ownerId").value(1));

        // Projects by developer ID works for both owner (1) and member (2)
        mockMvc.perform(get("/api/v1/projects/developer/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("DevConnect Platform"));

        mockMvc.perform(get("/api/v1/projects/developer/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("DevConnect Platform"));

        // Unknown developer ID returns 404 Not Found
        mockMvc.perform(get("/api/v1/projects/developer/999"))
                .andExpect(status().isNotFound());

        // Creating project with unknown owner or member returns 404 Not Found
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Orphan Project",
                                  "description": "Missing owner",
                                  "ownerId": 999
                                }
                                """))
                .andExpect(status().isNotFound());

        // Project skill-based search (matching & non-matching & missing param)
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "postgresql"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "GraphQL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/v1/projects/search"))
                .andExpect(status().isBadRequest());

        // Partial update (PATCH) keeps existing description, owner, skills, members
        mockMvc.perform(patch("/api/v1/projects/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "COMPLETED",
                                  "title": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.title").value("DevConnect Platform"))
                .andExpect(jsonPath("$.description").value("Developer networking backend"))
                .andExpect(jsonPath("$.skills", hasSize(2)))
                .andExpect(jsonPath("$.members", hasSize(1)));

        // Full update (PUT) replaces members & skills cleanly without unique constraint issues
        mockMvc.perform(put("/api/v1/projects/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "DevConnect v2",
                                  "description": "Rebuilt API",
                                  "status": "OPEN",
                                  "ownerId": 1,
                                  "skills": ["Java"],
                                  "members": [
                                    { "developerId": 1, "memberRole": "OWNER" },
                                    { "developerId": 2, "memberRole": "ADMIN" }
                                  ]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("DevConnect v2"))
                .andExpect(jsonPath("$.skills", hasSize(1)))
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andExpect(jsonPath("$.members[1].memberRole").value("ADMIN"));

        // Developer 1 is both owner and member, yet appears only once in projects-by-developer
        mockMvc.perform(get("/api/v1/projects/developer/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Developer 1 now reports ownedProjectIds = [1]
        mockMvc.perform(get("/api/v1/developers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownedProjectIds[0]").value(1));

        // Delete member developer (2) removes their membership without deleting project 1
        mockMvc.perform(delete("/api/v1/developers/2"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/projects/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].developerId").value(1));

        // Delete project
        mockMvc.perform(delete("/api/v1/projects/1"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/projects/1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletingProjectOwnerWhoIsAlsoMember_cascadesCleanly() throws Exception {
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Solo Owner",
                                  "email": "solo@devconnect.io",
                                  "phoneNumber": "+913333333333",
                                  "bio": "Owner and member"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Solo Project",
                                  "description": "Owned and joined by same dev",
                                  "ownerId": 1,
                                  "members": [
                                    { "developerId": 1, "memberRole": "OWNER" }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/v1/developers/1"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/developers/1"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/projects/1"))
                .andExpect(status().isNotFound());
    }
}
