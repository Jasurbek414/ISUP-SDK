package uz.isup.server.service;

import com.sun.jna.Pointer;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import uz.isup.server.dto.FaceEventRequest;
import uz.isup.server.sdk.HCISUPCMS;

import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HashMap;

/**
 * Service that initializes the Hikvision SDK, opens the ISUP ports,
 * and listens for hardware events directly from the cameras.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IsupServerManager {

    private final FaceEventPublisher eventPublisher;

    private int cmsListenHandle = -1;
    private int alarmListenHandle = -1;

    // We must keep hard references to callbacks to prevent Garbage Collection by JVM!
    private HCISUPCMS.EHomeRegisterCallBack registerCallBack;
    private HCISUPCMS.EHomeMessageCallBack alarmCallBack;

    @PostConstruct
    public void init() {
        log.info("Initializing Hikvision ISUP SDK...");
        
        try {
            boolean isInit = HCISUPCMS.INSTANCE.NET_ECMS_Init();
            if (!isInit) {
                log.error("Failed to initialize ISUP SDK! Ensure native libraries are in system PATH or java.library.path");
                return;
            }
            
            startRegistrationServer();
            startAlarmServer();
            
        } catch (UnsatisfiedLinkError e) {
            log.error("Hikvision Native SDK (libhcisupcms.so or HCISUPCMS.dll) not found! ISUP features disabled.");
            log.debug("Link error details: ", e);
        }
    }

    private void startRegistrationServer() {
        registerCallBack = (lUserID, dwDataType, pOutBuffer, dwOutLen, pInBuffer, dwInLen, pUser) -> {
            log.info("Device Registration Request! Type: {}", dwDataType);
            // In a real scenario, you parse pOutBuffer to XML/JSON to read device ID,
            // check against DB, and return true to accept the connection.
            return true;
        };

        HCISUPCMS.NET_EHOME_CMS_LISTEN_PARAM params = new HCISUPCMS.NET_EHOME_CMS_LISTEN_PARAM();
        System.arraycopy("0.0.0.0".getBytes(), 0, params.struAddress, 0, 7);
        params.wPort = 7660; // Standard ISUP Registration Port
        params.fnCB = registerCallBack;

        cmsListenHandle = HCISUPCMS.INSTANCE.NET_ECMS_StartListen(params);
        if (cmsListenHandle < 0) {
            log.error("Failed to start ISUP Registration Server on port 7660.");
        } else {
            log.info("ISUP Registration Server listening on port 7660.");
        }
    }

    private void startAlarmServer() {
        alarmCallBack = (lHandle, pAlarmInfo, dwAlarmInfoLen, pPicData, dwPicLen, pUser) -> {
            log.info("ALARM/FACE EVENT Received! Length: {}", dwPicLen);

            if (dwPicLen > 0 && pPicData != null) {
                // Extract image from memory pointer
                byte[] imageBytes = pPicData.getByteArray(0, dwPicLen);
                String base64Image = Base64.getEncoder().encodeToString(imageBytes);

                // Publish to RabbitMQ using our existing infrastructure!
                FaceEventRequest req = new FaceEventRequest(
                        "ISUP_DEVICE_" + lHandle,
                        OffsetDateTime.now(),
                        base64Image,
                        new HashMap<>()
                );
                
                eventPublisher.publishEvent(req);
                log.info("Successfully pushed ISUP native event to RabbitMQ processing queue.");
            }
            return true;
        };

        HCISUPCMS.NET_EHOME_ALARM_LISTEN_PARAM alarmParams = new HCISUPCMS.NET_EHOME_ALARM_LISTEN_PARAM();
        System.arraycopy("0.0.0.0".getBytes(), 0, alarmParams.struAddress, 0, 7);
        alarmParams.wPort = 7332; // Standard ISUP Alarm Port
        alarmParams.fnMsgCb = alarmCallBack;

        alarmListenHandle = HCISUPCMS.INSTANCE.NET_EALARM_StartListen(alarmParams);
        if (alarmListenHandle < 0) {
            log.error("Failed to start ISUP Alarm Server on port 7332.");
        } else {
            log.info("ISUP Alarm Server listening on port 7332.");
        }
    }

    @PreDestroy
    public void cleanup() {
        log.info("Shutting down ISUP SDK...");
        try {
            if (cmsListenHandle >= 0) HCISUPCMS.INSTANCE.NET_ECMS_StopListen(cmsListenHandle);
            if (alarmListenHandle >= 0) HCISUPCMS.INSTANCE.NET_EALARM_StopListen(alarmListenHandle);
            HCISUPCMS.INSTANCE.NET_ECMS_Cleanup();
        } catch (Throwable t) {
            log.error("Error during SDK cleanup", t);
        }
    }
}
