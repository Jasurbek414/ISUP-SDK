package uz.isup.server.dto;

import java.util.UUID;

/**
 * Data Transfer Object for responding to face event submissions.
 */
public record FaceEventResponse(
        UUID eventId,
        String status,
        String message
) {
    public static FaceEventResponse accepted(UUID eventId) {
        return new FaceEventResponse(eventId, "ACCEPTED", "Event queued for processing");
    }
}
