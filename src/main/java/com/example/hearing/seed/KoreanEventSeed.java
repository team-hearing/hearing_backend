package com.example.hearing.seed;

import java.time.LocalDate;

/**
 * 한국사 사건 시드 한 건. wikiTitle은 위키백과 검색에 사용하고,
 * displayName은 DB의 hist_event.event_name으로 저장한다 (다를 수 있음).
 */
public record KoreanEventSeed(
        String wikiTitle,
        String displayName,
        LocalDate eventDate,
        LocalDate startDate,
        LocalDate endDate
) {
    public KoreanEventSeed(String wikiTitle, String displayName, LocalDate eventDate) {
        this(wikiTitle, displayName, eventDate, eventDate, eventDate);
    }
}
