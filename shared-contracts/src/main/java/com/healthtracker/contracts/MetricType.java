package com.healthtracker.contracts;

/** Canonical set of health metric types exchanged over the Kafka topic. */
public enum MetricType {
  HEART_RATE,
  STEPS,
  CALORIES,
  SPO2,
  HRV,
  WALKING_STEP_LENGTH
}
