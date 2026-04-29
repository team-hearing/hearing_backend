package com.example.hearing.domain.histevent;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistEventRepository extends JpaRepository<HistEvent, Long> {

    /**
     * 이벤트를 event_date 내림차순으로 정렬해 반환.
     * images/videos 컬렉션은 lazy 로딩이며 @BatchSize로 N+1을 피한다.
     */
    List<HistEvent> findAllByOrderByEventDateDesc();

    boolean existsByEventName(String eventName);

    long countByEventKind(EventKind kind);

    boolean existsByEventKindAndEventNameAndEventDate(EventKind kind, String eventName, java.time.LocalDate eventDate);

    java.util.List<HistEvent> findAllByEventKindOrderByEventDateDesc(EventKind kind);
}
