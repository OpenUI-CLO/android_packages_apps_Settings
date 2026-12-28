/*
 * Copyright (C) 2026 OpenUI
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.fuelgauge;

import android.app.Dialog;
import android.app.settings.SettingsEnums;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.TwoStatePreference;

import com.android.settings.R;
import com.android.settings.core.instrumentation.InstrumentedDialogFragment;

/** Warns about the risk before fast charging is allowed for an unverified battery. */
public class UnverifiedFastChargeDialogFragment extends InstrumentedDialogFragment {

    private static final String ARG_KEY = "key";

    static UnverifiedFastChargeDialogFragment newInstance(String preferenceKey) {
        Bundle args = new Bundle();
        args.putString(ARG_KEY, preferenceKey);
        UnverifiedFastChargeDialogFragment dialog = new UnverifiedFastChargeDialogFragment();
        dialog.setArguments(args);
        return dialog;
    }

    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(R.string.openui_unverified_fast_charge_dialog_title)
                .setMessage(R.string.openui_unverified_fast_charge_dialog_message)
                .setPositiveButton(R.string.openui_unverified_fast_charge_dialog_confirm,
                        (d, which) -> turnOn())
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        dialog.setOnShowListener(
                d -> dialog.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus());
        return dialog;
    }

    private void turnOn() {
        UnverifiedFastChargePreferenceController.setEnabled(true);
        Fragment parent = getParentFragment();
        if (parent instanceof PreferenceFragmentCompat) {
            TwoStatePreference preference = ((PreferenceFragmentCompat) parent)
                    .findPreference(requireArguments().getString(ARG_KEY));
            if (preference != null) {
                preference.setChecked(true);
            }
        }
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }
}
