package com.urlshortener.service;

import com.urlshortener.config.AppConfig;
import com.urlshortener.dto.*;
import com.urlshortener.model.Url;
import com.urlshortener.repository.UrlRepository;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

@Service
public class UrlService {

    private final UrlRepository repo;
    private final AppConfig     config;

    private static final String CHARS =
        "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final DateTimeFormatter FMT =
        DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    public UrlService(UrlRepository repo, AppConfig config) {
        this.repo   = repo;
        this.config = config;
    }

    public ShortenResponse shorten(ShortenRequest request) {
        String code;
        if (request.getCustomAlias() != null && !request.getCustomAlias().isBlank()) {
            code = request.getCustomAlias().trim();
            if (repo.existsByShortCode(code))
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Alias '" + code + "' is already taken.");
        } else {
            code = generateUniqueCode();
        }

        LocalDateTime expiresAt = null;
        if (request.getExpiresInDays() != null)
            expiresAt = LocalDateTime.now().plusDays(request.getExpiresInDays());

        Url url = Url.builder()
            .originalUrl(request.getUrl())
            .shortCode(code)
            .clickCount(0)
            .expiresAt(expiresAt)
            .build();

        repo.save(url);

        return new ShortenResponse(
            config.getBaseUrl() + "/" + code, code,
            url.getOriginalUrl(),
            url.getCreatedAt().format(FMT),
            expiresAt != null ? expiresAt.format(FMT) : "Never"
        );
    }

    public String resolve(String code) {
        Url url = findByCode(code);
        if (url.getExpiresAt() != null && url.getExpiresAt().isBefore(LocalDateTime.now()))
            throw new ResponseStatusException(HttpStatus.GONE, "This short link has expired.");
        url.setClickCount(url.getClickCount() + 1);
        repo.save(url);
        return url.getOriginalUrl();
    }

    public UrlStatsResponse getStats(String code) {
        Url url = findByCode(code);
        return new UrlStatsResponse(
            config.getBaseUrl() + "/" + code, code,
            url.getOriginalUrl(), url.getClickCount(),
            url.getCreatedAt().format(FMT),
            url.getExpiresAt() != null ? url.getExpiresAt().format(FMT) : "Never"
        );
    }

    public List<UrlListResponse> listAll() {
        return repo.findAll().stream().map(url -> {
            boolean expired = url.getExpiresAt() != null &&
                              url.getExpiresAt().isBefore(LocalDateTime.now());
            return new UrlListResponse(
                config.getBaseUrl() + "/" + url.getShortCode(),
                url.getShortCode(), url.getOriginalUrl(),
                url.getClickCount(),
                url.getCreatedAt().format(FMT),
                url.getExpiresAt() != null ? url.getExpiresAt().format(FMT) : "Never",
                expired
            );
        }).collect(Collectors.toList());
    }

    public void delete(String code) {
        repo.delete(findByCode(code));
    }

    @Scheduled(fixedRate = 3_600_000)
    public void purgeExpiredUrls() {
        List<Url> expired = repo.findAll().stream()
            .filter(u -> u.getExpiresAt() != null && u.getExpiresAt().isBefore(LocalDateTime.now()))
            .collect(Collectors.toList());
        if (!expired.isEmpty()) {
            repo.deleteAll(expired);
            System.out.println("[Scheduler] Purged " + expired.size() + " expired URL(s).");
        }
    }

    private Url findByCode(String code) {
        return repo.findByShortCode(code).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Short URL '" + code + "' not found."));
    }

    private String generateUniqueCode() {
        Random rng = new Random();
        int len = config.getShortCodeLength();
        String code;
        int attempts = 0;
        do {
            StringBuilder sb = new StringBuilder(len);
            for (int i = 0; i < len; i++) sb.append(CHARS.charAt(rng.nextInt(CHARS.length())));
            code = sb.toString();
            if (++attempts > 20) throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR, "Could not generate unique code.");
        } while (repo.existsByShortCode(code));
        return code;
    }
}
