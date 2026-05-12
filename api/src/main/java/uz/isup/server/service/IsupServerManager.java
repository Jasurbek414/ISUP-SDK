package uz.isup.server.service;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import uz.isup.server.sdk.HCISUPCMS;
import uz.isup.server.sdk.HCISUPAlarm;

/**
 * ISUP 5.0 Server Manager - Production Grade
 * 
 * Qurilmalar (Face ID, NVR, Camera) ISUP 5.0 protokoli orqali
 * to'g'ridan-to'g'ri ushbu serverga ulanadi. Server 2 ta xizmatni ishga tushiradi:
 * 
 * 1. CMS (port 7660): Qurilmalarni ro'yxatdan o'tkazish va autentifikatsiya qilish
 * 2. Alarm (port 7663): Qurilmalardan keladigan yuz/xodisa signallarini qabul qilish
 * 
 * Face ID qurilmasi sozlamalari:
 * - Platform Access → Enable
 * - Protocol Version → ISUP 5.0
 * - Server Address → [Server IP]
 * - Server Port → 7660
 * - Device ID → [har bir qurilma uchun noyob ID]
 * - Key (Parol) → isup1234 (yoki config.properties da belgilangan)
 */
@Slf4j
@Service
public class IsupServerManager {

    @Value("${isup.server.ip:0.0.0.0}")
    private String serverIP;

    @Value("${isup.cms.port:7660}")
    private short cmsPort;

    @Value("${isup.alarm.port:7663}")
    private short alarmPort;

    @Value("${isup.key:isup1234}")
    private String isupKey;

    @Value("${isup.alarm.server.type:2}")
    private int alarmServerType; // 2 = MQTT (ISUP 5.0)

    @Autowired
    private AlarmEventProcessor alarmEventProcessor;

    // SDK instances
    private HCISUPCMS hcCMS;
    private HCISUPAlarm hcAlarm;

    // Handles
    private int cmsHandle = -1;
    private int alarmHandle = -1;

    // Keep callbacks as fields to prevent GC
    private CmsRegisterCallback cmsCallback;
    private AlarmMessageCallback alarmCallback;

    @PostConstruct
    public void init() {
        try {
            log.info("=== ISUP 5.0 Server Initializing ===");
            initCmsService();
            initAlarmService();
            startCmsListen();
            startAlarmListen();
            log.info("=== ISUP 5.0 Server Started Successfully ===");
            log.info("CMS listening on {}:{}", serverIP, cmsPort);
            log.info("Alarm listening on {}:{}", serverIP, alarmPort);
            log.info("ISUP Key: {}", isupKey);
        } catch (UnsatisfiedLinkError e) {
            log.warn("ISUP SDK native libraries not found. Server will run in API-only mode.");
            log.warn("To enable ISUP, place libHCISUPCMS.so and libHCISUPAlarm.so in /usr/lib/");
        } catch (Exception e) {
            log.error("Failed to initialize ISUP 5.0 Server: {}", e.getMessage());
        }
    }

    // ==================== CMS Service ====================

    private void initCmsService() {
        String libPath = "/usr/lib/libHCISUPCMS.so";
        hcCMS = Native.load(libPath, HCISUPCMS.class);

        // Set crypto library path
        HCISUPCMS.BYTE_ARRAY cryptoPath = new HCISUPCMS.BYTE_ARRAY(256);
        String crypto = "/usr/lib/libcrypto.so";
        System.arraycopy(crypto.getBytes(), 0, cryptoPath.byValue, 0, crypto.length());
        cryptoPath.write();
        hcCMS.NET_ECMS_SetSDKInitCfg(0, cryptoPath.getPointer());

        // Set SSL library path
        HCISUPCMS.BYTE_ARRAY sslPath = new HCISUPCMS.BYTE_ARRAY(256);
        String ssl = "/usr/lib/libssl.so";
        System.arraycopy(ssl.getBytes(), 0, sslPath.byValue, 0, ssl.length());
        sslPath.write();
        hcCMS.NET_ECMS_SetSDKInitCfg(1, sslPath.getPointer());

        // Initialize CMS
        boolean result = hcCMS.NET_ECMS_Init();
        if (!result) {
            throw new RuntimeException("NET_ECMS_Init failed! Error: " + hcCMS.NET_ECMS_GetLastError());
        }

        // Set component library path
        HCISUPCMS.BYTE_ARRAY comPath = new HCISUPCMS.BYTE_ARRAY(256);
        String com = "/usr/lib/HCAapSDKCom/";
        System.arraycopy(com.getBytes(), 0, comPath.byValue, 0, com.length());
        comPath.write();
        hcCMS.NET_ECMS_SetSDKLocalCfg(5, comPath.getPointer());

        // Enable logging
        hcCMS.NET_ECMS_SetLogToFile(3, "/app/logs/EHomeSDK", false);

        log.info("CMS Service initialized successfully");
    }

