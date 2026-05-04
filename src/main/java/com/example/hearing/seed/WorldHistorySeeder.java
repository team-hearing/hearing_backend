package com.example.hearing.seed;

import com.example.hearing.domain.histevent.EventKind;
import com.example.hearing.domain.histevent.HistEvent;
import com.example.hearing.domain.histevent.HistEventRepository;
import com.example.hearing.domain.histevent.HistImage;
import com.example.hearing.domain.histevent.ImageLicense;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
 * wikiTitle 필드가 있으면 직접 조회, 없으면 title로 opensearch 검색.
 * 기존 이벤트 중 이미지가 없는 경우도 업데이트한다.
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
        int updated = 0;
        int withImage = 0;
        int withoutImage = 0;

        for (WorldEventSeedJson seed : seeds) {
            String displayName = seed.title();
            LocalDate eventDate = LocalDate.of(seed.year(), 1, 1);

            Optional<HistEvent> existingOpt = repository.findWithImagesByKindAndNameAndDate(
                    EventKind.WORLD, displayName, eventDate);

            if (existingOpt.isPresent()) {
                HistEvent existing = existingOpt.get();
                if (!existing.getImages().isEmpty()) {
                    log.debug("skip (이미지 있음): {}", displayName);
                    withImage++;
                    continue;
                }
                // 기존 이벤트이지만 이미지 없음 → 이미지 추가 시도
                ResolvedSource src = resolve(displayName, seed.wikiTitle());
                if (src != null) {
                    if (src.description() != null && existing.getDescription() == null) {
                        existing.setDescription(src.description());
                    }
                    if (src.imageUrl() != null) {
                        HistImage img = buildImage(existing, displayName, src);
                        existing.getImages().add(img);
                        existing.setUpdatedAt(OffsetDateTime.now());
                        repository.save(existing);
                        withImage++;
                        updated++;
                        log.info("  ↳ 이미지 업데이트: {}", displayName);
                    } else {
                        withoutImage++;
                        log.info("- 이미지 없음(기존): {}", displayName);
                    }
                } else {
                    withoutImage++;
                    log.info("- 위키 페이지 못 찾음(기존): {}", displayName);
                }
                continue;
            }

            // 신규 삽입
            HistEvent event = HistEvent.builder()
                    .eventKind(EventKind.WORLD)
                    .region(seed.region())
                    .eventName(displayName)
                    .eventDate(eventDate)
                    .startDate(eventDate)
                    .endDate(LocalDate.of(seed.year(), 12, 31))
                    .createdAt(OffsetDateTime.now())
                    .updatedAt(OffsetDateTime.now())
                    .build();

            ResolvedSource src = resolve(displayName, seed.wikiTitle());
            if (src != null) {
                if (src.description() != null && !src.description().isBlank()) {
                    event.setDescription(src.description());
                }
                if (src.imageUrl() != null) {
                    event.getImages().add(buildImage(event, displayName, src));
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

        log.info("World seed 종료 — 신규 {}건, 업데이트 {}건 (이미지 있음 {}, 없음 {})",
                inserted, updated, withImage, withoutImage);
        log.info("Seed 완료 → 애플리케이션 종료");
        int exit = org.springframework.boot.SpringApplication.exit(context, () -> 0);
        System.exit(exit);
    }

    private HistImage buildImage(HistEvent event, String displayName, ResolvedSource src) {
        return HistImage.builder()
                .event(event)
                .url(src.imageUrl())
                .alt(displayName)
                .source(src.imageSourceLabel())
                .sourceUrl(src.pageUrl())
                .author("Wikipedia contributors")
                .license(ImageLicense.OTHER)
                .licenseUrl("https://commons.wikimedia.org/wiki/Commons:Licensing")
                .primary(true)
                .createdAt(OffsetDateTime.now())
                .build();
    }

    private List<WorldEventSeedJson> loadSeeds() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        try (InputStream in = new ClassPathResource("seed/world-events.json").getInputStream()) {
            return mapper.readValue(in, mapper.getTypeFactory()
                    .constructCollectionType(List.class, WorldEventSeedJson.class));
        }
    }

    /**
     * wikiTitle 우선 직접 조회 → displayName 직접 조회 → opensearch 검색 순으로 시도.
     * 이미지 없으면 langlinks + en 검색 + media-list fallback.
     */
    private ResolvedSource resolve(String displayName, String wikiTitle) {
        // 1단계: wikiTitle or displayName으로 직접 조회
        String resolvedKoTitle = null;
        WikipediaClient.PageSummary ko = null;

        if (wikiTitle != null && !wikiTitle.isBlank()) {
            ko = wikipedia.getKoreanSummary(wikiTitle).orElse(null);
            if (ko != null) {
                resolvedKoTitle = wikiTitle;
                log.debug("  ↳ wikiTitle 직접 [{}]", wikiTitle);
            }
        }
        if (ko == null && !displayName.equals(wikiTitle)) {
            ko = wikipedia.getKoreanSummary(displayName).orElse(null);
            if (ko != null) {
                resolvedKoTitle = displayName;
            }
        }

        // 2단계: opensearch (wikiTitle 먼저, 없으면 displayName)
        if (ko == null) {
            String searchQuery = (wikiTitle != null && !wikiTitle.isBlank()) ? wikiTitle : displayName;
            Optional<String> koTitle = wikipedia.searchKoreanTopMatch(searchQuery);
            if (koTitle.isPresent()) {
                ko = wikipedia.getKoreanSummary(koTitle.get()).orElse(null);
                if (ko != null) {
                    resolvedKoTitle = koTitle.get();
                    log.info("  ↳ ko 검색 [{}] for {}", koTitle.get(), displayName);
                }
            }
        }

        // 3단계: 영문 위키 (ko 이미지 없을 때)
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
                String enQuery = (wikiTitle != null && !wikiTitle.isBlank()) ? wikiTitle : displayName;
                Optional<String> enTitle = wikipedia.searchEnglishTopMatch(enQuery);
                if (enTitle.isPresent()) {
                    en = wikipedia.getEnglishSummary(enTitle.get()).orElse(null);
                    if (en != null) log.info("  ↳ en 검색 [{}] for {}", enTitle.get(), displayName);
                }
            }
        }

        if (ko == null && en == null) return null;

        boolean koHasImg = ko != null && ko.hasImage();
        boolean enHasImg = en != null && en.hasImage();

        // 4단계: summary 이미지 없으면 media-list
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

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WorldEventSeedJson(int year, String title, String region, String wikiTitle) {}
}
