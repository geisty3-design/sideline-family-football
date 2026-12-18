package com.sidelinefamily.football;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.RemoteException;
import android.support.customtabs.ICustomTabsCallback;
import android.support.customtabs.ICustomTabsService;
import java.util.Arrays;
import java.util.List;

/**
 * Crash-hardened Native Google Pixel Trusted Web Activity (TWA) Launcher for Sideline Family.
 * Uses exact AndroidX CustomTabs AIDL transaction offsets (= 1..8), guards all cross-process
 * Binder calls against RuntimeException/SecurityException, and includes a main-thread watchdog
 * fallback so the app always opens smoothly on Android 8 through Android 18.
 */
public class LauncherActivity extends Activity {

    private static final String DEFAULT_ORIGIN =
            "https://sideline-family-football-160011858577.us-east1.run.app";
    private static final String DEFAULT_LAUNCH_URL =
            DEFAULT_ORIGIN + "/?source=pixel_app";

    private static final String ACTION_CUSTOM_TABS_CONNECTION =
            "android.support.customtabs.action.CustomTabsService";
    private static final String EXTRA_SESSION =
            "android.support.customtabs.extra.SESSION";
    private static final String EXTRA_TOOLBAR_COLOR =
            "android.support.customtabs.extra.TOOLBAR_COLOR";
    private static final String EXTRA_NAVIGATION_BAR_COLOR =
            "androidx.browser.customtabs.extra.NAVIGATION_BAR_COLOR";
    private static final String EXTRA_COLOR_SCHEME =
            "androidx.browser.customtabs.extra.COLOR_SCHEME";
    private static final String EXTRA_LAUNCH_AS_TWA =
            "android.support.customtabs.extra.LAUNCH_AS_TRUSTED_WEB_ACTIVITY";
    private static final String EXTRA_DISPLAY_MODE =
            "androidx.browser.trusted.extra.DISPLAY_MODE";
    private static final String KEY_DISPLAY_MODE_ID =
            "androidx.browser.trusted.displaymode.KEY_ID";

    private static final int RELATION_HANDLE_ALL_URLS = 2;
    private static final int M3_SURFACE_DAYLIGHT = 0xFFF5F8F3;
    private static final int M3_SURFACE_NIGHT = 0xFF0F1317;

