package com.urlshortener.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ShortenResponse {
    private String shortUrl;
    private String shortCode;
    private String originalUrl;
    private String createdAt;
    private String expiresAt;
}
