CREATE TABLE bd_siger.tb_meeting_minutes(
    id BIGSERIAL PRIMARY KEY,
    meeting_id BIGINT NOT NULL,
    objectives VARCHAR(1000) NOT NULL,
    notes VARCHAR(1000) NOT NULL,
    decision VARCHAR(1000) NOT NULL,
    FOREIGN KEY (meeting_id) REFERENCES bd_siger.tb_meeting(id) ON DELETE CASCADE
);