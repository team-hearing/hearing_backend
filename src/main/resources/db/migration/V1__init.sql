-- V1: Hearing 초기 스키마 (한국 시대별 역사 사건 + 미디어 + 사용자)
-- ERD: HistEvent 1-N HistImage / HistEvent 1-N HistVideo

CREATE TABLE hist_event (
    event_id    BIGSERIAL PRIMARY KEY,
    event_name  VARCHAR(200) NOT NULL,
    description TEXT,
    key_figures VARCHAR(500),
    event_date  DATE,
    start_date  DATE,
    end_date    DATE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_hist_event_event_date ON hist_event(event_date);

CREATE TABLE hist_image (
    image_id    BIGSERIAL PRIMARY KEY,
    event_id    BIGINT NOT NULL REFERENCES hist_event(event_id) ON DELETE CASCADE,
    url         VARCHAR(1000) NOT NULL,
    alt         VARCHAR(500),
    source      VARCHAR(200),
    source_url  VARCHAR(1000),
    author      VARCHAR(200),
    license     VARCHAR(32) NOT NULL DEFAULT 'OTHER',
    license_url VARCHAR(1000),
    is_primary  BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_hist_image_event ON hist_image(event_id);

CREATE TABLE hist_video (
    video_id   BIGSERIAL PRIMARY KEY,
    event_id   BIGINT NOT NULL REFERENCES hist_event(event_id) ON DELETE CASCADE,
    url        VARCHAR(1000) NOT NULL,
    source     VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_hist_video_event ON hist_video(event_id);

CREATE TABLE app_user (
    user_id    BIGSERIAL PRIMARY KEY,
    username   VARCHAR(100) UNIQUE NOT NULL,
    email      VARCHAR(200) UNIQUE,
    role       VARCHAR(32) NOT NULL DEFAULT 'USER',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
