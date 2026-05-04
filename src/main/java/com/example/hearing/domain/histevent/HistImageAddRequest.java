package com.example.hearing.domain.histevent;

import jakarta.validation.constraints.NotBlank;

public record HistImageAddRequest(
        @NotBlank String url,
        String alt,
        String source,
        String sourceUrl,
        String author,
        ImageLicense license,
        String licenseUrl,
        boolean primary
) {}
