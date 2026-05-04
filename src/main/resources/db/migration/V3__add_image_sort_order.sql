-- V3: hist_image에 갤러리 표시 순서(sort_order) 컬럼 추가.
-- 기존 행은 이벤트별 image_id 순서로 초기화.

ALTER TABLE hist_image ADD COLUMN sort_order INT NOT NULL DEFAULT 0;

UPDATE hist_image h
SET sort_order = sub.rn - 1
FROM (
    SELECT image_id,
           ROW_NUMBER() OVER (PARTITION BY event_id ORDER BY image_id) AS rn
    FROM hist_image
) sub
WHERE h.image_id = sub.image_id;

CREATE INDEX idx_hist_image_sort ON hist_image(event_id, sort_order);