    private void startCmsListen() {
        cmsCallback = new CmsRegisterCallback();

        HCISUPCMS.NET_EHOME_CMS_LISTEN_PARAM listenParam = new HCISUPCMS.NET_EHOME_CMS_LISTEN_PARAM();
        System.arraycopy(serverIP.getBytes(), 0, listenParam.struAddress.szIP, 0, serverIP.length());
        listenParam.struAddress.wPort = cmsPort;
        listenParam.fnCB = cmsCallback;
        listenParam.write();

        cmsHandle = hcCMS.NET_ECMS_StartListen(listenParam);
        if (cmsHandle < 0) {
            throw new RuntimeException("NET_ECMS_StartListen failed! Error: " + hcCMS.NET_ECMS_GetLastError());
        }
        log.info("CMS Listen started. Handle: {}", cmsHandle);
    }

    // ==================== Alarm Service ====================

    private void initAlarmService() {
        String libPath = "/usr/lib/libHCISUPAlarm.so";
        hcAlarm = Native.load(libPath, HCISUPAlarm.class);

        // Set crypto library path
        HCISUPAlarm.BYTE_ARRAY cryptoPath = new HCISUPAlarm.BYTE_ARRAY(256);
        String crypto = "/usr/lib/libcrypto.so";
        System.arraycopy(crypto.getBytes(), 0, cryptoPath.byValue, 0, crypto.length());
        cryptoPath.write();
        hcAlarm.NET_EALARM_SetSDKInitCfg(0, cryptoPath.getPointer());

        // Set SSL library path
        HCISUPAlarm.BYTE_ARRAY sslPath = new HCISUPAlarm.BYTE_ARRAY(256);
        String ssl = "/usr/lib/libssl.so";
        System.arraycopy(ssl.getBytes(), 0, sslPath.byValue, 0, ssl.length());
        sslPath.write();
        hcAlarm.NET_EALARM_SetSDKInitCfg(1, sslPath.getPointer());

        // Initialize Alarm
        boolean result = hcAlarm.NET_EALARM_Init();
        if (!result) {
            throw new RuntimeException("NET_EALARM_Init failed!");
        }

        // Set component library path
        HCISUPAlarm.BYTE_ARRAY comPath = new HCISUPAlarm.BYTE_ARRAY(256);
        String com = "/usr/lib/HCAapSDKCom/";
        System.arraycopy(com.getBytes(), 0, comPath.byValue, 0, com.length());
        comPath.write();
        hcAlarm.NET_EALARM_SetSDKLocalCfg(5, comPath.getPointer());

        // Enable logging
        hcAlarm.NET_EALARM_SetLogToFile(3, "/app/logs/EHomeSDK", false);

        log.info("Alarm Service initialized successfully");
    }

    private void startAlarmListen() {
        alarmCallback = new AlarmMessageCallback();

        HCISUPAlarm.NET_EHOME_ALARM_LISTEN_PARAM listenParam = new HCISUPAlarm.NET_EHOME_ALARM_LISTEN_PARAM();
        System.arraycopy(serverIP.getBytes(), 0, listenParam.struAddress.szIP, 0, serverIP.length());
        listenParam.struAddress.wPort = alarmPort;
        listenParam.fnMsgCb = alarmCallback;
        listenParam.byProtocolType = 2;  // MQTT for ISUP 5.0
        listenParam.byUseCmsPort = 0;
        listenParam.write();

        alarmHandle = hcAlarm.NET_EALARM_StartListen(listenParam);
        if (alarmHandle < 0) {
            throw new RuntimeException("NET_EALARM_StartListen failed! Error: " + hcAlarm.NET_EALARM_GetLastError());
        }
        log.info("Alarm Listen started. Handle: {}", alarmHandle);
    }

    // ==================== CMS Callback (Device Registration) ====================

