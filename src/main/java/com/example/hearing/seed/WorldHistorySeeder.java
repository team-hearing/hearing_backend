package com.example.hearing.seed;

import com.example.hearing.domain.histevent.EventKind;
import com.example.hearing.domain.histevent.HistEvent;
import com.example.hearing.domain.histevent.HistEventRepository;
import com.example.hearing.domain.histevent.HistImage;
import com.example.hearing.domain.histevent.ImageLicense;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * "seed-world" 프로파일: 세계사 사건을 위키백과에서 자동 수집해 적재.
 *
 *   ./gradlew bootRun --args='--spring.profiles.active=seed-world'
 *
 * 데이터: src/main/resources/seed/world-events.json
 * Fallback 동일 패턴 (한글 페이지 → langlinks → en 페이지 → ko/en media-list).
 */
@Component
@Profile("seed-world")
@RequiredArgsConstructor
@Slf4j
public class WorldHistorySeeder implements CommandLineRunner {

    private final HistEventRepository repository;
    private final WikipediaClient wikipedia;
    private final ConfigurableApplicationContext context;

    @Override
    public void run(String... args) throws Exception {
        log.info("World seed 시작 — 기존 WORLD 사건 행수: {}", repository.countByEventKind(EventKind.WORLD));

        List<WorldEventSeedJson> seeds = loadSeeds();
        log.info("로드된 세계사 시드 {}건", seeds.size());

        int inserted = 0;
        int withImage = 0;
        int withoutImage = 0;

        for (WorldEventSeedJson seed : seeds) {
            String displayName = seed.title();
            // 같은 연도+이름 조합 이미 있으면 스킵
            if (repository.existsByEventKindAndEventNameAndEventDate(
                    EventKind.WORLD, displayName, LocalDate.of(seed.year(), 1, 1))) {
                continue;
            }

            HistEvent event = HistEvent.builder()
                    .eventKind(EventKind.WORLD)
                    .region(seed.region())
                    .eventName(displayName)
                    .eventDate(LocalDate.of(seed.year(), 1, 1))
                    .startDate(LocalDate.of(seed.year(), 1, 1))
                    .endDate(LocalDate.of(seed.year(), 12, 31))
                    .createdAt(OffsetDateTime.now())
                    .updatedAt(OffsetDateTime.now())
                    .build();

            ResolvedSource src = resolve(displayName);
            if (src != null) {
                if (src.description != null && !src.description.isBlank()) {
                    event.setDescription(src.description);
                }
                if (src.imageUrl != null) {
                    HistImage img = HistImage.builder()
                            .event(event)
                            .url(src.imageUrl)
                            .alt(displayName)
                            .source(src.imageSourceLabel)
                            .sourceUrl(src.pageUrl)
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
                }
            } else {
                withoutImage++;
                log.info("- 위키 페이지 못 찾음: {}", displayName);
            }

            repository.save(event);
            inserted++;
        }

        log.info("World seed 종료 — 삽입 {}건 (이미지 있음 {}, 없음 {})", inserted, withImage, withoutImage);
        log.info("Seed 완료 → 애플리케이션 종료");
        int exit = org.springframework.boot.SpringApplication.exit(context, () -> 0);
        System.exit(exit);
    }

    private List<WorldEventSeedJson> loadSeeds() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        try (InputStream in = new ClassPathResource("seed/world-events.json").getInputStream()) {
            return mapper.readValue(in, mapper.getTypeFactory()
                    .constructCollectionType(List.class, WorldEventSeedJson.class));
        }
    }

    /** KoreanHistorySeeder.resolve와 동일 fallback 적용. */
    private ResolvedSource resolve(String displayName) {
        String resolvedKoTitle = null;
        WikipediaClient.PageSummary ko = wikipedia.getKoreanSummary(displayName).orElse(null);
        if (ko != null) {
            resolvedKoTitle = displayName;
        } else {
            Optional<String> koTitle = wikipedia.searchKoreanTopMatch(displayName);
            if (koTitle.isPresent()) {
                ko = wikipedia.getKoreanSummary(koTitle.get()).orElse(null);
                if (ko != null) {
                    resolvedKoTitle = koTitle.get();
                    log.info("  ↳ ko 검색 [{}] for {}", koTitle.get(), displayName);
                }
            }
        }

        WikipediaClient.PageSummary en = null;
        if (ko == null || !ko.hasImage()) {
            if (resolvedKoTitle != null) {
                Optional<String> enFromLink = wikipedia.getEnglishLink(resolvedKoTitle);
                if (enFromLink.isPresent()) {
                    en = wikipedia.getEnglishSummary(enFromLink.get()).orElse(null);
                    if (en != null) log.info("  ↳ langlinks [{}] for {}", enFromLink.get(), displayName);
                }
            }
            if (en == null) {
                Optional<String> enTitle = wikipedia.searchEnglishTopMatch(displayName);
                if (enTitle.isPresent()) {
                    en = wikipedia.getEnglishSummary(enTitle.get()).orElse(null);
                    if (en != null) log.info("  ↳ en 검색 [{}] for {}", enTitle.get(), displayName);
                }
            }
        }

        if (ko == null && en == null) return null;

        boolean koHasImg = ko != null && ko.hasImage();
        boolean enHasImg = en != null && en.hasImage();

        String mediaImageUrl = null;
        String mediaPageUrl = null;
        String mediaSourceLabel = null;
        if (!koHasImg && !enHasImg) {
            if (ko != null && resolvedKoTitle != null) {
                Optional<String> img = wikipedia.firstMediaImage(resolvedKoTitle, "ko");
                if (img.isPresent()) {
                    mediaImageUrl = img.get();
                    mediaPageUrl = ko.pageUrl();
                    mediaSourceLabel = "Wikipedia (한국어)";
                    log.info("  ↳ media-list[ko] for {}", displayName);
                }
            }
            if (mediaImageUrl == null && en != null) {
                String enTitle = en.title();
                if (enTitle != null) {
                    Optional<String> img = wikipedia.firstMediaImage(enTitle, "en");
                    if (img.isPresent()) {
                        mediaImageUrl = img.get();
                        mediaPageUrl = en.pageUrl();
                        mediaSourceLabel = "Wikipedia (English)";
                        log.info("  ↳ media-list[en] for {}", displayName);
                    }
                }
            }
        }

        String desc =
                (ko != null && ko.extract() != null && !ko.extract().isBlank()) ? ko.extract() :
                (en != null && en.extract() != null && !en.extract().isBlank()) ? en.extract() : null;
        String imageUrl =
                koHasImg ? ko.imageUrl() :
                enHasImg ? en.imageUrl() :
                mediaImageUrl;
        String pageUrl =
                koHasImg ? ko.pageUrl() :
                enHasImg ? en.pageUrl() :
                mediaPageUrl != null ? mediaPageUrl :
                (ko != null) ? ko.pageUrl() :
                (en != null) ? en.pageUrl() : null;
        String imageSourceLabel =
                koHasImg ? "Wikipedia (한국어)" :
                enHasImg ? "Wikipedia (English)" :
                mediaSourceLabel != null ? mediaSourceLabel :
                (ko != null) ? "Wikipedia (한국어)" : "Wikipedia (English)";

        return new ResolvedSource(desc, pageUrl, imageUrl, imageSourceLabel);
    }

    private record ResolvedSource(String description, String pageUrl, String imageUrl, String imageSourceLabel) {}

    public record WorldEventSeedJson(int year, String title, String region) {}
}
