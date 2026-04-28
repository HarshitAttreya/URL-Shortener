package com.urlshortener.controller;

import com.urlshortener.dto.*;
import com.urlshortener.service.UrlService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
public class UrlController {

    private final UrlService service;

    public UrlController(UrlService service) {
        this.service = service;
    }

    // POST /api/shorten
    @PostMapping("/api/shorten")
    public ResponseEntity<ShortenResponse> shorten(@Valid @RequestBody ShortenRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.shorten(req));
    }

    // GET /{code} — redirect
    @GetMapping("/{code}")
    public void redirect(@PathVariable String code, HttpServletResponse response)
            throws IOException {
        response.sendRedirect(service.resolve(code));
    }

    // GET /api/stats/{code}
    @GetMapping("/api/stats/{code}")
    public ResponseEntity<UrlStatsResponse> stats(@PathVariable String code) {
        return ResponseEntity.ok(service.getStats(code));
    }

    // GET /api/urls — list all short links
    @GetMapping("/api/urls")
    public ResponseEntity<List<UrlListResponse>> listAll() {
        return ResponseEntity.ok(service.listAll());
    }

    // DELETE /api/delete/{code}
    @DeleteMapping("/api/delete/{code}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable String code) {
        service.delete(code);
        return ResponseEntity.ok(Map.of("message", "Short URL deleted successfully."));
    }

    // GET /api/health
    @GetMapping("/api/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
            "status", "UP", "service", "SnipURL", "version", "1.0.0"
        ));
    }
}
