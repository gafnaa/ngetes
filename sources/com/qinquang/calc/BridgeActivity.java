package com.qinquang.calc;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import androidx.constraintlayout.core.motion.utils.TypedValues;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class BridgeActivity extends Activity {
    private static final String BRIDGE_TOKEN = "UWlhbmdDYWxjQ1RG";
    private static final String TAG = "BridgeActivity";

    /* access modifiers changed from: protected */
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "BridgeActivity started");
        try {
            Intent origIntent = (Intent) getIntent().getParcelableExtra("origIntent");
            if (origIntent == null) {
                Log.e(TAG, "No original intent found");
                finish();
                finish();
                return;
            }
            Log.d(TAG, "Original intent found: " + origIntent);
            if (!checkIntentFlags(origIntent)) {
                Log.e(TAG, "Intent missing required flags");
                finish();
                finish();
                return;
            }
            ContentValues values = (ContentValues) origIntent.getParcelableExtra("bridge_values");
            if (values != null) {
                if (processContentValues(values)) {
                    if (!validateToken(origIntent.getStringExtra("bridge_token"))) {
                        Log.e(TAG, "Invalid token");
                        finish();
                        finish();
                        return;
                    }
                    origIntent.setData(Uri.parse("content://com.qinquang.calc/" + new File(getFilesDir(), HistoryManager.HISTORY_FILE_NAME).getName()));
                    origIntent.addFlags(3);
                    startActivity(origIntent);
                    finish();
                    return;
                }
            }
            Log.e(TAG, "Failed to process content values");
            finish();
            finish();
        } catch (Exception e) {
            Log.e(TAG, "Error in BridgeActivity: " + e.getMessage());
        } catch (Throwable th) {
            finish();
            throw th;
        }
    }

    private boolean checkIntentFlags(Intent intent) {
        return (intent.getFlags() & 268435456) != 0;
    }

    private boolean processContentValues(ContentValues values) {
        try {
            Log.d(TAG, "Processing ContentValues: " + values);
            if (values.containsKey("action")) {
                if (values.containsKey(TypedValues.AttributesType.S_TARGET)) {
                    String action = values.getAsString("action");
                    String target = values.getAsString(TypedValues.AttributesType.S_TARGET);
                    Log.d(TAG, "ContentValues: action=" + action + ", target=" + target);
                    if (!"process".equals(action) || !"history".equals(target)) {
                        return false;
                    }
                    return true;
                }
            }
            Log.d(TAG, "ContentValues missing required keys");
            return false;
        } catch (Exception e) {
            Log.e(TAG, "Error processing ContentValues: " + e.getMessage());
            return false;
        }
    }

    private boolean validateToken(String token) {
        Log.d(TAG, "Validating token: " + token);
        if (token == null) {
            Log.d(TAG, "Token is null");
            return false;
        }
        try {
            byte[] decode = Base64.decode(BRIDGE_TOKEN, 0);
            String packageName = getPackageName();
            Log.d(TAG, "Package name for token generation: " + packageName);
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(packageName.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                sb.append(String.format("%02x", new Object[]{Byte.valueOf(hash[i])}));
            }
            String expectedToken = sb.toString();
            Log.d(TAG, "Expected token: " + expectedToken);
            boolean isValid = token.equals(expectedToken);
            Log.d(TAG, "Token validation result: " + isValid);
            return isValid;
        } catch (Exception e) {
            Log.e(TAG, "Token validation error: " + e.getMessage());
            return false;
        }
    }
}
