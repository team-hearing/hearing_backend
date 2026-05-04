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
 *   1. 직접 wikiTitle (한글 위키)
 *   2. 한글 위키 opensearch(displayName)
 *   3. 영문 위키 langlinks
 *   4. 영문 위키 opensearch
 *   5. media-list[ko]
 *   6. media-list[en]
 *   7. Wikimedia Commons 키워드 검색
 *   8. 국가기록원 오픈 API (API 키 설정 시)
 *
 * 기존 이벤트 중 이미지 없는 건도 재시도해 업데이트한다.
 */
@Component
@Profile("seed")
@RequiredArgsConstructor
@Slf4j
public class KoreanHistorySeeder implements CommandLineRunner {

    private final HistEventRepository repository;
    private final WikipediaClient wikipedia;
    private final WikimediaCommonsClient commons;
    private final NationalArchivesClient archives;
    private final ConfigurableApplicationContext context;

    @Override
    public void run(String... args) {
        long existing = repository.count();
        log.info("Seed 시작 — 기존 hist_event 행수: {}", existing);
        log.info("국가기록원 API: {}", archives.isConfigured() ? "활성" : "미설정 (skip)");

        int inserted = 0;
        int updated = 0;
        int withImage = 0;
        int withoutImage = 0;

        for (KoreanEventSeed seed : KoreanHistorySeedData.EVENTS) {
            Optional<HistEvent> existingOpt = repository.findWithImagesByName(seed.displayName());

            if (existingOpt.isPresent()) {
                HistEvent event = existingOpt.get();
                if (!event.getImages().isEmpty()) {
                    withImage++;
                    log.debug("- skip (이미지 있음): {}", seed.displayName());
                    continue;
                }
                // 기존 이벤트, 이미지 없음 → 추가 시도
                ResolvedSource src = resolve(seed);
                if (src != null && src.imageUrl() != null) {
                    event.getImages().add(buildImage(event, seed.displayName(), src));
                    if (src.description() != null && event.getDescription() == null) {
                        event.setDescription(src.description());
                    }
                    event.setUpdatedAt(OffsetDateTime.now());
                    repository.save(event);
                    withImage++;
                    updated++;
                    log.info("  ↳ 이미지 업데이트: {}", seed.displayName());
                } else {
                    withoutImage++;
                    log.info("- 이미지 없음(기존): {}", seed.displayName());
                }
                continue;
            }

            // 신규 삽입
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
                if (src.description() != null && !src.description().isBlank()) {
                    event.setDescription(src.description());
                }
                if (src.imageUrl() != null) {
                    event.getImages().add(buildImage(event, seed.displayName(), src));
                    withImage++;
                } else {
                    withoutImage++;
                    log.info("- 이미지 없음: {}", seed.displayName());
                }
            }

            repository.save(event);
            inserted++;
        }

        log.info("Seed 종료 — 신규 {}건, 업데이트 {}건 (이미지 있음 {}, 없음 {})",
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
                .author(src.imageSourceLabel().contains("기록원") ? "국가기록원" : "Wikipedia contributors")
                .license(ImageLicense.OTHER)
                .licenseUrl(src.imageSourceLabel().contains("Commons")
                        ? "https://creativecommons.org/licenses/by-sa/4.0/"
                        : src.imageSourceLabel().contains("기록원")
                        ? "https://www.archives.go.kr/next/viewMain.do"
                        : "https://commons.wikimedia.org/wiki/Commons:Licensing")
                .primary(true)
                .createdAt(OffsetDateTime.now())
                .build();
    }

    /**
     * 단계별 fallback으로 Wikipedia → Wikimedia Commons → 국가기록원 순 시도.
     */
    private ResolvedSource resolve(KoreanEventSeed seed) {
        // 1~6: Wikipedia (기존 로직)
        ResolvedSource wikiResult = resolveWikipedia(seed);
        if (wikiResult != null && wikiResult.imageUrl() != null) return wikiResult;

        // 7: Wikimedia Commons — commonsKeyword(영문) 우선, 없으면 displayName
        log.info("  ↳ Commons 시도: {}", seed.displayName());
        String commonsQuery = seed.commonsKeyword() != null ? seed.commonsKeyword() : seed.displayName();
        Optional<String> commonsImg = commons.searchImage(commonsQuery);
        // commonsKeyword로 실패 시 displayName으로 재시도
        if (commonsImg.isEmpty() && seed.commonsKeyword() != null) {
            commonsImg = commons.searchImage(seed.displayName());
        }
        if (commonsImg.isPresent()) {
            String desc = wikiResult != null ? wikiResult.description() : null;
            String pageUrl = "https://commons.wikimedia.org/w/index.php?search=" +
                    java.net.URLEncoder.encode(commonsQuery, java.nio.charset.StandardCharsets.UTF_8);
            log.info("  ↳ Commons 매칭 [{}]: {}", commonsQuery, seed.displayName());
            return new ResolvedSource(desc, pageUrl, commonsImg.get(), "Wikimedia Commons");
        }

        // 8: 국가기록원 API
        if (archives.isConfigured()) {
            log.info("  ↳ 국가기록원 시도: {}", seed.displayName());
            Optional<String> archivesImg = archives.searchImage(seed.displayName());
            if (archivesImg.isPresent()) {
                String desc = wikiResult != null ? wikiResult.description() : null;
                log.info("  ↳ 국가기록원 매칭: {}", seed.displayName());
                return new ResolvedSource(desc, "https://www.archives.go.kr", archivesImg.get(), "국가기록원");
            }
        }

        // description만 있어도 반환
        return wikiResult;
    }

    private ResolvedSource resolveWikipedia(KoreanEventSeed seed) {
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
            if (resolvedKoTitle != null) {
                Optional<String> enFromLink = wikipedia.getEnglishLink(resolvedKoTitle);
                if (enFromLink.isPresent()) {
                    en = wikipedia.getEnglishSummary(enFromLink.get()).orElse(null);
                    if (en != null) log.info("  ↳ langlinks [{}] for {}", enFromLink.get(), seed.displayName());
                }
            }
            if (en == null) {
                Optional<String> enTitle = wikipedia.searchEnglishTopMatch(seed.displayName());
                if (enTitle.isPresent()) {
                    en = wikipedia.getEnglishSummary(enTitle.get()).orElse(null);
                    if (en != null) log.info("  ↳ 영문 검색 [{}] for {}", enTitle.get(), seed.displayName());
                }
            }
        }

        if (ko == null && en == null) return null;

        boolean koHasThumb = ko != null && ko.hasImage();
        boolean enHasThumb = en != null && en.hasImage();

        String mediaImageUrl = null;
        String mediaPageUrl = null;
        String mediaSourceLabel = null;
        if (!koHasThumb && !enHasThumb) {
            if (ko != null && resolvedKoTitle != null) {
                Optional<String> img = wikipedia.firstMediaImage(resolvedKoTitle, "ko");
                if (img.isPresent()) {
                    mediaImageUrl = img.get();
                    mediaPageUrl = ko.pageUrl();
                    mediaSourceLabel = "Wikipedia (한국어)";
                    log.info("  ↳ media-list[ko] for {}", seed.displayName());
                }
            }
            if (mediaImageUrl == null && en != null && en.title() != null) {
                Optional<String> img = wikipedia.firstMediaImage(en.title(), "en");
                if (img.isPresent()) {
                    mediaImageUrl = img.get();
                    mediaPageUrl = en.pageUrl();
                    mediaSourceLabel = "Wikipedia (English)";
                    log.info("  ↳ media-list[en] for {}", seed.displayName());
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
}
