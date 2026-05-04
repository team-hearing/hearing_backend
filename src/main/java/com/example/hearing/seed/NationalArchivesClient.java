package com.example.hearing.seed;

import com.fasterxml.jackson.databind.JsonNode;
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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 국가기록원 기록물 오픈 API 클라이언트.
 *
 * API 키 발급:
 *   1. https://www.data.go.kr 회원가입
 *   2. "국가기록원 기록물 오픈 API" 검색 → 활용신청
 *   3. application.yml에 hearing.archives.service-key=발급키 설정
 *
 * 키 미설정 시 모든 호출 skip (Optional.empty 반환).
 */
@Component
@Slf4j
public class NationalArchivesClient {

    private static final String API_BASE =
            "http://api.archives.go.kr/next/openapi/viewItemList.do";

    @Value("${hearing.archives.service-key:}")
    private String serviceKey;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final ObjectMapper mapper = new ObjectMapper();

    public boolean isConfigured() {
        return serviceKey != null && !serviceKey.isBlank();
    }

    /**
     * 키워드로 기록물 사진 검색 → 첫 번째 이미지 URL 반환.
     * 응답 구조: response.body.items[].thumbsPath 또는 filePath
     */
    public Optional<String> searchImage(String keyword) {
        if (!isConfigured()) return Optional.empty();
        try {
            String url = API_BASE
                    + "?ServiceKey=" + URLEncoder.encode(serviceKey, StandardCharsets.UTF_8)
                    + "&keyword=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8)
                    + "&mediaType=Photo&pageSize=5&pageNum=1&type=json";

            HttpResponse<String> res = http.send(
                    HttpRequest.newBuilder(URI.create(url))
                            .header("Accept", "application/json")
                            .header("User-Agent", "Hearing/0.1 (https://github.com/team-hearing) bot")
                            .timeout(Duration.ofSeconds(15))
                            .GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (res.statusCode() != 200) {
                log.warn("국가기록원 API {} for {}", res.statusCode(), keyword);
                return Optional.empty();
            }

            JsonNode root = mapper.readTree(res.body());
            // 응답 구조: response.body.items (array) 또는 response.body.items.item (array)
            JsonNode items = root.path("response").path("body").path("items");
            if (items.isMissingNode()) return Optional.empty();

            JsonNode arr = items.isArray() ? items : items.path("item");
            if (!arr.isArray() || arr.size() == 0) return Optional.empty();

            JsonNode first = arr.get(0);
            String thumb = first.path("thumbsPath").asText(null);
            if (thumb == null || thumb.isBlank()) {
                thumb = first.path("filePath").asText(null);
            }
            if (thumb == null || thumb.isBlank()) return Optional.empty();

            // http → https 정규화
            if (thumb.startsWith("http://")) thumb = "https://" + thumb.substring(7);
            return Optional.of(thumb);
        } catch (Exception e) {
            log.warn("국가기록원 API 실패 for {}: {}", keyword, e.getMessage());
            return Optional.empty();
        }
    }
}
