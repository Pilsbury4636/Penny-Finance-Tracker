package com.penuel.finance.common;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyPath;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.penuel.finance.WebTestConfig;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@WebMvcTest(GlobalExceptionHandlerTest.ThrowingController.class)
@Import({GlobalExceptionHandlerTest.ThrowingController.class, WebTestConfig.class})
@WithMockUser
class GlobalExceptionHandlerTest {

    record NameRequest(@NotBlank String name) {
    }

    @RestController
    static class ThrowingController {
        @GetMapping("/test/not-found")
        void notFound() {
            throw new NotFoundException("Account not found");
        }

        @GetMapping("/test/conflict")
        void conflict() {
            throw new ConflictException("Name already exists");
        }

        @GetMapping("/test/bad-request")
        void badRequest() {
            throw new IllegalArgumentException("Name is required");
        }

        @GetMapping("/test/data-integrity")
        void dataIntegrity() {
            throw new DataIntegrityViolationException("duplicate key value violates unique constraint uk_secret");
        }

        @GetMapping("/test/invalid-credentials")
        void invalidCredentials() {
            throw new InvalidCredentialsException("Invalid username or password");
        }

        @GetMapping("/test/bad-sort")
        void badSort() {
            PropertyPath.from("banana", NameRequest.class);
        }

        @PostMapping("/test/validated")
        void validated(@Valid @RequestBody NameRequest request) {
        }

        @GetMapping("/test/needs-user")
        Long needsUser(@CurrentUserId Long userId) {
            return userId;
        }
    }

    @Autowired
    private MockMvc mvc;

    @Test
    void notFoundBecomes404() throws Exception {
        mvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Account not found"));
    }

    @Test
    void conflictBecomes409() throws Exception {
        mvc.perform(get("/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Name already exists"));
    }

    @Test
    void illegalArgumentBecomes400() throws Exception {
        mvc.perform(get("/test/bad-request"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Name is required"));
    }

    @Test
    void dataIntegrityBecomes409WithoutLeakingDetails() throws Exception {
        mvc.perform(get("/test/data-integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Request conflicts with existing data"));
    }

    @Test
    void unknownSortFieldBecomes400() throws Exception {
        mvc.perform(get("/test/bad-sort"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Unknown sort field: banana"));
    }

    @Test
    void failedValidationBecomes400NamingTheField() throws Exception {
        mvc.perform(post("/test/validated")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.name").value("must not be blank"));
    }

    @Test
    void missingUserBecomes401ProblemDetail() throws Exception {
        mvc.perform(get("/test/needs-user"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("A valid login token is required"));
    }

    @Test
    void invalidCredentialsBecomes401() throws Exception {
        mvc.perform(get("/test/invalid-credentials"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Invalid username or password"));
    }
}
