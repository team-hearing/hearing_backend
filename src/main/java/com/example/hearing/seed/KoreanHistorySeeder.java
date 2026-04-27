package com.example.hearing.seed;

import com.example.hearing.domain.histevent.HistEvent;
import com.example.hearing.domain.histevent.HistEventRepository;
import com.example.hearing.domain.histevent.HistImage;
import com.example.hearing.domain.histevent.ImageLicense;
import java.time.OffsetDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * "seed" 프로파일: 한국사 38건을 다단계 fallback으로 위키백과에서 자동 수집해 DB에 적재 후 종료.
 *
 * Fallback 순서 (앞 단계 성공 시 다음 단계는 스킵):
 *   1. 직접 wikiTitle (한글)
 *   2. 한글 위키 opensearch(displayName) 결과 페이지의 요약
 *   3. 영문 위키 opensearch(displayName) 결과 페이지의 요약
 *
 * 이미지가 없는 페이지면 description만이라도 채운다.
 */
@Component
@Profile("seed")
@RequiredArgsConstructor
@Slf4j
public class KoreanHistorySeeder implements CommandLineRunner {

    private final HistEventRepository repository;
    private final WikipediaClient wikipedia;
    private final ConfigurableApplicationContext context;

    @Override
    public void run(String... args) {
        long existing = repository.count();
        log.info("Seed 시작 — 기존 hist_event 행수: {}", existing);

        int inserted = 0;
        int withImage = 0;
        int withoutImage = 0;

        for (KoreanEventSeed seed : KoreanHistorySeedData.EVENTS) {
            if (repository.existsByEventName(seed.displayName())) {
                log.info("- 스킵 (이미 존재): {}", seed.displayName());
                continue;
            }

            HistEvent event = HistEvent.builder()
                    .eventName(seed.displayName())
                    .eventDate(seed.eventDate())
                    .startDate(seed.startDate())
                    .endDate(seed.endDate())
                    .createdAt(OffsetDateTime.now())
                    .updatedAt(OffsetDateTime.now())
                    .build();

            ResolvedSource src = resolve(seed);

            if (src.summary != null) {
                if (src.summary.extract() != null && !src.summary.extract().isBlank()) {
                    event.setDescription(src.summary.extract());
                }
                if (src.summary.imageUrl() != null) {
                    HistImage img = HistImage.builder()
                            .event(event)
                            .url(src.summary.imageUrl())
                            .alt(seed.displayName())
                            .source(src.sourceLabel)
                            .sourceUrl(src.summary.pageUrl())
                            .author("Wikipedia contributors")
                            .license(ImageLicense.OTHER)
                            .licenseUrl("https://commons.wikimedia.org/wiki/Commons:Licensing")
                            .primary(true)
                            .createdAt(OffsetDateTime.now())
                            .build();
                    event.getImages().add(img);
                    withImage++;
                } else {
                    withoutImage++;
                    log.info("- 이미지 없음 ({}): {}", src.sourceLabel, seed.displayName());
                }
            } else {
                withoutImage++;
                log.info("- 위키 페이지 못 찾음: {}", seed.displayName());
            }

            repository.save(event);
            inserted++;
        }

        log.info("Seed 종료 — 삽입 {}건 (이미지 있음 {}, 이미지 없음 {})", inserted, withImage, withoutImage);
        log.info("Seed 완료 → 애플리케이션 종료");
        int exit = org.springframework.boot.SpringApplication.exit(context, () -> 0);
        System.exit(exit);
    }

    private ResolvedSource resolve(KoreanEventSeed seed) {
        // 1) 직접 wikiTitle 한글 요약
        Optional<WikipediaClient.PageSummary> direct = wikipedia.getKoreanSummary(seed.wikiTitle());
        if (direct.isPresent()) {
            return new ResolvedSource(direct.get(), "Wikipedia (한국어)");
        }

        // 2) 한글 검색
        Optional<String> koTitle = wikipedia.searchKoreanTopMatch(seed.displayName());
        if (koTitle.isPresent()) {
            Optional<WikipediaClient.PageSummary> hit = wikipedia.getKoreanSummary(koTitle.get());
            if (hit.isPresent()) {
                log.info("  ↳ 한글 검색 매칭 [{}] for {}", koTitle.get(), seed.displayName());
                return new ResolvedSource(hit.get(), "Wikipedia (한국어)");
            }
        }

        // 3) 영문 검색
        Optional<String> enTitle = wikipedia.searchEnglishTopMatch(seed.displayName());
        if (enTitle.isPresent()) {
            Optional<WikipediaClient.PageSummary> hit = wikipedia.getEnglishSummary(enTitle.get());
            if (hit.isPresent()) {
                log.info("  ↳ 영문 검색 매칭 [{}] for {}", enTitle.get(), seed.displayName());
                return new ResolvedSource(hit.get(), "Wikipedia (English)");
            }
        }

        return new ResolvedSource(null, null);
    }

    private record ResolvedSource(WikipediaClient.PageSummary summary, String sourceLabel) {}
}
