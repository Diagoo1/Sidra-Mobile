package com.sidra.mobile.app;

import android.content.Context;
import com.sidra.mobile.core.network.TvApiClient;
import com.sidra.mobile.core.network.TvAssetLoader;
import com.sidra.mobile.core.storage.SidraPrefs;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import org.json.JSONObject;

public interface AppController {
    Context context();
    SidraTheme theme();
    SidraPrefs prefs();
    TvApiClient api();
    TvAssetLoader assets();

    String currentIp();
    boolean isConnected();
    boolean isPreviewMode();

    void toast(String msg);
    void openTab(int tabIndex);
    void openSub(String subId);
    void closeSub();
    void openOnboarding(boolean jumpToPin);
    void openDiscovery();
    void openStudio();
    void setLandscape(boolean landscape);
    void setImmersive(boolean immersive);
    void pickPhotoForTv();
    /** the TV's copy of its settings, saved to a file on the phone */
    void saveBackupToPhone();
    /** a copy from the phone, sent to the TV; it is applied there */
    void sendBackupToTv();
    void onTvConnected(String ip, boolean preview);
    void refreshAllChrome();

    void fetchDomain(String domain, TvApiClient.Callback cb);
    void saveDomain(String domain, JSONObject payload, String okMsg, Runnable afterSave);
}
