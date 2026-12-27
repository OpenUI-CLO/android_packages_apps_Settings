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

import com.android.settings.Utils;
import com.android.settings.core.TogglePreferenceController;

/**
 * Controls whether a brief fingerprint area indicator is shown for 3 s after locking
 * when Always-On Display is disabled.
 */
public class FingerprintSettingsScreenOffHintPreferenceController
        extends TogglePreferenceController {
    private static final String SETTING_KEY = "openui_fod_icon_screen_off_hint";

    private final FingerprintManager mFingerprintManager;

    public FingerprintSettingsScreenOffHintPreferenceController(
            @NonNull Context context, @NonNull String preferenceKey) {
        super(context, preferenceKey);
        mFingerprintManager = Utils.getFingerprintManagerOrNull(context);
    }

    @Override
    public boolean isChecked() {
        return Settings.Secure.getIntForUser(
                mContext.getContentResolver(),
                SETTING_KEY,
                1,
                mContext.getUserId()) != 0;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return Settings.Secure.putIntForUser(
                mContext.getContentResolver(),
                SETTING_KEY,
                isChecked ? 1 : 0,
                mContext.getUserId());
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
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
