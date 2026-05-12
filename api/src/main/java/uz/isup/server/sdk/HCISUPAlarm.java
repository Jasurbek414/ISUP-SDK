package uz.isup.server.sdk;

import com.sun.jna.*;

import java.util.Arrays;
import java.util.List;

/**
 * ISUP 5.0 Alarm Service - JNA Interface
 * Qurilmalardan keladigan alarm/event (yuz aniqlash, eshik ochilishi, harakat) ni qabul qilish uchun.
 * Native kutubxona: libHCISUPAlarm.so (Linux) / HCISUPAlarm.dll (Windows)
 */
public interface HCISUPAlarm extends Library {

    // ==================== Constants ====================
    int MAX_DEVICE_ID_LEN = 256;
    int NET_EHOME_SERIAL_LEN = 12;
    int MAX_TIME_LEN = 32;
    int MAX_REMARK_LEN = 64;
    int MAX_URL_LEN = 512;

    // Alarm Types
    int EHOME_ALARM = 1;                // Basic alarm
    int EHOME_ALARM_FACESNAP_REPORT = 3; // Face snap report (YUZ ANIQLASH!)
    int EHOME_ALARM_CID_REPORT = 5;     // Access control CID alarm
    int EHOME_ALARM_NOTICE_PICURL = 6;  // Picture URL notification
    int EHOME_ALARM_ACS = 11;           // Access Control (ESHIK OCHILDI/YOPILDI!)
    int EHOME_ISAPI_ALARM = 13;         // ISAPI alarm (JSON/XML)
    int EHOME_ALARM_FACETEMP = 21;      // Face + temperature

    // ==================== Structures ====================

    class NET_EHOME_IPADDRESS extends Structure {
        public byte[] szIP = new byte[128];
        public short wPort;
        public byte[] byRes = new byte[2];

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("szIP", "wPort", "byRes");
        }
    }

    class BYTE_ARRAY extends Structure {
        public byte[] byValue;

        public BYTE_ARRAY(int iLen) {
            byValue = new byte[iLen];
        }

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("byValue");
        }
    }

    // Main alarm message structure
    class NET_EHOME_ALARM_MSG extends Structure {
        public int dwAlarmType;
        public Pointer pAlarmInfo;
        public int dwAlarmInfoLen;
        public Pointer pXmlBuf;
        public int dwXmlBufLen;
        public byte[] sSerialNumber = new byte[NET_EHOME_SERIAL_LEN];
        public Pointer pHttpUrl;
        public int dwHttpUrlLen;
        public byte[] byRes = new byte[12];

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("dwAlarmType", "pAlarmInfo", "dwAlarmInfoLen",
                    "pXmlBuf", "dwXmlBufLen", "sSerialNumber",
                    "pHttpUrl", "dwHttpUrlLen", "byRes");
        }
    }

    // ISAPI alarm info (JSON/XML data + pictures)
    class NET_EHOME_ALARM_ISAPI_INFO extends Structure {
        public Pointer pAlarmData;
        public int dwAlarmDataLen;
        public byte byDataType;     // 0-invalid, 1-xml, 2-json
        public byte byPicturesNumber;
        public byte[] byRes = new byte[2];
        public Pointer pPicPackData;
        public byte[] byRes1 = new byte[32];

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("pAlarmData", "dwAlarmDataLen", "byDataType",
                    "byPicturesNumber", "byRes", "pPicPackData", "byRes1");
        }
    }

    // Face snap report structure
    class NET_EHOME_FACESNAP_REPORT extends Structure {
        public int dwSize;
        public byte[] byDeviceID = new byte[MAX_DEVICE_ID_LEN];
        public int dwVideoChannel;
        public byte[] byAlarmTime = new byte[MAX_TIME_LEN];
        public int dwFacePicID;
        public int dwFaceScore;
        public int dwTargetID;
        public NET_EHOME_ZONE struTarketZone = new NET_EHOME_ZONE();
        public NET_EHOME_ZONE struFacePicZone = new NET_EHOME_ZONE();
        public NET_EHOME_HUMAN_FEATURE struHumanFeature = new NET_EHOME_HUMAN_FEATURE();
        public int dwStayDuration;
        public int dwFacePicLen;
        public byte[] byFacePicUrl = new byte[MAX_URL_LEN];
        public int dwBackgroudPicLen;
        public byte[] byBackgroudPicUrl = new byte[MAX_URL_LEN];
        public byte byRetransFlag;
        public byte byTimeDiffH;
        public byte byTimeDiffM;
        public byte[] byRes = new byte[61];

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("dwSize", "byDeviceID", "dwVideoChannel", "byAlarmTime",
                    "dwFacePicID", "dwFaceScore", "dwTargetID", "struTarketZone",
                    "struFacePicZone", "struHumanFeature", "dwStayDuration",
                    "dwFacePicLen", "byFacePicUrl", "dwBackgroudPicLen",
                    "byBackgroudPicUrl", "byRetransFlag", "byTimeDiffH", "byTimeDiffM", "byRes");
        }
    }

    class NET_EHOME_ZONE extends Structure {
        public int dwX;
        public int dwY;
        public int dwWidth;
        public int dwHeight;

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("dwX", "dwY", "dwWidth", "dwHeight");
        }
    }

    class NET_EHOME_HUMAN_FEATURE extends Structure {
        public byte byAgeGroup;  // 1-baby, 5-youth, 7-middle, 9-old
        public byte bySex;       // 1-male, 2-female
        public byte byEyeGlass;  // 1-no, 2-yes
        public byte byMask;      // 1-no, 2-yes
        public byte[] byRes = new byte[12];

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("byAgeGroup", "bySex", "byEyeGlass", "byMask", "byRes");
        }
    }

    // Alarm listen parameters
    interface EHomeMsgCallBack extends Callback {
        boolean invoke(int iHandle, NET_EHOME_ALARM_MSG pAlarmMsg, Pointer pUser);
    }

    class NET_EHOME_ALARM_LISTEN_PARAM extends Structure {
        public NET_EHOME_IPADDRESS struAddress = new NET_EHOME_IPADDRESS();
        public EHomeMsgCallBack fnMsgCb;
        public Pointer pUserData;
        public byte byProtocolType;  // 0-TCP, 1-UDP, 2-MQTT(ISUP5.0)
        public byte byUseCmsPort;    // 0-don't reuse, 1-reuse CMS port
        public byte byUseThreadPool;
        public byte[] byRes = new byte[29];

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("struAddress", "fnMsgCb", "pUserData",
                    "byProtocolType", "byUseCmsPort", "byUseThreadPool", "byRes");
        }
    }

    // ==================== SDK Functions ====================

    boolean NET_EALARM_Init();
    boolean NET_EALARM_Fini();
    boolean NET_EALARM_SetSDKInitCfg(int enumType, Pointer lpInBuff);
    boolean NET_EALARM_SetSDKLocalCfg(int enumType, Pointer lpInbuffer);
    int NET_EALARM_StartListen(NET_EHOME_ALARM_LISTEN_PARAM pAlarmListenParam);
    boolean NET_EALARM_StopListen(int iListenHandle);
    int NET_EALARM_GetLastError();
    boolean NET_EALARM_SetDeviceSessionKey(Pointer pDeviceKey);
    boolean NET_EALARM_SetLogToFile(int iLogLevel, String strLogDir, boolean bAutoDel);
}
