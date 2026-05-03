-- Index on foreign key for join performance
CREATE INDEX IF NOT EXISTS idx_anomaly_alerts_metric_id ON anomaly_alerts (metric_id);

-- Index for time-range queries on alerts
CREATE INDEX IF NOT EXISTS idx_anomaly_alerts_detected_at ON anomaly_alerts (user_id, detected_at DESC);

-- acknowledged_at column to track when an alert was acknowledged
ALTER TABLE anomaly_alerts ADD COLUMN IF NOT EXISTS acknowledged_at TIMESTAMPTZ;
