CREATE TABLE health_metrics (
    id UUID PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    metric_type VARCHAR(50) NOT NULL,
    value NUMERIC(10,4) NOT NULL,
    unit VARCHAR(50),
    recorded_at TIMESTAMPTZ NOT NULL,
    received_at TIMESTAMPTZ NOT NULL,
    source_device VARCHAR(255)
);

CREATE INDEX idx_health_metrics_user_recorded ON health_metrics (user_id, recorded_at DESC);

CREATE TABLE anomaly_alerts (
    id UUID PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    metric_id UUID NOT NULL REFERENCES health_metrics(id),
    severity VARCHAR(20) NOT NULL,
    message TEXT NOT NULL,
    detected_at TIMESTAMPTZ NOT NULL,
    acknowledged BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_anomaly_alerts_user ON anomaly_alerts (user_id);
