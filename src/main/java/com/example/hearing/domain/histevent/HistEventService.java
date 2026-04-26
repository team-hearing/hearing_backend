package com.example.hearing.domain.histevent;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HistEventService {

    private final HistEventRepository repository;

    /**
     * FE timeline·admin 페이지에서 호출하는 GET /hist-events/grouped-by-year용.
     * 결과는 연도 내림차순으로 정렬된 LinkedHashMap.
     */
    public Map<Integer, List<HistEventResponse>> groupedByYear() {
        List<HistEvent> events = repository.findAllByOrderByEventDateDesc();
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
}