    private class CmsRegisterCallback implements HCISUPCMS.DEVICE_REGISTER_CB {
        @Override
        public boolean invoke(int lUserID, int dwDataType, Pointer pOutBuffer, int dwOutLen,
                              Pointer pInBuffer, int dwInLen, Pointer pUser) {
            log.debug("CMS Callback: type={}, userID={}", dwDataType, lUserID);

            switch (dwDataType) {
                case HCISUPCMS.EHOME_REGISTER_TYPE.ENUM_DEV_ON -> {
                    // Qurilma onlayn! Ma'lumotlarini o'qiymiz
                    HCISUPCMS.NET_EHOME_DEV_REG_INFO_V12 regInfo = new HCISUPCMS.NET_EHOME_DEV_REG_INFO_V12();
                    regInfo.write();
                    Pointer p = regInfo.getPointer();
                    p.write(0, pOutBuffer.getByteArray(0, regInfo.size()), 0, regInfo.size());
                    regInfo.read();

                    String deviceID = new String(regInfo.struRegInfo.byDeviceID).trim();
                    String deviceIP = new String(regInfo.struRegInfo.struDevAdd.szIP).trim();
                    log.info("✅ Device ONLINE! ID: {}, IP: {}, UserID: {}", deviceID, deviceIP, lUserID);

                    // Qurilmaga alarm server manzilini bildirish
                    HCISUPCMS.NET_EHOME_SERVER_INFO_V50 serverInfo = new HCISUPCMS.NET_EHOME_SERVER_INFO_V50();
                    serverInfo.read();

                    // Alarm Server TCP/UDP address
                    byte[] alarmIP = serverIP.getBytes();
                    System.arraycopy(alarmIP, 0, serverInfo.struTCPAlarmSever.szIP, 0, alarmIP.length);
                    System.arraycopy(alarmIP, 0, serverInfo.struUDPAlarmSever.szIP, 0, alarmIP.length);
                    serverInfo.struTCPAlarmSever.wPort = alarmPort;
                    serverInfo.struUDPAlarmSever.wPort = alarmPort;
                    serverInfo.dwAlarmServerType = alarmServerType;

                    // Picture server (ISUP 5.0 type = cloud storage = 2)
                    System.arraycopy(alarmIP, 0, serverInfo.struPictureSever.szIP, 0, alarmIP.length);
                    serverInfo.struPictureSever.wPort = 6011;
                    serverInfo.dwPicServerType = 2;

                    serverInfo.write();
                    pInBuffer.write(0, serverInfo.getPointer().getByteArray(0, serverInfo.size()), 0, serverInfo.size());

                    return true;
                }

                case HCISUPCMS.EHOME_REGISTER_TYPE.ENUM_DEV_AUTH -> {
                    // ISUP 5.0 parol tekshirish - qurilma parolni so'ramoqda
                    HCISUPCMS.NET_EHOME_DEV_REG_INFO_V12 regInfo = new HCISUPCMS.NET_EHOME_DEV_REG_INFO_V12();
                    regInfo.write();
                    Pointer p = regInfo.getPointer();
                    p.write(0, pOutBuffer.getByteArray(0, regInfo.size()), 0, regInfo.size());
                    regInfo.read();

                    String deviceID = new String(regInfo.struRegInfo.byDeviceID).trim();
                    log.info("🔐 Device AUTH request. ID: {}", deviceID);

                    // Parolni (ISUP Key) qurilmaga yuboramiz
                    byte[] key = isupKey.getBytes();
                    pInBuffer.write(0, key, 0, key.length);

                    return true;
                }

                case HCISUPCMS.EHOME_REGISTER_TYPE.ENUM_DEV_SESSIONKEY -> {
                    // SessionKey almashish - shifrlangan aloqa uchun
                    HCISUPCMS.NET_EHOME_DEV_REG_INFO_V12 regInfo = new HCISUPCMS.NET_EHOME_DEV_REG_INFO_V12();
                    regInfo.write();
                    Pointer p = regInfo.getPointer();
                    p.write(0, pOutBuffer.getByteArray(0, regInfo.size()), 0, regInfo.size());
                    regInfo.read();

                    HCISUPCMS.NET_EHOME_DEV_SESSIONKEY sessionKey = new HCISUPCMS.NET_EHOME_DEV_SESSIONKEY();
                    System.arraycopy(regInfo.struRegInfo.byDeviceID, 0, sessionKey.sDeviceID, 0, regInfo.struRegInfo.byDeviceID.length);
                    System.arraycopy(regInfo.struRegInfo.bySessionKey, 0, sessionKey.sSessionKey, 0, regInfo.struRegInfo.bySessionKey.length);
                    sessionKey.write();

                    // CMS va Alarm xizmatlariga SessionKey ni o'rnatish
                    hcCMS.NET_ECMS_SetDeviceSessionKey(sessionKey.getPointer());
                    hcAlarm.NET_EALARM_SetDeviceSessionKey(sessionKey.getPointer());

                    log.info("🔑 SessionKey set for device");
                    return true;
                }

                case HCISUPCMS.EHOME_REGISTER_TYPE.ENUM_DEV_DAS_REQ -> {
                    // DAS (Direct Access Server) yo'naltirish
                    String dasJson = String.format("""
                        {
                            "Type":"DAS",
                            "DasInfo": {
                                "Address":"%s",
                                "Domain":"",
                                "ServerID":"",
                                "Port":%d,
                                "UdpPort":%d
                            }
                        }""", serverIP, cmsPort, cmsPort);

                    byte[] dasBytes = dasJson.getBytes();
                    pInBuffer.write(0, dasBytes, 0, dasBytes.length);
                    log.info("📡 DAS redirect info sent to device");
                    return true;
                }

                case HCISUPCMS.EHOME_REGISTER_TYPE.ENUM_DEV_OFF -> {
                    log.warn("⚠️ Device OFFLINE! UserID: {}", lUserID);
                    return true;
                }

                default -> {
                    log.debug("CMS Callback: unknown type {}", dwDataType);
                    return true;
                }
            }
        }
    }

