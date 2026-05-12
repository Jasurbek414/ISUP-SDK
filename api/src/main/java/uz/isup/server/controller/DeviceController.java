package uz.isup.server.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import uz.isup.server.service.IsupServerManager;

import java.util.Map;

/**
 * REST API Controller - Qurilmalarni masofadan boshqarish.
 * 
 * ISUP 5.0 da qurilmaga buyruq yuborish ISAPI PassThrough orqali amalga oshiriladi.
 * Qurilma avval CMS ga ro'yxatdan o'tishi kerak (loginID avtomatik olinadi).
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/device")
@RequiredArgsConstructor
public class DeviceController {

    private final IsupServerManager isupServerManager;
    private final ObjectMapper objectMapper;

    /**
     * Qurilma holat ma'lumotlarini olish.
     * Qurilma ISUP orqali ulanganidan so'ng ishlaydi.
     */
    @GetMapping("/{loginId}/info")
    public ResponseEntity<String> getDeviceInfo(@PathVariable int loginId) {
        try {
            String result = isupServerManager.isapiPassThrough(loginId,
                    "GET /ISAPI/System/deviceInfo", null);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Failed to get device info: {}", e.getMessage());
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }

    /**
     * Qurilmaga yuz yuklash (ISAPI PassThrough orqali).
     * Face ID qurilmasining xotirasiga xodim yuzini yuborish.
     */
    @PostMapping("/{loginId}/face")
    public ResponseEntity<String> uploadFace(@PathVariable int loginId,
                                              @RequestBody Map<String, Object> faceData) {
        try {
            // ISAPI URL for face upload
            String url = "POST /ISAPI/Intelligent/FDLib/FaceDataRecord?format=json";
            String jsonBody = objectMapper.writeValueAsString(faceData);

            String result = isupServerManager.isapiPassThrough(loginId, url, jsonBody);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Failed to upload face: {}", e.getMessage());
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }

    /**
     * Qurilmadan yuzni o'chirish.
     */
    @DeleteMapping("/{loginId}/face/{faceId}")
    public ResponseEntity<String> deleteFace(@PathVariable int loginId,
                                              @PathVariable String faceId) {
        try {
            String url = "DELETE /ISAPI/Intelligent/FDLib/FDSearch/Delete?format=json&FDID=1&FPID=" + faceId;
            String result = isupServerManager.isapiPassThrough(loginId, url, null);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Failed to delete face: {}", e.getMessage());
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }

    /**
     * Eshikni masofadan ochish (Access Control).
     */
    @PostMapping("/{loginId}/door/open")
    public ResponseEntity<String> openDoor(@PathVariable int loginId) {
        try {
            String url = "PUT /ISAPI/AccessControl/RemoteControl/door/1";
            String body = """
                <RemoteControlDoor>
                    <cmd>open</cmd>
                </RemoteControlDoor>
                """;
            String result = isupServerManager.isapiPassThrough(loginId, url, body);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Failed to open door: {}", e.getMessage());
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }

    /**
     * Qurilma kamerasi rasmini olish.
     */
    @GetMapping("/{loginId}/snapshot")
    public ResponseEntity<String> getSnapshot(@PathVariable int loginId) {
        try {
            String url = "GET /ISAPI/Streaming/channels/101/picture";
            String result = isupServerManager.isapiPassThrough(loginId, url, null);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Failed to capture snapshot: {}", e.getMessage());
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }
}
