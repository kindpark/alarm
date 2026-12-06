-- 기준: 빈 MySQL 8.4 에 ddl-auto=create 로 Hibernate 가 만든 스키마 (2026-12-06 덤프)
-- Hibernate 와 다른 점 (일부러 바꾼 것)
--  1. unique 제약 이름: 무작위(UKac78...) 대신 uk_notification_event_id. 나중에 V2 에서 이름으로 가리킬 수 있게
--  2. idx_notification_recipient_id 추가: 알림 목록·안 읽은 수가 전부 recipient_id 로 찾고 id 순으로 정렬한다.
--     InnoDB 보조 인덱스 끝에는 기본 키(id)가 붙어서 (recipient_id, id) 로 저장된다
CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    recipient_id BIGINT,
    type VARCHAR(255),
    actor_id BIGINT,
    post_id BIGINT,
    event_id VARCHAR(255) NOT NULL,
    is_read BIT(1) NOT NULL,
    created_at DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_notification_event_id UNIQUE (event_id),
    INDEX idx_notification_recipient_id (recipient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
