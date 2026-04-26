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
 * "seed" 프로파일로 띄울 때 한국사 38건을 위키백과에서 자동 수집해 DB에 적재한 뒤 종료한다.
 * 운영/dev에서는 Bean으로 등록되지 않는다.
 *
 *   ./gradlew bootRun --args='--spring.profiles.active=seed'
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
        // @Transactional 제거: System.exit가 메서드 종료 전 트랜잭션 commit을 막아 데이터가 롤백됨.
        // 각 repository.save()는 Spring Data JPA의 기본 단일 트랜잭션으로 안전하게 commit된다.
        long existing = repository.count();
        log.info("Seed 시작 — 기존 hist_event 행수: {}", existing);

        int inserted = 0;
        int withImage = 0;
        int withoutImage = 0;

        for (KoreanEventSeed seed : KoreanHistorySeedData.EVENTS) {
            // 동일 이름 사건이 이미 있으면 스킵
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

            Optional<WikipediaClient.PageSummary> summaryOpt = wikipedia.getKoreanSummary(seed.wikiTitle());
            if (summaryOpt.isPresent()) {
                WikipediaClient.PageSummary s = summaryOpt.get();
                if (s.extract() != null && !s.extract().isBlank()) {
                    event.setDescription(s.extract());
                }
                String imgUrl = s.imageUrl();
                if (imgUrl != null) {
                    HistImage img = HistImage.builder()
                            .event(event)
                            .url(imgUrl)
                            .alt(seed.displayName())
                            .source("Wikipedia (한국어)")
                            .sourceUrl(s.pageUrl())
                            .author("Wikipedia contributors")
                            .license(ImageLicense.OTHER) // 보수적 — 실제 라이선스는 추후 검토 필요
                            .licenseUrl("https://commons.wikimedia.org/wiki/Commons:Licensing")
                            .primary(true)
                            .createdAt(OffsetDateTime.now())
                            .build();
                    event.getImages().add(img);
                    withImage++;
                } else {
                    withoutImage++;
                    log.info("- 이미지 없음: {}", seed.displayName());
                }
            } else {
                withoutImage++;
                log.info("- 위키 페이지 없음: {}", seed.displayName());
            }

            repository.save(event);
            inserted++;
        }

        log.info("Seed 종료 — 삽입 {}건 (이미지 있음 {}, 이미지 없음 {})", inserted, withImage, withoutImage);

        // 시드 작업 후 자동 종료
        log.info("Seed 완료 → 애플리케이션 종료");
        int exit = org.springframework.boot.SpringApplication.exit(context, () -> 0);
        System.exit(exit);
    }
}
