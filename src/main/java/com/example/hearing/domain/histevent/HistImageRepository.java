package com.example.hearing.domain.histevent;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface HistImageRepository extends JpaRepository<HistImage, Long> {
    Optional<HistImage> findByImageIdAndEvent_EventId(Long imageId, Long eventId);
}
