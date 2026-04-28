package com.urlshortener;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.urlshortener.dto.ShortenRequest;
import com.urlshortener.repository.UrlRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class UrlShortenerApplicationTests {

    @Autowired MockMvc     mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UrlRepository repo;

    @BeforeEach
    void cleanUp() {
        repo.deleteAll();
    }

    // ─── Shorten ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("POST /api/shorten → 201 with short URL")
    void shorten_validUrl_returns201() throws Exception {
        ShortenRequest req = new ShortenRequest();
        req.setUrl("https://www.google.com");

        mvc.perform(post("/api/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.shortCode", hasLength(6)))
            .andExpect(jsonPath("$.originalUrl").value("https://www.google.com"))
            .andExpect(jsonPath("$.expiresAt").value("Never"));
    }

    @Test
    @DisplayName("POST /api/shorten with custom alias → uses alias as code")
    void shorten_customAlias_usesAlias() throws Exception {
        ShortenRequest req = new ShortenRequest();
        req.setUrl("https://www.github.com");
        req.setCustomAlias("github");

        mvc.perform(post("/api/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.shortCode").value("github"));
    }

    @Test
    @DisplayName("POST /api/shorten duplicate alias → 409 Conflict")
    void shorten_duplicateAlias_returns409() throws Exception {
        ShortenRequest req = new ShortenRequest();
        req.setUrl("https://example.com");
        req.setCustomAlias("dup");

        // First request
        mvc.perform(post("/api/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
            .andExpect(status().isCreated());

        // Duplicate
        mvc.perform(post("/api/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message", containsString("already taken")));
    }

    @Test
    @DisplayName("POST /api/shorten blank URL → 400 Bad Request")
    void shorten_blankUrl_returns400() throws Exception {
        mvc.perform(post("/api/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"url\":\"\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/shorten missing http → 400 Bad Request")
    void shorten_noHttpPrefix_returns400() throws Exception {
        mvc.perform(post("/api/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"url\":\"www.google.com\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/shorten with expiry → expiresAt is set")
    void shorten_withExpiry_setsExpiryDate() throws Exception {
        ShortenRequest req = new ShortenRequest();
        req.setUrl("https://example.com");
        req.setExpiresInDays(7);

        mvc.perform(post("/api/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.expiresAt", not("Never")));
    }

    // ─── Redirect ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /{code} → 302 redirect to original URL")
    void redirect_validCode_redirects() throws Exception {
        // Create link first
        ShortenRequest req = new ShortenRequest();
        req.setUrl("https://www.example.com");
        req.setCustomAlias("redir");

        mvc.perform(post("/api/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)));

        mvc.perform(get("/redir"))
            .andExpect(status().is3xxRedirection())
            .andExpect(header().string("Location", "https://www.example.com"));
    }

    @Test
    @DisplayName("GET /{code} unknown code → 404")
    void redirect_unknownCode_returns404() throws Exception {
        mvc.perform(get("/doesnotexist"))
            .andExpect(status().isNotFound());
    }

    // ─── Stats ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/stats/{code} → returns click count")
    void stats_validCode_returnsStats() throws Exception {
        ShortenRequest req = new ShortenRequest();
        req.setUrl("https://stats-test.com");
        req.setCustomAlias("statme");

        mvc.perform(post("/api/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)));

        // Trigger a click
        mvc.perform(get("/statme"));

        mvc.perform(get("/api/stats/statme"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.clickCount").value(1))
            .andExpect(jsonPath("$.shortCode").value("statme"));
    }

    // ─── List All ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/urls → returns list of all links")
    void listAll_returnsAllUrls() throws Exception {
        ShortenRequest r1 = new ShortenRequest(); r1.setUrl("https://a.com"); r1.setCustomAlias("aaa");
        ShortenRequest r2 = new ShortenRequest(); r2.setUrl("https://b.com"); r2.setCustomAlias("bbb");

        mvc.perform(post("/api/shorten").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(r1)));
        mvc.perform(post("/api/shorten").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(r2)));

        mvc.perform(get("/api/urls"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)));
    }

    // ─── Delete ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("DELETE /api/delete/{code} → 200 and link gone")
    void delete_validCode_deletesLink() throws Exception {
        ShortenRequest req = new ShortenRequest();
        req.setUrl("https://delete-me.com");
        req.setCustomAlias("delme");

        mvc.perform(post("/api/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)));

        mvc.perform(delete("/api/delete/delme"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message", containsString("deleted")));

        mvc.perform(get("/delme"))
            .andExpect(status().isNotFound());
    }

    // ─── Health ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/health → UP")
    void health_returnsUp() throws Exception {
        mvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }
}
