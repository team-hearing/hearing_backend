package com.example.hearing.domain.histevent;

import java.time.LocalDate;

/** null 필드는 업데이트 스킵 (PATCH 의미론). */
public record HistEventUpdateRequest(
        String eventName,
        String region,
        String description,
        String keyFigures,
        LocalDate eventDate,
        LocalDate startDate,
        LocalDate endDate
) {}
