package com.urlshortener.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ShortenRequest {

    @NotBlank(message = "URL must not be blank")
    @Pattern(regexp = "^(https?://).+", message = "URL must start with http:// or https://")
    private String url;

    @Size(min = 3, max = 10, message = "Custom alias must be 3-10 characters")
    @Pattern(regexp = "^[a-zA-Z0-9_-]*$", message = "Alias can only contain letters, numbers, - and _")
    private String customAlias;

    // Optional: expire after N days (null = never expires)
    @Min(value = 1, message = "Expiry must be at least 1 day")
    private Integer expiresInDays;
}
