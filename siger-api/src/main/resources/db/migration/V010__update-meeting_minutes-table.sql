ALTER TABLE bd_siger.tb_meeting_minutes
ADD COLUMN version INTEGER NOT NULL DEFAULT 1,
ADD COLUMN is_current BOOLEAN NOT NULL DEFAULT true,
ADD COLUMN created_at TIMESTAMP,
ADD COLUMN user_id BIGINT;

ALTER TABLE bd_siger.tb_meeting_minutes
ADD CONSTRAINT fk_meeting_minutes_user
FOREIGN KEY (user_id) REFERENCES bd_siger.tb_user(id) ON DELETE CASCADE;