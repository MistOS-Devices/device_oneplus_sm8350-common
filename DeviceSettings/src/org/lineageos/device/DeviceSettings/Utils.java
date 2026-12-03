/*
 * Copyright (C) 2018-2022 crDroid Android Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.lineageos.device.DeviceSettings;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.util.Log;

import com.oplus.bluetooth.OplusA2dpSharingManager;

import org.lineageos.device.DeviceSettings.audioshare.AudioShareTileService;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.List;

public final class Utils {

    private static final String TAG = "DeviceSettingsUtils";

    private Utils() {}

    /**
     * Enables or disables the Audio sharing QS tile to match whether the Bluetooth
     * app provides the Oplus A2DP sharing service. A disabled tile cannot be added
     * (and is dropped from the panel on the next SystemUI reload/reboot).
     */
    public static void syncAudioShareTile(Context context) {
        ComponentName tile = new ComponentName(context, AudioShareTileService.class);
        boolean supported = isA2dpSharingSupported(context);
        int state = supported
                ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        try {
            context.getPackageManager().setComponentEnabledSetting(
                    tile, state, PackageManager.DONT_KILL_APP);
            Log.i(TAG, "Audio sharing tile " + (supported ? "enabled" : "disabled"));
        } catch (Exception e) {
            Log.w(TAG, "Failed to update Audio sharing tile state", e);
        }
    }

    /**
     * True when the Bluetooth app implements the Oplus dual-A2DP sharing service.
     * Stock AOSP/Lineage Bluetooth has no such service, so the Audio sharing page
     * and its QS tile have nothing to talk to on those builds.
     */
    public static boolean isA2dpSharingSupported(Context context) {
        Intent intent = new Intent(OplusA2dpSharingManager.ACTION_A2DP_SHARING_SERVICE)
                .setPackage(OplusA2dpSharingManager.BLUETOOTH_PACKAGE_NAME);
        return !context.getPackageManager().queryIntentServices(intent, 0).isEmpty();
    }

    /**
     * Write a string value to the specified file using fast NIO.
     */
    public static void writeValue(String filename, String value) {
        if (filename == null || value == null) return;
        
        try {
            Files.write(Paths.get(filename), value.getBytes(StandardCharsets.UTF_8), StandardOpenOption.WRITE);
        } catch (IOException e) {
            Log.e(TAG, "Failed to write value to " + filename, e);
        }
    }

    /**
     * Reads the first line of a file, automatically handling stream closures.
     */
    public static String readLine(String filename) {
        if (filename == null) return null;
        
        try {
            List<String> lines = Files.readAllLines(Paths.get(filename), StandardCharsets.UTF_8);
            return lines.isEmpty() ? null : lines.get(0).trim();
        } catch (IOException e) {
            return null;
        }
    }

    public static String getFileValue(String filename, String defValue) {
        String fileValue = readLine(filename);
        return fileValue != null ? fileValue : defValue;
    }

    public static boolean getFileValueAsBoolean(String filename, boolean defValue) {
        String fileValue = readLine(filename);
        if (fileValue != null) {
            return !"0".equals(fileValue);
        }
        return defValue;
    }

    public static boolean fileExists(String filename) {
        return filename != null && new File(filename).exists();
    }

    public static boolean fileWritable(String filename) {
        return filename != null && new File(filename).canWrite();
    }

    public static void applyAppTheme(android.app.Activity activity) {
        if (activity == null) return;
        android.content.SharedPreferences prefs = activity.getSharedPreferences("band_lock_prefs", android.content.Context.MODE_PRIVATE);
        boolean useDynamic = prefs.getBoolean("use_dynamic_colors", true);
        if (!useDynamic) {
            activity.setTheme(R.style.Theme_DeviceSettings_WarmPeach);
        } else {
            activity.setTheme(R.style.Theme_DeviceSettings);
        }
    }

    public static int getSystemAccentColor(android.content.Context context) {
        if (context == null) return android.graphics.Color.parseColor("#E5A376");
        android.content.SharedPreferences prefs = context.getSharedPreferences("band_lock_prefs", android.content.Context.MODE_PRIVATE);
        boolean useDynamic = prefs.getBoolean("use_dynamic_colors", true);
        boolean isNight = (context.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        if (!useDynamic) {
            return isNight ? android.graphics.Color.parseColor("#E5A376") : android.graphics.Color.parseColor("#D97736");
        }
        int accent = 0;
        if (isNight) {
            try {
                int resId = context.getResources().getIdentifier("system_accent1_300", "color", "android");
                if (resId != 0) accent = context.getColor(resId);
            } catch (Exception ignored) {}
        } else {
            try {
                int resId = context.getResources().getIdentifier("system_accent1_600", "color", "android");
                if (resId != 0) accent = context.getColor(resId);
            } catch (Exception ignored) {}
        }
        if (accent == 0) {
            try {
                android.util.TypedValue typedValue = new android.util.TypedValue();
                if (context.getTheme().resolveAttribute(android.R.attr.colorAccent, typedValue, true)) {
                    if (typedValue.data != 0) accent = typedValue.data;
                }
            } catch (Exception ignored) {}
        }
        if (accent == 0) {
            accent = isNight ? android.graphics.Color.parseColor("#E5A376") : android.graphics.Color.parseColor("#D97736");
        }
        return accent;
    }
}