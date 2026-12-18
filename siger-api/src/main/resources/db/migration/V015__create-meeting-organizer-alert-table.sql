-- Controle de idempotência do alerta enviado ao organizador quando nenhum participante confirmou presença.
-- A chave inclui meeting_date (snapshot): se a reunião for remarcada, um novo alerta volta a ser elegível.
CREATE TABLE bd_siger.tb_meeting_organizer_alert(
    id BIGSERIAL PRIMARY KEY,
    meeting_id BIGINT NOT NULL,
    meeting_date TIMESTAMP NOT NULL,
    sent_at TIMESTAMP NOT NULL,
    FOREIGN KEY (meeting_id) REFERENCES bd_siger.tb_meeting(id) ON DELETE CASCADE,
    CONSTRAINT uq_meeting_organizer_alert UNIQUE (meeting_id, meeting_date)
);
