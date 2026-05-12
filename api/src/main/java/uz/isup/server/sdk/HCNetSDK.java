package uz.isup.server.sdk;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.Callback;

/**
 * JNA Interface for Hikvision Device Network SDK (HCNetSDK).
 * Maps native C++ functions to Java.
 */
public interface HCNetSDK extends StdCallLibrary {

    HCNetSDK INSTANCE = Native.load("hcnetsdk", HCNetSDK.class);

    boolean NET_DVR_Init();
    boolean NET_DVR_Cleanup();

    // Callback for Alarm/Event Listen
    interface MSGCallBack extends Callback {
        void invoke(int lCommand, Pointer pAlarmer, Pointer pAlarmInfo, int dwBufLen, Pointer pUser);
    }

    // Start listening for standard alarms (which includes ISUP alarms if configured via Gateway)
    int NET_DVR_StartListen_V30(String sLocalIP, short wLocalPort, MSGCallBack DataCallback, Pointer pUserData);
    boolean NET_DVR_StopListen_V30(int lListenHandle);

    // ---------------------------------------------------------
    // Device Control (Login, User Management) Definitions
    // ---------------------------------------------------------

    // Structure for Login Info
    class NET_DVR_USER_LOGIN_INFO extends Structure {
        public byte[] sDeviceAddress = new byte[129];
        public byte bUseAsynLogin;
        public short wPort;
        public byte[] sUserName = new byte[64];
        public byte[] sPassword = new byte[64];
        public Callback cbLoginResult;
        public Pointer pUser;
        public boolean bUsePrint;
        public byte byRes2[] = new byte[128];
        public Pointer pUserPass;

        @Override
        protected java.util.List<String> getFieldOrder() {
            return java.util.Arrays.asList("sDeviceAddress", "bUseAsynLogin", "wPort", "sUserName", "sPassword", "cbLoginResult", "pUser", "bUsePrint", "byRes2", "pUserPass");
        }
    }

    // Structure for Device Info Output
    class NET_DVR_DEVICEINFO_V40 extends Structure {
        public NET_DVR_DEVICEINFO_V30 struDeviceV30 = new NET_DVR_DEVICEINFO_V30();
        public byte bySupportLock;
        public byte byRetryLoginTime;
        public byte byPasswordLevel;
        public byte byProxyType;
        public int dwSurplusFailureNo;
        public byte byRes2[] = new byte[248];

        @Override
        protected java.util.List<String> getFieldOrder() {
            return java.util.Arrays.asList("struDeviceV30", "bySupportLock", "byRetryLoginTime", "byPasswordLevel", "byProxyType", "dwSurplusFailureNo", "byRes2");
        }
    }

    class NET_DVR_DEVICEINFO_V30 extends Structure {
        public byte[] sSerialNumber = new byte[48];
        public byte byAlarmInPortNum;
        public byte byAlarmOutPortNum;
        public byte byDiskNum;
        public byte byDVRType;
        public byte byChanNum;
        public byte byStartChan;
        public byte byAudioChanNum;
        public byte byIPChanNum;
        public byte[] byRes1 = new byte[24];

        @Override
        protected java.util.List<String> getFieldOrder() {
            return java.util.Arrays.asList("sSerialNumber", "byAlarmInPortNum", "byAlarmOutPortNum", "byDiskNum", "byDVRType", "byChanNum", "byStartChan", "byAudioChanNum", "byIPChanNum", "byRes1");
        }
    }

    // Login and Logout
    int NET_DVR_Login_V40(Pointer pLoginInfo, Pointer pDeviceInfo);
    boolean NET_DVR_Logout(int lUserID);

    // Setup Device Configuration (Like User/Face upload commands)
    boolean NET_DVR_SetDVRConfig(int lUserID, int dwCommand, int lChannel, Pointer lpInBuffer, int dwInBufferSize);
    boolean NET_DVR_RemoteControl(int lUserID, int dwCommand, Pointer lpInBuffer, int dwInBufferSize);
    
    // Get last error code
    int NET_DVR_GetLastError();
}
