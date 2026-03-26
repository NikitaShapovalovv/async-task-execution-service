CREATE TABLE tasks (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    duration_ms BIGINT NOT NULL CHECK (duration_ms > 0 AND duration_ms <= 86400000),
    status VARCHAR(32) NOT NULL,
    result_message VARCHAR(2000),
    error_message VARCHAR(2000),
    progress_percent INTEGER NOT NULL DEFAULT 0 CHECK (progress_percent >= 0 AND progress_percent <= 100),
    progress_message VARCHAR(1000),
    idempotency_key VARCHAR(255) NOT NULL,
    worker_id VARCHAR(128),
    retry_count INTEGER NOT NULL DEFAULT 0,
    max_retries INTEGER NOT NULL DEFAULT 3,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    started_at TIMESTAMP WITH TIME ZONE,
    finished_at TIMESTAMP WITH TIME ZONE
);

CREATE UNIQUE INDEX uq_tasks_idempotency_key ON tasks(idempotency_key);
CREATE INDEX idx_tasks_status ON tasks(status);
CREATE INDEX idx_tasks_started_at ON tasks(started_at);
CREATE INDEX idx_tasks_created_at ON tasks(created_at);
