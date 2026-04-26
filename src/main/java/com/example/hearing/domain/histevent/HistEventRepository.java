package com.example.hearing.domain.histevent;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistEventRepository extends JpaRepository<HistEvent, Long> {

    @EntityGraph(attributePaths = {"images", "videos"})
    List<HistEvent> findAllByOrderByEventDateDesc();

    @EntityGraph(attributePaths = {"images", "videos"})
    @Override
    java.util.Optional<HistEvent> findById(Long id);
}
