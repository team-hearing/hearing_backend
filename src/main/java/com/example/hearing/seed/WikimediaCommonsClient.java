package com.example.hearing.seed;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Wikimedia Commons 이미지 검색 API (API 키 불필요, CC 라이선스).
 * 키워드 → 파일 검색 → 이미지 URL 반환. SVG/동영상 제외.
 */
@Component
@Slf4j
public class WikimediaCommonsClient {

    private static final String API = "https://commons.wikimedia.org/w/api.php";

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * 키워드로 Commons 검색 → 첫 번째 이미지 URL 반환.
     * 없으면 Optional.empty().
     */
    public Optional<String> searchImage(String keyword) {
        try {
            String searchUrl = API + "?action=query&list=search&srsearch="
                    + encode(keyword) + "&srnamespace=6&format=json&srlimit=10";

            HttpResponse<String> res = get(searchUrl);
            if (res.statusCode() != 200) return Optional.empty();

            @SuppressWarnings("unchecked")
            Map<String, Object> root = mapper.readValue(res.body(), Map.class);
            @SuppressWarnings("unchecked")
            Map<String, Object> query = (Map<String, Object>) root.get("query");
            if (query == null) return Optional.empty();

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> results = (List<Map<String, Object>>) query.get("search");
            if (results == null || results.isEmpty()) return Optional.empty();

            for (Map<String, Object> item : results) {
                String title = (String) item.get("title");
                if (title == null) continue;
                String lower = title.toLowerCase();
                if (lower.endsWith(".svg") || lower.endsWith(".ogg")
                        || lower.endsWith(".ogv") || lower.endsWith(".webm")
                        || lower.endsWith(".pdf")) continue;

                Optional<String> url = imageUrl(title);
                if (url.isPresent()) return url;
            }
            return Optional.empty();
        } catch (Exception e) {
            log.warn("Wikimedia Commons search failed for {}: {}", keyword, e.getMessage());
            return Optional.empty();
        }
    }

    @SuppressWarnings("unchecked")
    private Optional<String> imageUrl(String fileTitle) {
        try {
            String infoUrl = API + "?action=query&titles=" + encode(fileTitle)
                    + "&prop=imageinfo&iiprop=url%7Cmime&format=json";

            HttpResponse<String> res = get(infoUrl);
            if (res.statusCode() != 200) return Optional.empty();

            Map<String, Object> root = mapper.readValue(res.body(), Map.class);
            Map<String, Object> query = (Map<String, Object>) root.get("query");
            if (query == null) return Optional.empty();

            Map<String, Object> pages = (Map<String, Object>) query.get("pages");
            if (pages == null) return Optional.empty();

            for (Object val : pages.values()) {
                Map<String, Object> page = (Map<String, Object>) val;
                List<Map<String, Object>> info = (List<Map<String, Object>>) page.get("imageinfo");
                if (info == null || info.isEmpty()) continue;
                Object url = info.get(0).get("url");
                if (url != null) return Optional.of(url.toString());
            }
            return Optional.empty();
        } catch (Exception e) {
            log.warn("Wikimedia Commons imageinfo failed for {}: {}", fileTitle, e.getMessage());
            return Optional.empty();
        }
    }

    private HttpResponse<String> get(String url) throws Exception {
        return http.send(
                HttpRequest.newBuilder(URI.create(url))
                        .header("Accept", "application/json")
                        .header("User-Agent", "Hearing/0.1 (https://github.com/team-hearing) bot")
                        .timeout(Duration.ofSeconds(15))
                        .GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
