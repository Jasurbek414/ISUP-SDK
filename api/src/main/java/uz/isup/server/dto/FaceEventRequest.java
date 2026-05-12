package uz.isup.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Data Transfer Object for incoming face events from Hikvision or other biometric devices.
 */
public record FaceEventRequest(
        @NotBlank(message = "Device ID must not be blank")
        String deviceId,

        @NotNull(message = "Timestamp must not be null")
        OffsetDateTime timestamp,

        @NotBlank(message = "Image (Base64) must not be blank")
        String image,

        Map<String, Object> meta
) {
}
