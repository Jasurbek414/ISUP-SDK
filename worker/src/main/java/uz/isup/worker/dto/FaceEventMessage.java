package uz.isup.worker.dto;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Message payload received from RabbitMQ.
 * Must match the payload published by the API module.
 */
public record FaceEventMessage(
        UUID eventId,
        String deviceId,
        OffsetDateTime timestamp,
        String imageBase64,
        Map<String, Object> meta,
        long receivedAtEpochMs
) {
}
