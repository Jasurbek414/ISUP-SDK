package uz.isup.server.service;

import com.sun.jna.Pointer;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import uz.isup.server.dto.FaceEventRequest;
import uz.isup.server.sdk.HCNetSDK;

import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HashMap;

/**
 * Service that initializes the Hikvision SDK and listens for events.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IsupServerManager {

    private final FaceEventPublisher eventPublisher;

    private int alarmListenHandle = -1;

    // Hard reference to prevent Garbage Collection
    private HCNetSDK.MSGCallBack alarmCallBack;

    @PostConstruct
    public void init() {
        log.info("Initializing Hikvision Device Network SDK...");
        
        try {
            boolean isInit = HCNetSDK.INSTANCE.NET_DVR_Init();
            if (!isInit) {
                log.error("Failed to initialize Hikvision SDK!");
                return;
            }
            log.info("Hikvision SDK Initialized Successfully!");
            
            startAlarmServer();
            
        } catch (UnsatisfiedLinkError e) {
            log.error("Hikvision Native SDK (libhcnetsdk.so or hcnetsdk.dll) not found! Features disabled.");
            log.debug("Link error details: ", e);
        } catch (Exception e) {
            log.error("Error during SDK initialization", e);
        }
    }

    private void startAlarmServer() {
        alarmCallBack = (lCommand, pAlarmer, pAlarmInfo, dwBufLen, pUser) -> {
            log.info("ALARM/FACE EVENT Received! Command: {}, Length: {}", lCommand, dwBufLen);

            // In a real scenario, you parse pAlarmInfo and cast it to NET_DVR_ALARMER structure
            // to extract images. For now, we simulate sending a payload.
            if (dwBufLen > 0 && pAlarmInfo != null) {
                FaceEventRequest req = new FaceEventRequest(
                        "HIK_DEVICE_" + lCommand,
                        OffsetDateTime.now(),
                        "simulated_base64_image_data",
                        new HashMap<>()
                );
                eventPublisher.publishEvent(req);
                log.info("Successfully pushed Hikvision native event to RabbitMQ.");
            }
        };

        alarmListenHandle = HCNetSDK.INSTANCE.NET_DVR_StartListen_V30("0.0.0.0", (short) 7332, alarmCallBack, null);
        if (alarmListenHandle < 0) {
            log.error("Failed to start Hikvision Alarm Server on port 7332.");
        } else {
            log.info("Hikvision Alarm Server listening on port 7332.");
        }
    }

    @PreDestroy
    public void cleanup() {
        log.info("Shutting down Hikvision SDK...");
        try {
            if (alarmListenHandle >= 0) {
                HCNetSDK.INSTANCE.NET_DVR_StopListen_V30(alarmListenHandle);
            }
            HCNetSDK.INSTANCE.NET_DVR_Cleanup();
        } catch (Throwable t) {
            log.error("Error during SDK cleanup", t);
        }
    }
}
