package uz.isup.server.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import uz.isup.server.dto.FaceEventRequest;
import uz.isup.server.dto.FaceEventResponse;
import uz.isup.server.service.FaceEventPublisher;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/face")
@RequiredArgsConstructor
public class FaceEventController {

    private final FaceEventPublisher eventPublisher;

    @PostMapping("/event")
    public ResponseEntity<FaceEventResponse> receiveEvent(@Valid @RequestBody FaceEventRequest request) {
        log.debug("Received face event from device: {}", request.deviceId());
        
        UUID eventId = eventPublisher.publishEvent(request);
        
        return ResponseEntity.accepted().body(FaceEventResponse.accepted(eventId));
    }
}
