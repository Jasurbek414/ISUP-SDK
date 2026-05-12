package uz.isup.server.sdk;

import com.sun.jna.*;

import java.util.Arrays;
import java.util.List;

/**
 * ISUP 5.0 CMS (Central Management Service) - JNA Interface
 * Qurilmalarni ro'yxatdan o'tkazish, autentifikatsiya qilish va boshqarish uchun.
 * Native kutubxona: libHCISUPCMS.so (Linux) / HCISUPCMS.dll (Windows)
 */
public interface HCISUPCMS extends Library {

    // ==================== Constants ====================
    int MAX_DEVICE_ID_LEN = 256;
    int MAX_MASTER_KEY_LEN = 16;
    int NET_EHOME_SERIAL_LEN = 12;
    int MAX_DEVNAME_LEN_EX = 64;
    int MAX_FULL_SERIAL_NUM_LEN = 64;
    int NET_SDK_MAX_FILE_PATH = 256;

    // ==================== Enumerations ====================
    interface EHOME_REGISTER_TYPE {
        int ENUM_DEV_ON = 0;            // Qurilma onlayn bo'ldi
        int ENUM_DEV_OFF = 1;           // Qurilma oflayn bo'ldi
        int ENUM_DEV_ADDRESS_CHANGED = 2; // IP manzil o'zgardi
        int ENUM_DEV_AUTH = 3;          // ISUP 5.0 autentifikatsiya (parol tekshirish)
        int ENUM_DEV_SESSIONKEY = 4;    // ISUP 5.0 SessionKey almashish
        int ENUM_DEV_DAS_REQ = 5;       // ISUP 5.0 DAS yo'naltirish so'rovi
    }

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

