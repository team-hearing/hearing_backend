package com.example.hearing.seed;

import java.time.LocalDate;

/**
 * 한국사 사건 시드 한 건.
 * wikiTitle: ko.wikipedia.org 직접 조회용
 * displayName: DB의 hist_event.event_name
 * commonsKeyword: Wikimedia Commons 영문 검색 키워드 (null이면 displayName으로 검색)
 */
public record KoreanEventSeed(
        String wikiTitle,
        String displayName,
        LocalDate eventDate,
        LocalDate startDate,
        LocalDate endDate,
        String commonsKeyword
) {
    public KoreanEventSeed(String wikiTitle, String displayName, LocalDate eventDate) {
        this(wikiTitle, displayName, eventDate, eventDate, eventDate, null);
    }

    public KoreanEventSeed(String wikiTitle, String displayName, LocalDate eventDate,
                           LocalDate startDate, LocalDate endDate) {
        this(wikiTitle, displayName, eventDate, startDate, endDate, null);
    }
}
