CREATE TABLE IF NOT EXISTS processed_events (
    event_id varchar(255) PRIMARY KEY,
    processed_at timestamptz NOT NULL DEFAULT now()
);
