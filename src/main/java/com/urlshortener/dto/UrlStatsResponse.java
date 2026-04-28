package com.urlshortener.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UrlStatsResponse {
    private String shortUrl;
    private String shortCode;
    private String originalUrl;
    private long   clickCount;
    private String createdAt;
    private String expiresAt;
}
