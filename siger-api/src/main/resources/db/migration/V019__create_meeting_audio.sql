CREATE TABLE bd_siger.tb_meeting_audio (
    id             BIGSERIAL PRIMARY KEY,
    meeting_id     BIGINT      NOT NULL UNIQUE,
    total_segments INTEGER,
    status         VARCHAR(20) NOT NULL DEFAULT 'RECORDING',
    transcript     TEXT,
    CONSTRAINT fk_meeting_audio_meeting
    FOREIGN KEY (meeting_id) REFERENCES bd_siger.tb_meeting (id) ON DELETE CASCADE
);

CREATE TABLE bd_siger.tb_meeting_audio_segment (
    id            BIGSERIAL PRIMARY KEY,
    meeting_id    BIGINT       NOT NULL,
    topic_id      BIGINT,
    segment_index INTEGER      NOT NULL,
    file_path     VARCHAR(500) NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    attempts      INTEGER      NOT NULL DEFAULT 0,
    text          TEXT,
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_segment_meeting_index UNIQUE (meeting_id, segment_index),
    CONSTRAINT fk_segment_meeting
    FOREIGN KEY (meeting_id) REFERENCES bd_siger.tb_meeting (id) ON DELETE CASCADE
);

CREATE INDEX idx_segment_status_updated ON bd_siger.tb_meeting_audio_segment (status, updated_at);
CREATE INDEX idx_segment_topic ON bd_siger.tb_meeting_audio_segment (meeting_id, topic_id);