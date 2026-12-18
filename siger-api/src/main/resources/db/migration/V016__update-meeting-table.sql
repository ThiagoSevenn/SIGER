ALTER TABLE bd_siger.tb_meeting
ADD COLUMN started_at TIMESTAMP DEFAULT NULL,
ADD COLUMN ended_at TIMESTAMP DEFAULT NULL,
ADD COLUMN is_present BOOLEAN NOT NULL DEFAULT true;

ALTER TABLE bd_siger.tb_meeting
RENAME COLUMN meeting_date TO estimated_meeting_date;
