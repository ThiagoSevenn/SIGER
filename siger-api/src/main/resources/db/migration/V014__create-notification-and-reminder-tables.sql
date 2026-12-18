CREATE TABLE bd_siger.tb_notification(
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    meeting_id BIGINT,
    type VARCHAR(50) NOT NULL,
    title VARCHAR(150) NOT NULL,
    message VARCHAR(500) NOT NULL,
    read_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    FOREIGN KEY (user_id) REFERENCES bd_siger.tb_user(id) ON DELETE CASCADE,
    FOREIGN KEY (meeting_id) REFERENCES bd_siger.tb_meeting(id) ON DELETE CASCADE
);

CREATE INDEX idx_notification_user_read_created ON bd_siger.tb_notification(user_id, read_at, created_at DESC);

-- Controle de idempotência dos lembretes. A chave inclui meeting_date (snapshot):
-- se a reunião for remarcada, novos lembretes voltam a ser elegíveis sem reset.
CREATE TABLE bd_siger.tb_meeting_reminder(
    id BIGSERIAL PRIMARY KEY,
    participant_id BIGINT NOT NULL,
    reminder_type VARCHAR(10) NOT NULL,
    meeting_date TIMESTAMP NOT NULL,
    sent_at TIMESTAMP NOT NULL,
    FOREIGN KEY (participant_id) REFERENCES bd_siger.tb_participant(id) ON DELETE CASCADE,
    CONSTRAINT uq_meeting_reminder UNIQUE (participant_id, reminder_type, meeting_date)
);
