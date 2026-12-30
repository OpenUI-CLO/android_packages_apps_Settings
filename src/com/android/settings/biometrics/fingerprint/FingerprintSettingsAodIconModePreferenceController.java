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

package com.android.settings.biometrics.fingerprint;

import android.annotation.SuppressLint;
import android.content.Context;
import android.hardware.fingerprint.FingerprintManager;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.Utils;
import com.android.settings.core.BasePreferenceController;

/**
 * Controls how the UDFPS fingerprint icon is displayed on Always-On Display:
 * 0 = Always, 1 = Briefly after locking (3 s, the default), 2 = Never.
 */
public class FingerprintSettingsAodIconModePreferenceController
        extends BasePreferenceController implements Preference.OnPreferenceChangeListener {
    private static final String SETTING_KEY = "openui_fod_icon_aod_mode";
    private static final int DEFAULT_MODE = 1;

    private final FingerprintManager mFingerprintManager;

    public FingerprintSettingsAodIconModePreferenceController(
            @NonNull Context context, @NonNull String preferenceKey) {
        super(context, preferenceKey);
        mFingerprintManager = Utils.getFingerprintManagerOrNull(context);
    }

    @SuppressLint("MissingPermission")
    @Override
    public int getAvailabilityStatus() {
        if (mFingerprintManager != null
                && mFingerprintManager.isHardwareDetected()
                && !mFingerprintManager.isPowerbuttonFps()) {
            return mFingerprintManager.hasEnrolledTemplates()
                    ? AVAILABLE : CONDITIONALLY_UNAVAILABLE;
        }
        return UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void updateState(Preference preference) {
        if (!(preference instanceof ListPreference)) {
            return;
        }
        ListPreference listPref = (ListPreference) preference;
        int mode = Settings.Secure.getIntForUser(
                mContext.getContentResolver(),
                SETTING_KEY,
                DEFAULT_MODE,
                mContext.getUserId());
        listPref.setValue(String.valueOf(mode));
        listPref.setSummary(getSummaryForMode(mode));
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        int mode = DEFAULT_MODE;
        try {
            mode = Integer.parseInt(String.valueOf(newValue));
        } catch (NumberFormatException ignored) {
        }
        Settings.Secure.putIntForUser(
                mContext.getContentResolver(),
                SETTING_KEY,
                mode,
                mContext.getUserId());
        preference.setSummary(getSummaryForMode(mode));
        return true;
    }

    private CharSequence getSummaryForMode(int mode) {
        String[] entries = mContext.getResources().getStringArray(
                R.array.openui_fod_aod_icon_mode_entries);
        if (mode >= 0 && mode < entries.length) {
            return entries[mode];
        }
        return entries[DEFAULT_MODE];
    }
}