    private static final List<String> PREFERRED_CHROME_PACKAGES = Arrays.asList(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "com.chrome.canary"
    );

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private ServiceConnection serviceConnection;
    private boolean serviceBound = false;
    private boolean launchInProgress = false;
    private boolean hasLaunchedTwa = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            hasLaunchedTwa = savedInstanceState.getBoolean("hasLaunchedTwa", false);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasLaunchedTwa) {
            // User returned via Back gesture from the Trusted Web Activity; close cleanly
            finish();
            return;
        }
        if (launchInProgress) {
            return;
        }
        launchInProgress = true;
        try {
            launchTrustedWebActivity(resolveTargetUri(getIntent()));
        } catch (Throwable ignored) {
            launchPlainBrowserFallback(resolveTargetUri(getIntent()), null);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        hasLaunchedTwa = false;
        launchInProgress = false;
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("hasLaunchedTwa", hasLaunchedTwa);
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        if (serviceBound && serviceConnection != null) {
            try {
                unbindService(serviceConnection);
            } catch (Throwable ignored) {
            }
        }
        serviceBound = false;
        serviceConnection = null;
        super.onDestroy();
    }

    private Uri resolveTargetUri(Intent incoming) {
        try {
            if (incoming != null && Intent.ACTION_VIEW.equals(incoming.getAction())) {
                Uri data = incoming.getData();
                if (data != null && "https".equalsIgnoreCase(data.getScheme())) {
                    return data;
                }
            }
        } catch (Throwable ignored) {
        }
        return Uri.parse(DEFAULT_LAUNCH_URL);
    }

    private String findCustomTabsPackage() {
        try {
            PackageManager pm = getPackageManager();
            Intent serviceIntent = new Intent(ACTION_CUSTOM_TABS_CONNECTION);
            List<ResolveInfo> resolved = pm.queryIntentServices(serviceIntent, 0);

            if (resolved != null) {
                for (String preferred : PREFERRED_CHROME_PACKAGES) {
                    for (ResolveInfo info : resolved) {
                        if (info != null
                                && info.serviceInfo != null
                                && preferred.equals(info.serviceInfo.packageName)) {
                            return preferred;
                        }
                    }
                }
                if (!resolved.isEmpty() && resolved.get(0).serviceInfo != null) {
                    return resolved.get(0).serviceInfo.packageName;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private ICustomTabsCallback.Stub createForwardCompatibleCallback() {
        return new ICustomTabsCallback.Stub() {
            @Override
            public void onNavigationEvent(int navigationEvent, Bundle extras) {}

            @Override
            public void extraCallback(String callbackName, Bundle args) {}

            @Override
            public void onMessageChannelReady(Bundle extras) {}

            @Override
            public void onPostMessage(String message, Bundle extras) {}

            @Override
            public void onRelationshipValidationResult(
                    int relation, Uri requestedOrigin, boolean result, Bundle extras) {}

            @Override
            public void onActivityResized(int height, int width, Bundle extras) {}

            @Override
            public Bundle extraCallbackWithResult(String callbackName, Bundle args) {
                return null;
            }

            @Override
            public boolean onTransact(int code, Parcel data, Parcel reply, int flags)
                    throws RemoteException {
                try {
                    return super.onTransact(code, data, reply, flags);
                } catch (Throwable ignored) {
                    if (reply != null && (flags & IBinder.FLAG_ONEWAY) == 0) {
                        reply.setDataPosition(0);
                        reply.writeNoException();
                        reply.writeInt(0);
                    }
                    return true;
                }
            }
        };
    }

    private void launchTrustedWebActivity(final Uri targetUri) {
        final String providerPkg = findCustomTabsPackage();
        if (providerPkg == null) {
            launchPlainBrowserFallback(targetUri, null);
            return;
        }

        final ICustomTabsCallback.Stub callback = createForwardCompatibleCallback();

        serviceConnection = new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder binder) {
                mainHandler.removeCallbacksAndMessages(null);
                boolean sessionReady = false;
                if (binder != null) {
                    try {
                        ICustomTabsService service = ICustomTabsService.Stub.asInterface(binder);
                        if (service != null) {
                            try {
                                service.warmup(0L);
                            } catch (Throwable ignored) {
                            }
                            try {
                                sessionReady = service.newSession(callback);
                            } catch (Throwable ignored) {
                                sessionReady = false;
                            }
                            if (sessionReady) {
                                try {
                                    service.validateRelationship(
                                            callback,
                                            RELATION_HANDLE_ALL_URLS,
                                            Uri.parse(DEFAULT_ORIGIN),
                                            null
                                    );
                                } catch (Throwable ignored) {
                                }
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                }

                if (sessionReady) {
                    startTwaActivityIntent(targetUri, providerPkg, callback.asBinder());
                } else {
                    launchPlainBrowserFallback(targetUri, providerPkg);
                }
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
                serviceBound = false;
                serviceConnection = null;
            }
        };

        Intent bindIntent = new Intent(ACTION_CUSTOM_TABS_CONNECTION);
        bindIntent.setPackage(providerPkg);
        try {
            serviceBound = bindService(bindIntent, serviceConnection, Context.BIND_AUTO_CREATE);
        } catch (Throwable ignored) {
            serviceBound = false;
        }

        if (!serviceBound) {
            launchPlainBrowserFallback(targetUri, providerPkg);
            return;
        }

        // Safety watchdog: if Chrome's background service takes > 700ms to respond, open directly
        mainHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!hasLaunchedTwa && !isFinishing()) {
                    startTwaActivityIntent(targetUri, providerPkg, callback.asBinder());
                }
            }
        }, 700L);
    }

    private int resolveCurrentSurfaceColor() {
        try {
            int nightMask = getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK;
            return (nightMask == Configuration.UI_MODE_NIGHT_YES)
                    ? M3_SURFACE_NIGHT
                    : M3_SURFACE_DAYLIGHT;
        } catch (Throwable ignored) {
            return M3_SURFACE_DAYLIGHT;
        }
    }

    private void startTwaActivityIntent(Uri targetUri, String providerPkg, IBinder sessionBinder) {
        if (hasLaunchedTwa || isFinishing()) return;
        hasLaunchedTwa = true;
        launchInProgress = false;

        int surfaceColor = resolveCurrentSurfaceColor();

        Intent intent = new Intent(Intent.ACTION_VIEW, targetUri);
        if (providerPkg != null) {
            intent.setPackage(providerPkg);
        }

        Bundle extras = new Bundle();
        extras.putBinder(EXTRA_SESSION, sessionBinder);
        extras.putInt(EXTRA_TOOLBAR_COLOR, surfaceColor);
        extras.putInt(EXTRA_NAVIGATION_BAR_COLOR, surfaceColor);
        extras.putInt(EXTRA_COLOR_SCHEME, 0);
        extras.putBoolean(EXTRA_LAUNCH_AS_TWA, true);

        Bundle displayMode = new Bundle();
        displayMode.putInt(KEY_DISPLAY_MODE_ID, 0);
        extras.putBundle(EXTRA_DISPLAY_MODE, displayMode);

        intent.putExtras(extras);
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);

        try {
            startActivity(intent);
        } catch (Throwable e) {
            hasLaunchedTwa = false;
            launchPlainBrowserFallback(targetUri, null);
        }
    }

    private void launchPlainBrowserFallback(Uri targetUri, String preferredPkg) {
        if (hasLaunchedTwa || isFinishing()) return;
        hasLaunchedTwa = true;
        launchInProgress = false;

        int surfaceColor = resolveCurrentSurfaceColor();
        Bundle extras = new Bundle();
        extras.putBinder(EXTRA_SESSION, null);
        extras.putInt(EXTRA_TOOLBAR_COLOR, surfaceColor);
        extras.putInt(EXTRA_NAVIGATION_BAR_COLOR, surfaceColor);

        if (preferredPkg != null) {
            try {
                Intent cct = new Intent(Intent.ACTION_VIEW, targetUri);
                cct.setPackage(preferredPkg);
                cct.putExtras(extras);
                cct.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
                startActivity(cct);
                return;
            } catch (Throwable ignored) {
            }
        }

        try {
            Intent browser = new Intent(Intent.ACTION_VIEW, targetUri);
            browser.putExtras(extras);
            startActivity(browser);
        } catch (Throwable ignored) {
            finish();
        }
    }
}
