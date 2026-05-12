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
}
