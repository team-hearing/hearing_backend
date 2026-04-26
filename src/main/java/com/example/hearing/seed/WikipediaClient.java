package com.example.hearing.seed;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 위키백과 REST API에서 페이지 요약(썸네일·설명·링크) 조회.
 * - ko.wikipedia.org → 한국사
 * - 결과 없으면 호출부가 다음 시드로 진행
 */
@Component
@Slf4j
public class WikipediaClient {

    private static final String KO_BASE = "https://ko.wikipedia.org/api/rest_v1/page/summary/";

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final ObjectMapper mapper = new ObjectMapper();

    public Optional<PageSummary> getKoreanSummary(String title) {
        String encoded = URLEncoder.encode(title, StandardCharsets.UTF_8);
        URI uri = URI.create(KO_BASE + encoded);
        HttpRequest req = HttpRequest.newBuilder(uri)
                .header("Accept", "application/json")
                .header("User-Agent", "Hearing/0.1 (https://github.com/team-hearing) bot")
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        try {
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (res.statusCode() == 404) {
                log.warn("Wikipedia 404: {}", title);
                return Optional.empty();
            }
            if (res.statusCode() != 200) {
                log.warn("Wikipedia {} for {}: {}", res.statusCode(), title, res.body());
                return Optional.empty();
            }
            return Optional.of(mapper.readValue(res.body(), PageSummary.class));
        } catch (Exception e) {
            log.warn("Wikipedia fetch failed for {}: {}", title, e.getMessage());
            return Optional.empty();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PageSummary(
            String title,
            String description,
            String extract,
            Image originalimage,
            Image thumbnail,
            ContentUrls content_urls
    ) {
        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Image(String source, Integer width, Integer height) {}

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record ContentUrls(Desktop desktop) {
            @JsonIgnoreProperties(ignoreUnknown = true)
            public record Desktop(String page) {}
        }

        public String pageUrl() {
            return content_urls != null && content_urls.desktop != null ? content_urls.desktop.page : null;
        }

        public String imageUrl() {
            if (originalimage != null && originalimage.source != null) return originalimage.source;
            if (thumbnail != null && thumbnail.source != null) return thumbnail.source;
            return null;
        }
    }
}
