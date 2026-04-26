package com.example.hearing.domain.histevent;

import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/hist-events")
@RequiredArgsConstructor
public class HistEventController {

    private final HistEventService service;

    /** GET /hist-events/grouped-by-year — FE Admin이 호출하는 첫 엔드포인트 */
    @GetMapping("/grouped-by-year")
    public Map<Integer, List<HistEventResponse>> groupedByYear() {
        return service.groupedByYear();
    }

    /** GET /hist-events/{id} — 사건 상세 */
    @GetMapping("/{id}")
    public HistEventResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }
}
