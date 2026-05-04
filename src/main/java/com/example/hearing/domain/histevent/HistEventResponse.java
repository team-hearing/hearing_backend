package com.example.hearing.domain.histevent;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.util.List;

/**
 * 사건 상세 응답 DTO. FE의 TimelineEvent 타입과 매칭.
 * 노션 BE 설계는 DTO 생략을 권고했으나, JPA 양방향 참조와 lazy 컬렉션 직렬화 문제를
 * 피하기 위해 단순 record DTO로 응답을 고정한다.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record HistEventResponse(
        Long eventId,
        EventKind eventKind,
        String region,
        String eventName,
        String description,
        String keyFigures,
        LocalDate eventDate,
        LocalDate startDate,
        LocalDate endDate,
        ImageMetaResponse thumbnail,
        List<ImageMetaResponse> images,
        List<VideoResponse> videos
) {

    public static HistEventResponse from(HistEvent e) {
        List<ImageMetaResponse> imgs = e.getImages().stream()
                .map(ImageMetaResponse::from)
                .toList();
        ImageMetaResponse thumb = e.getImages().stream()
                .filter(HistImage::isPrimary)
                .findFirst()
                .or(() -> e.getImages().stream().findFirst())
                .map(ImageMetaResponse::from)
                .orElse(null);
        List<VideoResponse> vids = e.getVideos().stream()
                .map(VideoResponse::from)
                .toList();
        return new HistEventResponse(
                e.getEventId(),
                e.getEventKind(),
                e.getRegion(),
                e.getEventName(),
                e.getDescription(),
                e.getKeyFigures(),
                e.getEventDate(),
                e.getStartDate(),
                e.getEndDate(),
                thumb,
                imgs,
                vids
        );
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ImageMetaResponse(
            Long imageId,
            String url,
            String alt,
            String source,
            String sourceUrl,
            String author,
            ImageLicense license,
            String licenseUrl,
            int sortOrder
    ) {
        public static ImageMetaResponse from(HistImage i) {
            return new ImageMetaResponse(
                    i.getImageId(),
                    i.getUrl(),
                    i.getAlt(),
                    i.getSource(),
                    i.getSourceUrl(),
                    i.getAuthor(),
                    i.getLicense(),
                    i.getLicenseUrl(),
                    i.getSortOrder()
            );
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record VideoResponse(
            Long videoId,
            String url,
            String source
    ) {
        public static VideoResponse from(HistVideo v) {
            return new VideoResponse(v.getVideoId(), v.getUrl(), v.getSource());
        }
    }
}
