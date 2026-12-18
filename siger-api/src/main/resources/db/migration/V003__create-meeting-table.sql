CREATE TABLE bd_siger.tb_meeting(
    id BIGSERIAL PRIMARY KEY,
    organizer_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    title VARCHAR(100) NOT NULL,
    description VARCHAR (1000) NOT NULL,
    meeting_date TIMESTAMP NOT NULL,
    duration INTEGER NOT NULL,
    status VARCHAR(100) NOT NULL,
    location VARCHAR(100) NOT NULL,
    FOREIGN KEY (organizer_id) REFERENCES bd_siger.tb_user(id) ON DELETE CASCADE
);