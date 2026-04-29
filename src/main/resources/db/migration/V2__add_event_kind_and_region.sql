-- V2: hist_event에 사건 종류(KOREAN/WORLD)와 region 추가.
-- 기존 행은 모두 KOREAN으로 마이그레이션.

ALTER TABLE hist_event
    ADD COLUMN event_kind VARCHAR(16) NOT NULL DEFAULT 'KOREAN',
    ADD COLUMN region     VARCHAR(100);

-- 사건 종류별 조회용 인덱스
CREATE INDEX idx_hist_event_kind ON hist_event(event_kind);
CREATE INDEX idx_hist_event_kind_date ON hist_event(event_kind, event_date DESC);
