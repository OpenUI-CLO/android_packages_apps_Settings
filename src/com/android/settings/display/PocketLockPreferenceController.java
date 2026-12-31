/*
 * Copyright (C) 2026 The OpenUI Project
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

package com.android.settings.display;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.provider.Settings;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

/** Controls whether SystemUI covers the lock screen while the phone is in a pocket or a bag. */
public class PocketLockPreferenceController extends TogglePreferenceController {
    private static final String SETTING_KEY = "openui_pocket_lock";
    private static final String SENSOR_TYPE = "org.openui.sensor.pocket";

    public PocketLockPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public boolean isChecked() {
        return Settings.Secure.getIntForUser(mContext.getContentResolver(), SETTING_KEY, 1,
                mContext.getUserId()) != 0;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return Settings.Secure.putIntForUser(mContext.getContentResolver(), SETTING_KEY,
                isChecked ? 1 : 0, mContext.getUserId());
    }

    @Override
    public int getAvailabilityStatus() {
        final SensorManager manager = mContext.getSystemService(SensorManager.class);
        for (Sensor sensor : manager.getSensorList(Sensor.TYPE_ALL)) {
            if (SENSOR_TYPE.equals(sensor.getStringType())) return AVAILABLE;
        }
        return UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_display;
    }
}
