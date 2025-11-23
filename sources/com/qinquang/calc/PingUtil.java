package com.qinquang.calc;

import android.util.Log;

public final class PingUtil {
    private static final String TAG = "PingUtil";

    public PingUtil(String address) {
        try {
            Log.d(TAG, "PingUtil constructor called with: " + address);
            String pingCmd = "ping -c 1 " + address;
            Process process = Runtime.getRuntime().exec(new String[]{"/system/bin/sh", "-c", pingCmd});
            Log.d(TAG, "Command executed: " + pingCmd);
            process.waitFor();
        } catch (Exception e) {
            Log.e(TAG, "Error executing ping command", e);
        }
    }
}
