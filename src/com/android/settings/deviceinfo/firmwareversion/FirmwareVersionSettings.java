package com.android.settings.deviceinfo.firmwareversion;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;
import com.android.settingslib.widget.LayoutPreference;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

@SearchIndexable
public class FirmwareVersionSettings extends DashboardFragment {

    private static final String TAG = "FirmwareVersionSettings";
    private static final String KEY_AIOS_ABOUT_BANNER = "aios_about_banner";
    private static final String AIOS_BANNER_PREFS = "aios_about_banner_prefs";
    private static final String AIOS_BANNER_MODE_KEY = "banner_mode";
    private static final String AIOS_CUSTOM_BANNER_FILE = "aios_about_custom.png";
    private static final int REQUEST_PICK_AIOS_BANNER = 9846;

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.firmware_version;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.DIALOG_FIRMWARE_VERSION;
    }

    @Override
    public void onStart() {
        super.onStart();
        initAiosBanner();
    }

    @Override
    public void onResume() {
        super.onResume();
        initAiosBanner();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQUEST_PICK_AIOS_BANNER && resultCode == Activity.RESULT_OK
                && data != null && data.getData() != null) {
            saveCustomAiosBanner(data.getData());
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    private void initAiosBanner() {
        final LayoutPreference bannerPref =
                getPreferenceScreen().findPreference(KEY_AIOS_ABOUT_BANNER);
        if (bannerPref == null) return;
        final View card = bannerPref.findViewById(R.id.aios_about_banner_card);
        final ImageView imageView = bannerPref.findViewById(R.id.aios_about_banner_image);
        if (imageView == null) return;
        applyAiosBanner(imageView);
        View target = card != null ? card : imageView;
        target.setOnLongClickListener(v -> {
            showBannerPicker(imageView);
            return true;
        });
    }

    private void applyAiosBanner(ImageView imageView) {
        Context context = getContext();
        if (context == null) return;
        SharedPreferences prefs = context.getSharedPreferences(AIOS_BANNER_PREFS, Context.MODE_PRIVATE);
        int mode = prefs.getInt(AIOS_BANNER_MODE_KEY, 0);
        if (mode == 1) {
            imageView.setImageResource(R.drawable.aios_about_banner_2);
        } else if (mode == 2) {
            imageView.setImageResource(R.drawable.aios_about_banner_3);
        } else if (mode == 3) {
            File f = new File(context.getFilesDir(), AIOS_CUSTOM_BANNER_FILE);
            if (f.exists()) {
                Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
                if (bmp != null) {
                    imageView.setImageBitmap(bmp);
                    return;
                }
            }
            imageView.setImageResource(R.drawable.aios_about_banner_1);
        } else {
            imageView.setImageResource(R.drawable.aios_about_banner_1);
        }
    }

    private void showBannerPicker(ImageView imageView) {
        Context context = getContext();
        if (context == null) return;
        final CharSequence[] items = new CharSequence[] {
                context.getString(R.string.aios_banner_opt_1),
                context.getString(R.string.aios_banner_opt_2),
                context.getString(R.string.aios_banner_opt_3),
                context.getString(R.string.aios_banner_opt_custom),
        };
        new AlertDialog.Builder(context)
                .setTitle(R.string.aios_banner_picker_title)
                .setItems(items, (dialog, which) -> {
                    if (which == 3) {
                        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                        intent.addCategory(Intent.CATEGORY_OPENABLE);
                        intent.setType("image/*");
                        startActivityForResult(intent, REQUEST_PICK_AIOS_BANNER);
                    } else {
                        SharedPreferences prefs = context.getSharedPreferences(
                                AIOS_BANNER_PREFS, Context.MODE_PRIVATE);
                        prefs.edit().putInt(AIOS_BANNER_MODE_KEY, which).apply();
                        applyAiosBanner(imageView);
                    }
                })
                .show();
    }

    private void saveCustomAiosBanner(Uri uri) {
        Context context = getContext();
        if (context == null) return;
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) return;
            Bitmap orig = BitmapFactory.decodeStream(is);
            if (orig == null) return;
            int maxW = 1080;
            Bitmap outBmp = orig;
            if (orig.getWidth() > maxW) {
                int newH = Math.max(1, (int) ((long) orig.getHeight() * maxW / orig.getWidth()));
                outBmp = Bitmap.createScaledBitmap(orig, maxW, newH, true);
            }
            File dst = new File(context.getFilesDir(), AIOS_CUSTOM_BANNER_FILE);
            try (FileOutputStream fos = new FileOutputStream(dst)) {
                outBmp.compress(Bitmap.CompressFormat.PNG, 95, fos);
            }
            if (outBmp != orig) orig.recycle();
            SharedPreferences prefs = context.getSharedPreferences(
                    AIOS_BANNER_PREFS, Context.MODE_PRIVATE);
            prefs.edit().putInt(AIOS_BANNER_MODE_KEY, 3).apply();
            initAiosBanner();
        } catch (Exception e) {
            Log.e(TAG, "Failed to save custom banner", e);
        }
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.firmware_version);
}
