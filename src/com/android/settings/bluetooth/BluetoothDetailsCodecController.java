/*
 * Copyright (C) 2026 OpenUI
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.bluetooth;

import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothCodecConfig;
import android.bluetooth.BluetoothCodecStatus;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.util.Log;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.bluetooth.LocalBluetoothManager;
import com.android.settingslib.core.lifecycle.Lifecycle;

import java.util.ArrayList;
import java.util.List;

/**
 * Exposes A2DP audio codec (SBC/AAC/aptX/aptX HD/LDAC), LDAC playback quality,
 * sample rate and bits-per-sample directly in Bluetooth device details.
 */
public class BluetoothDetailsCodecController extends BluetoothDetailsController
        implements Preference.OnPreferenceChangeListener {

    private static final String TAG = "BtDetailsCodecCtrl";
    private static final String KEY_CATEGORY = "bluetooth_audio_codec_group";
    private static final String KEY_CODEC = "openui_bt_codec";
    private static final String KEY_LDAC_QUALITY = "openui_bt_ldac_quality";
    private static final String KEY_SAMPLE_RATE = "openui_bt_sample_rate";
    private static final String KEY_BITS_PER_SAMPLE = "openui_bt_bits_per_sample";

    private static final int LDAC_QUALITY_HIGH = 1000;
    private static final int LDAC_QUALITY_MID = 1001;
    private static final int LDAC_QUALITY_LOW = 1002;
    private static final int LDAC_QUALITY_ABR = 1003;

    private final BluetoothAdapter mBluetoothAdapter;
    private final BroadcastReceiver mCodecReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            BluetoothDevice device = intent.getParcelableExtra(
                    BluetoothDevice.EXTRA_DEVICE, BluetoothDevice.class);
            if (mCachedDevice.getDevice().equals(device)) {
                refresh();
            }
        }
    };
    private ProxyRequest mRequest;
    private BluetoothA2dp mBluetoothA2dp;
    private PreferenceCategory mCategory;
    private ListPreference mCodecPref;
    private ListPreference mLdacQualityPref;
    private ListPreference mSampleRatePref;
    private ListPreference mBitsPref;

    public BluetoothDetailsCodecController(
            Context context,
            PreferenceFragmentCompat fragment,
            LocalBluetoothManager manager,
            CachedBluetoothDevice device,
            Lifecycle lifecycle) {
        super(context, fragment, device, lifecycle);
        mBluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
    }

    @Override
    protected void init(PreferenceScreen screen) {
        mCategory = screen.findPreference(KEY_CATEGORY);
        if (mCategory == null) {
            return;
        }
        mCategory.setTitle(R.string.openui_bt_audio_codec_category);

        mCodecPref = createListPref(KEY_CODEC, R.string.openui_bt_codec_title);
        mLdacQualityPref = createListPref(KEY_LDAC_QUALITY, R.string.openui_bt_ldac_quality_title);
        mSampleRatePref = createListPref(KEY_SAMPLE_RATE, R.string.openui_bt_sample_rate_title);
        mBitsPref = createListPref(KEY_BITS_PER_SAMPLE, R.string.openui_bt_bits_per_sample_title);

        mCategory.addPreference(mCodecPref);
        mCategory.addPreference(mLdacQualityPref);
        mCategory.addPreference(mSampleRatePref);
        mCategory.addPreference(mBitsPref);
        mCategory.setVisible(false);
    }

    private ListPreference createListPref(String key, int titleRes) {
        ListPreference pref = new ListPreference(mCategory.getContext());
        pref.setKey(key);
        pref.setTitle(titleRes);
        pref.setDialogTitle(titleRes);
        pref.setPersistent(false);
        pref.setOnPreferenceChangeListener(this);
        return pref;
    }

    /**
     * One request for a proxy, valid from onResume() to onPause(). The adapter keeps the listener
     * until the proxy is closed, and also calls it because of that close.
     */
    private final class ProxyRequest implements BluetoothProfile.ServiceListener {
        private BluetoothProfile mProxy;

        @Override
        public void onServiceConnected(int profile, BluetoothProfile proxy) {
            if (mRequest != this) {
                mBluetoothAdapter.closeProfileProxy(BluetoothProfile.A2DP, proxy);
                return;
            }
            mProxy = proxy;
            mBluetoothA2dp = (BluetoothA2dp) proxy;
            refresh();
        }

        @Override
        public void onServiceDisconnected(int profile) {
            if (mRequest == this) {
                mBluetoothA2dp = null;
                refresh();
            }
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        mContext.unregisterReceiver(mCodecReceiver);
        if (mRequest != null) {
            BluetoothProfile proxy = mRequest.mProxy;
            mRequest = null;
            mBluetoothA2dp = null;
            mBluetoothAdapter.closeProfileProxy(BluetoothProfile.A2DP, proxy);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // Exported: the sender is the Bluetooth app, and the broadcast is protected.
        mContext.registerReceiver(mCodecReceiver,
                new IntentFilter(BluetoothA2dp.ACTION_CODEC_CONFIG_CHANGED),
                Context.RECEIVER_EXPORTED);
        if (mBluetoothAdapter != null) {
            mRequest = new ProxyRequest();
            mBluetoothAdapter.getProfileProxy(mContext, mRequest, BluetoothProfile.A2DP);
        }
    }

    @Override
    protected void refresh() {
        if (mCategory == null) {
            return;
        }
        BluetoothDevice device = mCachedDevice.getDevice();
        if (mBluetoothA2dp == null || device == null || !mCachedDevice.isConnectedA2dpDevice()) {
            mCategory.setVisible(false);
            return;
        }
        BluetoothCodecStatus status = mBluetoothA2dp.getCodecStatus(device);
        if (status == null || status.getCodecConfig() == null) {
            mCategory.setVisible(false);
            return;
        }
        List<BluetoothCodecConfig> selectable = status.getCodecsSelectableCapabilities();
        if (selectable == null || selectable.isEmpty()) {
            mCategory.setVisible(false);
            return;
        }

        mCategory.setVisible(true);
        BluetoothCodecConfig current = status.getCodecConfig();

        // 1. Codec selector (only codecs supported by the connected device)
        List<CharSequence> codecEntries = new ArrayList<>();
        List<CharSequence> codecValues = new ArrayList<>();
        for (BluetoothCodecConfig cap : selectable) {
            int type = cap.getCodecType();
            String label = codecTypeLabel(type);
            if (label != null && !codecValues.contains(String.valueOf(type))) {
                codecEntries.add(label);
                codecValues.add(String.valueOf(type));
            }
        }
        mCodecPref.setEntries(codecEntries.toArray(new CharSequence[0]));
        mCodecPref.setEntryValues(codecValues.toArray(new CharSequence[0]));
        mCodecPref.setValue(String.valueOf(current.getCodecType()));
        String curLabel = codecTypeLabel(current.getCodecType());
        mCodecPref.setSummary(curLabel != null ? curLabel : String.valueOf(current.getCodecType()));

        // 2. LDAC playback quality (only visible when LDAC is active)
        boolean isLdac = current.getCodecType() == BluetoothCodecConfig.SOURCE_CODEC_TYPE_LDAC;
        mLdacQualityPref.setVisible(isLdac);
        if (isLdac) {
            CharSequence[] qEntries = new CharSequence[]{
                    mContext.getString(R.string.openui_bt_ldac_990),
                    mContext.getString(R.string.openui_bt_ldac_660),
                    mContext.getString(R.string.openui_bt_ldac_330),
                    mContext.getString(R.string.openui_bt_ldac_abr)
            };
            CharSequence[] qValues = new CharSequence[]{
                    String.valueOf(LDAC_QUALITY_HIGH),
                    String.valueOf(LDAC_QUALITY_MID),
                    String.valueOf(LDAC_QUALITY_LOW),
                    String.valueOf(LDAC_QUALITY_ABR)
            };
            mLdacQualityPref.setEntries(qEntries);
            mLdacQualityPref.setEntryValues(qValues);
            int curQ = (int) current.getCodecSpecific1();
            if (curQ < LDAC_QUALITY_HIGH || curQ > LDAC_QUALITY_ABR) {
                curQ = LDAC_QUALITY_ABR;
            }
            mLdacQualityPref.setValue(String.valueOf(curQ));
            mLdacQualityPref.setSummary(mLdacQualityPref.getEntry());
        }

        // Find matching selectable capability for current codec
        BluetoothCodecConfig activeCap = null;
        for (BluetoothCodecConfig cap : selectable) {
            if (cap.getCodecType() == current.getCodecType()) {
                activeCap = cap;
                break;
            }
        }

        // 3. Sample rate
        int srMask = activeCap != null ? activeCap.getSampleRate() : current.getSampleRate();
        populateMaskPref(
                mSampleRatePref,
                srMask,
                current.getSampleRate(),
                new int[]{
                        BluetoothCodecConfig.SAMPLE_RATE_44100,
                        BluetoothCodecConfig.SAMPLE_RATE_48000,
                        BluetoothCodecConfig.SAMPLE_RATE_88200,
                        BluetoothCodecConfig.SAMPLE_RATE_96000
                },
                mContext.getResources().getStringArray(R.array.openui_bt_sample_rates));

        // 4. Bits per sample
        int bitsMask = activeCap != null ? activeCap.getBitsPerSample() : current.getBitsPerSample();
        populateMaskPref(
                mBitsPref,
                bitsMask,
                current.getBitsPerSample(),
                new int[]{
                        BluetoothCodecConfig.BITS_PER_SAMPLE_16,
                        BluetoothCodecConfig.BITS_PER_SAMPLE_24,
                        BluetoothCodecConfig.BITS_PER_SAMPLE_32
                },
                mContext.getResources().getStringArray(R.array.openui_bt_bits_per_sample));
    }

    private void populateMaskPref(
            ListPreference pref, int mask, int currentVal, int[] flags, String[] labels) {
        List<CharSequence> entries = new ArrayList<>();
        List<CharSequence> values = new ArrayList<>();
        String currentLabel = null;
        for (int i = 0; i < flags.length; i++) {
            if ((mask & flags[i]) != 0 || currentVal == flags[i]) {
                entries.add(labels[i]);
                values.add(String.valueOf(flags[i]));
                if (currentVal == flags[i]) {
                    currentLabel = labels[i];
                }
            }
        }
        pref.setVisible(entries.size() > 1);
        pref.setEntries(entries.toArray(new CharSequence[0]));
        pref.setEntryValues(values.toArray(new CharSequence[0]));
        pref.setValue(String.valueOf(currentVal));
        if (currentLabel != null) {
            pref.setSummary(currentLabel);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        BluetoothDevice device = mCachedDevice.getDevice();
        if (mBluetoothA2dp == null || device == null) {
            return false;
        }
        BluetoothCodecStatus status = mBluetoothA2dp.getCodecStatus(device);
        if (status == null || status.getCodecConfig() == null) {
            return false;
        }
        BluetoothCodecConfig cur = status.getCodecConfig();
        int codecType = cur.getCodecType();
        int sampleRate = cur.getSampleRate();
        int bitsPerSample = cur.getBitsPerSample();
        int channelMode = cur.getChannelMode();
        long specific1 = cur.getCodecSpecific1();

        int val = Integer.parseInt(newValue.toString());
        String key = preference.getKey();
        if (KEY_CODEC.equals(key)) {
            codecType = val;
            sampleRate = BluetoothCodecConfig.SAMPLE_RATE_NONE;
            bitsPerSample = BluetoothCodecConfig.BITS_PER_SAMPLE_NONE;
            channelMode = BluetoothCodecConfig.CHANNEL_MODE_NONE;
            specific1 = 0;
        } else if (KEY_LDAC_QUALITY.equals(key)) {
            specific1 = val;
        } else if (KEY_SAMPLE_RATE.equals(key)) {
            sampleRate = val;
        } else if (KEY_BITS_PER_SAMPLE.equals(key)) {
            bitsPerSample = val;
        } else {
            return false;
        }

        BluetoothCodecConfig next = new BluetoothCodecConfig.Builder()
                .setCodecType(codecType)
                .setCodecPriority(BluetoothCodecConfig.CODEC_PRIORITY_HIGHEST)
                .setSampleRate(sampleRate)
                .setBitsPerSample(bitsPerSample)
                .setChannelMode(channelMode)
                .setCodecSpecific1(specific1)
                .setCodecSpecific2(cur.getCodecSpecific2())
                .setCodecSpecific3(cur.getCodecSpecific3())
                .setCodecSpecific4(cur.getCodecSpecific4())
                .build();

        Log.i(TAG, "Setting BT codec preference: " + next);
        mBluetoothA2dp.setCodecConfigPreference(device, next);
        return true;
    }

    private static String codecTypeLabel(int codecType) {
        switch (codecType) {
            case BluetoothCodecConfig.SOURCE_CODEC_TYPE_SBC:
                return "SBC";
            case BluetoothCodecConfig.SOURCE_CODEC_TYPE_AAC:
                return "AAC";
            case BluetoothCodecConfig.SOURCE_CODEC_TYPE_APTX:
                return "aptX";
            case BluetoothCodecConfig.SOURCE_CODEC_TYPE_APTX_HD:
                return "aptX HD";
            case BluetoothCodecConfig.SOURCE_CODEC_TYPE_LDAC:
                return "LDAC";
            case BluetoothCodecConfig.SOURCE_CODEC_TYPE_OPUS:
                return "Opus";
            default:
                return null;
        }
    }

    @Override
    public String getPreferenceKey() {
        return KEY_CATEGORY;
    }
}
