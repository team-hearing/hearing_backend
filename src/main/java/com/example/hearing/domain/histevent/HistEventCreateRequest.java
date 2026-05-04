package com.example.hearing.domain.histevent;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public record HistEventCreateRequest(
        @NotBlank String eventName,
        EventKind eventKind,
        String region,
        String description,
        String keyFigures,
        LocalDate eventDate,
        LocalDate startDate,
        LocalDate endDate
) {}