    // ==================== Alarm Callback (Face/Event Reception) ====================

    private class AlarmMessageCallback implements HCISUPAlarm.EHomeMsgCallBack {
        @Override
        public boolean invoke(int iHandle, HCISUPAlarm.NET_EHOME_ALARM_MSG pAlarmMsg, Pointer pUser) {
            log.info("🚨 ALARM received! Type: {}, InfoLen: {}, XmlLen: {}",
                    pAlarmMsg.dwAlarmType, pAlarmMsg.dwAlarmInfoLen, pAlarmMsg.dwXmlBufLen);

            // XML data o'qish (barcha alarm turlari uchun)
            if (pAlarmMsg.dwXmlBufLen > 0 && pAlarmMsg.pXmlBuf != null) {
                byte[] xmlBytes = pAlarmMsg.pXmlBuf.getByteArray(0, pAlarmMsg.dwXmlBufLen);
                String xmlData = new String(xmlBytes).trim();
                log.info("Alarm XML Data:\n{}", xmlData);
            }

            // Alarm turlariga qarab ishlov berish
            switch (pAlarmMsg.dwAlarmType) {
                case HCISUPAlarm.EHOME_ALARM_FACESNAP_REPORT -> {
                    // YUZ ANIQLANDI! (Face Snap)
                    if (pAlarmMsg.pAlarmInfo != null && pAlarmMsg.dwAlarmInfoLen > 0) {
                        HCISUPAlarm.NET_EHOME_FACESNAP_REPORT faceReport = new HCISUPAlarm.NET_EHOME_FACESNAP_REPORT();
                        faceReport.write();
                        Pointer p = faceReport.getPointer();
                        p.write(0, pAlarmMsg.pAlarmInfo.getByteArray(0, Math.min(pAlarmMsg.dwAlarmInfoLen, faceReport.size())), 0,
                                Math.min(pAlarmMsg.dwAlarmInfoLen, faceReport.size()));
                        faceReport.read();

                        String deviceID = new String(faceReport.byDeviceID).trim();
                        String alarmTime = new String(faceReport.byAlarmTime).trim();
                        String facePicUrl = new String(faceReport.byFacePicUrl).trim();

                        log.info("👤 FACE DETECTED! Device: {}, Time: {}, Score: {}, Sex: {}, Age: {}",
                                deviceID, alarmTime, faceReport.dwFaceScore,
                                faceReport.struHumanFeature.bySex == 1 ? "Male" : "Female",
                                faceReport.struHumanFeature.byAgeGroup);

                        // Send to RabbitMQ for async processing
                        alarmEventProcessor.processFaceEvent(deviceID, alarmTime, facePicUrl,
                                faceReport.dwFaceScore, faceReport.struHumanFeature.bySex);
                    }
                }

                case HCISUPAlarm.EHOME_ALARM_ACS -> {
                    // ESHIK OCHILDI/YOPILDI! (Access Control Event)
                    log.info("🚪 ACCESS CONTROL EVENT received from device");
                    if (pAlarmMsg.dwXmlBufLen > 0 && pAlarmMsg.pXmlBuf != null) {
                        byte[] xmlBytes = pAlarmMsg.pXmlBuf.getByteArray(0, pAlarmMsg.dwXmlBufLen);
                        String xmlData = new String(xmlBytes).trim();
                        alarmEventProcessor.processAccessEvent(xmlData);
                    }
                }

                case HCISUPAlarm.EHOME_ISAPI_ALARM -> {
                    // ISAPI Alarm (JSON/XML) - eng ko'p ishlatiladigan format
                    if (pAlarmMsg.pAlarmInfo != null && pAlarmMsg.dwAlarmInfoLen > 0) {
                        HCISUPAlarm.NET_EHOME_ALARM_ISAPI_INFO isapi = new HCISUPAlarm.NET_EHOME_ALARM_ISAPI_INFO();
                        isapi.write();
                        Pointer p = isapi.getPointer();
                        p.write(0, pAlarmMsg.pAlarmInfo.getByteArray(0, Math.min(pAlarmMsg.dwAlarmInfoLen, isapi.size())), 0,
                                Math.min(pAlarmMsg.dwAlarmInfoLen, isapi.size()));
                        isapi.read();

                        if (isapi.dwAlarmDataLen > 0 && isapi.pAlarmData != null) {
                            byte[] data = isapi.pAlarmData.getByteArray(0, isapi.dwAlarmDataLen);
                            String content = new String(data).trim();
                            log.info("📋 ISAPI Alarm (type={}): {}", isapi.byDataType, content);
                            alarmEventProcessor.processIsapiEvent(content, isapi.byDataType);
                        }
                    }
                }

                default -> log.info("ℹ️ Other alarm type: {}", pAlarmMsg.dwAlarmType);
            }

            return true;
        }
    }

