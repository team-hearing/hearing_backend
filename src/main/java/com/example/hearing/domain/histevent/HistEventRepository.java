package com.example.hearing.domain.histevent;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HistEventRepository extends JpaRepository<HistEvent, Long> {

    /**
     * 이벤트를 event_date 내림차순으로 정렬해 반환.
     * images/videos 컬렉션은 lazy 로딩이며 @BatchSize로 N+1을 피한다.
     */
    List<HistEvent> findAllByOrderByEventDateDesc();

    boolean existsByEventName(String eventName);

    long countByEventKind(EventKind kind);

    boolean existsByEventKindAndEventNameAndEventDate(EventKind kind, String eventName, java.time.LocalDate eventDate);

    List<HistEvent> findAllByEventKindOrderByEventDateDesc(EventKind kind);

    @Query("SELECT e FROM HistEvent e LEFT JOIN FETCH e.images " +
           "WHERE e.eventKind = :kind AND e.eventName = :name AND e.eventDate = :date")
    Optional<HistEvent> findWithImagesByKindAndNameAndDate(
        @Param("kind") EventKind kind,
        @Param("name") String name,
        @Param("date") java.time.LocalDate date);

    @Query("SELECT e FROM HistEvent e LEFT JOIN FETCH e.images WHERE e.eventName = :name")
    Optional<HistEvent> findWithImagesByName(@Param("name") String name);
}
