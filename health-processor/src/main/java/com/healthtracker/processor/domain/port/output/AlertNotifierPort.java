package com.healthtracker.processor.domain.port.output;

import com.healthtracker.processor.domain.model.AnomalyAlert;

/**
 * Output port for sending real-time alert notifications.
 */
public interface AlertNotifierPort {

    /**
     * Sends a real-time notification for the given anomaly alert.
     *
     * @param alert the alert to notify about
     */
    void notify(AnomalyAlert alert);
}
