package com.example.hearing.domain.histevent;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HistEventService {

    private final HistEventRepository repository;

    // ── 조회 ────────────────────────────────────────────────────────────────

    public Map<Integer, List<HistEventResponse>> groupedByYear() {
        return groupByYear(repository.findAllByEventKindOrderByEventDateDesc(EventKind.KOREAN));
    }

    public Map<Integer, List<HistEventResponse>> worldGroupedByYear() {
        return groupByYear(repository.findAllByEventKindOrderByEventDateDesc(EventKind.WORLD));
    }

    private Map<Integer, List<HistEventResponse>> groupByYear(List<HistEvent> events) {
        Map<Integer, List<HistEventResponse>> grouped = new LinkedHashMap<>();
        for (HistEvent e : events) {
            LocalDate d = e.getEventDate() != null ? e.getEventDate() : e.getStartDate();
            int year = d != null ? d.getYear() : 0;
            grouped.computeIfAbsent(year, y -> new ArrayList<>())
                    .add(HistEventResponse.from(e));
        }
        return grouped;
    }

    public HistEventResponse getById(Long id) {
        return repository.findById(id)
                .map(HistEventResponse::from)
                .orElseThrow(() -> new HistEventNotFoundException(id));
    }

    // ── 사건 생성/수정 (F301) ────────────────────────────────────────────────

    @Transactional
    public HistEventResponse create(HistEventCreateRequest req) {
        HistEvent event = HistEvent.builder()
                .eventName(req.eventName())
                .eventKind(req.eventKind() != null ? req.eventKind() : EventKind.KOREAN)
                .region(req.region())
                .description(req.description())
                .keyFigures(req.keyFigures())
                .eventDate(req.eventDate())
                .startDate(req.startDate())
                .endDate(req.endDate())
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .build();
        return HistEventResponse.from(repository.save(event));
    }

    @Transactional
    public HistEventResponse update(Long id, HistEventUpdateRequest req) {
        HistEvent event = repository.findById(id)
                .orElseThrow(() -> new HistEventNotFoundException(id));
        if (req.eventName() != null) event.setEventName(req.eventName());
        if (req.region() != null)    event.setRegion(req.region());
        if (req.description() != null) event.setDescription(req.description());
        if (req.keyFigures() != null)  event.setKeyFigures(req.keyFigures());
        if (req.eventDate() != null)   event.setEventDate(req.eventDate());
        if (req.startDate() != null)   event.setStartDate(req.startDate());
        if (req.endDate() != null)     event.setEndDate(req.endDate());
        event.setUpdatedAt(OffsetDateTime.now());
        return HistEventResponse.from(repository.save(event));
    }

    // ── 이미지 관리 (F302) ───────────────────────────────────────────────────

    @Transactional
    public HistEventResponse addImage(Long eventId, HistImageAddRequest req) {
        HistEvent event = repository.findById(eventId)
                .orElseThrow(() -> new HistEventNotFoundException(eventId));
        if (req.primary()) {
            event.getImages().forEach(img -> img.setPrimary(false));
        }
        int nextOrder = event.getImages().stream()
                .mapToInt(HistImage::getSortOrder)
                .max().orElse(-1) + 1;
        HistImage image = HistImage.builder()
                .event(event)
                .url(req.url())
                .alt(req.alt())
                .source(req.source())
                .sourceUrl(req.sourceUrl())
                .author(req.author())
                .license(req.license() != null ? req.license() : ImageLicense.OTHER)
                .licenseUrl(req.licenseUrl())
                .primary(req.primary())
                .sortOrder(nextOrder)
                .createdAt(OffsetDateTime.now())
                .build();
        event.getImages().add(image);
        event.setUpdatedAt(OffsetDateTime.now());
        return HistEventResponse.from(repository.save(event));
    }

    @Transactional
    public void deleteImage(Long eventId, Long imageId) {
        HistEvent event = repository.findById(eventId)
                .orElseThrow(() -> new HistEventNotFoundException(eventId));
        HistImage target = event.getImages().stream()
                .filter(img -> img.getImageId().equals(imageId))
                .findFirst()
                .orElseThrow(() -> new HistImageNotFoundException(imageId));
        boolean wasPrimary = target.isPrimary();
        event.getImages().remove(target);
        // 삭제된 이미지가 primary였으면 남은 첫 번째를 primary로 승격
        if (wasPrimary && !event.getImages().isEmpty()) {
            event.getImages().get(0).setPrimary(true);
        }
        event.setUpdatedAt(OffsetDateTime.now());
        repository.save(event);
    }

    @Transactional
    public HistEventResponse reorderImages(Long eventId, ImageReorderRequest req) {
        HistEvent event = repository.findById(eventId)
                .orElseThrow(() -> new HistEventNotFoundException(eventId));
        Map<Long, HistImage> imageMap = event.getImages().stream()
                .collect(Collectors.toMap(HistImage::getImageId, img -> img));
        List<Long> imageIds = req.imageIds();
        for (int i = 0; i < imageIds.size(); i++) {
            HistImage img = imageMap.get(imageIds.get(i));
            if (img != null) {
                img.setSortOrder(i);
                img.setPrimary(i == 0);
            }
        }
        // 요청에 포함되지 않은 이미지는 primary 해제
        imageMap.values().stream()
                .filter(img -> !imageIds.contains(img.getImageId()))
                .forEach(img -> img.setPrimary(false));
        event.setUpdatedAt(OffsetDateTime.now());
        return HistEventResponse.from(repository.save(event));
    }
}
