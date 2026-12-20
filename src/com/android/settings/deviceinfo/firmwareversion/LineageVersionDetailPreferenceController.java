package com.android.settings.deviceinfo.firmwareversion;

import android.content.Context;
import android.os.SystemProperties;
import android.os.UserManager;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settings.slices.Sliceable;
import com.android.settingslib.development.DevelopmentSettingsEnabler;

public class LineageVersionDetailPreferenceController extends BasePreferenceController {

    private static final String KEY_BUILD_DISPLAY_PROP = "ro.build.display.id";
    private static final String KEY_MOD_VERSION_PROP = "ro.modversion";
    private static final int TAPS_TO_BE_A_DEVELOPER = 5;

    private final UserManager mUm;
    private int mDevHitCountdown;
    private Toast mDevHitToast;

    public LineageVersionDetailPreferenceController(Context context, String key) {
        super(context, key);
        mUm = (UserManager) context.getSystemService(Context.USER_SERVICE);
        mDevHitCountdown = DevelopmentSettingsEnabler.isDevelopmentSettingsEnabled(mContext)
                ? -1 : TAPS_TO_BE_A_DEVELOPER;
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean useDynamicSliceSummary() {
        return true;
    }

    @Override
    public boolean isSliceable() {
        return true;
    }

    @Override
    public CharSequence getSummary() {
        String aiosVer = SystemProperties.get(KEY_BUILD_DISPLAY_PROP, "AiOS 1");
        String crdVer = SystemProperties.get(KEY_MOD_VERSION_PROP, "8.20");
        return aiosVer + "（基于crDroid " + crdVer + "）";
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!TextUtils.equals(preference.getKey(), getPreferenceKey())) {
            return false;
        }
        if (mUm != null && (!mUm.isAdminUser() || mUm.hasUserRestriction(UserManager.DISALLOW_DEBUGGING_FEATURES))) {
            return false;
        }
        if (DevelopmentSettingsEnabler.isDevelopmentSettingsEnabled(mContext)) {
            showToast(mContext.getString(R.string.show_dev_already));
            return true;
        }
        if (mDevHitCountdown > 0) {
            mDevHitCountdown--;
            if (mDevHitCountdown == 0) {
                DevelopmentSettingsEnabler.setDevelopmentSettingsEnabled(mContext, true);
                showToast(mContext.getString(R.string.show_dev_on));
            } else if (mDevHitCountdown > 0 && mDevHitCountdown <= (TAPS_TO_BE_A_DEVELOPER - 1)) {
                showToast(mContext.getResources().getQuantityString(
                        R.plurals.show_dev_countdown, mDevHitCountdown, mDevHitCountdown));
            }
        } else {
            showToast(mContext.getString(R.string.show_dev_already));
        }
        return true;
    }

    private void showToast(String msg) {
        if (mDevHitToast != null) {
            mDevHitToast.cancel();
        }
        mDevHitToast = Toast.makeText(mContext, msg, Toast.LENGTH_SHORT);
        mDevHitToast.show();
    }

    @Override
    public void copy() {
        Sliceable.setCopyContent(mContext, getSummary(),
                mContext.getText(org.lineageos.platform.internal.R.string.lineage_version));
    }
}
