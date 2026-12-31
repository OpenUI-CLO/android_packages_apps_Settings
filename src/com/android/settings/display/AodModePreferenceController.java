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

import android.content.ContentResolver;
import android.content.Context;
import android.hardware.display.AmbientDisplayConfiguration;
import android.provider.Settings;

import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Chooses when the always-on display is shown. */
public class AodModePreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {
    private static final String SETTING_KEY = "openui_aod_mode";
    private static final int MODE_AUTO = 1;
    /** Stored as DOZE_ALWAYS_ON off. */
    private static final int MODE_OFF = 3;

    private final AmbientDisplayConfiguration mConfig;

    public AodModePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
        mConfig = new AmbientDisplayConfiguration(context);
    }

    @Override
    public int getAvailabilityStatus() {
        return mConfig.alwaysOnAvailableForUser(mContext.getUserId())
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void updateState(Preference preference) {
        final int mode = getMode();
        ((ListPreference) preference).setValue(String.valueOf(mode));
        preference.setSummary(getSummary(mode));
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final int mode = Integer.parseInt((String) newValue);
        final int user = mContext.getUserId();
        final ContentResolver resolver = mContext.getContentResolver();
        final int on = mode == MODE_OFF ? 0 : 1;
        if (mode != MODE_OFF) {
            Settings.Secure.putIntForUser(resolver, SETTING_KEY, mode, user);
        }
        Settings.Secure.putIntForUser(resolver, Settings.Secure.DOZE_TAP_SCREEN_GESTURE, on, user);
        Settings.Secure.putIntForUser(resolver, Settings.Secure.DOZE_ALWAYS_ON, on, user);
        preference.setSummary(getSummary(mode));
        return true;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_display;
    }

    private int getMode() {
        final int user = mContext.getUserId();
        if (!mConfig.alwaysOnEnabled(user)) return MODE_OFF;
        return Settings.Secure.getIntForUser(mContext.getContentResolver(), SETTING_KEY, MODE_AUTO,
                user);
    }

    private CharSequence getSummary(int mode) {
        return mContext.getResources().getStringArray(R.array.openui_aod_mode_summaries)[mode];
    }
}
