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
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 위키백과 REST + opensearch API.
 * 시드 fallback 순서: 직접 wikiTitle 요약 → 한글 검색 매칭 → 영문 검색+요약.
 */
@Component
@Slf4j
public class WikipediaClient {

    private static final String KO_SUMMARY = "https://ko.wikipedia.org/api/rest_v1/page/summary/";
    private static final String EN_SUMMARY = "https://en.wikipedia.org/api/rest_v1/page/summary/";
    private static final String KO_OPENSEARCH = "https://ko.wikipedia.org/w/api.php?action=opensearch&format=json&limit=1&search=";
    private static final String EN_OPENSEARCH = "https://en.wikipedia.org/w/api.php?action=opensearch&format=json&limit=1&search=";
    private static final String KO_LANGLINKS = "https://ko.wikipedia.org/w/api.php?action=query&prop=langlinks&lllang=en&format=json&titles=";
    private static final String KO_MEDIA = "https://ko.wikipedia.org/api/rest_v1/page/media-list/";
    private static final String EN_MEDIA = "https://en.wikipedia.org/api/rest_v1/page/media-list/";

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final ObjectMapper mapper = new ObjectMapper();

    public Optional<PageSummary> getKoreanSummary(String title) {
        return fetchSummary(KO_SUMMARY, title, "ko");
    }

    public Optional<PageSummary> getEnglishSummary(String title) {
        return fetchSummary(EN_SUMMARY, title, "en");
    }

    /** 한글 위키에서 검색어와 가장 매칭되는 페이지 제목 1건 반환. */
    public Optional<String> searchKoreanTopMatch(String query) {
        return searchTopMatch(KO_OPENSEARCH, query);
    }

    /** 영문 위키에서 검색어와 가장 매칭되는 페이지 제목 1건 반환. */
    public Optional<String> searchEnglishTopMatch(String query) {
        return searchTopMatch(EN_OPENSEARCH, query);
    }

    /**
     * 한글 위키 페이지의 langlinks에서 동일 주제의 영문 페이지 제목을 가져온다.
     * 예: "박근혜 대통령 탄핵" → "Impeachment of Park Geun-hye"
     */
    @SuppressWarnings("unchecked")
    public Optional<String> getEnglishLink(String koTitle) {
        String encoded = urlPath(koTitle);
        URI uri = URI.create(KO_LANGLINKS + encoded);
        HttpRequest req = HttpRequest.newBuilder(uri)
                .header("Accept", "application/json")
                .header("User-Agent", "Hearing/0.1 (https://github.com/team-hearing) bot")
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        try {
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (res.statusCode() != 200) return Optional.empty();
            java.util.Map<String, Object> root = mapper.readValue(res.body(), java.util.Map.class);
            java.util.Map<String, Object> query = (java.util.Map<String, Object>) root.get("query");
            if (query == null) return Optional.empty();
            java.util.Map<String, Object> pages = (java.util.Map<String, Object>) query.get("pages");
            if (pages == null || pages.isEmpty()) return Optional.empty();
            for (Object pageVal : pages.values()) {
                java.util.Map<String, Object> page = (java.util.Map<String, Object>) pageVal;
                List<java.util.Map<String, Object>> ll = (List<java.util.Map<String, Object>>) page.get("langlinks");
                if (ll != null && !ll.isEmpty()) {
                    Object t = ll.get(0).get("*");
                    if (t != null) return Optional.of(t.toString());
                }
            }
            return Optional.empty();
        } catch (Exception e) {
            log.warn("Wikipedia langlinks failed for {}: {}", koTitle, e.getMessage());
            return Optional.empty();
        }
    }

    private Optional<PageSummary> fetchSummary(String base, String title, String lang) {
        String encoded = urlPath(title);
        URI uri = URI.create(base + encoded);
        HttpRequest req = HttpRequest.newBuilder(uri)
                .header("Accept", "application/json")
                .header("User-Agent", "Hearing/0.1 (https://github.com/team-hearing) bot")
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        try {
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (res.statusCode() == 404) return Optional.empty();
            if (res.statusCode() != 200) {
                log.warn("Wikipedia[{}] {} for {}: {}", lang, res.statusCode(), title, truncate(res.body(), 200));
                return Optional.empty();
            }
            return Optional.of(mapper.readValue(res.body(), PageSummary.class));
        } catch (Exception e) {
            log.warn("Wikipedia[{}] fetch failed for {}: {}", lang, title, e.getMessage());
            return Optional.empty();
        }
    }

    private Optional<String> searchTopMatch(String openSearchUrl, String query) {
        // opensearch는 form-encoded 쿼리 파라미터라 + 그대로 OK이지만 통일성 위해 urlPath 사용.
        String encoded = urlPath(query);
        URI uri = URI.create(openSearchUrl + encoded);
        HttpRequest req = HttpRequest.newBuilder(uri)
                .header("Accept", "application/json")
                .header("User-Agent", "Hearing/0.1 (https://github.com/team-hearing) bot")
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        try {
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (res.statusCode() != 200) return Optional.empty();
            // opensearch 응답: [query, [titles], [descs], [urls]]
            List<?> root = mapper.readValue(res.body(), List.class);
            if (root.size() < 2) return Optional.empty();
            Object titles = root.get(1);
            if (!(titles instanceof List<?> list) || list.isEmpty()) return Optional.empty();
            return Optional.ofNullable(list.get(0)).map(Object::toString);
        } catch (Exception e) {
            log.warn("Wikipedia opensearch failed for {}: {}", query, e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * 페이지 본문에 사용된 이미지 첫 번째 URL.
     * summary thumbnail이 없는 페이지에서 보완용으로 호출.
     */
    public Optional<String> firstMediaImage(String title, String lang) {
        String base = "ko".equals(lang) ? KO_MEDIA : EN_MEDIA;
        URI uri = URI.create(base + urlPath(title));
        HttpRequest req = HttpRequest.newBuilder(uri)
                .header("Accept", "application/json")
                .header("User-Agent", "Hearing/0.1 (https://github.com/team-hearing) bot")
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        try {
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (res.statusCode() != 200) return Optional.empty();
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> root = mapper.readValue(res.body(), java.util.Map.class);
            @SuppressWarnings("unchecked")
            List<java.util.Map<String, Object>> items = (List<java.util.Map<String, Object>>) root.get("items");
            if (items == null) return Optional.empty();
            for (java.util.Map<String, Object> item : items) {
                if (!"image".equals(item.get("type"))) continue;
                @SuppressWarnings("unchecked")
                List<java.util.Map<String, Object>> srcset = (List<java.util.Map<String, Object>>) item.get("srcset");
                if (srcset == null || srcset.isEmpty()) continue;
                Object src = srcset.get(0).get("src");
                if (src == null) continue;
                String url = src.toString();
                if (url.startsWith("//")) url = "https:" + url;
                return Optional.of(url);
            }
            return Optional.empty();
        } catch (Exception e) {
            log.warn("Wikipedia media-list[{}] failed for {}: {}", lang, title, e.getMessage());
            return Optional.empty();
        }
    }

    /** URLEncoder는 form-urlencoded라 공백을 "+"로 만든다. 위키 path는 "%20" 또는 "_"를 기대. */
    private static String urlPath(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String truncate(String s, int n) {
        return s == null || s.length() <= n ? s : s.substring(0, n) + "…";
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

        public boolean hasImage() {
            return imageUrl() != null;
        }
    }
}
