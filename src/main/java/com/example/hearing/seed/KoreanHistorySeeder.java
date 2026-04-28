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

            if (src == null) {
                withoutImage++;
                log.info("- 위키 페이지 못 찾음: {}", seed.displayName());
            } else {
                if (src.description != null && !src.description.isBlank()) {
                    event.setDescription(src.description);
                }
                if (src.imageUrl != null) {
                    HistImage img = HistImage.builder()
                            .event(event)
                            .url(src.imageUrl)
                            .alt(seed.displayName())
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
                    log.info("- 이미지 없음 ({}): {}", src.imageSourceLabel, seed.displayName());
                }
            }

            repository.save(event);
            inserted++;
        }

        log.info("Seed 종료 — 삽입 {}건 (이미지 있음 {}, 이미지 없음 {})", inserted, withImage, withoutImage);
        log.info("Seed 완료 → 애플리케이션 종료");
        int exit = org.springframework.boot.SpringApplication.exit(context, () -> 0);
        System.exit(exit);
    }

    /**
     * 한글·영문 위키를 합성해 description은 한글 우선, 이미지는 한글 없으면 영문에서 가져온다.
     *
     * 영문 페이지 발견 우선순위:
     *   a. 한글 페이지의 langlinks에서 영문 제목 추출 (정밀)
     *   b. 영문 위키 opensearch(displayName) (한국어 키워드 매칭은 약하지만 시도)
     */
    private ResolvedSource resolve(KoreanEventSeed seed) {
        String resolvedKoTitle = null;
        WikipediaClient.PageSummary ko = wikipedia.getKoreanSummary(seed.wikiTitle()).orElse(null);
        if (ko != null) {
            resolvedKoTitle = seed.wikiTitle();
        } else {
            Optional<String> koTitle = wikipedia.searchKoreanTopMatch(seed.displayName());
            if (koTitle.isPresent()) {
                ko = wikipedia.getKoreanSummary(koTitle.get()).orElse(null);
                if (ko != null) {
                    resolvedKoTitle = koTitle.get();
                    log.info("  ↳ 한글 검색 매칭 [{}] for {}", koTitle.get(), seed.displayName());
                }
            }
        }

        WikipediaClient.PageSummary en = null;
        if (ko == null || !ko.hasImage()) {
            // a. 한글 페이지의 langlinks
            if (resolvedKoTitle != null) {
                Optional<String> enFromLink = wikipedia.getEnglishLink(resolvedKoTitle);
                if (enFromLink.isPresent()) {
                    en = wikipedia.getEnglishSummary(enFromLink.get()).orElse(null);
                    if (en != null) log.info("  ↳ langlinks 매칭 [{}] for {}", enFromLink.get(), seed.displayName());
                }
            }
            // b. opensearch fallback
            if (en == null) {
                Optional<String> enTitle = wikipedia.searchEnglishTopMatch(seed.displayName());
                if (enTitle.isPresent()) {
                    en = wikipedia.getEnglishSummary(enTitle.get()).orElse(null);
                    if (en != null) log.info("  ↳ 영문 검색 매칭 [{}] for {}", enTitle.get(), seed.displayName());
                }
            }
        }

        if (ko == null && en == null) return null;

        // media-list 보완: summary thumbnail 없는 페이지에서 본문 첫 이미지로 폴백
        String mediaImageUrl = null;
        String mediaPageUrl = null;
        String mediaSourceLabel = null;
        boolean koHasThumb = ko != null && ko.hasImage();
        boolean enHasThumb = en != null && en.hasImage();
        if (!koHasThumb && !enHasThumb) {
            if (ko != null && resolvedKoTitle != null) {
                Optional<String> img = wikipedia.firstMediaImage(resolvedKoTitle, "ko");
                if (img.isPresent()) {
                    mediaImageUrl = img.get();
                    mediaPageUrl = ko.pageUrl();
                    mediaSourceLabel = "Wikipedia (한국어)";
                    log.info("  ↳ media-list[ko] 매칭 for {}", seed.displayName());
                }
            }
            if (mediaImageUrl == null && en != null) {
                String enTitle = en.title() != null ? en.title() : null;
                if (enTitle != null) {
                    Optional<String> img = wikipedia.firstMediaImage(enTitle, "en");
                    if (img.isPresent()) {
                        mediaImageUrl = img.get();
                        mediaPageUrl = en.pageUrl();
                        mediaSourceLabel = "Wikipedia (English)";
                        log.info("  ↳ media-list[en] 매칭 for {}", seed.displayName());
                    }
                }
            }
        }

        String desc =
                (ko != null && ko.extract() != null && !ko.extract().isBlank()) ? ko.extract() :
                (en != null && en.extract() != null && !en.extract().isBlank()) ? en.extract() : null;

        boolean koHasImg = ko != null && ko.hasImage();
        boolean enHasImg = en != null && en.hasImage();

        String imageUrl =
                koHasImg ? ko.imageUrl() :
                enHasImg ? en.imageUrl() :
                mediaImageUrl;  // media-list 폴백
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
}
