package uz.isup.server.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import uz.isup.server.sdk.HCNetSDK;

/**
 * Service responsible for actively controlling devices (Face ID, Access Control).
 * Includes functions to Login, Upload User, Delete User, and Open Doors.
 */
@Slf4j
@Service
public class DeviceControlService {

    // Hikvision Command Constants
    private static final int NET_DVR_SET_FACE_PARAM_CFG = 1062; // Command to upload face
    private static final int NET_DVR_DEL_FACE_PARAM_CFG = 1065; // Command to delete face
    private static final int NET_DVR_OPEN_DOOR = 3133;          // Command to remotely open door

    /**
     * Authenticates and logs into the Hikvision Device via SDK.
     * @return UserID handle used for all subsequent commands. Returns -1 on failure.
     */
    public int loginToDevice(String ipAddress, short port, String username, String password) {
        log.info("Attempting to login to device at {}:{}", ipAddress, port);

        HCNetSDK.NET_DVR_USER_LOGIN_INFO loginInfo = new HCNetSDK.NET_DVR_USER_LOGIN_INFO();
        System.arraycopy(ipAddress.getBytes(), 0, loginInfo.sDeviceAddress, 0, ipAddress.length());
        System.arraycopy(username.getBytes(), 0, loginInfo.sUserName, 0, username.length());
        System.arraycopy(password.getBytes(), 0, loginInfo.sPassword, 0, password.length());
        loginInfo.wPort = port;
        loginInfo.bUseAsynLogin = 0; // Synchronous login
        loginInfo.write();

        HCNetSDK.NET_DVR_DEVICEINFO_V40 deviceInfo = new HCNetSDK.NET_DVR_DEVICEINFO_V40();

        int lUserID = HCNetSDK.INSTANCE.NET_DVR_Login_V40(loginInfo.getPointer(), deviceInfo.getPointer());

        if (lUserID < 0) {
            int err = HCNetSDK.INSTANCE.NET_DVR_GetLastError();
            log.error("Device Login Failed! Error code: {}", err);
            return -1;
        }

        deviceInfo.read();
        log.info("Successfully logged into device. Serial Number: {}", new String(deviceInfo.struDeviceV30.sSerialNumber).trim());
        return lUserID;
    }

    /**
     * Logs out from the device to free up resources.
     */
    public void logoutDevice(int lUserID) {
        if (lUserID >= 0) {
            HCNetSDK.INSTANCE.NET_DVR_Logout(lUserID);
            log.info("Logged out from device session {}", lUserID);
        }
    }

    /**
     * Example: Remotely open the door connected to the Face ID terminal.
     */
    public boolean openDoor(int lUserID, int doorIndex) {
        // NET_DVR_OPEN_DOOR requires RemoteControl
        boolean result = HCNetSDK.INSTANCE.NET_DVR_RemoteControl(lUserID, NET_DVR_OPEN_DOOR, null, doorIndex);
        if (!result) {
            log.error("Failed to open door. Error: {}", HCNetSDK.INSTANCE.NET_DVR_GetLastError());
            return false;
        }
        log.info("Door {} successfully opened remotely.", doorIndex);
        return true;
    }

    /**
     * Example: Delete a user's face from the device.
     */
    public boolean deleteUserFace(int lUserID, String employeeId) {
        log.info("Sending command to delete face for Employee: {}", employeeId);
        
        // In a real application, you would populate a NET_DVR_FACE_PARAM_CTRL JNA Structure here
        // and pass its pointer to lpInBuffer.
        // For architectural setup, we define the method signature.
        
        // boolean result = HCNetSDK.INSTANCE.NET_DVR_SetDVRConfig(lUserID, NET_DVR_DEL_FACE_PARAM_CFG, 0, pointer, size);
        // return result;
        return true; 
    }
}
