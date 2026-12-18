CREATE TABLE bd_siger.tb_user_availability(
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    day_of_week VARCHAR(20) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES bd_siger.tb_user(id) ON DELETE CASCADE,
    CONSTRAINT chk_user_availability_time_order CHECK (start_time < end_time)
);

CREATE INDEX idx_user_availability_user_day ON bd_siger.tb_user_availability(user_id, day_of_week);
