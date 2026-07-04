package com.moneymind.apiserver.exception;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Full context under the `test` profile (loads reliably); addFilters = false bypasses security so
// the nested stub /test routes are reachable. The @ControllerAdvice under test is component-scanned,
// as is the nested StubController below.
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Import(GlobalExceptionHandlerTest.StubController.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void resourceNotFound_returns404WithErrorBody() throws Exception {
        mockMvc.perform(get("/test/not-found").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("User not found with id: 99"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void businessException_returns400WithErrorBody() throws Exception {
        // A single-arg BusinessException defaults to 400 BAD_REQUEST (the app-wide default).
        mockMvc.perform(get("/test/business-error").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Email already in use"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void unexpectedException_returns500() throws Exception {
        mockMvc.perform(get("/test/error").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }

    @RestController
    @RequestMapping("/test")
    static class StubController {

        @GetMapping("/not-found")
        void notFound() {
            throw new ResourceNotFoundException("User", 99L);
        }

        @GetMapping("/business-error")
        void businessError() {
            throw new BusinessException("Email already in use");
        }

        @GetMapping("/error")
        void genericError() {
            throw new RuntimeException("boom");
        }
    }
}