    // ==================== ISAPI PassThrough (Face management) ====================

    /**
     * ISAPI orqali qurilmaga buyruq yuborish (Yuz qo'shish, o'chirish, config)
     * Bu funksiya qurilma ISUP orqali ro'yxatdan o'tgandan keyin ishlaydi.
     */
    public String isapiPassThrough(int loginID, String requestUrl, String requestBody) {
        if (hcCMS == null) {
            throw new IllegalStateException("CMS service not initialized");
        }

        HCISUPCMS.NET_EHOME_PTXML_PARAM param = new HCISUPCMS.NET_EHOME_PTXML_PARAM();
        param.read();

        // Set URL
        HCISUPCMS.BYTE_ARRAY urlBuf = new HCISUPCMS.BYTE_ARRAY(requestUrl.length() + 1);
        System.arraycopy(requestUrl.getBytes(), 0, urlBuf.byValue, 0, requestUrl.length());
        urlBuf.write();
        param.pRequestUrl = urlBuf.getPointer();
        param.dwRequestUrlLen = requestUrl.length();

        // Set input body
        if (requestBody != null && !requestBody.isEmpty()) {
            byte[] bodyBytes = requestBody.getBytes();
            HCISUPCMS.BYTE_ARRAY inBuf = new HCISUPCMS.BYTE_ARRAY(bodyBytes.length + 1);
            System.arraycopy(bodyBytes, 0, inBuf.byValue, 0, bodyBytes.length);
            inBuf.write();
            param.pInBuffer = inBuf.getPointer();
            param.dwInSize = bodyBytes.length;
        }

        // Allocate output buffer
        int outSize = 2 * 1024 * 1024;
        HCISUPCMS.BYTE_ARRAY outBuf = new HCISUPCMS.BYTE_ARRAY(outSize);
        param.pOutBuffer = outBuf.getPointer();
        param.dwOutSize = outSize;
        param.dwRecvTimeOut = 5000;
        param.write();

        boolean success = hcCMS.NET_ECMS_ISAPIPassThrough(loginID, param);
        if (!success) {
            int err = hcCMS.NET_ECMS_GetLastError();
            log.error("ISAPI PassThrough failed! Error: {}", err);
            throw new RuntimeException("ISAPI PassThrough failed with error: " + err);
        }

        param.read();
        outBuf.read();
        String result = new String(outBuf.byValue).trim();
        log.info("ISAPI PassThrough success: {}", result.substring(0, Math.min(200, result.length())));
        return result;
    }

    // ==================== Shutdown ====================

    @PreDestroy
    public void shutdown() {
        log.info("Shutting down ISUP 5.0 Server...");
        try {
            if (cmsHandle >= 0 && hcCMS != null) {
                hcCMS.NET_ECMS_StopListen(cmsHandle);
                hcCMS.NET_ECMS_Fini();
                log.info("CMS service stopped");
            }
            if (alarmHandle >= 0 && hcAlarm != null) {
                hcAlarm.NET_EALARM_StopListen(alarmHandle);
                hcAlarm.NET_EALARM_Fini();
                log.info("Alarm service stopped");
            }
        } catch (Exception e) {
            log.error("Error during shutdown: {}", e.getMessage());
        }
    }
}
