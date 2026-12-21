/*
 * Copyright (C) 2018 The LineageOS Project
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

package com.android.settings.development;

import android.content.Context;
import android.os.Build;
import android.os.SystemProperties;
import android.os.UserManager;

import androidx.annotation.VisibleForTesting;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.PreferenceControllerMixin;
import com.android.settingslib.development.DeveloperOptionsPreferenceController;

import java.io.File;

public class RootAccessPreferenceController extends DeveloperOptionsPreferenceController
        implements Preference.OnPreferenceChangeListener, PreferenceControllerMixin {

    private static final String TAG = "RootAccessPreferenceController";
    private static final String PREF_KEY = "root_access";

    private static final String ROOT_ACCESS_PROPERTY = "persist.sys.root_access";
    private static final String SU_PATH = "/system/bin/su";

    private final DevelopmentSettingsDashboardFragment mFragment;
    private Object mPendingRootAccessValue;

    public RootAccessPreferenceController(Context context,
            DevelopmentSettingsDashboardFragment fragment) {
        super(context);

        mFragment = fragment;
    }

    @Override
    public boolean isAvailable() {
        // User builds don't get root, and only a build with su can hand it out
        return Build.IS_DEBUGGABLE && new File(SU_PATH).exists();
    }

    @Override
    public String getPreferenceKey() {
        return PREF_KEY;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);

        ((ListPreference) mPreference).setEntries(R.array.root_access_entries);
        ((ListPreference) mPreference).setEntryValues(R.array.root_access_values);

        updatePreference();

        if (!isAdminUser()) {
            mPreference.setEnabled(false);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if ("0".equals(newValue.toString())) {
            writeRootAccessOptions(newValue);
        } else {
            mPendingRootAccessValue = newValue;
            RootAccessWarningDialog.show(mFragment);
        }
        return true;
    }

    @Override
    protected void onDeveloperOptionsSwitchEnabled() {
        if (isAdminUser()) {
            mPreference.setEnabled(true);
        }
    }

    public void onRootAccessDialogConfirmed() {
        writeRootAccessOptions(mPendingRootAccessValue);
    }

    public void onRootAccessDialogDismissed() {
        updatePreference();
    }

    private void writeRootAccessOptions(Object newValue) {
        SystemProperties.set(ROOT_ACCESS_PROPERTY, newValue.toString());
        updatePreference();
    }

    private void updatePreference() {
        String value = SystemProperties.get(ROOT_ACCESS_PROPERTY, "0");
        ((ListPreference) mPreference).setValue(value);
        ((ListPreference) mPreference).setSummary(mContext.getResources()
                .getStringArray(R.array.root_access_entries)[Integer.valueOf(value)]);
    }

    @VisibleForTesting
    boolean isAdminUser() {
        return ((UserManager) mContext.getSystemService(Context.USER_SERVICE)).isAdminUser();
    }
}
