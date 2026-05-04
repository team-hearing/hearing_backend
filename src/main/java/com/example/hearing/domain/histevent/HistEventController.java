package com.example.hearing.domain.histevent;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class HistEventController {

    private final HistEventService service;

    // ── 조회 ────────────────────────────────────────────────────────────────

    /** GET /hist-events/grouped-by-year — 한국사 연도별 그룹 */
    @GetMapping("/hist-events/grouped-by-year")
    public Map<Integer, List<HistEventResponse>> groupedByYear() {
        return service.groupedByYear();
    }

    /** GET /world-events/grouped-by-year — 세계사 연도별 그룹 */
    @GetMapping("/world-events/grouped-by-year")
    public Map<Integer, List<HistEventResponse>> worldGroupedByYear() {
        return service.worldGroupedByYear();
    }

    /** GET /hist-events/{id} — 사건 상세 */
    @GetMapping("/hist-events/{id}")
    public HistEventResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    // ── 사건 생성/수정 (F301) ────────────────────────────────────────────────

    /** POST /hist-events — 사건 기초정보 등록 */
    @PostMapping("/hist-events")
    @ResponseStatus(HttpStatus.CREATED)
    public HistEventResponse create(@Valid @RequestBody HistEventCreateRequest req) {
        return service.create(req);
    }

    /** PATCH /hist-events/{id} — 사건 기초정보 수정 (null 필드 스킵) */
    @PatchMapping("/hist-events/{id}")
    public HistEventResponse update(@PathVariable Long id,
                                    @RequestBody HistEventUpdateRequest req) {
        return service.update(id, req);
    }

    // ── 이미지 관리 (F302) ───────────────────────────────────────────────────

    /** POST /hist-events/{id}/images — 이미지 URL 추가 */
    @PostMapping("/hist-events/{id}/images")
    @ResponseStatus(HttpStatus.CREATED)
    public HistEventResponse addImage(@PathVariable Long id,
                                      @Valid @RequestBody HistImageAddRequest req) {
        return service.addImage(id, req);
    }

    /** DELETE /hist-events/{id}/images/{imageId} — 이미지 삭제 */
    @DeleteMapping("/hist-events/{id}/images/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteImage(@PathVariable Long id, @PathVariable Long imageId) {
        service.deleteImage(id, imageId);
    }

    /** PUT /hist-events/{id}/images/reorder — 갤러리 순서 변경 (첫 번째 → primary) */
    @PutMapping("/hist-events/{id}/images/reorder")
    public HistEventResponse reorderImages(@PathVariable Long id,
                                           @Valid @RequestBody ImageReorderRequest req) {
        return service.reorderImages(id, req);
    }
}