    class NET_EHOME_DEV_REG_INFO extends Structure {
        public int dwSize;
        public int dwNetUnitType;
        public byte[] byDeviceID = new byte[MAX_DEVICE_ID_LEN];
        public byte[] byFirmwareVersion = new byte[24];
        public NET_EHOME_IPADDRESS struDevAdd = new NET_EHOME_IPADDRESS();
        public int dwDevType;
        public int dwManufacture;
        public byte[] byPassWord = new byte[32];
        public byte[] sDeviceSerial = new byte[NET_EHOME_SERIAL_LEN];
        public byte byReliableTransmission;
        public byte byWebSocketTransmission;
        public byte bySupportRedirect;
        public byte[] byDevProtocolVersion = new byte[6];
        public byte[] bySessionKey = new byte[16];
        public byte byMarketType;
        public byte[] byRes = new byte[26];

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("dwSize", "dwNetUnitType", "byDeviceID", "byFirmwareVersion",
                    "struDevAdd", "dwDevType", "dwManufacture", "byPassWord", "sDeviceSerial",
                    "byReliableTransmission", "byWebSocketTransmission", "bySupportRedirect",
                    "byDevProtocolVersion", "bySessionKey", "byMarketType", "byRes");
        }
    }

    class NET_EHOME_DEV_REG_INFO_V12 extends Structure {
        public NET_EHOME_DEV_REG_INFO struRegInfo = new NET_EHOME_DEV_REG_INFO();
        public NET_EHOME_IPADDRESS struRegAddr = new NET_EHOME_IPADDRESS();
        public byte[] sDevName = new byte[MAX_DEVNAME_LEN_EX];
        public byte[] byDeviceFullSerial = new byte[MAX_FULL_SERIAL_NUM_LEN];
        public byte[] byRes = new byte[128];

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("struRegInfo", "struRegAddr", "sDevName", "byDeviceFullSerial", "byRes");
        }
    }

    class NET_EHOME_DEV_SESSIONKEY extends Structure {
        public byte[] sDeviceID = new byte[MAX_DEVICE_ID_LEN];
        public byte[] sSessionKey = new byte[MAX_MASTER_KEY_LEN];

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("sDeviceID", "sSessionKey");
        }
    }

    class NET_EHOME_BLACKLIST_SEVER extends Structure {
        public NET_EHOME_IPADDRESS struAdd = new NET_EHOME_IPADDRESS();
        public byte[] byServerName = new byte[32];
        public byte[] byUserName = new byte[32];
        public byte[] byPassWord = new byte[32];
        public byte[] byRes = new byte[64];

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("struAdd", "byServerName", "byUserName", "byPassWord", "byRes");
        }
    }

    class NET_EHOME_SERVER_INFO_V50 extends Structure {
        public int dwSize;
        public int dwKeepAliveSec;
        public int dwTimeOutCount;
        public NET_EHOME_IPADDRESS struTCPAlarmSever = new NET_EHOME_IPADDRESS();
        public NET_EHOME_IPADDRESS struUDPAlarmSever = new NET_EHOME_IPADDRESS();
        public int dwAlarmServerType;
        public NET_EHOME_IPADDRESS struNTPSever = new NET_EHOME_IPADDRESS();
        public int dwNTPInterval;
        public NET_EHOME_IPADDRESS struPictureSever = new NET_EHOME_IPADDRESS();
        public int dwPicServerType;
        public NET_EHOME_BLACKLIST_SEVER struBlackListServer = new NET_EHOME_BLACKLIST_SEVER();
        public NET_EHOME_IPADDRESS struRedirectSever = new NET_EHOME_IPADDRESS();
        public byte[] byClouldAccessKey = new byte[64];
        public byte[] byClouldSecretKey = new byte[64];
        public byte byClouldHttps;
        public byte[] byRes1 = new byte[3];
        public int dwAlarmKeepAliveSec;
        public int dwAlarmTimeOutCount;
        public int dwClouldPoolId;
        public byte[] byRes = new byte[368];

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("dwSize", "dwKeepAliveSec", "dwTimeOutCount",
                    "struTCPAlarmSever", "struUDPAlarmSever", "dwAlarmServerType",
                    "struNTPSever", "dwNTPInterval", "struPictureSever", "dwPicServerType",
                    "struBlackListServer", "struRedirectSever", "byClouldAccessKey",
                    "byClouldSecretKey", "byClouldHttps", "byRes1",
                    "dwAlarmKeepAliveSec", "dwAlarmTimeOutCount", "dwClouldPoolId", "byRes");
        }
    }

    // CMS Listening Parameter
    interface DEVICE_REGISTER_CB extends Callback {
        boolean invoke(int lUserID, int dwDataType, Pointer pOutBuffer, int dwOutLen,
                       Pointer pInBuffer, int dwInLen, Pointer pUser);
    }

    class NET_EHOME_CMS_LISTEN_PARAM extends Structure {
        public NET_EHOME_IPADDRESS struAddress = new NET_EHOME_IPADDRESS();
        public DEVICE_REGISTER_CB fnCB;
        public Pointer pUserData;
        public byte[] byRes = new byte[32];

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("struAddress", "fnCB", "pUserData", "byRes");
        }
    }

    // ISAPI PassThrough structure
    class NET_EHOME_PTXML_PARAM extends Structure {
        public Pointer pRequestUrl;
        public int dwRequestUrlLen;
        public Pointer pCondBuffer;
        public int dwCondSize;
        public Pointer pInBuffer;
        public int dwInSize;
        public Pointer pOutBuffer;
        public int dwOutSize;
        public int dwReturnedXMLLen;
        public int dwRecvTimeOut;
        public int dwHandle;
        public byte[] byRes = new byte[24];

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("pRequestUrl", "dwRequestUrlLen", "pCondBuffer", "dwCondSize",
                    "pInBuffer", "dwInSize", "pOutBuffer", "dwOutSize",
                    "dwReturnedXMLLen", "dwRecvTimeOut", "dwHandle", "byRes");
        }
    }

    // Utility: variable-length byte array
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

    // ==================== SDK Functions ====================

    // Initialize / Finalize CMS Service
    boolean NET_ECMS_Init();
    boolean NET_ECMS_Fini();

    // Set SDK init config (crypto / SSL paths)
    boolean NET_ECMS_SetSDKInitCfg(int enumType, Pointer lpInBuff);

    // Set SDK local config (component paths)
    boolean NET_ECMS_SetSDKLocalCfg(int enumType, Pointer lpInBuff);
    boolean NET_ECMS_GetSDKLocalCfg(int enumType, Pointer lpOutBuff);

    // Set device SessionKey for ISUP 5.0
    boolean NET_ECMS_SetDeviceSessionKey(Pointer pDeviceKey);

    // Start / Stop CMS Listening
    int NET_ECMS_StartListen(NET_EHOME_CMS_LISTEN_PARAM lpCMSListenPara);
    boolean NET_ECMS_StopListen(int iHandle);

    // Force logout device
    boolean NET_ECMS_ForceLogout(int lUserID);

    // Enable logging
    boolean NET_ECMS_SetLogToFile(int iLogLevel, String strLogDir, boolean bAutoDel);

    // Get last error code
    int NET_ECMS_GetLastError();

    // ISAPI PassThrough (the key function for Face management, Config, etc.)
    boolean NET_ECMS_ISAPIPassThrough(int lUserID, NET_EHOME_PTXML_PARAM lpParam);
}
