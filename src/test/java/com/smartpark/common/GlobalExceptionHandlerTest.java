package com.smartpark.common;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

    record Body(@NotBlank String name) {}

    @RestController
    static class TestController {
        @GetMapping("/t/notfound")
        void nf() { throw new NotFoundException("nope"); }

        @GetMapping("/t/conflict")
        void cf() { throw new ConflictException("taken"); }

        @GetMapping("/t/num/{id}")
        void num(@org.springframework.web.bind.annotation.PathVariable Long id) {}

        @PostMapping("/t/body")
        void body(@Valid @RequestBody Body b) {}
    }

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
        mvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler(clock)).build();
    }

    @Test
    void notFound_returns404Body() throws Exception {
        mvc.perform(get("/t/notfound"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("nope"))
                .andExpect(jsonPath("$.path").value("/t/notfound"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    void conflict_returns409Body() throws Exception {
        mvc.perform(get("/t/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("taken"))
                .andExpect(jsonPath("$.path").value("/t/conflict"));
    }

    @Test
    void invalidBody_returns400WithDetails() throws Exception {
        mvc.perform(post("/t/body").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/t/body"))
                .andExpect(jsonPath("$.details.name").exists());
    }

    @Test
    void wrongMethod_returns405() throws Exception {
        mvc.perform(post("/t/notfound"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.path").value("/t/notfound"));
    }

    @Test
    void typeMismatch_returns400() throws Exception {
        mvc.perform(get("/t/num/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/t/num/abc"));
    }

    @Test
    void malformedJson_returns400()throws Exception {
        mvc.perform(post("/t/body").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Malformed JSON request"))
                .andExpect(jsonPath("$.path").value("/t/body"));
    }
}
