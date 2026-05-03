package com.healthtracker.contracts;

/** Kafka topic name constants shared by both services. */
public final class Topics {

  public static final String HEALTH_METRICS_RAW = "health.metrics.raw";
  public static final String HEALTH_METRICS_RAW_DLT = "health.metrics.raw.DLT";

  private Topics() {}
}
