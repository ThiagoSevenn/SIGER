-- Preferência de recebimento de e-mail por tipo de notificação.
-- Ausência de linha = habilitado (opt-out). A notificação in-app é sempre gravada.
CREATE TABLE bd_siger.tb_notification_preference(
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    type VARCHAR(50) NOT NULL,
    email_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP NOT NULL,
    FOREIGN KEY (user_id) REFERENCES bd_siger.tb_user(id) ON DELETE CASCADE,
    CONSTRAINT uq_notification_preference UNIQUE (user_id, type)
);
