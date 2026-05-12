package uz.isup.server.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import uz.isup.server.service.DeviceControlService;

@Slf4j
@RestController
@RequestMapping("/api/v1/device")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceControlService deviceControlService;

    // A simple DTO for login requests
    public record DeviceLoginRequest(String ipAddress, short port, String username, String password) {}

    /**
     * Endpoint to remotely open a door connected to the Face ID terminal.
     */
    @PostMapping("/open-door")
    public ResponseEntity<String> openDoor(@RequestBody DeviceLoginRequest req) {
        int userId = deviceControlService.loginToDevice(req.ipAddress(), req.port(), req.username(), req.password());
        
        if (userId < 0) {
            return ResponseEntity.badRequest().body("Failed to login to device. Check credentials or network.");
        }

        try {
            boolean success = deviceControlService.openDoor(userId, 1);
            if (success) {
                return ResponseEntity.ok("Door opened successfully.");
            } else {
                return ResponseEntity.internalServerError().body("Door open command failed on device.");
            }
        } finally {
            deviceControlService.logoutDevice(userId); // Always logout to free memory
        }
    }

    /**
     * Endpoint to delete an employee's face from a specific device.
     */
    @DeleteMapping("/user/{employeeId}/face")
    public ResponseEntity<String> deleteFace(@PathVariable String employeeId, @RequestBody DeviceLoginRequest req) {
        int userId = deviceControlService.loginToDevice(req.ipAddress(), req.port(), req.username(), req.password());
        
        if (userId < 0) {
            return ResponseEntity.badRequest().body("Failed to login to device.");
        }

        try {
            boolean success = deviceControlService.deleteUserFace(userId, employeeId);
            return ResponseEntity.ok("Face deletion command sent to device.");
        } finally {
            deviceControlService.logoutDevice(userId);
        }
    }
}
