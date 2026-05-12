package uz.isup.server.dto;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Message payload to be sent to RabbitMQ for processing.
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
