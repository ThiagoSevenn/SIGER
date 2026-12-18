ALTER TABLE bd_siger.tb_meeting_minutes
    ADD COLUMN ai_notes     TEXT,
    ADD COLUMN ai_decisions TEXT,
    ADD COLUMN ai_status    VARCHAR(20);