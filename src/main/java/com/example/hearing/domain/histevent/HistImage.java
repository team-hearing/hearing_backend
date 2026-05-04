package com.example.hearing.domain.histevent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "hist_image")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HistImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "image_id")
    private Long imageId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private HistEvent event;

    @Column(name = "url", nullable = false, length = 1000)
    private String url;

    @Column(name = "alt", length = 500)
    private String alt;

    @Column(name = "source", length = 200)
    private String source;

    @Column(name = "source_url", length = 1000)
    private String sourceUrl;

    @Column(name = "author", length = 200)
    private String author;

    @Enumerated(EnumType.STRING)
    @Column(name = "license", nullable = false, length = 32)
    @Builder.Default
    private ImageLicense license = ImageLicense.OTHER;

    @Column(name = "license_url", length = 1000)
    private String licenseUrl;

    @Column(name = "is_primary", nullable = false)
    @Builder.Default
    private boolean primary = false;

    @Column(name = "sort_order", nullable = false)
    @Builder.Default
    private int sortOrder = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}
