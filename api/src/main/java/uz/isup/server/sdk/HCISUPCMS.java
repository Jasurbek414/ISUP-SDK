package uz.isup.server.sdk;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.Callback;

/**
 * JNA Interface for Hikvision ISUP 5.0 (EHome) CMS SDK.
 * This binds Java to the native C++ library provided by Hikvision (HCISUPCMS.dll or libhcisupcms.so).
 */
public interface HCISUPCMS extends StdCallLibrary {

    // Load the native SDK library dynamically
    HCISUPCMS INSTANCE = Native.load("HCISUPCMS", HCISUPCMS.class);

    // Initialization and Cleanup
    boolean NET_ECMS_Init();
    boolean NET_ECMS_Cleanup();

    // ---------------------------------------------------------
    // 1. Registration (CMS) Definitions
    // ---------------------------------------------------------

    // Callback for device registration
    interface EHomeRegisterCallBack extends Callback {
        boolean invoke(int lUserID, int dwDataType, Pointer pOutBuffer, int dwOutLen, Pointer pInBuffer, int dwInLen, Pointer pUser);
    }

    // Structure for starting listen
    class NET_EHOME_CMS_LISTEN_PARAM extends Structure {
        public byte[] struAddress = new byte[128]; // Local IP
        public int wPort; // usually 7660
        public EHomeRegisterCallBack fnCB;
        public Pointer pUserData;
        public byte byProtocolType; // 0-TCP, 1-UDP, 2-Any
        public byte[] byRes = new byte[127];

        @Override
        protected java.util.List<String> getFieldOrder() {
            return java.util.Arrays.asList("struAddress", "wPort", "fnCB", "pUserData", "byProtocolType", "byRes");
        }
    }

    int NET_ECMS_StartListen(NET_EHOME_CMS_LISTEN_PARAM pListenParam);
    boolean NET_ECMS_StopListen(int lListenHandle);

    // ---------------------------------------------------------
    // 2. Alarm/Event Server Definitions (Port 7332)
    // ---------------------------------------------------------

    interface EHomeMessageCallBack extends Callback {
        boolean invoke(int lHandle, Pointer pAlarmInfo, int dwAlarmInfoLen, Pointer pPicData, int dwPicLen, Pointer pUser);
    }

    class NET_EHOME_ALARM_LISTEN_PARAM extends Structure {
        public byte[] struAddress = new byte[128];
        public int wPort; // usually 7332
        public EHomeMessageCallBack fnMsgCb;
        public Pointer pUserData;
        public byte byProtocolType; 
        public byte byUseCmsPort; // 0-standalone port, 1-reuse CMS port
        public byte[] byRes = new byte[126];

        @Override
        protected java.util.List<String> getFieldOrder() {
            return java.util.Arrays.asList("struAddress", "wPort", "fnMsgCb", "pUserData", "byProtocolType", "byUseCmsPort", "byRes");
        }
    }

    int NET_EALARM_StartListen(NET_EHOME_ALARM_LISTEN_PARAM pListenParam);
    boolean NET_EALARM_StopListen(int lListenHandle);
}
