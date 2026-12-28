/*
 * Copyright (C) 2026 OpenUI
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

package com.android.settings.fuelgauge;

import android.content.Context;
import android.os.SystemProperties;
import android.os.UserManager;

import androidx.preference.PreferenceFragmentCompat;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

/**
 * Allows lifting the 2 A current cap on unauthenticated replacement batteries while keeping
 * kernel JEITA thermal bounds (15-48 C) and float-voltage protection enforced.
 */
public class UnverifiedFastChargePreferenceController extends TogglePreferenceController {

    private static final String PROP_KEY = "persist.sys.openui.unverified_fast_charge";
    // Set by the health HAL while the battery is known to be unverified.
    private static final String APPLIES_PROP_KEY =
            "vendor.openui.battery.unverified_fast_charge";
    private static final String DIALOG_TAG = "UnverifiedFastChargeDialog";

    private PreferenceFragmentCompat mFragment;

    public UnverifiedFastChargePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    /** Sets the fragment that shows the warning. Without it, the switch can only be turned off. */
    public void setFragment(PreferenceFragmentCompat fragment) {
        mFragment = fragment;
    }

    @Override
    public int getAvailabilityStatus() {
        if (!SystemProperties.getBoolean(APPLIES_PROP_KEY, false)) {
            return CONDITIONALLY_UNAVAILABLE;
        }
        // It is one setting for the whole device.
        return mContext.getSystemService(UserManager.class).isAdminUser()
                ? AVAILABLE : DISABLED_FOR_USER;
    }

    @Override
    public boolean isChecked() {
        return "1".equals(SystemProperties.get(PROP_KEY, "0"));
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        if (!isChecked) {
            setEnabled(false);
            return true;
        }
        if (mFragment != null && !mFragment.getChildFragmentManager().isStateSaved()
                && mFragment.getChildFragmentManager().findFragmentByTag(DIALOG_TAG) == null) {
            UnverifiedFastChargeDialogFragment.newInstance(getPreferenceKey())
                    .show(mFragment.getChildFragmentManager(), DIALOG_TAG);
        }
        // The dialog turns it on once the user accepts the risk.
        return false;
    }

    static void setEnabled(boolean enabled) {
        SystemProperties.set(PROP_KEY, enabled ? "1" : "0");
    }

    @Override
    public boolean isSliceable() {
        // A slice cannot show the warning.
        return false;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_battery;
    }
}
