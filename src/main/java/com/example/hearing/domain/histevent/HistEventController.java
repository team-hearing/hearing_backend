package com.example.hearing.domain.histevent;

import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class HistEventController {

    private final HistEventService service;

    /** GET /hist-events/grouped-by-year — 한국사 연도별 그룹 (FE Timeline·Admin) */
    @GetMapping("/hist-events/grouped-by-year")
    public Map<Integer, List<HistEventResponse>> groupedByYear() {
        return service.groupedByYear();
    }

    /** GET /world-events/grouped-by-year — 세계사 연도별 그룹 (FE Timeline 세계사 영역) */
    @GetMapping("/world-events/grouped-by-year")
    public Map<Integer, List<HistEventResponse>> worldGroupedByYear() {
        return service.worldGroupedByYear();
    }

    /** GET /hist-events/{id} — 사건 상세 (kind 무관) */
    @GetMapping("/hist-events/{id}")
    public HistEventResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }
}
