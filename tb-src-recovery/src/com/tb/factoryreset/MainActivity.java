package com.tb.factoryreset;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.NotificationManager;
import android.app.admin.DevicePolicyManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import io.github.muntashirakon.adb.PairingConnectionCtx;
import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
public class MainActivity extends Activity {
    private static final int REQ_ACTIVATE = 4711;
    private static final int REQ_NEARBY = 8;
    static final int REQ_REC = 7732;
    static final int REQ_WIFI = 7731;
    static final int TAB_APPS = 0;
    static final int TAB_CATALOG = 3;
    static final int TAB_CONNECT = 8;
    static final int TAB_GAMING = 1;
    static final int TAB_HOME = 4;
    static final int TAB_HOWTO = 6;
    static final int TAB_KEYS = 10;
    static final int TAB_LOG = 9;
    static final int TAB_MDM = 5;
    static final int TAB_PLUGINS = 7;
    static final int TAB_SETTINGS = 2;
    int ACC;
    int BG;
    int CARD;
    int CARD2;
    int LINE;
    int ONACC;
    int SUB;
    int TXT;
    int WARN;
    Runnable activateAction;
    ArrayAdapter<String> adapter;
    ComponentName admin;
    Runnable afterNearbyGrant;
    Button appsFzBtn;
    boolean awaitingAccounts;
    LinearLayout catalogHost;
    Runnable chargeAlertRefresh;
    Runnable connectionDiscovery;
    Runnable connectionRefresh;
    LinearLayout cpuTilesNow;
    DevicePolicyManager dpm;
    TextView emptyMsg;
    TextView gpuTvNow;
    TextView lastActionTv;
    TextView mdmAllOut;
    EditText mdmLink;
    Runnable myGamesRefreshNow;
    boolean nearbyAsked;
    boolean night;
    ScrollView pageSv;
    PackageManager pm;
    ProgressBar progress;
    LinearLayout root;
    SetupState.Listener setupListener;
    String shownSig;
    ScrollView tabSv;
    ViewGroup target;
    Runnable wifiNext;
    TextView wifiOut;
    static volatile String LAST_SECTION = "start";
    static volatile String LAST_RESULT = BuildConfig.FLAVOR;
    static final String[] TAB_NAMES = {"App Manager", "Gaming", "Settings", "Catalog", "Home", "MDM", "How to", "Plugins", "Connection", "LOG", "Keys"};
    List<ApplicationInfo> apps = new ArrayList();
    List<ApplicationInfo> shown = new ArrayList();
    String filter = BuildConfig.FLAVOR;
    boolean onHome = true;
    boolean screenLeftLowered = false;
    float textScale = 1.0f;
    boolean boostScreen = false;
    int currentTab = 0;
    boolean fg = false;
    final AtomicBoolean cleanBusy = new AtomicBoolean(false);
    final AtomicBoolean helperBusy = new AtomicBoolean(false);
    int cpuGen = 0;
    int cpuTopCount = 0;
    private final ArrayDeque<Intent> actScreens = new ArrayDeque<>();
    private boolean actRunning = false;
    private String actDid = BuildConfig.FLAVOR;
    long lastRearm = 0;
    int tabSvTab = -1;
    String lastPageTitle = null;
    boolean faithShowing = false;
    String dMode = null;
    String dTheme = null;
    Float dScale = null;
    boolean wifiTofu = false;
    boolean wifiAsking = false;
    final HashMap<String, Drawable> icons = new HashMap<>();
    final HashMap<String, String> labels = new HashMap<>();
    final HashSet<String> frozen = new HashSet<>();
    final ExecutorService pool = Executors.newFixedThreadPool(3);
    final Handler ui = new Handler(Looper.getMainLooper());
    boolean frozenOnly = false;

    interface AppPick {
        void picked(ApplicationInfo applicationInfo);
    }

    interface AppPickList {
        void picked(List<ApplicationInfo> list);
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        CrashLog.install(getApplicationContext());
        try {
            Activator.log(Persistence.noteLaunch(this));
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:47", thc);
        }
        initColors();
        try {
            DisplayGuardService.clearStale(this);
        } catch (Throwable th2) {
            Trace.swallow("MainActivity:50", th2);
        }
        try {
            getWindow().setBackgroundDrawable(new ColorDrawable(this.BG));
        } catch (Throwable th3c) {
            Trace.swallow("MainActivity:51", th3c);
        }
        this.dpm = (DevicePolicyManager) getSystemService("device_policy");
        this.admin = new ComponentName(this, (Class<?>) AdminReceiver.class);
        this.pm = getPackageManager();
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0, new OnBackInvokedCallback() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda160
                @Override // android.window.OnBackInvokedCallback
                public final void onBackInvoked() {
                    MainActivity.this.lambda$onCreate$0();
                }
            });
        }
        if (DisplayTweaks.guardPending(this)) {
            DisplayGuardService.start(this);
        }
        this.screenLeftLowered = (!DisplayTweaks.modified(this) || FpsOverlayService.RUNNING || DisplayGuardService.RUNNING) ? false : true;
        showHome();
        if (bundle == null) {
            WelcomeActivity.maybeShow(this);
        }
        try {
            askFaith(false);
        } catch (Throwable th4) {
            Trace.swallow("MainActivity:64", th4);
        }
        try {
            SetupFlow.APPCTX = getApplicationContext();
            SetupFlow.warmAudio(getApplicationContext());
        } catch (Throwable th5) {
            Trace.swallow("MainActivity:65", th5);
        }
        try {
            if (Persistence.releaseAttempted(this) && !isOwner()) {
                Persistence.markRelease(this, false);
                Activator.log("Device Owner was released last time. If the app closed by itself at that moment, that is the phone restarting it after the release, not a crash.");
            }
        } catch (Throwable th6) {
            Trace.swallow("MainActivity:71", th6);
        }
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda161
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$onCreate$1();
            }
        }, "lift-fs").start();
        try {
            Updater.afterLaunch(this, new SetupFlow.Sink() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda162
                @Override // com.tb.factoryreset.SetupFlow.Sink
                public final void say(String str) {
                    Activator.log("Update: " + str);
                }
            });
        } catch (Throwable th7) {
            Trace.swallow("MainActivity:upd1", th7);
        }
        try {
            if (!SetupState.pending(this)) {
                Updater.auto(this, true);
            }
        } catch (Throwable th8) {
            Trace.swallow("MainActivity:upd2", th8);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1() {
        try {
            Activator.log(Mdm.liftForceStop(this));
        } catch (Throwable thc) {
            Trace.swallow("liftForceStop", thc);
        }
    }

    @Override // android.app.Activity
    protected void onPause() {
        super.onPause();
        detachSetup();
    }

    void resumeSetup() {
        if (SetupState.pending(this) && !SetupState.RUNNING && !SetupFlow.RUNNING && isOwner()) {
            SetupService.launch(this, true);
        }
        if (this.mdmAllOut != null && ((SetupState.RUNNING || SetupFlow.RUNNING || SetupState.pending(this)) && this.setupListener == null)) {
            attachSetup(this.mdmAllOut, true);
        }
        try {
            if (!Kiosk.ENGAGED || !SetupFlow.RUNNING) {
                return;
            }
            startLockTask();
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:117", thc);
        }
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.boostScreen = false;
        try {
            this.ui.removeCallbacksAndMessages(null);
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:123", thc);
        }
        try {
            this.pool.shutdownNow();
        } catch (Throwable th2) {
            Trace.swallow("MainActivity:124", th2);
        }
        try {
            if (this.adapter != null) {
                this.adapter = null;
            }
        } catch (Throwable th3c) {
            Trace.swallow("MainActivity:125", th3c);
        }
        super.onDestroy();
    }

    String stateSig() {
        try {
            String str = "1";
            String str2 = isOwner() ? "1" : "0";
            String str3 = Activator.isPaired(this) ? "1" : "0";
            String str4 = Wireless.isOn(this) ? "1" : "0";
            String str5 = Wireless.canWrite(this) ? "1" : "0";
            if (!Adb.connected()) {
                str = "0";
            }
            return str2 + "|" + str3 + "|" + str4 + "|" + str5 + "|" + str + "|" + themeSig();
        } catch (Throwable thc) {
            return "?";
        }
    }

    String themeSig() {
        try {
            return Theme.mode(this) + Theme.accent(this) + Theme.textScale(this);
        } catch (Throwable thc) {
            return "?";
        }
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        this.fg = true;
        try {
            if (this.cpuTilesNow != null && this.currentTab == 4) {
                refreshCpuTile(this.cpuTilesNow, this.gpuTvNow);
            }
        } catch (Throwable thc) {
            Trace.swallow("resume.cpu", thc);
        }
        try {
            endGameSession();
        } catch (Throwable th2) {
            Activator.log("Screen restore failed: " + String.valueOf(th2));
        }
        try {
            resumeSetup();
        } catch (Throwable th3c) {
            Activator.log("Set-up reattach failed: " + String.valueOf(th3c));
        }
        try {
            if (this.currentTab == 1 && this.myGamesRefreshNow != null) {
                synchronized (this.icons) {
                    this.icons.clear();
                }
                this.myGamesRefreshNow.run();
            }
        } catch (Throwable th4) {
            Trace.swallow("resume.icons", th4);
        }
        try {
            if (!SetupState.pending(this)) {
                Updater.auto(this, false);
            }
        } catch (Throwable th5) {
            Trace.swallow("MainActivity:upd3", th5);
        }
        try {
            askFaith(false);
        } catch (Throwable th6) {
            Trace.swallow("MainActivity:147", th6);
        }
        try {
            if (isOwner() && KeepAliveService.on(this) && !KeepAliveService.RUNNING) {
                startKeepAlive();
            }
        } catch (Throwable th7) {
            Activator.log("Background service did not start: " + th7.getMessage());
        }
        if (this.root != null && this.onHome) {
            String strStateSig = stateSig();
            if (this.shownSig == null || !this.shownSig.equals(strStateSig)) {
                this.shownSig = strStateSig;
                safeTab(this.currentTab);
                return;
            }
            return;
        }
        if (this.currentTab == 8 && this.connectionDiscovery != null) {
            this.ui.postDelayed(this.connectionDiscovery, 500L);
        }
        Runnable runnable = Activator.listener;
        if (runnable != null) {
            try {
                runnable.run();
            } catch (Throwable th8) {
                Activator.log("Refresh failed: " + String.valueOf(th8));
            }
        }
        if (this.awaitingAccounts) {
            this.awaitingAccounts = false;
            Runnable runnable2 = this.activateAction;
            if (runnable2 != null && !isOwner()) {
                Activator.log(BuildConfig.FLAVOR);
                Activator.log("Back from the accounts screen, checking again ...");
                this.ui.postDelayed(runnable2, 800L);
            }
        }
    }

    @Override // android.app.Activity
    protected void onStop() {
        super.onStop();
        this.fg = false;
        try {
            if (DisplayTweaks.guardPending(this)) {
                DisplayGuardService.keep(this);
                Activator.log("Left the app while a display change was waiting for an answer, so it was kept.");
            }
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:180", thc);
        }
    }

    void needActivation() {
        lambda$applyOptNow$6("Activate Device Owner first (see the setup steps at the top)");
    }

    boolean isOwner() {
        return this.dpm.isDeviceOwnerApp(getPackageName());
    }

    void initColors() {
        Throwable th = null;
        try {
            this.night = Theme.night(this);
            Theme.Palette palette = Theme.palette(this, this.night);
            this.BG = palette.bg;
            this.CARD = palette.card;
            this.CARD2 = palette.card2;
            this.TXT = palette.txt;
            this.SUB = palette.sub;
            this.ACC = palette.acc;
            this.ONACC = palette.onacc;
            this.WARN = palette.warn;
            this.LINE = palette.line;
            this.textScale = Theme.textScale(this);
        } catch (Throwable thc) {
            this.night = false;
            this.BG = -723465;
            this.CARD = -1;
            this.CARD2 = -1183757;
            this.TXT = -15460838;
            this.SUB = -10656656;
            this.ACC = -13669377;
            this.ONACC = -1;
            this.WARN = -5036514;
            this.LINE = -2235929;
            this.textScale = 1.0f;
            try {
                CrashLog.write(this, Thread.currentThread(), th);
            } catch (Throwable th2) {
                Trace.swallow("MainActivity:207", th2);
            }
        }
    }

    void applyBars() {
        try {
            getWindow().setStatusBarColor(this.BG);
            getWindow().setNavigationBarColor(this.BG);
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:211", thc);
        }
        getWindow().setBackgroundDrawable(new ColorDrawable(this.BG));
        getWindow().getDecorView().post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda19
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$applyBars$3();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$applyBars$3() {
        try {
            WindowInsetsController insetsController = getWindow().getInsetsController();
            if (insetsController != null) {
                insetsController.setSystemBarsAppearance(this.night ? 0 : 24, 24);
            }
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:220", thc);
        }
    }

    void fit(View view) {
        final int paddingLeft = view.getPaddingLeft();
        final int paddingTop = view.getPaddingTop();
        final int paddingRight = view.getPaddingRight();
        final int paddingBottom = view.getPaddingBottom();
        if (view instanceof ViewGroup) {
            ((ViewGroup) view).setClipToPadding(false);
        }
        view.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda336
            @Override // android.view.View.OnApplyWindowInsetsListener
            public final WindowInsets onApplyWindowInsets(View view2, WindowInsets windowInsets) {
                return MainActivity.lambda$fit$4(paddingLeft, paddingTop, paddingRight, paddingBottom, view2, windowInsets);
            }
        });
        view.requestApplyInsets();
    }

    static /* synthetic */ WindowInsets lambda$fit$4(int i, int i2, int i3, int i4, View view, WindowInsets windowInsets) {
        Insets insets = windowInsets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        view.setPadding(i + insets.left, i2 + insets.top, i3 + insets.right, i4 + insets.bottom);
        return windowInsets;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* JADX INFO: renamed from: goBack, reason: merged with bridge method [inline-methods] */
    public void lambda$onCreate$0() {
        try {
            if (!this.onHome) {
                safeTab(this.currentTab);
            } else if (this.currentTab != 4) {
                safeTab(4);
            } else {
                finish();
            }
        } catch (Throwable thc) {
            Trace.swallow("goBack", thc);
            finish();
        }
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        lambda$onCreate$0();
    }

    int dp(int i) {
        return (int) (i * getResources().getDisplayMetrics().density);
    }

    GradientDrawable round(int i, int i2) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(i2));
        return gradientDrawable;
    }

    LinearLayout.LayoutParams lp(int i) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(i);
        return layoutParams;
    }

    Drawable pressable(int i, int i2, int i3) {
        return new RippleDrawable(ColorStateList.valueOf(i3), round(i, i2), null);
    }

    Button btn(String str, View.OnClickListener onClickListener) {
        Button button = new Button(this);
        button.setText(str);
        button.setAllCaps(false);
        button.setTextColor(this.ONACC);
        button.setTextSize(16.0f);
        button.setBackground(pressable(this.ACC, 24, this.night ? 1090519039 : 855638016));
        button.setOnClickListener(onClickListener);
        button.setMinHeight(dp(52));
        button.setOnTouchListener(new View.OnTouchListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda123
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return MainActivity.lambda$btn$5(view, motionEvent);
            }
        });
        return button;
    }

    static /* synthetic */ boolean lambda$btn$5(View view, MotionEvent motionEvent) {
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked != 0) {
            if (actionMasked == 1 || actionMasked == 3) {
                view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(150L).start();
                return false;
            }
            return false;
        }
        view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90L).start();
        return false;
    }

    Button sbtn(String str, View.OnClickListener onClickListener) {
        Button buttonBtn = btn(str, onClickListener);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(0);
        gradientDrawable.setCornerRadius(dp(24));
        gradientDrawable.setStroke(dp(1), this.LINE);
        buttonBtn.setBackground(new RippleDrawable(ColorStateList.valueOf(this.night ? 654311423 : 436207616), gradientDrawable, null));
        buttonBtn.setTextColor(this.ACC);
        return buttonBtn;
    }

    ProgressBar busyBar() {
        ProgressBar progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setIndeterminate(true);
        progressBar.setIndeterminateTintList(ColorStateList.valueOf(this.ACC));
        progressBar.setVisibility(8);
        return progressBar;
    }

    TextView text(String str, int i, boolean z) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextSize(i * this.textScale);
        textView.setTextColor(z ? this.TXT : this.SUB);
        textView.setLineSpacing(0.0f, 1.15f);
        if (z) {
            textView.setTypeface(null, 1);
        }
        return textView;
    }

    LinearLayout card(String str, String str2) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(round(this.CARD, 20));
        linearLayout.setPadding(dp(20), dp(16), dp(20), dp(16));
        linearLayout.addView(text(str, 16, true));
        if (str2 != null) {
            TextView textViewText = text(str2, 13, false);
            textViewText.setPadding(0, dp(6), 0, dp(2));
            linearLayout.addView(textViewText);
        }
        this.root.addView(linearLayout, lp(12));
        return linearLayout;
    }

    void section(String str) {
        TextView textViewText = text(str, 11, true);
        textViewText.setTextColor(this.SUB);
        textViewText.setLetterSpacing(0.14f);
        textViewText.setAllCaps(true);
        textViewText.setPadding(dp(4), dp(20), dp(4), 0);
        this.root.addView(textViewText);
    }

    String versionName() {
        try {
            return this.pm.getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable thc) {
            return BuildConfig.FLAVOR;
        }
    }

    void styleSwitch(Switch r8) {
        try {
            int[][] iArr = {new int[]{android.R.attr.state_checked}, new int[0]};
            r8.setThumbTintList(new ColorStateList(iArr, new int[]{this.ACC, this.SUB}));
            r8.setTrackTintList(new ColorStateList(iArr, new int[]{(this.ACC & 16777215) | 1711276032, this.LINE}));
            StateListDrawable stateListDrawable = new StateListDrawable();
            GradientDrawable gradientDrawableRound = round((this.ACC & 16777215) | 637534208, 12);
            gradientDrawableRound.setStroke(dp(1), this.ACC);
            stateListDrawable.addState(new int[]{android.R.attr.state_checked}, gradientDrawableRound);
            stateListDrawable.addState(new int[0], round(0, 12));
            r8.setBackground(stateListDrawable);
            r8.setPadding(dp(10), dp(10), dp(10), dp(10));
        } catch (Throwable thc) {
            Trace.swallow("styleSwitch", thc);
        }
    }

    void styleSel(Button button, boolean z) {
        if (z) {
            button.setBackground(pressable(this.ACC, 24, this.night ? 1090519039 : 855638016));
            button.setTextColor(this.ONACC);
            return;
        }
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(0);
        gradientDrawable.setCornerRadius(dp(24));
        gradientDrawable.setStroke(dp(1), this.LINE);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(this.night ? 654311423 : 436207616), gradientDrawable, null));
        button.setTextColor(this.ACC);
    }

    void applyOptNow(final String str, final boolean z) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda175
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$applyOptNow$7(str, z);
            }
        }, "opt-apply").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:4:0x000b  */
    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    public /* synthetic */ void lambda$applyOptNow$7(String str, boolean z) {
        String strWifiLock;
        byte b = 0;
        try {
            String strGame = GameBoost.game(this);
            switch (str.hashCode()) {
                case 99610:
                    b = !str.equals("dnd") ? (byte) -1 : (byte) 1;
                    break;
                case 2998801:
                    if (str.equals("anim")) {
                        b = 2;
                    }
                    break;
                case 3437289:
                    if (str.equals("perf")) {
                        b = 3;
                    }
                    break;
                case 3649301:
                    if (str.equals("wifi")) {
                        b = 0;
                    }
                    break;
                case 1318812136:
                    if (str.equals("downscale")) {
                        b = 4;
                    }
                    break;
                default:
                    break;
            }
            strWifiLock = "saved; choose a game first, it is applied to the chosen game";
            switch (b) {
                case 0:
                    strWifiLock = GameBoost.wifiLock(this, z);
                    break;
                case 1:
                    strWifiLock = GameBoost.dndAllowed(this) ? GameBoost.dnd(this, z) : "Do Not Disturb is not allowed yet (ACTIVATE ALL on Home asks for it)";
                    break;
                case 2:
                    strWifiLock = GameBoost.anim(this, z);
                    break;
                case 3:
                    if (!strGame.isEmpty()) {
                        strWifiLock = runCmd(GameBoost.gameMode(strGame, z));
                    }
                    break;
                case 4:
                    if (!strGame.isEmpty()) {
                        strWifiLock = runCmd(GameBoost.downscale(strGame, z));
                    }
                    break;
                default:
                    strWifiLock = "saved; it runs when a game opens";
                    break;
            }
        } catch (Throwable thc) {
            strWifiLock = "failed: " + thc.getClass().getSimpleName();
        }
        final String str2 = str + " " + (z ? "on" : "off") + ": " + strWifiLock;
        Activator.log("Gaming option applied now: " + str2);
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda158
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$applyOptNow$6(str2);
            }
        });
    }

    Switch gswitch(String str, final String str2) {
        Switch r0 = new Switch(this);
        r0.setText(str);
        r0.setTextColor(this.TXT);
        r0.setTextSize(14.0f);
        r0.setChecked(GameBoost.opt(this, str2));
        styleSwitch(r0);
        r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda148
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.lambda$gswitch$8(str2, compoundButton, z);
            }
        });
        return r0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$gswitch$8(String str, CompoundButton compoundButton, boolean z) {
        GameBoost.setOpt(this, str, z);
        if (compoundButton.isPressed()) {
            applyOptNow(str, z);
        }
    }

    Switch sw(String str) {
        Switch r0 = new Switch(this);
        r0.setText(str);
        r0.setTextColor(this.TXT);
        r0.setTextSize(15.0f);
        r0.setPadding(0, dp(10), 0, dp(10));
        if (!isOwner()) {
            r0.setAlpha(0.45f);
            r0.setOnTouchListener(new View.OnTouchListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda18
                @Override // android.view.View.OnTouchListener
                public final boolean onTouch(View view, MotionEvent motionEvent) {
                    return MainActivity.this.lambda$sw$9(view, motionEvent);
                }
            });
        }
        return r0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$sw$9(View view, MotionEvent motionEvent) {
        if (motionEvent.getAction() == 1) {
            needActivation();
        }
        return true;
    }

    AlertDialog.Builder dlg() {
        return new AlertDialog.Builder(this, this.night ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* JADX INFO: renamed from: toast, reason: merged with bridge method [inline-methods] */
    public void lambda$applyOptNow$6(String str) {
        Toast.makeText(this, str, 0).show();
    }

    LinearLayout panel() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(round(this.CARD, 22));
        linearLayout.setPadding(dp(22), dp(18), dp(22), dp(18));
        return linearLayout;
    }

    View ringBadge(final int i, int i2) {
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.addView(new View(this) { // from class: com.tb.factoryreset.MainActivity.1
            @Override // android.view.View
            protected void onDraw(Canvas canvas) {
                Paint paint = new Paint(1);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(MainActivity.this.dp(7));
                float fMin = (Math.min(getWidth(), getHeight()) / 2.0f) - MainActivity.this.dp(6);
                paint.setColor(MainActivity.this.night ? 587202559 : 335544320);
                canvas.drawCircle(getWidth() / 2.0f, getHeight() / 2.0f, fMin, paint);
                paint.setColor(MainActivity.this.ACC);
                paint.setStrokeCap(Paint.Cap.ROUND);
                canvas.drawArc(new RectF((getWidth() / 2.0f) - fMin, (getHeight() / 2.0f) - fMin, (getWidth() / 2.0f) + fMin, (getHeight() / 2.0f) + fMin), -90.0f, (i * 360.0f) / Math.max(1, i2), false, paint);
            }
        }, new FrameLayout.LayoutParams(-1, -1));
        TextView textViewText = text(i + "/" + i2, 13, true);
        textViewText.setTextColor(this.TXT);
        textViewText.setGravity(17);
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2);
        layoutParams.gravity = 17;
        frameLayout.addView(textViewText, layoutParams);
        return frameLayout;
    }

    View stepRow(String str, boolean z) {
        int i;
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        TextView textViewText = text(z ? "✓" : "○", 11, true);
        textViewText.setTextColor(z ? this.ACC : this.SUB);
        textViewText.setGravity(17);
        if (z) {
            i = (this.ACC & 16777215) | 570425344;
        } else {
            i = this.night ? 352321535 : 218103808;
        }
        textViewText.setBackground(round(i, 8));
        linearLayout.addView(textViewText, new LinearLayout.LayoutParams(dp(22), dp(22)));
        TextView textViewText2 = text(str, 13, false);
        textViewText2.setTextColor(z ? this.TXT : this.SUB);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.leftMargin = dp(10);
        linearLayout.addView(textViewText2, layoutParams);
        return linearLayout;
    }

    void refreshCpuTile(LinearLayout linearLayout, TextView textView) {
        this.cpuTilesNow = linearLayout;
        this.gpuTvNow = textView;
        int i = this.cpuGen + 1;
        this.cpuGen = i;
        lambda$cpuTileStep$12(linearLayout, textView, i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: cpuTileStep, reason: merged with bridge method [inline-methods] */
    public void lambda$cpuTileStep$12(final LinearLayout linearLayout, final TextView textView, final int i) {
        if (i != this.cpuGen || !this.fg || this.currentTab != 4 || !linearLayout.isAttachedToWindow()) {
            return;
        }
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda144
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$cpuTileStep$11(i, linearLayout, textView);
            }
        }, "cpu-tile").start();
        this.ui.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda145
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$cpuTileStep$12(linearLayout, textView, i);
            }
        }, 5000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$cpuTileStep$11(final int i, final LinearLayout linearLayout, final TextView textView) {
        final double dQuick = Cpu.quick(Adb.get(this));
        final double dOwnShare = Cpu.ownShare();
        final double d = Gpu.read(Adb.get(this));
        if (dQuick >= 70.0d) {
            int i2 = this.cpuTopCount;
            this.cpuTopCount = i2 + 1;
            if (i2 % 6 == 0) {
                String str = Cpu.topRead(Adb.get(this));
                if (!str.isEmpty()) {
                    Activator.log("CPU top while the phone is at " + Math.round(dQuick) + "%: " + str + " (per core, 100% = one core)");
                }
            }
        }
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda21
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$cpuTileStep$10(i, dQuick, dOwnShare, linearLayout, textView, d);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$cpuTileStep$10(int i, double d, double d2, LinearLayout linearLayout, TextView textView, double d3) {
        try {
            if (i == this.cpuGen && this.currentTab == 4) {
                String str = d >= 0.0d ? String.format(Locale.US, "%.0f%%", Double.valueOf(d)) : "-- %";
                String str2 = BuildConfig.FLAVOR;
                if (d >= 0.0d) {
                    if (d2 >= 0.0d) {
                        str2 = String.format(Locale.US, " · app %.1f%%", Double.valueOf(d2));
                    }
                    str2 = "whole phone" + str2;
                }
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -1, 1.0f);
                linearLayout.removeViewAt(0);
                linearLayout.addView(tile("Processor", str, d >= 0.0d ? (int) Math.round(d) : 0, str2), 0, layoutParams);
                if (textView != null) {
                    textView.setText(d3 >= 0.0d ? String.format(Locale.US, "GPU usage: %.0f%%", Double.valueOf(d3)) : "GPU usage not readable on this device");
                }
            }
        } catch (Throwable thc) {
            Trace.swallow("cpuTile.ui", thc);
        }
    }

    void showHowTo() {
        tabPage("HOW TO", 6);
        LinearLayout linearLayoutCard = card("Quick guide", "The instructions are collected here. Keep the other screens for actions and live status.");
        String[][] strArr = {new String[]{"Place a spot", "Gaming > Place spots on the screen, then drag the spot where you want it and pull its corner to size it."}, new String[]{"Bind a key", "Tap the spot, press Bind a key, then press the key or mouse button you want. It is saved for this game."}, new String[]{"Set the recoil", "Place a Recoil circle, open it and set how far, how strong and how often it pulls. It pulls straight down inside itself unless you change the direction."}, new String[]{"Aim hold", "In the in-game drawer: Aim hold from the FIRE button is the default. Tap Fire button, drag the red FIRE ring over your fire button in the game, tap SAVE. Tap Pull spot to place the circle where the pull should happen (on the look area, away from the fire button). While your thumb is on the fire button the aim is pulled down and it stops when you lift. Use the minus and plus to change the strength in steps; it applies at once. The right strength depends on the game's own sensitivity: change that and tune again. The circle and key modes stay as options in the Aim hold button."}, new String[]{"Centre dot", "In the drawer, tap Centre dot to show or hide a small dot at the exact centre of the screen. It is remembered per game."}, new String[]{"Drawer", "Only what you use mid-match is on the panel. More holds the cleaning actions, controls, snap points, macros, sensitivity profiles, mouse and the running apps. One-handed layout moves every control to the bottom-right reach area; pressing it again gives the same result."}, new String[]{"Start the bridge", "Gaming > REPAIR THE BRIDGE and wait for it to say connected. Without the bridge no key reaches the game."}, new String[]{"Share a keymap", "Gaming > Share these controls as a code, send the code, and on the other phone press Import the code into this game."}};
        for (int i = 0; i < 8; i++) {
            String[] strArr2 = strArr[i];
            TextView textViewText = text(strArr2[0], 15, true);
            textViewText.setTextColor(this.TXT);
            linearLayoutCard.addView(textViewText, lp(14));
            linearLayoutCard.addView(text(strArr2[1], 12, false), lp(4));
        }
        LinearLayout linearLayoutCard2 = card("Wireless debugging", "Open Developer options and turn on Wireless debugging. Developer options must stay on.");
        linearLayoutCard2.addView(text("If Developer options is hidden, open About phone and tap Build number seven times.", 12, false), lp(6));
        linearLayoutCard2.addView(text("On the Connection screen, tap PAIR. Open the pairing popup, copy the 6-digit code into the notification prompt, and wait for confirmation.", 12, false), lp(6));
        linearLayoutCard2.addView(text("After pairing, the app finds the connect port and reconnects automatically while Wireless debugging is on.", 12, false), lp(6));
        LinearLayout linearLayoutCard3 = card("In the drawer", "What each drawer section does, in full. The drawer keeps only the short lines, so the whole explanation lives here.");
        for (String[] strArr3 : DrawerHelp.ROWS) {
            TextView textViewText2 = text(strArr3[0], 14, true);
            textViewText2.setTextColor(this.TXT);
            linearLayoutCard3.addView(textViewText2, lp(12));
            linearLayoutCard3.addView(text(strArr3[1], 12, false), lp(4));
        }
        failureCard();
        card("Troubleshooting", "Use these fixes only when the live status shows a problem.").addView(text(troubleLines(), 12, false), lp(6));
        buildProblemsCard(this.root);
        buildInfoCard(this.root);
    }

    void failureCard() {
        LinearLayout linearLayoutCard = card("What a failure means", "Each line: the state you see, and the one thing to do about it.");
        for (String str : troubleLines().split("\n")) {
            if (!str.trim().isEmpty()) {
                LinearLayout linearLayout = new LinearLayout(this);
                linearLayout.setOrientation(0);
                linearLayout.setGravity(16);
                linearLayout.addView(text(str, 12, false), new LinearLayout.LayoutParams(0, -2, 1.0f));
                linearLayout.addView(copyChip(str), new LinearLayout.LayoutParams(dp(34), dp(34)));
                linearLayoutCard.addView(linearLayout, lp(6));
            }
        }
    }

    void showLog() {
        tabPage("LOG", 9);
        LinearLayout linearLayoutCard = card("LOG", "Everything the app does is written here and nowhere else: time, level (I info, W warning, E error), source and the line. Newest first. It is kept in memory only and holds the last 2000 entries.");
        final TextView textViewText = text(BuildConfig.FLAVOR, 11, false);
        textViewText.setTypeface(Typeface.MONOSPACE);
        textViewText.setTextIsSelectable(true);
        final TextView textViewText2 = text(BuildConfig.FLAVOR, 12, false);
        final Runnable runnable = new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda47
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$showLog$13(textViewText, textViewText2);
            }
        };
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams2.leftMargin = dp(8);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams3.leftMargin = dp(8);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams4.leftMargin = dp(8);
        final Button buttonSbtn = sbtn("Copy", null);
        buttonSbtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda48
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showLog$14(buttonSbtn, view);
            }
        });
        linearLayout.addView(buttonSbtn, layoutParams);
        linearLayout.addView(sbtn("Share", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda49
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showLog$15(view);
            }
        }), layoutParams2);
        linearLayout.addView(sbtn("Refresh", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda50
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                runnable.run();
            }
        }), layoutParams3);
        linearLayout.addView(sbtn("Clear", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda51
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showLog$18(runnable, view);
            }
        }), layoutParams4);
        linearLayoutCard.addView(linearLayout, lp(8));
        linearLayoutCard.addView(textViewText2, lp(6));
        linearLayoutCard.addView(textViewText, lp(6));
        runnable.run();
        Activator.listener = runnable;
    }

    static /* synthetic */ void lambda$showLog$13(TextView textView, TextView textView2) {
        String strNewestFirst = Log.newestFirst(300);
        if (strNewestFirst.isEmpty()) {
            strNewestFirst = "Nothing logged yet.";
        }
        textView.setText(strNewestFirst);
        textView2.setText(Log.size() + " entries (the newest 300 are shown; Copy and Share carry all of them)");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showLog$14(Button button, View view) {
        copyLog(button);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showLog$15(View view) {
        shareLog();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showLog$18(final Runnable runnable, View view) {
        dlg().setTitle("Clear the log?").setMessage("This empties the one log. It cannot be brought back.").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Clear", new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda88
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.lambda$showLog$17(runnable, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showLog$17(Runnable runnable, DialogInterface dialogInterface, int i) {
        Log.clear();
        runnable.run();
        lambda$applyOptNow$6("Log cleared");
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r10v4, types: [android.widget.LinearLayout] */
    /* JADX WARN: Type inference failed for: r12v12 */
    /* JADX WARN: Type inference failed for: r12v13 */
    /* JADX WARN: Type inference failed for: r12v14 */
    /* JADX WARN: Type inference failed for: r12v2 */
    /* JADX WARN: Type inference failed for: r12v3 */
    /* JADX WARN: Type inference failed for: r16v0, types: [android.content.Context, com.tb.factoryreset.MainActivity] */
    /* JADX WARN: Type inference failed for: r8v0 */
    /* JADX WARN: Type inference failed for: r8v1, types: [boolean] */
    /* JADX WARN: Type inference failed for: r8v4 */
    void showKeys() {
        String string;
        int r8;
        tabPage("KEYS", 10);
        final String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            card("Keyboard and mouse map", "No game is chosen yet. Choose the game in Gaming first; its controls and their keys are listed here.");
            return;
        }
        try {
            string = this.pm.getApplicationLabel(this.pm.getApplicationInfo(strGame, 0)).toString();
        } catch (Throwable thc) {
            Trace.swallow("keys.label", thc);
            string = strGame;
        }
        LinearLayout linearLayoutCard = card("Keyboard and mouse map", string + ". Each line is one control on the game screen and what is bound to it. Controls are placed in Gaming; keys and mouse buttons are set here.");
        List<Controls.C> listLoad = Controls.load(this, strGame);
        if (listLoad.isEmpty()) {
            linearLayoutCard.addView(text("No controls yet. Place one in Gaming > Controls first.", 12, false), lp(8));
            return;
        }
        HashMap map = new HashMap();
        Iterator<Controls.C> it = listLoad.iterator();
        while (true) {
            r8 = 1;
            if (!it.hasNext()) {
                break;
            }
            Controls.C next = it.next();
            for (int i = 0; i < next.keyCount(); i++) {
                if (next.keys[i] != 0) {
                    Integer num = (Integer) map.get(Integer.valueOf(next.keys[i]));
                    map.put(Integer.valueOf(next.keys[i]), Integer.valueOf(num == null ? 1 : num.intValue() + 1));
                }
            }
        }
        int i2 = 0;
        while (i2 < listLoad.size()) {
            final Controls.C c = listLoad.get(i2);
            int i3 = i2 + 1;
            LinearLayout Card = card(i3 + ". " + Controls.NAMES[c.type], Controls.WHAT[c.type]);
            int i4 = 0;
            int r12 = 0;
            while (i4 < c.keyCount()) {
                Integer num2 = (Integer) map.get(Integer.valueOf(c.keys[i4]));
                if (c.keys[i4] != 0 && num2 != null && num2.intValue() > r8) {
                    r12 = r8;
                }
                i4++;
                r12 = r12;
            }
            TextView textViewText = text("Bound to: " + Controls.keysText(c) + (r12 != 0 ? "   (a key here is used by more than one control)" : BuildConfig.FLAVOR), 14, r8 != 0);
            textViewText.setTextColor(r12 != 0 ? this.WARN : this.ACC);
            Card.addView(textViewText, lp(8));
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(0);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams2.leftMargin = dp(8);
            LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams3.leftMargin = dp(8);
            final int i2F = i2;
            linearLayout.addView(sbtn("Bind", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda342
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$showKeys$19(strGame, i2F, view);
                }
            }), layoutParams);
            final int i2FF = i2;
            linearLayout.addView(sbtn("Clear", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda343
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$showKeys$20(strGame, i2FF, view);
                }
            }), layoutParams2);
            linearLayout.addView(sbtn("Delete", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda344
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$showKeys$22(c, strGame, i2F, view);
                }
            }), layoutParams3);
            Card.addView(linearLayout, lp(6));
            i2 = i3;
            r8 = 1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showKeys$19(String str, int i, View view) {
        captureKey(str, i, 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showKeys$20(String str, int i, View view) {
        List<Controls.C> listLoad = Controls.load(this, str);
        if (i < listLoad.size()) {
            Arrays.fill(listLoad.get(i).keys, 0);
            saveKeys(str, listLoad);
        }
        safeTab(10);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showKeys$22(Controls.C c, final String str, final int i, View view) {
        dlg().setTitle("Delete this control?").setMessage(Controls.line(c)).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Delete", new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda291
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                MainActivity.this.lambda$showKeys$21(str, i, dialogInterface, i2);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showKeys$21(String str, int i, DialogInterface dialogInterface, int i2) {
        List<Controls.C> listLoad = Controls.load(this, str);
        if (i < listLoad.size()) {
            listLoad.remove(i);
            saveKeys(str, listLoad);
        }
        safeTab(10);
    }

    void saveKeys(String str, List<Controls.C> list) {
        Controls.save(this, str, list);
        try {
            if (MappingBridge.running()) {
                MappingBridge.send("CTRL " + Controls.serialize(list));
            }
        } catch (Throwable thc) {
            Trace.swallow("keys.send", thc);
        }
    }

    void captureKey(final String str, final int i, int i2) {
        List<Controls.C> listLoad = Controls.load(this, str);
        if (i >= listLoad.size()) {
            return;
        }
        final boolean zIsPad = listLoad.get(i).isPad();
        TextView textViewText = text((zIsPad ? "Press the key for " + new String[]{"up", "down", "left", "right"}[i2] + " (key " + (i2 + 1) + " of 4)" : "Press the key or mouse button to bind") + ". Back cancels.", 15, true);
        textViewText.setPadding(dp(24), dp(24), dp(24), dp(24));
        textViewText.setFocusable(true);
        textViewText.setFocusableInTouchMode(true);
        final AlertDialog alertDialogCreate = dlg().setTitle("Bind").setView(textViewText).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).create();
        final boolean[] zArr = {false};
        final IntConsumer intConsumer = new IntConsumer() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda153
            @Override // java.util.function.IntConsumer
            public final void accept(int i3) {
                MainActivity.this.lambda$captureKey$24(zArr, str, i, i2, alertDialogCreate, zIsPad, i3);
            }
        };
        alertDialogCreate.setOnKeyListener(new DialogInterface.OnKeyListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda154
            @Override // android.content.DialogInterface.OnKeyListener
            public final boolean onKey(DialogInterface dialogInterface, int i3, KeyEvent keyEvent) {
                return MainActivity.lambda$captureKey$25(intConsumer, dialogInterface, i3, keyEvent);
            }
        });
        textViewText.setOnTouchListener(new View.OnTouchListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda155
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return MainActivity.lambda$captureKey$26(intConsumer, view, motionEvent);
            }
        });
        textViewText.setOnGenericMotionListener(new View.OnGenericMotionListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda156
            @Override // android.view.View.OnGenericMotionListener
            public final boolean onGenericMotion(View view, MotionEvent motionEvent) {
                return MainActivity.lambda$captureKey$27(intConsumer, view, motionEvent);
            }
        });
        alertDialogCreate.show();
        textViewText.requestFocus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$captureKey$24(boolean[] zArr, final String str, final int i, int i2, AlertDialog alertDialog, boolean z, int i3) {
        if (zArr[0] || i3 <= 0) {
            return;
        }
        zArr[0] = true;
        List<Controls.C> listLoad = Controls.load(this, str);
        if (i < listLoad.size()) {
            listLoad.get(i).keys[Math.min(3, i2)] = i3;
            saveKeys(str, listLoad);
        }
        alertDialog.dismiss();
        if (!z || i2 >= 3) {
            safeTab(10);
        } else {
            this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda163
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$captureKey$23(str, i, i2);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$captureKey$23(String str, int i, int i2) {
        captureKey(str, i, i2 + 1);
    }

    static /* synthetic */ boolean lambda$captureKey$25(IntConsumer intConsumer, DialogInterface dialogInterface, int i, KeyEvent keyEvent) {
        if (i == 4) {
            return false;
        }
        if (keyEvent.getAction() != 0 || keyEvent.getRepeatCount() != 0) {
            return true;
        }
        intConsumer.accept(keyEvent.getScanCode());
        return true;
    }

    static /* synthetic */ boolean lambda$captureKey$26(IntConsumer intConsumer, View view, MotionEvent motionEvent) {
        if (motionEvent.getActionMasked() != 0 || motionEvent.getToolType(0) != 3) {
            return false;
        }
        intConsumer.accept(mouseCode(motionEvent.getButtonState()));
        return true;
    }

    static /* synthetic */ boolean lambda$captureKey$27(IntConsumer intConsumer, View view, MotionEvent motionEvent) {
        if (motionEvent.getActionMasked() != 11) {
            return false;
        }
        intConsumer.accept(mouseCode(motionEvent.getActionButton()));
        return true;
    }

    static int mouseCode(int i) {
        if ((i & 1) != 0) {
            return 272;
        }
        if ((i & 2) != 0) {
            return 273;
        }
        if ((i & 4) != 0) {
            return 274;
        }
        if ((i & 8) != 0) {
            return 275;
        }
        return (i & 16) != 0 ? 276 : 0;
    }

    void extractApk(final String str, final String str2) {
        lambda$applyOptNow$6("Extracting " + str2 + " ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda306
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$extractApk$29(str, str2);
            }
        }, "extract-apk").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$extractApk$29(String str, final String str2) {
        String strTrim;
        String str3;
        String str4;
        String str5 = BuildConfig.FLAVOR;
        try {
            ApplicationInfo applicationInfo = this.pm.getApplicationInfo(str, 0);
            try {
                str3 = this.pm.getPackageInfo(str, 0).versionName;
            } catch (Throwable thc) {
                Trace.swallow("extract.ver", thc);
                str3 = BuildConfig.FLAVOR;
            }
            if (str3 == null) {
                str3 = BuildConfig.FLAVOR;
            }
            String strReplaceAll = str3.replaceAll("[^A-Za-z0-9._-]", "_");
            AdbManager adbManager = Adb.get(getApplicationContext());
            if (Shell.ready(adbManager)) {
                Shell.run(adbManager, "mkdir -p /sdcard/Download/tb_extract", 10000L);
                String[] strArr = applicationInfo.splitSourceDirs == null ? new String[0] : applicationInfo.splitSourceDirs;
                String str6 = "/sdcard/Download/tb_extract/" + str + "-" + strReplaceAll + (strArr.length > 0 ? "-base" : BuildConfig.FLAVOR) + ".apk";
                StringBuilder sb = new StringBuilder();
                boolean zCopyChecked = copyChecked(adbManager, applicationInfo.sourceDir, str6, sb);
                if (!zCopyChecked) {
                    zCopyChecked = zCopyChecked;
                } else {
                    if (strArr.length > 0) {
                        str4 = "This app is installed as splits (" + strArr.length + " extra files). The BASE APK alone may not install on its own.\n";
                    } else {
                        str4 = BuildConfig.FLAVOR;
                    }
                    int i = 0;
                    sb.insert(0, str4 + "Saved: " + str6 + "\n");
                    int length = strArr.length;
                    while (i < length) {
                        String str7 = strArr[i];
                        copyChecked(adbManager, str7, "/sdcard/Download/tb_extract/" + str + "-" + strReplaceAll + "-" + new File(str7).getName().replace(".apk", str5) + ".apk", sb);
                        i++;
                        str5 = str5;
                    }
                }
                if (zCopyChecked) {
                    strTrim = sb.toString().trim();
                } else {
                    strTrim = "Extract failed: " + sb.toString().trim();
                }
            } else {
                strTrim = "No shell session yet. Pair on the Connection screen first; the file is copied through it.";
            }
        } catch (Throwable th2) {
            strTrim = "Extract failed: " + th2.getClass().getSimpleName();
        }
        Activator.log("Extract " + str + ": " + strTrim.replace('\n', ' '));
        final String strTrimF = strTrim;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda125
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$extractApk$28(str2, strTrimF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$extractApk$28(String str, String str2) {
        dlg().setTitle("Extract: " + str).setMessage(str2).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    private boolean copyChecked(AdbManager adbManager, String str, String str2, StringBuilder sb) {
        String strTrim = Shell.run(adbManager, "cp '" + str + "' '" + str2 + "' 2>&1; stat -c %s '" + str + "'; stat -c %s '" + str2 + "'", 60000L).trim();
        String[] strArrSplit = strTrim.split("\n");
        int length = strArrSplit.length;
        String strTrim2 = BuildConfig.FLAVOR;
        String strTrim3 = length >= 2 ? strArrSplit[strArrSplit.length - 2].trim() : BuildConfig.FLAVOR;
        if (strArrSplit.length >= 1) {
            strTrim2 = strArrSplit[strArrSplit.length - 1].trim();
        }
        if (strTrim3.matches("\\d+") && strTrim3.equals(strTrim2)) {
            sb.append(new File(str2).getName()).append(": ").append(String.format(Locale.US, "%.1f MB", Double.valueOf(Long.parseLong(strTrim2) / 1048576.0d))).append(" (").append(strTrim2).append(" bytes)\n");
            return true;
        }
        sb.append(new File(str2).getName()).append(": ").append(strTrim.isEmpty() ? "nothing was copied" : strTrim.replace('\n', ' ')).append('\n');
        return false;
    }

    void showPlugins() {
        tabPage("PLUGINS", 7);
        buildPluginsCard(this.root);
    }

    void buildPluginsCard(LinearLayout linearLayout) {
        LinearLayout linearLayoutCard = card("PLUGINS", "What runs over the game while you play. Every line is the phone's own state, read now.");
        final TextView textViewText = text(BuildConfig.FLAVOR, 11, false);
        textViewText.setTextIsSelectable(true);
        final Runnable runnable = new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$buildPluginsCard$30(textViewText);
            }
        };
        linearLayoutCard.addView(sbtn("Start the plugins", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildPluginsCard$31(textViewText, runnable, view);
            }
        }), lp(10));
        linearLayoutCard.addView(sbtn("Stop the plugins", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildPluginsCard$32(runnable, view);
            }
        }), lp(8));
        linearLayoutCard.addView(sbtn("Guides: " + (HudService.guidesOn(this) ? "on" : "off"), new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildPluginsCard$33(view);
            }
        }), lp(6));
        linearLayoutCard.addView(sbtn("Tap counter: " + (HudService.counterOn(this) ? "on" : "off"), new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda11
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildPluginsCard$34(view);
            }
        }), lp(6));
        linearLayoutCard.addView(sbtn("Screenshot now", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildPluginsCard$37(textViewText, view);
            }
        }), lp(8));
        final Button buttonSbtn = sbtn(HudService.recBtnText(), null);
        HudService.recUiHookB = new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$buildPluginsCard$39(buttonSbtn, textViewText);
            }
        };
        buttonSbtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildPluginsCard$42(buttonSbtn, textViewText, view);
            }
        });
        linearLayoutCard.addView(buttonSbtn, lp(8));
        linearLayoutCard.addView(sbtn("Quality: " + HudService.REC_NAMES[HudService.recStep(this)], new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildPluginsCard$43(view);
            }
        }), lp(6));
        linearLayoutCard.addView(text("Screen recording: " + HudService.REC_W[HudService.recStep(this)] + "x" + HudService.REC_H[HudService.recStep(this)] + " (" + HudService.REC_NAMES[HudService.recStep(this)] + "), in the phone's own recorder run as the shell user, so it works with the game in front and asks no dialog. One recording stops by itself at 1000 MB; the files land in Movies. Change the quality above and this line follows.", 11, false), lp(6));
        linearLayoutCard.addView(sbtn("Refresh", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildPluginsCard$44(textViewText, view);
            }
        }), lp(6));
        linearLayoutCard.addView(textViewText, lp(8));
        textViewText.setText(pluginsState());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$30(TextView textView) {
        textView.setText(pluginsState());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$31(TextView textView, Runnable runnable, View view) {
        if (!Settings.canDrawOverlays(this)) {
            textView.setText("Display over other apps is not allowed, so a plugin cannot draw. ACTIVATE ALL asks for it.");
            return;
        }
        startHud();
        this.ui.postDelayed(runnable, 600L);
        lambda$applyOptNow$6("Plugins started");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$32(Runnable runnable, View view) {
        KeepAliveService.setWantsPlugins(this, false);
        try {
            stopService(new Intent(this, (Class<?>) HudService.class));
        } catch (Throwable thc) {
            Trace.swallow("home.plugins.stop", thc);
        }
        this.ui.postDelayed(runnable, 400L);
        lambda$applyOptNow$6("Plugins stopped");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$33(View view) {
        HudService.setGuidesOn(this, !HudService.guidesOn(this));
        if (HudService.guidesOn(this) && !HudService.RUNNING) {
            startHud();
        }
        safeTab(this.currentTab);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$34(View view) {
        HudService.setCounterOn(this, !HudService.counterOn(this));
        if (HudService.counterOn(this) && !HudService.RUNNING) {
            startHud();
        }
        safeTab(this.currentTab);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$37(final TextView textView, View view) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda310
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$buildPluginsCard$36(textView);
            }
        }, "home-shot").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$36(final TextView textView) {
        final String strScreenshot = HudService.screenshot(this);
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda292
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$buildPluginsCard$35(textView, strScreenshot);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$35(TextView textView, String str) {
        textView.setText(str + "\n\n" + pluginsState());
        lambda$applyOptNow$6(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$39(final Button button, final TextView textView) {
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda46
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$buildPluginsCard$38(button, textView);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$38(Button button, TextView textView) {
        try {
            button.setText(HudService.recBtnText());
            textView.setText(HudService.recStatus() + "\n" + HudService.recLine(this) + "\n\n" + pluginsState());
        } catch (Throwable thc) {
            Trace.swallow("rec.ui.main", thc);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$42(final Button button, final TextView textView, View view) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$buildPluginsCard$41(button, textView);
            }
        }, "home-record").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$41(final Button button, final TextView textView) {
        final String strStopRecording = HudService.RECORDING ? HudService.stopRecording(this) : HudService.startRecording(this);
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda169
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$buildPluginsCard$40(button, textView, strStopRecording);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$40(Button button, TextView textView, String str) {
        button.setText(HudService.recBtnText());
        textView.setText(str + "\n" + HudService.recLine(this) + "\n\n" + pluginsState());
        lambda$applyOptNow$6(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$43(View view) {
        HudService.setRecStep(this, (HudService.recStep(this) + 1) % HudService.REC_NAMES.length);
        safeTab(this.currentTab);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPluginsCard$44(TextView textView, View view) {
        textView.setText(pluginsState());
    }

    String pluginsState() {
        StringBuilder sb = new StringBuilder();
        sb.append(HudService.RUNNING ? "Plugins are running." : "Plugins are not running.").append('\n');
        sb.append("Display over other apps: ").append(Settings.canDrawOverlays(this) ? "allowed" : "not allowed").append('\n');
        sb.append("Guides: ").append(HudService.guidesOn(this) ? "on" : "off").append('\n');
        sb.append("Tap counter: ").append(HudService.counterOn(this) ? "on" : "off").append('\n');
        sb.append("Screen recording: ").append(HudService.RECORDING ? "recording now" : "not recording").append('\n');
        sb.append("  ").append(HudService.recLine(this)).append('\n');
        sb.append("Keyboard and mouse bridge: ").append(MappingBridge.running() ? "connected" : "not connected");
        return sb.toString();
    }

    void buildProblemsCard(LinearLayout linearLayout) {
        LinearLayout linearLayoutCard = card("PROBLEMS", "Everything this app needs that the phone is not giving it right now, read live. An empty list means nothing is failing.");
        final TextView textViewText = text("Reading the phone's state ...", 12, false);
        textViewText.setTextIsSelectable(true);
        final Runnable runnable = new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda249
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$buildProblemsCard$47(textViewText);
            }
        };
        linearLayoutCard.addView(sbtn("Read it again", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda250
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                runnable.run();
            }
        }), lp(10));
        linearLayoutCard.addView(textViewText, lp(8));
        runnable.run();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildProblemsCard$47(final TextView textView) {
        textView.setText("Reading the phone's state ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda324
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$buildProblemsCard$46(textView);
            }
        }, "problems-read").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildProblemsCard$46(final TextView textView) {
        final String strProblemsNow = problemsNow();
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda90
            @Override // java.lang.Runnable
            public final void run() {
                textView.setText(strProblemsNow);
            }
        });
    }

    String problemsNow() {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        try {
            for (ActivateAll.Step step : ActivateAll.steps(this)) {
                if (!step.on) {
                    i++;
                    sb.append("✗  ").append(step.name).append(" - ").append(step.state).append('\n');
                }
            }
        } catch (Throwable thc) {
            sb.append("The capability list itself could not be read: ").append(thc.getClass().getSimpleName()).append('\n');
        }
        if (!MappingBridge.running()) {
            i++;
            sb.append("✗  Keyboard and mouse bridge - not connected. ");
            String strTrim = MappingBridge.lastReport.trim();
            sb.append(strTrim.isEmpty() ? "Run REPAIR THE BRIDGE in the keyboard and mouse card." : "Last repair said: " + firstLine(strTrim));
            sb.append('\n');
        }
        String strAction = ShizukuState.action(this);
        if (!strAction.isEmpty()) {
            i++;
            sb.append("✗  Shizuku - ").append(strAction).append('\n');
        }
        String strProblem = TouchGate.problem(this);
        if (strProblem != null) {
            i++;
            sb.append("✗  ").append(strProblem).append('\n');
        }
        if (!Probe.tested(this)) {
            i++;
            sb.append("✗  Injection is untested - run the mapping test in GAMING once, and this line is replaced by its result.\n");
        } else if (Probe.route(this).startsWith("none")) {
            i++;
            sb.append("✗  Injection has no working route - ").append(Probe.summary(this)).append('\n');
        }
        if (i == 0) {
            sb.append("Nothing is failing. Every capability this app asks for is granted and running.");
        } else {
            sb.append("\n").append(i).append(i == 1 ? " problem" : " problems").append(" right now.");
        }
        return sb.toString();
    }

    void buildInfoCard(LinearLayout linearLayout) {
        LinearLayout linearLayoutCard = card("INFO", "This build and this phone. Copy it when something needs a closer look.");
        final TextView textViewText = text("Reading ...", 11, false);
        textViewText.setTypeface(Typeface.MONOSPACE);
        textViewText.setTextIsSelectable(true);
        final Runnable runnable = new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda330
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$buildInfoCard$51(textViewText);
            }
        };
        linearLayoutCard.addView(sbtn("Refresh", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda331
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                runnable.run();
            }
        }), lp(10));
        linearLayoutCard.addView(sbtn("Copy all of it", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda332
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildInfoCard$53(textViewText, view);
            }
        }), lp(6));
        linearLayoutCard.addView(textViewText, lp(8));
        runnable.run();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildInfoCard$51(final TextView textView) {
        textView.setText("Reading ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda122
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$buildInfoCard$50(textView);
            }
        }, "info-read").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildInfoCard$50(final TextView textView) {
        Throwable th = null;
        String str;
        String strInfoNow;
        try {
            strInfoNow = infoNow();
        } catch (Throwable thc) {
            String simpleName = thc.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = ": " + th.getMessage();
            }
            strInfoNow = "The info could not be read: " + simpleName + str;
        }
        final String strInfoNowF = strInfoNow;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda345
            @Override // java.lang.Runnable
            public final void run() {
                textView.setText(strInfoNowF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildInfoCard$53(TextView textView, View view) {
        copy("info", textView.getText().toString());
    }

    String infoNow() {
        StringBuilder sb = new StringBuilder();
        sb.append("App: TAB UNLOCKER MDM ").append(versionName()).append('\n');
        sb.append("Package: ").append(getPackageName()).append('\n');
        sb.append("Android: ").append(Build.VERSION.RELEASE).append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append(" (").append(Build.DEVICE).append(")\n");
        sb.append("Build id: ").append(Build.DISPLAY).append('\n');
        String strTrim = BuildConfig.FLAVOR;
        try {
            AdbManager adbManager = Adb.get(this);
            if (Shell.ready(adbManager)) {
                strTrim = Shell.run(adbManager, "getprop ro.build.version.oneui").trim();
            }
        } catch (Throwable thc) {
            Trace.swallow("info.oneui", thc);
        }
        StringBuilder sbAppend = sb.append("One UI: ");
        if (strTrim.isEmpty()) {
            strTrim = "not readable without adb";
        }
        sbAppend.append(strTrim).append('\n');
        sb.append("Device owner: ").append(isOwner() ? "yes" : "no").append('\n');
        sb.append("adb session: ").append(Adb.connected() ? "connected" : "not connected").append('\n');
        sb.append("Wireless debugging: ").append(Wireless.isOn(this) ? "on" : "off").append(", this app may switch it: ").append(Wireless.canWrite(this) ? "yes" : "no").append('\n');
        sb.append("Keyboard and mouse bridge: ").append(MappingBridge.running() ? "connected" : "not connected").append('\n');
        String strTrim2 = MappingBridge.lastReport.trim();
        sb.append("Last repair: ").append(strTrim2.isEmpty() ? "none run in this session" : strTrim2.replace("\n", " | ")).append('\n');
        sb.append("Plugins: ").append(HudService.RUNNING ? "running" : "not running").append('\n');
        sb.append("Injection: ").append(Probe.summary(this)).append('\n');
        sb.append(TouchGate.info(this)).append('\n');
        for (String str : ShizukuState.report(this).split("\n")) {
            sb.append(str).append('\n');
        }
        sb.append("Screen: ").append(getResources().getDisplayMetrics().widthPixels).append('x').append(getResources().getDisplayMetrics().heightPixels).append(" at ").append(getResources().getDisplayMetrics().densityDpi).append(" dpi\n");
        return sb.toString();
    }

    void activateAllRun(TextView textView) {
        if (textView != null) {
            textView.setText("Activating ...");
        }
        this.actDid = ActivateAll.direct(this);
        this.actScreens.clear();
        this.actScreens.addAll(ActivateAll.screens(this));
        this.actRunning = true;
        Activator.log("ACTIVATE ALL: " + (this.actDid.isEmpty() ? "nothing needed starting." : this.actDid.replace('\n', ' ')));
        activateStep();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void activateStep() {
        Throwable th = null;
        String str;
        if (this.actRunning) {
            if (this.actScreens.isEmpty()) {
                this.actRunning = false;
                Activator.log("ACTIVATE ALL result: " + ActivateAll.report(this).replace('\n', ' '));
                lambda$applyOptNow$6("Done. Every line says what the phone gave.");
                if (this.root != null) {
                    safeTab(this.currentTab);
                    return;
                }
                return;
            }
            Intent intentPoll = this.actScreens.poll();
            try {
                startActivityForResult(intentPoll, REQ_ACTIVATE);
                Activator.log("ACTIVATE ALL: opened " + intentPoll.getAction() + " for him.");
            } catch (Throwable thc) {
                String action = intentPoll.getAction();
                String simpleName = th.getClass().getSimpleName();
                if (th.getMessage() == null) {
                    str = BuildConfig.FLAVOR;
                } else {
                    str = " - " + th.getMessage();
                }
                Activator.log("ACTIVATE ALL could not open " + action + ": " + simpleName + str);
                activateStep();
            }
        }
    }

    View tile(String str, String str2, int i) {
        return tile(str, str2, i, null);
    }

    View tile(String str, String str2, int i, String str3) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(round(this.CARD, 16));
        linearLayout.setPadding(dp(16), dp(13), dp(16), dp(13));
        TextView textViewText = text(str.toUpperCase(Locale.US), 10, true);
        textViewText.setLetterSpacing(0.12f);
        textViewText.setTextColor(this.SUB);
        linearLayout.addView(textViewText);
        TextView textViewText2 = text(str2, 17, true);
        textViewText2.setTextColor(this.TXT);
        textViewText2.setSingleLine(true);
        linearLayout.addView(textViewText2, lp(4));
        if (str3 != null && !str3.isEmpty()) {
            TextView textViewText3 = text(str3, 11, false);
            textViewText3.setTextColor(this.SUB);
            textViewText3.setSingleLine(true);
            textViewText3.setEllipsize(TextUtils.TruncateAt.END);
            linearLayout.addView(textViewText3, lp(2));
        }
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        View view = new View(this);
        view.setBackground(round(this.ACC, 3));
        View view2 = new View(this);
        view2.setBackground(round(this.night ? 587202559 : 285212672, 3));
        int iMax = Math.max(1, Math.min(100, i));
        linearLayout2.addView(view, new LinearLayout.LayoutParams(0, dp(6), iMax));
        linearLayout2.addView(view2, new LinearLayout.LayoutParams(0, dp(6), Math.max(1, 100 - iMax)));
        linearLayout.addView(linearLayout2, lp(10));
        return linearLayout;
    }

    String deviceLine() {
        String str;
        try {
            str = Build.MANUFACTURER + " " + Build.MODEL;
        } catch (Throwable thc) {
            str = "this phone";
        }
        return str + " · Android " + Build.VERSION.RELEASE + (isOwner() ? " · device owner" : " · not activated");
    }

    String deviceInfo() {
        String str;
        String str2;
        int intExtra;
        String str3 = BuildConfig.FLAVOR;
        StringBuilder sb = new StringBuilder();
        try {
            Intent intentRegisterReceiver = registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            if (intentRegisterReceiver == null) {
                sb.append("Battery: not readable\n");
            } else {
                int intExtra2 = intentRegisterReceiver.getIntExtra("level", -1);
                int intExtra3 = intentRegisterReceiver.getIntExtra("scale", 100);
                int intExtra4 = intentRegisterReceiver.getIntExtra("status", -1);
                int intExtra5 = intentRegisterReceiver.getIntExtra("plugged", 0);
                int intExtra6 = intentRegisterReceiver.getIntExtra("health", -1);
                int intExtra7 = intentRegisterReceiver.getIntExtra("temperature", -1);
                int intExtra8 = intentRegisterReceiver.getIntExtra("voltage", -1);
                String str4 = "unknown";
                if (intExtra4 == 2) {
                    str = "charging";
                } else if (intExtra4 == 5) {
                    str = "full";
                } else if (intExtra4 == 3) {
                    str = "discharging";
                } else {
                    str = intExtra4 == 4 ? "not charging" : "unknown";
                }
                if (intExtra6 == 2) {
                    str4 = "good";
                } else if (intExtra6 == 3) {
                    str4 = "overheated";
                } else if (intExtra6 == 4) {
                    str4 = "dead";
                } else if (intExtra6 == 7) {
                    str4 = "cold";
                } else if (intExtra6 == 5) {
                    str4 = "over voltage";
                }
                StringBuilder sbAppend = sb.append("Battery: ").append((intExtra2 < 0 || intExtra3 <= 0) ? "?" : ((intExtra2 * 100) / intExtra3) + "%").append(", ").append(str);
                if (intExtra5 == 0) {
                    str2 = BuildConfig.FLAVOR;
                } else if (intExtra5 == 1) {
                    str2 = " (AC)";
                } else {
                    str2 = intExtra5 == 2 ? " (USB)" : " (wireless)";
                }
                sbAppend.append(str2).append('\n');
                sb.append("Battery health: ").append(str4).append(intExtra7 > 0 ? ", " + String.format(Locale.US, "%.1f", Double.valueOf(((double) intExtra7) / 10.0d)) + " C" : BuildConfig.FLAVOR).append(intExtra8 > 0 ? ", " + intExtra8 + " mV" : BuildConfig.FLAVOR);
                if (Build.VERSION.SDK_INT >= 34 && (intExtra = intentRegisterReceiver.getIntExtra("android.os.extra.CYCLE_COUNT", -1)) > 0) {
                    sb.append(", ").append(intExtra).append(" cycles");
                }
                sb.append('\n');
            }
        } catch (Throwable thc) {
            sb.append("Battery: not readable (").append(thc.getClass().getSimpleName()).append(")\n");
        }
        try {
            StatFs statFs = new StatFs(Environment.getDataDirectory().getPath());
            long totalBytes = statFs.getTotalBytes();
            long availableBytes = statFs.getAvailableBytes();
            double d = totalBytes;
            sb.append(String.format(Locale.US, "Storage: %.1f GB free of %.1f GB (%d%% used)\n", Double.valueOf(availableBytes / 1.073741824E9d), Double.valueOf(d / 1.073741824E9d), Long.valueOf(totalBytes > 0 ? Math.round(((totalBytes - availableBytes) * 100.0d) / d) : 0L)));
        } catch (Throwable th2) {
            sb.append("Storage: not readable (").append(th2.getClass().getSimpleName()).append(")\n");
        }
        try {
            ActivityManager activityManager = (ActivityManager) getSystemService("activity");
            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
            activityManager.getMemoryInfo(memoryInfo);
            Locale locale = Locale.US;
            Double dValueOf = Double.valueOf(memoryInfo.availMem / 1.073741824E9d);
            Double dValueOf2 = Double.valueOf(memoryInfo.totalMem / 1.073741824E9d);
            if (memoryInfo.lowMemory) {
                str3 = " (Android says memory is low)";
            }
            sb.append(String.format(locale, "Memory: %.1f GB free of %.1f GB%s\n", dValueOf, dValueOf2, str3));
        } catch (Throwable th3c) {
            sb.append("Memory: not readable (").append(th3c.getClass().getSimpleName()).append(")\n");
        }
        try {
            long jElapsedRealtime = SystemClock.elapsedRealtime() / 1000;
            sb.append("Up for ").append(jElapsedRealtime / 3600).append(" h ").append((jElapsedRealtime % 3600) / 60).append(" min since the last restart");
        } catch (Throwable th4) {
            sb.append("Uptime: not readable");
        }
        return sb.toString();
    }

    void showHome() {
        Throwable th = null;
        boolean zModified;
        int i;
        int i2 = 0;
        int i3 = 0;
        int iMax;
        int iRound;
        int iRound2 = 0;
        this.onHome = true;
        this.boostScreen = false;
        Activator.listener = null;
        Activator.pairedListener = null;
        applyBars();
        int scrollY = (this.tabSv == null || this.tabSvTab != 4) ? 0 : this.tabSv.getScrollY();
        this.lastPageTitle = null;
        ScrollView scrollView = new ScrollView(this);
        this.tabSv = scrollView;
        this.tabSvTab = 4;
        keepScroll(scrollView, scrollY);
        scrollView.setBackgroundColor(this.BG);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(26), dp(20), dp(26), dp(22));
        scrollView.addView(linearLayout);
        this.root = linearLayout;
        mount(scrollView, 4);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        linearLayout3.addView(text("TAB UNLOCKER", 26, true));
        linearLayout3.addView(text(deviceLine(), 12, false), lp(2));
        linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
        boolean zConnected = Adb.connected();
        TextView textViewText = text(zConnected ? "● Connected" : "● Not connected", 12, true);
        textViewText.setTextColor(zConnected ? this.ACC : this.WARN);
        textViewText.setBackground(round(((zConnected ? this.ACC : this.WARN) & 16777215) | 436207616, 999));
        textViewText.setPadding(dp(14), dp(8), dp(14), dp(8));
        linearLayout2.addView(textViewText);
        linearLayout.addView(linearLayout2);
        LinearLayout linearLayoutCard = card("This device", "Battery, storage and memory right now.");
        final TextView textViewText2 = text(deviceInfo(), 13, false);
        textViewText2.setTypeface(Typeface.MONOSPACE);
        linearLayoutCard.addView(textViewText2, lp(6));
        linearLayoutCard.addView(btn("Refresh", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda65
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showHome$54(textViewText2, view);
            }
        }), lp(8));
        final TextView textViewText3 = text(ChargeAlert.status(this), 12, false);
        final Switch r14 = new Switch(this);
        r14.setText("Alert when charging reaches " + ChargeAlert.level(this) + "%");
        r14.setTextColor(this.TXT);
        r14.setTextSize(14.0f);
        r14.setChecked(ChargeAlert.on(this));
        styleSwitch(r14);
        r14.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda69
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.lambda$showHome$55(textViewText3, compoundButton, z);
            }
        });
        linearLayoutCard.addView(r14, lp(8));
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(0);
        this.chargeAlertRefresh = new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda70
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showHome$56(r14, textViewText3);
            }
        };
        View viewSbtn = sbtn("− 5%", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda71
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showHome$57(r14, textViewText3, view);
            }
        });
        View viewSbtn2 = sbtn("+ 5%", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda72
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showHome$58(r14, textViewText3, view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.rightMargin = dp(8);
        linearLayout4.addView(viewSbtn, layoutParams);
        linearLayout4.addView(viewSbtn2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutCard.addView(linearLayout4, lp(6));
        linearLayoutCard.addView(textViewText3, lp(8));
        final TextView textViewText4 = text(BuildConfig.FLAVOR, 12, false);
        Button buttonSbtn = sbtn("Free cache space", null);
        buttonSbtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda73
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showHome$61(textViewText4, textViewText2, view);
            }
        });
        linearLayoutCard.addView(buttonSbtn, lp(8));
        linearLayoutCard.addView(textViewText4, lp(6));
        boolean z = zConnected || Shell.shizukuReady();
        LinearLayout linearLayoutCard2 = card(z ? "Shell: connected" : "Step 1 - the app needs a shell on this tablet", "Snap points, macros, recoil, smoothing, the combined press and the joystick all send a touch, and Android only lets the shell user inject one. Pairing the tablet's own Wireless debugging once is what makes this app that user.");
        linearLayoutCard2.addView(text(Shell.status(), 12, false), lp(6));
        linearLayoutCard2.addView(btn(z ? "Open Connection" : "Connection (pair this tablet once)", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda74
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showHome$62(view);
            }
        }), lp(10));
        if (!isOwner()) {
            card("This app is not device owner", "Without device owner the app cannot lock the tablet, block settings changes or enforce anything. The rest of the app still works. Two ways to get it, both one time.").addView(btn("How to make it device owner", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda75
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$showHome$63(view);
                }
            }), lp(10));
        }
        boolean zIsPaired = Activator.isPaired(this);
        boolean zIsOn = Wireless.isOn(this);
        boolean zIsOwner = isOwner();
        int i4 = (zIsOn ? 1 : 0) + (zIsPaired ? 1 : 0) + (zConnected ? 1 : 0) + (zIsOwner ? 1 : 0);
        LinearLayout linearLayout5 = new LinearLayout(this);
        linearLayout5.setOrientation(0);
        final TextView textViewText5 = text(BuildConfig.FLAVOR, 12, false);
        textViewText5.setTypeface(Typeface.MONOSPACE);
        textViewText5.setTextIsSelectable(true);
        LinearLayout linearLayoutPanel = panel();
        LinearLayout linearLayout6 = new LinearLayout(this);
        linearLayout6.setOrientation(0);
        LinearLayout linearLayout7 = new LinearLayout(this);
        linearLayout7.setOrientation(1);
        linearLayout7.addView(text("ACTIVATE", 18, true));
        linearLayout7.addView(text("Wireless debugging on this phone, paired once. Everything else runs over that.", 12, false), lp(6));
        linearLayout6.addView(linearLayout7, new LinearLayout.LayoutParams(0, -2, 1.0f));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(dp(72), dp(72));
        layoutParams2.leftMargin = dp(14);
        linearLayout6.addView(ringBadge(i4, 4), layoutParams2);
        linearLayoutPanel.addView(linearLayout6);
        linearLayoutPanel.addView(stepRow("Wireless debugging on", zIsOn), lp(14));
        linearLayoutPanel.addView(stepRow("Paired with this phone", zIsPaired), lp(8));
        linearLayoutPanel.addView(stepRow("adb connection open", zConnected), lp(8));
        linearLayoutPanel.addView(stepRow("Device owner active", zIsOwner), lp(8));
        TextView textViewText6 = text("Pairing and the session live in Connection: the button at the top of this page.", 12, false);
        textViewText6.setTextColor(this.SUB);
        linearLayoutPanel.addView(textViewText6, lp(18));
        linearLayoutPanel.addView(textViewText5, lp(8));
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, 115.0f);
        layoutParams3.rightMargin = dp(16);
        linearLayout5.addView(linearLayoutPanel, layoutParams3);
        LinearLayout linearLayoutPanel2 = panel();
        linearLayoutPanel2.addView(text("RELEASE", 18, true));
        linearLayoutPanel2.addView(text("Puts every setting back the way it was: resolution, colour, mouse speed, background apps.", 12, false), lp(6));
        try {
            zModified = DisplayTweaks.modified(this);
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:492", thc);
            zModified = false;
        }
        linearLayoutPanel2.addView(stepRow("Display changed by this app: " + (zModified ? "yes" : "no"), !zModified), lp(14));
        linearLayoutPanel2.addView(stepRow("Device owner: " + (zIsOwner ? "active" : "none"), !zIsOwner), lp(8));
        linearLayoutPanel2.addView(text("Nothing is wiped, and no app is removed.", 12, false), lp(8));
        Button buttonBtn = btn("Stop and undo", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda76
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showHome$64(view);
            }
        });
        buttonBtn.setBackground(pressable(-2729382, 14, 1090519039));
        buttonBtn.setTextColor(-1);
        LinearLayout linearLayout8 = new LinearLayout(this);
        linearLayout8.setOrientation(1);
        View viewBtn = btn("ACTIVATE", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda77
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showHome$65(textViewText5, view);
            }
        });
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams4.bottomMargin = dp(8);
        linearLayout8.addView(viewBtn, layoutParams4);
        linearLayout8.addView(buttonBtn, new LinearLayout.LayoutParams(-1, -2));
        linearLayoutPanel2.addView(linearLayout8, lp(18));
        linearLayout5.addView(linearLayoutPanel2, new LinearLayout.LayoutParams(0, -2, 100.0f));
        linearLayout.addView(linearLayout5, lp(18));
        try {
            Intent intentRegisterReceiver = registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            if (intentRegisterReceiver != null) {
                int intExtra = intentRegisterReceiver.getIntExtra("level", -1);
                int intExtra2 = intentRegisterReceiver.getIntExtra("scale", 100);
                if (intExtra >= 0 && intExtra2 > 0) {
                    i = (intExtra * 100) / intExtra2;
                } else {
                    i = 100;
                }
                try {
                    int intExtra3 = intentRegisterReceiver.getIntExtra("temperature", -1);
                    iRound2 = intExtra3 > 0 ? Math.round(intExtra3 / 10.0f) : -1;
                } catch (Throwable th2) {
                    Trace.swallow("MainActivity:514", th);
                    i2 = i;
                    i3 = -1;
                }
            } else {
                i = 100;
                iRound2 = -1;
            }
            i2 = i;
            i3 = iRound2;
        } catch (Throwable th3c) {
            i = 100;
        }
        String str = "--";
        try {
            ActivityManager activityManager = (ActivityManager) getSystemService("activity");
            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
            activityManager.getMemoryInfo(memoryInfo);
            str = String.format(Locale.US, "%.1f GB", Double.valueOf(memoryInfo.availMem / 1.073741824E9d));
            iMax = (int) ((memoryInfo.availMem * 100) / Math.max(1L, memoryInfo.totalMem));
        } catch (Throwable th4) {
            Trace.swallow("MainActivity:523", th4);
            iMax = 50;
        }
        String str2 = str;
        int i5 = iMax;
        try {
            iRound = Math.round(getDisplay().getRefreshRate());
        } catch (Throwable th5) {
            Trace.swallow("MainActivity:525", th5);
            iRound = 60;
        }
        LinearLayout linearLayout9 = new LinearLayout(this);
        linearLayout9.setOrientation(0);
        String[] strArr = {"Processor", "Battery", "Free RAM", "Display"};
        String[] strArr2 = {"reading ...", i2 + "%" + (i3 > 0 ? " · " + i3 + "°C" : BuildConfig.FLAVOR), str2, iRound + " Hz"};
        int[] iArr = {5, i2, i5, Math.min(100, iRound)};
        for (int i6 = 0; i6 < 4; i6++) {
            LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(0, -1, 1.0f);
            if (i6 > 0) {
                layoutParams5.leftMargin = dp(12);
            }
            linearLayout9.addView(tile(strArr[i6], strArr2[i6], iArr[i6]), layoutParams5);
        }
        linearLayout.addView(linearLayout9, lp(18));
        TextView textViewText7 = text("GPU usage: reading ...", 12, false);
        textViewText7.setTextColor(this.SUB);
        textViewText7.setTypeface(Typeface.MONOSPACE);
        linearLayout.addView(textViewText7, lp(6));
        final TextView textViewText8 = text(BuildConfig.FLAVOR, 12, false);
        textViewText8.setTypeface(Typeface.MONOSPACE);
        textViewText8.setTextIsSelectable(true);
        refreshCpuTile(linearLayout9, textViewText7);
        linearLayout.addView(btn("OPTIMIZE ALL", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda66
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showHome$68(textViewText8, view);
            }
        }), lp(10));
        linearLayout.addView(textViewText8, lp(8));
        linearLayout.addView(text("Update: " + (Updater.lastLine.isEmpty() ? "checks by itself when the app opens." : Updater.lastLine), 11, false), lp(8));
        LinearLayout linearLayoutPanel3 = panel();
        linearLayoutPanel3.addView(text("HELPER", 18, true));
        linearLayoutPanel3.addView(text("The small process that reads the keyboard and the mouse and puts touches into the game. It runs as the shell user over the adb connection.", 12, false), lp(6));
        final TextView textViewText9 = text(MappingBridge.running() ? "Connected." : "Not connected.", 13, true);
        textViewText9.setTextColor(MappingBridge.running() ? this.ACC : this.WARN);
        linearLayoutPanel3.addView(textViewText9, lp(10));
        final TextView textViewText10 = text("Reading the helper's state ...", 11, false);
        textViewText10.setTextIsSelectable(true);
        textViewText10.setTypeface(Typeface.MONOSPACE);
        linearLayoutPanel3.addView(textViewText10, lp(6));
        linearLayoutPanel3.addView(btn("Start the helper now", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda67
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showHome$71(textViewText10, textViewText9, view);
            }
        }), lp(10));
        linearLayoutPanel3.addView(sbtn("Copy this", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda68
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showHome$72(textViewText9, textViewText10, view);
            }
        }), lp(6));
        Runnable[] runnableArr = new Runnable[1];
        runnableArr[0] = new AnonymousClass2(textViewText10, textViewText9, runnableArr);
        this.ui.postDelayed(runnableArr[0], 1200L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$54(TextView textView, View view) {
        textView.setText(deviceInfo());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$55(TextView textView, CompoundButton compoundButton, boolean z) {
        ChargeAlert.setOn(this, z);
        if (z) {
            try {
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 9001);
                }
            } catch (Throwable thc) {
                Trace.swallow("chargealert.perm", thc);
            }
        }
        textView.setText(ChargeAlert.status(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$56(Switch r4, TextView textView) {
        r4.setText("Alert when charging reaches " + ChargeAlert.level(this) + "%");
        textView.setText(ChargeAlert.status(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$57(Switch r3, TextView textView, View view) {
        ChargeAlert.setLevel(this, ChargeAlert.level(this) - 5);
        r3.setText("Alert when charging reaches " + ChargeAlert.level(this) + "%");
        textView.setText(ChargeAlert.status(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$58(Switch r3, TextView textView, View view) {
        ChargeAlert.setLevel(this, ChargeAlert.level(this) + 5);
        r3.setText("Alert when charging reaches " + ChargeAlert.level(this) + "%");
        textView.setText(ChargeAlert.status(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$61(final TextView textView, final TextView textView2, View view) {
        if (this.cleanBusy.compareAndSet(false, true)) {
            textView.setText("Freeing cache space ...");
            new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda311
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$showHome$60(textView, textView2);
                }
            }, "cache-trim").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$60(final TextView textView, final TextView textView2) {
        String str;
        try {
            AdbManager adbManager = Adb.get(this);
            if (Shell.ready(adbManager)) {
                long availableBytes = new StatFs(Environment.getDataDirectory().getPath()).getAvailableBytes();
                Shell.run(adbManager, "pm trim-caches 1G", 60000L);
                long availableBytes2 = new StatFs(Environment.getDataDirectory().getPath()).getAvailableBytes();
                str = String.format(Locale.US, "Cache trim done. Free storage %.2f GB -> %.2f GB (%+.0f MB). Cached files only; no app data or settings were touched.", Double.valueOf(availableBytes / 1.073741824E9d), Double.valueOf(availableBytes2 / 1.073741824E9d), Double.valueOf((availableBytes2 - availableBytes) / 1048576.0d));
            } else {
                str = "Needs the shell (wireless adb or Shizuku). Open Connection first. Nothing was changed.";
            }
        } catch (Throwable thc) {
            str = "Could not free cache space: " + thc.getClass().getSimpleName();
        }
        Activator.log("Free cache space from Home: " + str);
        final String strF = str;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda83
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showHome$59(textView, strF, textView2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$59(TextView textView, String str, TextView textView2) {
        textView.setText(str);
        textView2.setText(deviceInfo());
        this.cleanBusy.set(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$62(View view) {
        safeTab(8);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$63(View view) {
        showOwnerGuide();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$64(View view) {
        stopUndo();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$65(TextView textView, View view) {
        activateAllRun(textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$68(final TextView textView, View view) {
        textView.setText("Optimizing, about 6 seconds ...");
        Rocket.show(this, "Optimizing");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda325
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showHome$67(textView);
            }
        }, "optimize-all").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$67(final TextView textView) {
        String strOptimize;
        try {
            strOptimize = Cpu.optimize(this, Adb.get(this));
        } catch (Throwable thc) {
            strOptimize = "Optimize failed: " + thc.getClass().getName() + " - " + thc.getMessage();
        }
        Log.add("Optimize", 'I', strOptimize);
        String strFirstLine = "Optimize done. The full report is in LOG.";
        for (String str : strOptimize.split("\n")) {
            if (str.startsWith("Freed:")) {
                strFirstLine = str.trim() + ". Full report in LOG.";
            }
        }
        if (strOptimize.startsWith("Optimize")) {
            strFirstLine = firstLine(strOptimize);
        }
        final String strFirstLineF = strFirstLine;
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda240
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$showHome$66(textView, strFirstLineF);
            }
        });
    }

    static /* synthetic */ void lambda$showHome$66(TextView textView, String str) {
        textView.setText(str);
        Rocket.finish(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$71(final TextView textView, final TextView textView2, View view) {
        textView.setText("Starting ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda54
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showHome$70(textView, textView2);
            }
        }, "helper-start").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$70(final TextView textView, final TextView textView2) {
        Throwable th = null;
        String str;
        String strStart;
        try {
            strStart = MappingBridge.start(this);
        } catch (Throwable thc) {
            String name = thc.getClass().getName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = " - " + th.getMessage();
            }
            strStart = "The start itself failed: " + name + str;
        }
        final String strStartF = strStart;
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda97
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showHome$69(textView, strStartF, textView2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$69(TextView textView, String str, TextView textView2) {
        textView.setText(str);
        textView2.setText(MappingBridge.running() ? "Connected." : "Not connected.");
        textView2.setTextColor(MappingBridge.running() ? this.ACC : this.WARN);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHome$72(TextView textView, TextView textView2, View view) {
        copy("helper", String.valueOf(textView.getText()) + "\n" + String.valueOf(textView2.getText()));
    }

    /* JADX INFO: renamed from: com.tb.factoryreset.MainActivity$2, reason: invalid class name */
    class AnonymousClass2 implements Runnable {
        final /* synthetic */ TextView val$helperDetail;
        final /* synthetic */ TextView val$helperLive;
        final /* synthetic */ Runnable[] val$helperTick;

        AnonymousClass2(TextView textView, TextView textView2, Runnable[] runnableArr) {
            this.val$helperDetail = textView;
            this.val$helperLive = textView2;
            this.val$helperTick = runnableArr;
        }

        @Override // java.lang.Runnable
        public void run() {
            if (MainActivity.this.currentTab != 4) {
                return;
            }
            if (MainActivity.this.helperBusy.compareAndSet(false, true)) {
                final TextView textView = this.val$helperDetail;
                final TextView textView2 = this.val$helperLive;
                new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$2$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        AnonymousClass2.this.lambda$run$1(textView, textView2);
                    }
                }, "helper-tick").start();
            }
            MainActivity.this.ui.postDelayed(this.val$helperTick[0], 20000L);
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* JADX WARN: Code duplicated, block: B:15:0x002c A[Catch: all -> 0x0038, TRY_ENTER, TryCatch #1 {all -> 0x0038, blocks: (B:6:0x0012, B:8:0x0018, B:15:0x002c), top: B:66:0x0012 }] */
        /* JADX WARN: Code duplicated, block: B:17:0x0032  */
        /* JADX WARN: Code duplicated, block: B:19:0x0035  */
        public /* synthetic */ void lambda$run$1(final TextView textView, final TextView textView2) {
            Throwable th = null;
            String strPidOf;
            boolean yVar;
            String str = null;
            String str2;
            String str3 = BuildConfig.FLAVOR;
            try {
                AdbManager adbManager = Adb.get(MainActivity.this);
                yVar = Shell.ready(adbManager);
                str = "listening";
                if (yVar) {
                    try {
                        if (!MappingBridge.running()) {
                            strPidOf = MappingBridge.pidOf(adbManager);
                            try {
                                if (MappingBridge.listening(adbManager).isEmpty()) {
                                    str = "nothing is listening";
                                }
                            } catch (Throwable thc) {
                                thc = thc;
                                try {
                                    Trace.swallow("helper.tick", th);
                                    str = BuildConfig.FLAVOR;
                                } catch (Throwable th2) {
                                    MainActivity.this.helperBusy.set(false);
                                    throw th2;
                                }
                            }
                        } else if (MappingBridge.running()) {
                            strPidOf = "(connected)";
                        } else {
                            str = BuildConfig.FLAVOR;
                            strPidOf = str;
                        }
                    } catch (Throwable th3c) {
                        strPidOf = BuildConfig.FLAVOR;
                    }
                } else if (MappingBridge.running()) {
                    strPidOf = "(connected)";
                } else {
                    str = BuildConfig.FLAVOR;
                    strPidOf = str;
                }
            } catch (Throwable th4) {
                strPidOf = BuildConfig.FLAVOR;
                yVar = false;
            }
            boolean zRunning = MappingBridge.running();
            long jCurrentTimeMillis = System.currentTimeMillis();
            if (!zRunning && strPidOf.isEmpty() && yVar && KeepAliveService.wantsBridge(MainActivity.this) && jCurrentTimeMillis - MainActivity.this.lastRearm > 120000) {
                MainActivity.this.lastRearm = jCurrentTimeMillis;
                str2 = "It was wanted and was not running, so it is being started again now.";
                try {
                    MappingBridge.start(MainActivity.this);
                } catch (Throwable th5) {
                    str2 = "Starting it again failed: " + th5.getClass().getSimpleName();
                }
            } else {
                str2 = BuildConfig.FLAVOR;
            }
            String str4 = strPidOf.isEmpty() ? "not running" : "pid " + strPidOf;
            if (str.isEmpty()) {
                str = yVar ? "not read" : "not checked, no adb session";
            }
            String str5 = zRunning ? "yes" : "no";
            if (!str2.isEmpty()) {
                str3 = "\n" + str2;
            }
            final String str6 = "Helper process: " + str4 + "\nPort 47120: " + str + "\nApp connected to it: " + str5 + str3;
            MainActivity.this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$run$0(textView, str6, textView2);
                }
            });
            MainActivity.this.helperBusy.set(false);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$run$0(TextView textView, String str, TextView textView2) {
            textView.setText(str);
            textView2.setText(MappingBridge.running() ? "Connected." : "Not connected.");
            textView2.setTextColor(MappingBridge.running() ? MainActivity.this.ACC : MainActivity.this.WARN);
        }
    }

    void stopUndo() {
        lambda$applyOptNow$6("Stopping and putting the phone back");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda62
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$stopUndo$74();
            }
        }, "stop-undo").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$stopUndo$74() {
        StringBuilder sb = new StringBuilder();
        try {
            stopService(new Intent(this, (Class<?>) HudService.class));
            sb.append("Game plugins stopped. ");
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:577", thc);
        }
        try {
            MappingBridge.stop();
            KeepAliveService.setWantsBridge(this, false);
            sb.append("Mapping bridge stopped. ");
        } catch (Throwable th2) {
            Trace.swallow("MainActivity:578", th2);
        }
        try {
            Background.setOverlayWanted(this, false);
            stopService(new Intent(this, (Class<?>) FpsOverlayService.class));
            sb.append("Overlay stopped. ");
        } catch (Throwable th3c) {
            Trace.swallow("MainActivity:579", th3c);
        }
        AdbManager adbManager = Adb.get(this);
        if (adbManager != null) {
            try {
                sb.append(DisplayTweaks.restoreAll(adbManager, this)).append(' ');
            } catch (Throwable th4) {
                sb.append("Display: ").append(th4.getClass().getSimpleName()).append(' ');
            }
        } else {
            sb.append("Display not changed back: no adb connection. ");
        }
        try {
            sb.append(GameBoost.restoreInput(this)).append(' ');
        } catch (Throwable th5) {
            Trace.swallow("MainActivity:584", th5);
        }
        final String strTrim = sb.toString().trim();
        Activator.log("Stop and undo: " + strTrim);
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda283
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$stopUndo$73(strTrim);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$stopUndo$73(String str) {
        lambda$applyOptNow$6("Done: " + str);
        safeTab(4);
    }

    void mount(final View view, int i) {
        this.currentTab = i;
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setBackgroundColor(this.BG);
        final View viewNavRail = navRail(i);
        linearLayout.addView(viewNavRail, new LinearLayout.LayoutParams(dp(96), -1));
        linearLayout.addView(view, new LinearLayout.LayoutParams(0, -1, 1.0f));
        linearLayout.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda359
            @Override // android.view.View.OnApplyWindowInsetsListener
            public final WindowInsets onApplyWindowInsets(View view2, WindowInsets windowInsets) {
                return MainActivity.this.lambda$mount$75(view, viewNavRail, view2, windowInsets);
            }
        });
        setContentView(linearLayout);
        linearLayout.requestApplyInsets();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ WindowInsets lambda$mount$75(View view, View view2, View view3, WindowInsets windowInsets) {
        Insets insets = windowInsets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        view.setPadding(view.getPaddingLeft(), insets.top, view.getPaddingRight(), insets.bottom);
        view2.setPadding(dp(10), insets.top + dp(14), dp(10), insets.bottom + dp(14));
        return windowInsets;
    }

    View navRail(int i) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(this.night ? -16052974 : this.CARD2);
        int i2 = 10;
        linearLayout.setPadding(dp(10), dp(10), dp(10), dp(10));
        TextView textView = new TextView(this);
        textView.setText("TU");
        textView.setTextSize(15.0f);
        Typeface typeface = null;
        textView.setTypeface(null, 1);
        textView.setTextColor(this.ONACC);
        int i3 = 17;
        textView.setGravity(17);
        int i4 = 14;
        textView.setBackground(round(this.ACC, 14));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(46), dp(46));
        layoutParams.gravity = 1;
        layoutParams.bottomMargin = dp(20);
        linearLayout.addView(textView, layoutParams);
        int[] iArr = {4, 8, 1, 10, 7, 6, 0, 5, 2, 9};
        String[] strArr = {"⌂", "⚡", "◈", "⌨", "◉", "ℹ", "▦", "⚿", "⚙", "≡"};
        String[] strArr2 = {"Home", "Connection", "Gaming", "Keys", "Plugins", "How to", "App Manager", "MDM", "Settings", "LOG"};
        int i5 = 0;
        for (int i6 = 0; i6 < 10; i6++) {
            if (iArr[i6] == i) {
                i5 = i6;
            }
        }
        int i7 = 0;
        while (i7 < i2) {
            final int i8 = iArr[i7];
            boolean z = i7 == i5;
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(1);
            linearLayout2.setGravity(i3);
            linearLayout2.setBackground(round(z ? (this.ACC & 16777215) | 570425344 : 0, i4));
            TextView textView2 = new TextView(this);
            textView2.setText(strArr[i7]);
            textView2.setTextSize(19.0f);
            textView2.setGravity(i3);
            textView2.setTextColor(z ? this.ACC : this.SUB);
            TextView textView3 = new TextView(this);
            textView3.setText(strArr2[i7]);
            textView3.setTextSize(this.textScale * 10.0f);
            textView3.setGravity(i3);
            textView3.setTextColor(z ? this.ACC : this.SUB);
            if (z) {
                textView3.setTypeface(typeface, 1);
            }
            linearLayout2.addView(textView2, new LinearLayout.LayoutParams(-1, 0, 1.0f));
            linearLayout2.addView(textView3, new LinearLayout.LayoutParams(-1, -2));
            linearLayout2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda95
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$navRail$76(i8, view);
                }
            });
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(62));
            layoutParams2.bottomMargin = dp(6);
            linearLayout.addView(linearLayout2, layoutParams2);
            i7++;
            i2 = 10;
            typeface = null;
            i3 = 17;
            i4 = 14;
        }
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(this.night ? -16052974 : this.CARD2);
        scrollView.setFillViewport(true);
        scrollView.addView(linearLayout);
        return scrollView;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$navRail$76(int i, View view) {
        safeTab(i);
    }

    void safeTab(int i) {
        Throwable th = null;
        LAST_SECTION = tabName(i);
        try {
            if (i == 4) {
                showHome();
            } else if (i == 8) {
                showConnect();
            } else if (i == 0) {
                showApps();
            } else if (i == 5) {
                showMdm();
            } else if (i == 1) {
                showGaming();
            } else if (i == 2) {
                showSettings();
            } else if (i == 6) {
                showHowTo();
            } else if (i == 7) {
                showPlugins();
            } else if (i == 10) {
                showKeys();
            } else if (i == 9) {
                showLog();
            } else {
                showCatalog();
            }
            this.shownSig = stateSig();
        } catch (Throwable thc) {
            Activator.log("Section " + tabName(i) + " failed: " + String.valueOf(thc));
            showSectionError(i, th);
        }
    }

    String tabName(int i) {
        return (i < 0 || i >= TAB_NAMES.length) ? String.valueOf(i) : TAB_NAMES[i];
    }

    void showSectionError(int i, Throwable th) {
        try {
            StringWriter stringWriter = new StringWriter();
            th.printStackTrace(new PrintWriter(stringWriter));
            final String string = stringWriter.toString();
            try {
                CrashLog.write(this, Thread.currentThread(), th);
            } catch (Throwable th2) {
                Trace.swallow("MainActivity:715", th2);
            }
            ScrollView scrollView = new ScrollView(this);
            scrollView.setBackgroundColor(this.BG);
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(1);
            linearLayout.setPadding(dp(18), dp(20), dp(18), dp(24));
            scrollView.addView(linearLayout);
            LinearLayout linearLayout2 = this.root;
            this.root = linearLayout;
            LinearLayout linearLayoutCard = card("This section could not open", "The app stayed open. The details are below; copy them and send them.");
            ((TextView) linearLayoutCard.getChildAt(0)).setTextColor(this.WARN);
            linearLayoutCard.addView(text(th.getClass().getSimpleName() + ": " + th.getMessage(), 13, true), lp(8));
            TextView textViewText = text(string, 11, false);
            textViewText.setTypeface(Typeface.MONOSPACE);
            textViewText.setTextIsSelectable(true);
            textViewText.setBackground(round(this.BG, 12));
            textViewText.setPadding(dp(12), dp(12), dp(12), dp(12));
            linearLayoutCard.addView(textViewText, lp(10));
            linearLayoutCard.addView(sbtn("Copy details", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda333
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$showSectionError$77(string, view);
                }
            }), lp(10));
            this.root = linearLayout2;
            mount(scrollView, i);
        } catch (Throwable th3c) {
            lambda$applyOptNow$6("Could not show the error: " + th3c.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSectionError$77(String str, View view) {
        copy("crash", str);
    }

    void keepScroll(final ScrollView scrollView, final int i) {
        if (scrollView == null || i <= 0) {
            return;
        }
        scrollView.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda288
            @Override // java.lang.Runnable
            public final void run() {
                scrollView.scrollTo(0, i);
            }
        });
        scrollView.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda289
            @Override // java.lang.Runnable
            public final void run() {
                scrollView.scrollTo(0, i);
            }
        }, 60L);
        scrollView.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda290
            @Override // java.lang.Runnable
            public final void run() {
                scrollView.scrollTo(0, i);
            }
        }, 200L);
    }

    ScrollView tabPage(String str, int i) {
        this.onHome = true;
        int scrollY = 0;
        this.boostScreen = false;
        Activator.listener = null;
        Activator.pairedListener = null;
        applyBars();
        if (this.tabSv != null && this.tabSvTab == i) {
            scrollY = this.tabSv.getScrollY();
        }
        this.lastPageTitle = null;
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(this.BG);
        this.tabSv = scrollView;
        this.tabSvTab = i;
        keepScroll(scrollView, scrollY);
        this.root = new LinearLayout(this);
        this.root.setOrientation(1);
        this.root.setPadding(dp(18), dp(20), dp(18), dp(26));
        scrollView.addView(this.root);
        mount(scrollView, i);
        return scrollView;
    }

    void showOwnerGuide() {
        this.onHome = false;
        this.boostScreen = false;
        Activator.listener = null;
        Activator.pairedListener = null;
        applyBars();
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(this.BG);
        this.root = new LinearLayout(this);
        this.root.setOrientation(1);
        this.root.setPadding(dp(18), dp(20), dp(18), dp(26));
        scrollView.addView(this.root);
        Button buttonSbtn = sbtn("← Back", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda43
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showOwnerGuide$81(view);
            }
        });
        buttonSbtn.setTextSize(12.0f);
        this.root.addView(buttonSbtn, new LinearLayout.LayoutParams(-2, -2));
        this.root.addView(text("Device owner", 26, true));
        TextView textViewText = text(isOwner() ? "This app IS device owner on this tablet." : "This app is NOT device owner on this tablet.", 14, true);
        textViewText.setTextColor(isOwner() ? this.ACC : this.WARN);
        this.root.addView(textViewText, lp(8));
        this.root.addView(text("Device owner is the one thing that lets the app lock the tablet, block setting changes and set values a normal app cannot. Nothing in this app pretends to have it: every screen asks Android and prints the answer.", 12, false), lp(8));
        section("Route 1: the adb command");
        LinearLayout linearLayoutCard = card("On a freshly reset tablet with no accounts added", "From a computer with adb, tablet connected, USB debugging on.");
        final TextView textViewText2 = text("adb install -r TAB_UNLOCKER_MDM.apk\nadb shell dpm set-device-owner com.tb.factoryreset/.AdminReceiver", 12, false);
        textViewText2.setTypeface(Typeface.MONOSPACE);
        textViewText2.setTextIsSelectable(true);
        textViewText2.setBackground(round(this.BG, 12));
        textViewText2.setPadding(dp(12), dp(12), dp(12), dp(12));
        linearLayoutCard.addView(textViewText2, lp(8));
        linearLayoutCard.addView(btn("Copy the command", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda44
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showOwnerGuide$82(textViewText2, view);
            }
        }), lp(8));
        linearLayoutCard.addView(text("If it answers \"already set-up\" or \"not allowed\": the tablet has been through the setup wizard already, or a Google account was added. Factory reset it, finish the welcome screens without signing in to any account, install the APK and run the command again. This is the usual reason it refuses.", 12, false), lp(8));
        section("Route 2: QR provisioning from the setup wizard");
        LinearLayout linearLayoutCard2 = card("After a factory reset, on the welcome screen", "Tap the welcome screen six times with one finger, or join a Wi-Fi network and tap the QR button, and the wizard opens its QR scanner. Then scan the payload below as a QR code.");
        final TextView textViewText3 = text(ownerPayload(), 11, false);
        textViewText3.setTypeface(Typeface.MONOSPACE);
        textViewText3.setTextIsSelectable(true);
        textViewText3.setBackground(round(this.BG, 12));
        textViewText3.setPadding(dp(12), dp(12), dp(12), dp(12));
        linearLayoutCard2.addView(textViewText3, lp(8));
        linearLayoutCard2.addView(btn("Copy the payload", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda45
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showOwnerGuide$83(textViewText3, view);
            }
        }), lp(8));
        linearLayoutCard2.addView(text("Two values in it are about the file itself and cannot be written in advance:\n- DOWNLOAD_LOCATION: a link to the APK. Android downloads it during provisioning, so it must be a link the tablet can open without a login.\n- PACKAGE_CHECKSUM: the SHA-256 of that exact APK, base64url. On a computer: openssl dgst -sha256 -binary TAB_UNLOCKER_MDM.apk | base64, then replace + with - and / with _, and drop the = at the end.\nThe signature checksum below is fixed: it is this app's signing certificate, so every build of this app matches it.", 12, false), lp(8));
        this.root.addView(text("Both routes end the same way: the tablet shows a work profile badge, and this screen turns green saying the app is device owner. Nothing else in the app needs it.", 12, false), lp(10));
        mount(scrollView, this.currentTab);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showOwnerGuide$81(View view) {
        lambda$onCreate$0();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showOwnerGuide$82(TextView textView, View view) {
        copy("device owner command", textView.getText().toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showOwnerGuide$83(TextView textView, View view) {
        copy("provisioning payload", textView.getText().toString());
    }

    String ownerPayload() {
        return "{\n  \"android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME\": \"com.tb.factoryreset/.AdminReceiver\",\n  \"android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION\": \"https://YOUR-LINK-TO/TAB_UNLOCKER_MDM.apk\",\n  \"android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_CHECKSUM\": \"BASE64URL_SHA256_OF_THAT_APK\",\n  \"android.app.extra.PROVISIONING_DEVICE_ADMIN_SIGNATURE_CHECKSUM\": \"Sn2Ie76ilkezNNRRyR-VqCDo_sgzfYdFIRld2EbRAhI\",\n  \"android.app.extra.PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED\": true,\n  \"android.app.extra.PROVISIONING_SKIP_ENCRYPTION\": true\n}";
    }

    void askFaith(boolean z) {
        if (this.faithShowing) {
            return;
        }
        if (z || !(Faith.asked(this) || Kiosk.ENGAGED)) {
            final Dialog dialog = new Dialog(this);
            try {
                dialog.requestWindowFeature(1);
            } catch (Throwable thc) {
                Trace.swallow("MainActivity:824", thc);
            }
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(1);
            linearLayout.setBackgroundColor(this.CARD);
            linearLayout.setPadding(dp(30), dp(26), dp(30), dp(22));
            TextView textView = new TextView(this);
            textView.setText("Your religion?");
            textView.setTextSize(this.textScale * 28.0f);
            textView.setTextColor(this.TXT);
            textView.setTypeface(null, 1);
            linearLayout.addView(textView);
            TextView textView2 = new TextView(this);
            textView2.setText("Muslim turns on prayer-time reminders and the spoken salawat every three hours. Any other answer, or skip, schedules nothing. You can change this later in Settings.");
            textView2.setTextSize(this.textScale * 17.0f);
            textView2.setTextColor(this.SUB);
            textView2.setLineSpacing(dp(5), 1.2f);
            textView2.setPadding(0, dp(12), 0, dp(18));
            linearLayout.addView(textView2);
            ScrollView scrollView = new ScrollView(this);
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(1);
            scrollView.addView(linearLayout2);
            for (int i = 0; i < Faith.LABELS.length; i++) {
                TextView textView3 = new TextView(this);
                textView3.setText(Faith.LABELS[i]);
                textView3.setTextSize(this.textScale * 21.0f);
                textView3.setTextColor(this.TXT);
                textView3.setGravity(16);
                textView3.setBackground(round(this.BG, 16));
                textView3.setPadding(dp(24), dp(20), dp(24), dp(20));
                textView3.setMinHeight(dp(68));
                final int iF = i;
                textView3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda79
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.lambda$askFaith$84(iF, dialog, view);
                    }
                });
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
                layoutParams.bottomMargin = dp(12);
                linearLayout2.addView(textView3, layoutParams);
            }
            linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
            this.faithShowing = true;
            dialog.setOnDismissListener(new DialogInterface.OnDismissListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda80
                @Override // android.content.DialogInterface.OnDismissListener
                public final void onDismiss(DialogInterface dialogInterface) {
                    MainActivity.this.lambda$askFaith$85(dialogInterface);
                }
            });
            dialog.setContentView(linearLayout);
            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(this.CARD));
                window.setLayout((int) (((double) getResources().getDisplayMetrics().widthPixels) * 0.66d), (int) (((double) getResources().getDisplayMetrics().heightPixels) * 0.82d));
            }
            dialog.show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$askFaith$84(int i, Dialog dialog, View view) {
        Faith.set(this, Faith.KEYS[i]);
        Reminder.reschedule(this);
        lambda$applyOptNow$6(Faith.describe(this));
        try {
            dialog.dismiss();
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:863", thc);
        }
        try {
            safeTab(this.currentTab);
        } catch (Throwable th2) {
            Trace.swallow("MainActivity:864", th2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$askFaith$85(DialogInterface dialogInterface) {
        this.faithShowing = false;
    }

    void pickCity(final TextView textView) {
        new AlertDialog.Builder(this).setTitle("Prayer times follow").setItems(Prayer.CITIES, new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda296
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.lambda$pickCity$86(textView, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pickCity$86(TextView textView, DialogInterface dialogInterface, int i) {
        Prayer.setCity(this, i);
        Reminder.reschedule(this);
        if (textView != null) {
            textView.setText(prayerLine());
        }
    }

    String prayerLine() {
        String str;
        String str2 = Faith.describe(this) + "\n";
        if (!Faith.isMuslim(this)) {
            return str2 + "Prayer times and the salawat stay off.";
        }
        int[] iArr = Prayer.today(this);
        StringBuilder sb = new StringBuilder(str2);
        for (int i = 0; i < 5; i++) {
            sb.append(Prayer.NAMES[i]).append(" ").append(Prayer.hhmm(iArr[i]));
            if (i < 4) {
                sb.append("   ");
            }
        }
        sb.append("\nTimes follow ").append(Prayer.placeName(this)).append(", worked out on the phone with no internet.");
        if (Reminder.exactAllowed(this)) {
            str = "\nAlarms: exact.";
        } else {
            str = "\nAlarms: Android has not allowed exact alarms for this app, so a reminder can arrive a few minutes late. Android's own Alarms and reminders screen allows it.";
        }
        sb.append(str);
        return sb.toString();
    }

    void showSettings() {
        String str;
        String str2;
        tabPage("Settings", 2);
        this.root.addView(text("Settings", 26, true));
        final boolean zIsOwner = isOwner();
        TextView textViewText = text(zIsOwner ? "Device Owner: active" : "Device Owner: not active", 13, true);
        textViewText.setTextColor(zIsOwner ? this.ACC : this.WARN);
        textViewText.setBackground(round(this.CARD, 14));
        textViewText.setPadding(dp(14), dp(10), dp(14), dp(10));
        this.root.addView(textViewText, lp(14));
        this.root.addView(sbtn("How to make this app device owner", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda103
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showSettings$87(view);
            }
        }), lp(8));
        this.root.addView(sbtn("Contact group on WhatsApp", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda111
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showSettings$88(view);
            }
        }), lp(8));
        section("Updates");
        LinearLayout linearLayoutCard = card("Updates", "The app updates itself: it checks when it opens and installs a newer version only if the file is verified as this app.");
        String strInstalledName = Updater.installedName(this);
        long jInstalledCode = Updater.installedCode(this);
        if (Updater.lastLine.isEmpty()) {
            str = BuildConfig.FLAVOR;
        } else {
            str = "\n" + Updater.lastLine;
        }
        TextView textViewText2 = text("Installed: " + strInstalledName + " (versionCode " + jInstalledCode + ")" + str, 12, false);
        textViewText2.setTypeface(Typeface.MONOSPACE);
        textViewText2.setTextIsSelectable(true);
        linearLayoutCard.addView(textViewText2, lp(6));
        section("Activation");
        LinearLayout linearLayoutCard2 = card("Pair and activate", "Phone-only activation over Wireless debugging. Pair once, then ACTIVATE; the app keeps the pairing.");
        linearLayoutCard2.addView(text(Activator.isPaired(this) ? "Pairing: paired." : "Pairing: not paired yet.", 13, false), lp(6));
        TextView textViewText3 = text(wirelessLine(), 12, false);
        textViewText3.setTextColor(Wireless.isOn(this) ? this.TXT : this.WARN);
        linearLayoutCard2.addView(textViewText3, lp(4));
        TextView textViewText4 = text(wirelessPermLine(), 12, false);
        textViewText4.setTextColor(this.SUB);
        linearLayoutCard2.addView(textViewText4, lp(4));
        linearLayoutCard2.addView(text("The adb session, the pairing and the permissions are in the Connection section; this card only runs activation.", 12, false), lp(14));
        linearLayoutCard2.addView(btn("Activate on this phone (no computer)", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda112
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showSettings$89(view);
            }
        }), lp(12));
        linearLayoutCard2.addView(sbtn("Connection: pairing, session and permissions", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda113
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showSettings$90(view);
            }
        }), lp(8));
        section("Device");
        LinearLayout linearLayoutCard3 = card("Secure Charge", "Blocks USB data while charging. Use it on public chargers or other people's PCs.");
        this.target = linearLayoutCard3;
        if (Build.VERSION.SDK_INT >= 31) {
            Switch switchSw = sw("Block USB data");
            if (zIsOwner) {
                try {
                    switchSw.setChecked(!this.dpm.isUsbDataSignalingEnabled());
                } catch (Exception e) {
                    Trace.swallow("MainActivity:958", e);
                }
            }
            switchSw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda114
                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                    MainActivity.this.lambda$showSettings$91(compoundButton, z);
                }
            });
            linearLayoutCard3.addView(switchSw);
        } else {
            addRestrictionSwitch("Block USB file transfer", "no_usb_file_transfer");
        }
        LinearLayout linearLayoutCard4 = card("Device restrictions", null);
        this.target = linearLayoutCard4;
        addRestrictionSwitch("Block USB file transfer", "no_usb_file_transfer");
        addRestrictionSwitch("Block Bluetooth", "no_bluetooth");
        addRestrictionSwitch("Block installing unknown apps", "no_install_unknown_sources");
        addRestrictionSwitch("Block changing wallpaper", "no_set_wallpaper");
        addRestrictionSwitch("Block safe mode", "no_safe_boot");
        addRestrictionSwitch("Block factory reset from Settings", "no_factory_reset");
        addRestrictionSwitch("Block Wi-Fi changes", "no_config_wifi");
        Switch switchSw2 = sw("Disable camera");
        if (zIsOwner) {
            try {
                switchSw2.setChecked(this.dpm.getCameraDisabled(this.admin));
            } catch (Throwable thc) {
                Trace.swallow("MainActivity:981", thc);
            }
        }
        switchSw2.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda115
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.lambda$showSettings$92(compoundButton, z);
            }
        });
        linearLayoutCard4.addView(switchSw2);
        Switch switchSw3 = sw("Block screen capture");
        if (zIsOwner) {
            try {
                switchSw3.setChecked(this.dpm.getScreenCaptureDisabled(this.admin));
            } catch (Throwable th2) {
                Trace.swallow("MainActivity:988", th2);
            }
        }
        switchSw3.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda116
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.lambda$showSettings$93(compoundButton, z);
            }
        });
        linearLayoutCard4.addView(switchSw3);
        section("Religion");
        LinearLayout linearLayoutCard5 = card("Religion and prayer times", "Only the Muslim answer schedules anything. Any other answer, or skip, schedules nothing.");
        final TextView textViewText5 = text(prayerLine(), 12, false);
        textViewText5.setTextColor(this.SUB);
        linearLayoutCard5.addView(textViewText5, lp(8));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams2.leftMargin = dp(8);
        linearLayout.addView(btn("Change the answer", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda117
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showSettings$95(textViewText5, view);
            }
        }), layoutParams);
        linearLayout.addView(sbtn("City", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda118
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showSettings$96(textViewText5, view);
            }
        }), layoutParams2);
        linearLayoutCard5.addView(linearLayout, lp(10));
        section("Background");
        LinearLayout linearLayoutCard6 = card("Keep working in the background", "One quiet notification, and the app puts back what the system drops: the keyboard and mouse bridge and the game plugins. It never starts a game by itself and never changes a setting on its own.");
        final TextView textViewText6 = text(backgroundText(), 12, false);
        linearLayoutCard6.addView(textViewText6, lp(8));
        Switch r5 = new Switch(this);
        r5.setText("Run in the background");
        r5.setTextColor(this.TXT);
        r5.setTextSize(14.0f);
        r5.setChecked(KeepAliveService.on(this));
        r5.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda119
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.lambda$showSettings$98(textViewText6, compoundButton, z);
            }
        });
        linearLayoutCard6.addView(r5, lp(10));
        if (KeepAliveService.batteryFree(this)) {
            str2 = "Battery: allowed. Android will not freeze the app in the background.";
        } else {
            str2 = "Battery: not allowed yet. Press Battery on the Connection screen to allow it.";
        }
        linearLayoutCard6.addView(text(str2, 12, false), lp(8));
        linearLayoutCard6.addView(text("Android may still close a background app on a long gaming session. The exemption is what stops that, and it is one tap in the system dialog.", 11, false), lp(10));
        section("App");
        this.root.addView(sbtn("Appearance: theme, accent, text size", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda104
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showSettings$99(view);
            }
        }), lp(8));
        this.root.addView(sbtn("Device info", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda105
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showSettings$100(view);
            }
        }), lp(8));
        this.root.addView(sbtn("What this app can and cannot do", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda106
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showSettings$101(view);
            }
        }), lp(8));
        this.root.addView(sbtn("Licenses and libraries", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda107
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showSettings$102(view);
            }
        }), lp(8));
        section("Remove");
        LinearLayout linearLayoutCard7 = card("Release", "Clears all restrictions and unfreezes apps. Nothing is wiped. It runs in the background and reports each step here as it goes, so the screen never freezes and a refusal never closes the app.");
        final TextView textViewText7 = text(BuildConfig.FLAVOR, 12, false);
        textViewText7.setTypeface(Typeface.MONOSPACE);
        textViewText7.setTextIsSelectable(true);
        Button buttonBtn = btn("Release Device Owner", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda108
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showSettings$104(zIsOwner, textViewText7, view);
            }
        });
        buttonBtn.setBackground(pressable(-2729382, 14, 1090519039));
        buttonBtn.setTextColor(-1);
        if (!zIsOwner) {
            buttonBtn.setAlpha(0.45f);
        }
        linearLayoutCard7.addView(buttonBtn, lp(8));
        linearLayoutCard7.addView(textViewText7, lp(10));
        section("Saved settings");
        LinearLayout linearLayoutCard8 = card("Saved settings", "Every setting is written to this app's own storage the moment you change it, and written straight to disk so a closed app cannot lose it. This shows what is on disk right now, so a setting that does not survive a restart can be proved instead of guessed. Switches that need Device Owner stay off until ACTIVATE succeeds; nothing you set is thrown away.");
        final TextView textViewText8 = text(Persistence.report(this), 11, false);
        textViewText8.setTypeface(Typeface.MONOSPACE);
        textViewText8.setTextIsSelectable(true);
        linearLayoutCard8.addView(textViewText8, lp(8));
        final TextView textViewText9 = text(BuildConfig.FLAVOR, 12, false);
        linearLayoutCard8.addView(btn("Check saving now", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda109
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showSettings$105(textViewText9, textViewText8, view);
            }
        }), lp(10));
        linearLayoutCard8.addView(textViewText9, lp(6));
        linearLayoutCard8.addView(sbtn("Copy this report", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda110
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showSettings$106(view);
            }
        }), lp(8));
        TextView textViewText10 = text("Version " + versionName() + "  ·  runs on this phone only", 11, false);
        textViewText10.setGravity(17);
        textViewText10.setPadding(0, dp(22), 0, 0);
        this.root.addView(textViewText10);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$87(View view) {
        showOwnerGuide();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$88(View view) {
        try {
            Intent intent = new Intent("android.intent.action.VIEW", Uri.parse("https://chat.whatsapp.com/Ko4ou7Yhri89veHyLR9NRS?s=cl&p=a&iam=2"));
            intent.addFlags(268435456);
            startActivity(intent);
        } catch (Throwable thc) {
            try {
                ((ClipboardManager) getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText("contact group", "https://chat.whatsapp.com/Ko4ou7Yhri89veHyLR9NRS?s=cl&p=a&iam=2"));
                lambda$applyOptNow$6("Could not open it. The link is copied.");
            } catch (Throwable th2) {
                lambda$applyOptNow$6("Could not open the link");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$89(View view) {
        showAuto();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$90(View view) {
        safeTab(8);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$91(CompoundButton compoundButton, boolean z) {
        try {
            if (this.dpm.canUsbDataSignalingBeDisabled()) {
                this.dpm.setUsbDataSignalingEnabled(z ? false : true);
                setRestriction("no_usb_file_transfer", z);
            } else {
                lambda$applyOptNow$6("This phone cannot block USB data");
                compoundButton.setChecked(false);
            }
        } catch (Exception e) {
            lambda$applyOptNow$6("Failed: " + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$92(CompoundButton compoundButton, boolean z) {
        try {
            this.dpm.setCameraDisabled(this.admin, z);
        } catch (Throwable thc) {
            lambda$applyOptNow$6("The phone refused: " + thc.getMessage());
            compoundButton.setChecked(!z);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$93(CompoundButton compoundButton, boolean z) {
        try {
            this.dpm.setScreenCaptureDisabled(this.admin, z);
        } catch (Throwable thc) {
            lambda$applyOptNow$6("The phone refused: " + thc.getMessage());
            compoundButton.setChecked(!z);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$94(TextView textView) {
        textView.setText(prayerLine());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$95(final TextView textView, View view) {
        askFaith(true);
        textView.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda100
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showSettings$94(textView);
            }
        }, 800L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$96(TextView textView, View view) {
        pickCity(textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$98(final TextView textView, CompoundButton compoundButton, boolean z) {
        KeepAliveService.setOn(this, z);
        if (z) {
            startKeepAlive();
        } else {
            stopKeepAlive();
        }
        this.ui.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda267
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showSettings$97(textView);
            }
        }, 700L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$97(TextView textView) {
        textView.setText(backgroundText());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$99(View view) {
        showAppearance();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$100(View view) {
        showInfo();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$101(View view) {
        showCaps();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$102(View view) {
        showLicenses();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$104(boolean z, final TextView textView, View view) {
        if (z) {
            dlg().setTitle("Release Device Owner?").setMessage("All restrictions are cleared and frozen apps are restored. Nothing is wiped.").setPositiveButton("Release", new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda287
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    MainActivity.this.lambda$showSettings$103(textView, dialogInterface, i);
                }
            }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
        } else {
            needActivation();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$103(TextView textView, DialogInterface dialogInterface, int i) {
        releaseOwner(textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$105(TextView textView, TextView textView2, View view) {
        String strProbe = Persistence.probe(this);
        textView.setText(strProbe);
        textView.setTextColor(strProbe.startsWith("Saving works") ? this.ACC : this.WARN);
        textView2.setText(Persistence.report(this));
        Activator.log("Saved settings check: " + strProbe);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showSettings$106(View view) {
        copy("saved settings", Persistence.report(this));
    }

    void showLicenses() {
        page("Licenses and libraries");
        card("This app", "Written for this phone. No analytics, no advertising, no account, no server of its own.").addView(text("The app is local only. Its only network use is the APPS catalog: it downloads the catalog file and the APKs from the address you set, over https. Nothing else leaves the phone.", 13, false), lp(8));
        card("Libraries", null).addView(text("libadb-android 3.1.1 (Apache-2.0): talks to this phone's own adb over Wireless debugging.\nspake2-android 2.2.1 (Apache-2.0): the pairing handshake.\nConscrypt 2.5.3 (Apache-2.0): TLS for that connection.\nBouncy Castle bcprov 1.81 (MIT): certificate support.\nNo AndroidX, no Gradle.", 12, false), lp(8));
    }

    void showCatalog() {
        tabPage("APPS", 3);
        this.root.addView(text("APPS", 26, true));
        this.root.addView(text("A catalog of apps you can download and install. You choose the address; the app only reads from it.", 13, false), lp(6));
        LinearLayout linearLayoutCard = card("Catalog address", "A JSON file over https. Leave it empty and this screen stays empty.");
        final EditText editTextField = field("https://example.com/apps.json", false);
        editTextField.setText(Catalog.url(this));
        linearLayoutCard.addView(editTextField, lp(10));
        final TextView textViewText = text(Catalog.url(this).isEmpty() ? "No address set yet." : "Address saved.", 12, false);
        textViewText.setTextColor(this.SUB);
        linearLayoutCard.addView(btn("Save address", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda86
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showCatalog$107(editTextField, textViewText, view);
            }
        }), lp(12));
        linearLayoutCard.addView(btn("Load catalog", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda87
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showCatalog$108(editTextField, textViewText, view);
            }
        }), lp(8));
        linearLayoutCard.addView(textViewText, lp(10));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        this.catalogHost = linearLayout;
        this.root.addView(linearLayout, lp(6));
        TextView textViewText2 = text("Nothing to show yet.\n\nSet the catalog address above and tap Load catalog. The address is a JSON list; the format is written below.", 13, false);
        textViewText2.setGravity(17);
        textViewText2.setPadding(dp(10), dp(30), dp(10), dp(30));
        linearLayout.addView(textViewText2);
        LinearLayout linearLayoutCard2 = card("Catalog format", "One JSON array, one object per app. Only these fields are used.");
        TextView textViewText3 = text("[\n  {\n    \"name\": \"App name\",\n    \"version\": \"1.2\",\n    \"url\": \"https://your-host/app.apk\",\n    \"sha256\": \"the sha-256 of that exact file\",\n    \"icon\": \"https://your-host/icon.png\"\n  }\n]", 12, true);
        textViewText3.setTypeface(Typeface.MONOSPACE);
        textViewText3.setTextIsSelectable(true);
        textViewText3.setBackground(round(this.BG, 12));
        textViewText3.setPadding(dp(12), dp(12), dp(12), dp(12));
        linearLayoutCard2.addView(textViewText3, lp(10));
        linearLayoutCard2.addView(text("The sha-256 is required: the app refuses to install a file whose hash does not match. Addresses must start with https:// and the APK must be served over https too. \"icon\" is optional and only used when it is an https address. Installs always go through Android's own confirmation prompt; nothing is installed silently.", 12, false), lp(10));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showCatalog$107(EditText editText, TextView textView, View view) {
        Catalog.setUrl(this, editText.getText().toString());
        textView.setText("Address saved.");
        lambda$applyOptNow$6("Saved");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showCatalog$108(EditText editText, TextView textView, View view) {
        Catalog.setUrl(this, editText.getText().toString());
        loadCatalog(textView);
    }

    void loadCatalog(final TextView textView) {
        final String strUrl = Catalog.url(this);
        if (strUrl.isEmpty()) {
            textView.setText("No address set yet.");
        } else if (!Catalog.isHttps(strUrl)) {
            textView.setText("The address must start with https://");
        } else {
            textView.setText("Loading " + strUrl + " ...");
            new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda299
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$loadCatalog$110(strUrl, textView);
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadCatalog$110(String str, final TextView textView) {
        String str2;
        List<Catalog.Item> list = null;
        try {
            list = Catalog.parse(Catalog.fetch(str));
            if (list.isEmpty()) {
                str2 = "The catalog loaded but has no apps in it.";
            } else {
                str2 = list.size() + " app" + (list.size() == 1 ? BuildConfig.FLAVOR : "s") + " in the catalog.";
            }
        } catch (Throwable thc) {
            str2 = "Could not load the catalog: " + (thc.getMessage() == null ? thc.getClass().getSimpleName() : thc.getMessage());
        }
        final List<Catalog.Item> listF = list;
        final String str2F = str2;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda55
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$loadCatalog$109(textView, str2F, listF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadCatalog$109(TextView textView, String str, List list) {
        textView.setText(str);
        if (list != null) {
            renderCatalog(list);
        }
    }

    void renderCatalog(List<Catalog.Item> list) {
        showCatalog();
        LinearLayout linearLayout = this.catalogHost;
        if (linearLayout == null) {
            return;
        }
        linearLayout.removeAllViews();
        if (list.isEmpty()) {
            TextView textViewText = text("The catalog has no apps in it yet.", 13, false);
            textViewText.setPadding(dp(10), dp(20), dp(10), dp(20));
            linearLayout.addView(textViewText);
            return;
        }
        for (final Catalog.Item item : list) {
            LinearLayout linearLayoutCard = card(item.name, (item.version.isEmpty() ? BuildConfig.FLAVOR : "version " + item.version + "  ·  ") + item.url);
            if (item.problem != null) {
                TextView textViewText2 = text("Cannot install: " + item.problem, 12, false);
                textViewText2.setTextColor(this.WARN);
                linearLayoutCard.addView(textViewText2, lp(8));
            } else {
                final TextView textViewText3 = text(BuildConfig.FLAVOR, 12, false);
                linearLayoutCard.addView(btn("Download and install", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda356
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.lambda$renderCatalog$111(item, textViewText3, view);
                    }
                }), lp(10));
                linearLayoutCard.addView(textViewText3, lp(8));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderCatalog$111(Catalog.Item item, TextView textView, View view) {
        installItem(item, textView);
    }

    void installItem(final Catalog.Item item, final TextView textView) {
        textView.setText("Downloading ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda235
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$installItem$114(item, textView);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$installItem$114(Catalog.Item item, final TextView textView) {
        try {
            File file = new File(getCacheDir(), "catalog");
            if (!file.exists()) {
                file.mkdirs();
            }
            File file2 = new File(file, item.name.replaceAll("[^A-Za-z0-9._-]", "_") + ".apk");
            Catalog.download(item.url, file2, item.sha256);
            this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda120
                @Override // java.lang.Runnable
                public final void run() {
                    textView.setText("SHA-256 matches. Opening Android's installer ...");
                }
            });
            Catalog.install(this, file2, item.name);
        } catch (Throwable thc) {
            final String str = "Not installed: " + (thc.getMessage() == null ? thc.getClass().getSimpleName() : thc.getMessage());
            this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda121
                @Override // java.lang.Runnable
                public final void run() {
                    textView.setText(str);
                }
            });
        }
    }

    void showAppearance() {
        this.dMode = null;
        this.dTheme = null;
        this.dScale = null;
        renderAppearance0();
    }

    void renderAppearance() {
        final int scrollY = this.pageSv != null ? this.pageSv.getScrollY() : 0;
        renderAppearance0();
        final ScrollView scrollView = this.pageSv;
        if (scrollView == null || scrollY <= 0) {
            return;
        }
        scrollView.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda93
            @Override // java.lang.Runnable
            public final void run() {
                scrollView.scrollTo(0, scrollY);
            }
        });
        scrollView.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda94
            @Override // java.lang.Runnable
            public final void run() {
                scrollView.scrollTo(0, scrollY);
            }
        }, 60L);
    }

    boolean appearanceDirty() {
        return (this.dMode == null && this.dTheme == null && this.dScale == null) ? false : true;
    }

    void renderAppearance0() {
        float f;
        int i;
        boolean z;
        String strMode = this.dMode != null ? this.dMode : Theme.mode(this);
        String strTheme = this.dTheme != null ? this.dTheme : Theme.theme(this);
        float fFloatValue = this.dScale != null ? this.dScale.floatValue() : Theme.textScale(this);
        page("Appearance");
        this.root.addView(text("Colours and text size for this app only. Pick as many as you like: nothing changes on the phone and nothing is saved until you press Save.", 13, false), lp(4));
        LinearLayout linearLayoutCard = card("Light or dark", "Follow the phone, or always light or always dark.");
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        int i2 = 0;
        while (true) {
            f = 1.0f;
            if (i2 >= Theme.MODES.length) {
                break;
            }
            final String str = Theme.MODES[i2];
            Button buttonBtn = strMode.equals(str) ? btn(Theme.MODE_NAMES[i2], new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda348
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$renderAppearance0$117(str, view);
                }
            }) : sbtn(Theme.MODE_NAMES[i2], new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda349
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$renderAppearance0$118(str, view);
                }
            });
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            if (i2 > 0) {
                layoutParams.leftMargin = dp(8);
            }
            linearLayout.addView(buttonBtn, layoutParams);
            i2++;
        }
        linearLayoutCard.addView(linearLayout, lp(12));
        LinearLayout linearLayoutCard2 = card("Theme", "Twenty palettes. Each one changes the background, the cards, the text tone and the action colour together.");
        LinearLayout linearLayout2 = null;
        int i3 = 0;
        while (true) {
            if (i3 >= Theme.THEMES.length) {
                break;
            }
            if (i3 % 4 == 0) {
                linearLayout2 = new LinearLayout(this);
                linearLayout2.setOrientation(0);
                linearLayoutCard2.addView(linearLayout2, lp(6));
            }
            final String str2 = Theme.THEMES[i3];
            boolean zEquals = strTheme.equals(str2);
            Theme.Palette palettePaletteFor = Theme.paletteFor(str2, true);
            Button button = new Button(this);
            button.setText(Theme.THEME_NAMES[i3]);
            button.setAllCaps(false);
            button.setTextSize(11.0f);
            button.setTextColor(palettePaletteFor.onacc);
            GradientDrawable gradientDrawableRound = round(palettePaletteFor.acc, 12);
            if (zEquals) {
                gradientDrawableRound.setStroke(dp(3), this.TXT);
            }
            button.setBackground(gradientDrawableRound);
            button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda350
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$renderAppearance0$119(str2, view);
                }
            });
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, dp(42), 1.0f);
            layoutParams2.leftMargin = dp(5);
            layoutParams2.rightMargin = dp(5);
            layoutParams2.topMargin = dp(4);
            linearLayout2.addView(button, layoutParams2);
            i3++;
        }
        linearLayoutCard2.addView(text("Selected: " + Theme.name(strTheme) + (this.dTheme != null ? " (not saved yet)" : BuildConfig.FLAVOR) + ". The in-game crosshair can follow this colour too.", 12, false), lp(10));
        LinearLayout linearLayoutCard3 = card("Text size", "Makes every screen easier to read.");
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        String[] strArr = {"Normal", "Large", "Larger"};
        float[] fArr = {1.0f, 1.12f, 1.26f};
        int i4 = 0;
        for (i = 3; i4 < i; i = 3) {
            final float f2 = fArr[i4];
            Button buttonBtn2 = (Math.abs(fFloatValue - f2) > 0.01f ? 1 : (Math.abs(fFloatValue - f2) == 0.01f ? 0 : -1)) < 0 ? btn(strArr[i4], new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda351
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$renderAppearance0$120(f2, view);
                }
            }) : sbtn(strArr[i4], new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda352
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$renderAppearance0$121(f2, view);
                }
            });
            LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, f);
            if (i4 > 0) {
                layoutParams3.leftMargin = dp(8);
            }
            linearLayout3.addView(buttonBtn2, layoutParams3);
            i4++;
            f = 1.0f;
        }
        linearLayoutCard3.addView(linearLayout3, lp(12));
        if ("dark".equals(strMode)) {
            z = true;
        } else {
            z = "light".equals(strMode) ? false : this.night;
        }
        Theme.Palette palettePaletteFor2 = Theme.paletteFor(strTheme, z);
        LinearLayout linearLayoutCard4 = card("Preview", "How the choice above will look. Not applied yet.");
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(1);
        linearLayout4.setBackground(round(palettePaletteFor2.bg, 14));
        linearLayout4.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout linearLayout5 = new LinearLayout(this);
        linearLayout5.setOrientation(1);
        linearLayout5.setBackground(round(palettePaletteFor2.card, 12));
        linearLayout5.setPadding(dp(14), dp(12), dp(14), dp(12));
        TextView textView = new TextView(this);
        textView.setText("A card");
        textView.setTextColor(palettePaletteFor2.txt);
        textView.setTextSize(16.0f * fFloatValue);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        TextView textView2 = new TextView(this);
        textView2.setText("This is how text looks with the pending choice.");
        textView2.setTextColor(palettePaletteFor2.sub);
        textView2.setTextSize(13.0f * fFloatValue);
        Button button2 = new Button(this);
        button2.setText("Example button");
        button2.setAllCaps(false);
        button2.setTextColor(palettePaletteFor2.onacc);
        button2.setBackground(round(palettePaletteFor2.acc, 12));
        button2.setTextSize(fFloatValue * 14.0f);
        linearLayout5.addView(textView);
        linearLayout5.addView(textView2);
        linearLayout5.addView(button2, lp(8));
        linearLayout4.addView(linearLayout5);
        linearLayoutCard4.addView(linearLayout4, lp(8));
        boolean zAppearanceDirty = appearanceDirty();
        TextView textViewText = text(zAppearanceDirty ? "You have a change that is NOT saved. Save applies it. Discard drops it." : "Nothing pending. The saved settings are what the app shows now.", 12, false);
        textViewText.setTextColor(zAppearanceDirty ? this.WARN : this.SUB);
        this.root.addView(textViewText, lp(10));
        Button buttonBtn3 = btn("Save", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda353
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$renderAppearance0$122(view);
            }
        });
        buttonBtn3.setEnabled(zAppearanceDirty);
        this.root.addView(buttonBtn3, lp(8));
        Button buttonSbtn = sbtn("Discard the change", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda354
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$renderAppearance0$123(view);
            }
        });
        buttonSbtn.setEnabled(zAppearanceDirty);
        this.root.addView(buttonSbtn, lp(8));
        this.root.addView(sbtn("Back (drops an unsaved change)", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda355
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$renderAppearance0$124(view);
            }
        }), lp(22));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderAppearance0$117(String str, View view) {
        this.dMode = str;
        renderAppearance();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderAppearance0$118(String str, View view) {
        this.dMode = str;
        renderAppearance();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderAppearance0$119(String str, View view) {
        this.dTheme = str;
        renderAppearance();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderAppearance0$120(float f, View view) {
        this.dScale = Float.valueOf(f);
        renderAppearance();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderAppearance0$121(float f, View view) {
        this.dScale = Float.valueOf(f);
        renderAppearance();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderAppearance0$122(View view) {
        if (!appearanceDirty()) {
            lambda$applyOptNow$6("Nothing to save");
            return;
        }
        if (this.dMode != null) {
            Theme.setMode(this, this.dMode);
        }
        if (this.dTheme != null) {
            Theme.setTheme(this, this.dTheme);
        }
        if (this.dScale != null) {
            Theme.setTextScale(this, this.dScale.floatValue());
        }
        this.dMode = null;
        this.dTheme = null;
        this.dScale = null;
        lambda$applyOptNow$6("Saved");
        recreate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderAppearance0$123(View view) {
        this.dMode = null;
        this.dTheme = null;
        this.dScale = null;
        renderAppearance();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderAppearance0$124(View view) {
        this.dMode = null;
        this.dTheme = null;
        this.dScale = null;
        showSettings();
    }

    void report(final TextView textView, final String str) {
        LAST_RESULT = str;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda22
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$report$125(textView, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$report$125(TextView textView, String str) {
        if (textView != null) {
            try {
                textView.setText(str);
            } catch (Throwable thc) {
                Trace.swallow("MainActivity:1295", thc);
                return;
            }
        }
        if (this.lastActionTv != null) {
            this.lastActionTv.setText(str);
        }
    }

    void connectAdb(final TextView textView, final TextView textView2) {
        if (Adb.connected()) {
            textView.setTextColor(this.ACC);
            textView.setText(Adb.statusLine(this));
        } else {
            textView.setTextColor(this.SUB);
            textView.setText("Connecting with the saved pairing ... this can take up to about 30 seconds the first time.");
            new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$connectAdb$127(textView, textView2);
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$connectAdb$127(final TextView textView, final TextView textView2) {
        AdbManager adbManager = Adb.get(getApplicationContext());
        final String strStatusLine = Adb.statusLine(getApplicationContext());
        final boolean z = adbManager != null;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda82
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$connectAdb$126(textView, z, strStatusLine, textView2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$connectAdb$126(TextView textView, boolean z, String str, TextView textView2) {
        try {
            textView.setTextColor(z ? this.ACC : this.WARN);
            textView.setText(str);
            if (z && textView2 != null && textView2.getText().toString().startsWith("Nothing run")) {
                textView2.setText("Connected. Everything below can run now.");
            }
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:1319", thc);
        }
    }

    void showDisp(TextView textView) {
        String str;
        String strGame = GameBoost.game(this);
        if (textView == null) {
            return;
        }
        if (strGame == null || strGame.isEmpty()) {
            textView.setText("Choose a game first.");
            return;
        }
        int iDres = GameBoost.dres(this);
        int iDden = GameBoost.dden(this);
        int iProfileDres = GameBoost.profileDres(this, strGame);
        int iProfileDden = GameBoost.profileDden(this, strGame);
        String str2 = iDres >= 100 ? "the phone's own resolution" : iDres + "% of it";
        String str3 = iDden <= 0 ? "the phone's own density" : iDden + " dpi";
        if (iProfileDres < 100 || iProfileDden > 0) {
            str = (iProfileDres < 100 ? iProfileDres + "% of it" : "the phone's own resolution") + ", " + (iProfileDden > 0 ? iProfileDden + " dpi" : "the phone's own density");
        } else {
            str = "nothing, so its screen is never touched";
        }
        textView.setText("Chosen now: " + str2 + ", " + str3 + ".\nSaved for " + strGame + ": " + str + ".");
    }

    void saveDisplayForGame(TextView textView) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            lambda$applyOptNow$6("Choose a game first");
            return;
        }
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        for (String str : GameBoost.profile(this, strGame)) {
            if (!str.startsWith("dres:") && !str.startsWith("dden:")) {
                linkedHashSet.add(str);
            }
        }
        int iDres = GameBoost.dres(this);
        int iDden = GameBoost.dden(this);
        if (iDres > 0 && iDres < 100) {
            linkedHashSet.add("dres:" + iDres);
        }
        if (iDden > 0) {
            linkedHashSet.add("dden:" + iDden);
        }
        GameBoost.saveProfile(this, strGame, linkedHashSet);
        String str2 = "Saved for " + strGame + ": " + (iDres >= 100 ? "the phone's own resolution" : iDres + "% of it") + ", " + (iDden <= 0 ? "the phone's own density" : iDden + " dpi") + ". Applied before it opens, put back when you leave.";
        Activator.log(str2);
        lambda$applyOptNow$6(str2);
        showDisp(textView);
    }

    void advisorCard() {
        LinearLayout linearLayoutCard = card("Auto setup by rules", "No model runs on this phone: this is a fixed list of rules written in the app. It reads what is saved for the game, keeps every value you set, and fills only what is missing. Every line says why. Nothing here changes resolution or density, and everything it fills can be taken back with one button.");
        final TextView textViewText = text(BuildConfig.FLAVOR, 12, false);
        textViewText.setTypeface(Typeface.MONOSPACE);
        linearLayoutCard.addView(textViewText, lp(8));
        final Runnable runnable = new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda229
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$advisorCard$128(textViewText);
            }
        };
        runnable.run();
        linearLayoutCard.addView(btn("Show what the rules would do", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda230
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                runnable.run();
            }
        }), lp(8));
        linearLayoutCard.addView(btn("Fill what is missing", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda231
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$advisorCard$130(textViewText, view);
            }
        }), lp(8));
        linearLayoutCard.addView(sbtn("Take back what the rules filled", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda232
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$advisorCard$131(textViewText, view);
            }
        }), lp(6));
        final Button buttonSbtn = sbtn(Advisor.autoOn(this) ? "Fill new games by itself: on" : "Fill new games by itself: off", null);
        buttonSbtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda233
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$advisorCard$132(buttonSbtn, view);
            }
        });
        linearLayoutCard.addView(buttonSbtn, lp(6));
        linearLayoutCard.addView(text("By itself means: the first time a game you have never set up comes to the front while the drawer is running, the missing pieces are filled and each one is logged. A game that already has controls is left alone, and nothing you set by hand is ever changed.", 11, false), lp(8));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$advisorCard$128(TextView textView) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            textView.setText("Choose a game in GAMING first.");
        } else {
            textView.setText(Advisor.report(this, Advisor.plan(this, strGame)));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$advisorCard$130(TextView textView, View view) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            lambda$applyOptNow$6("Choose a game in GAMING first");
            return;
        }
        Advisor.Plan plan = Advisor.plan(this, strGame);
        if (!plan.hasWork()) {
            textView.setText(Advisor.report(this, plan));
            lambda$applyOptNow$6("Nothing is missing for this game");
            return;
        }
        textView.setText(Advisor.report(this, Advisor.plan(this, strGame)) + "\n\nDone:\n" + Advisor.apply(this, plan));
        lambda$applyOptNow$6("Filled what was missing for " + Profiles.label(this, strGame));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$advisorCard$131(TextView textView, View view) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            lambda$applyOptNow$6("Choose a game in GAMING first");
        } else {
            textView.setText(Advisor.undo(this, strGame));
            lambda$applyOptNow$6("Taken back");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$advisorCard$132(Button button, View view) {
        boolean zAutoOn = Advisor.autoOn(this);
        Advisor.setAutoOn(this, !zAutoOn);
        button.setText(!zAutoOn ? "Fill new games by itself: on" : "Fill new games by itself: off");
        lambda$applyOptNow$6(!zAutoOn ? "New games are filled the first time they open" : "New games are left alone");
    }

    void swapCard() {
        LinearLayout linearLayoutCard = card("Swap the settings", "Moves everything that belongs to a game in one tap: the controls, the look area, the pointer speed and natural scrolling. The screen values saved with a game are applied on the way into it, never in the middle, because changing them restarts whatever is in front.");
        final TextView textViewText = text(swapNowLine(), 12, false);
        linearLayoutCard.addView(textViewText, lp(8));
        final LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayoutCard.addView(linearLayout, lp(6));
        linearLayoutCard.addView(btn("Switch to the next game", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda64
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$swapCard$133(textViewText, linearLayout, view);
            }
        }), lp(10));
        fillSwapList(linearLayout, textViewText);
        linearLayoutCard.addView(text("It also switches by itself: while the drawer is running, when a game you have controls for comes to the front, that game's own set is applied without a tap and the line above follows it. Nothing is switched for an app you never set up, and nothing saved for a game is overwritten by a switch.", 11, false), lp(8));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$swapCard$133(TextView textView, LinearLayout linearLayout, View view) {
        String next = Profiles.next(this);
        if (next == null || next.isEmpty()) {
            lambda$applyOptNow$6("No game has settings saved yet");
            return;
        }
        String strApply = Profiles.apply(this, next);
        textView.setText(swapNowLine());
        fillSwapList(linearLayout, textView);
        lambda$applyOptNow$6("Switched to " + Profiles.label(this, next));
        Activator.log("Settings switched by hand to " + next + ": " + strApply.replace('\n', ' '));
    }

    String swapNowLine() {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            return "Now on: nothing chosen yet.";
        }
        return "Now on: " + Profiles.label(this, strGame) + " - " + Profiles.summary(this, strGame) + ".";
    }

    void fillSwapList(final LinearLayout linearLayout, final TextView textView) {
        linearLayout.removeAllViews();
        List<String> listKnown = Profiles.known(this);
        if (listKnown.isEmpty()) {
            linearLayout.addView(text("No game has settings saved yet. Set one up in the controls editor and it appears here.", 12, false), lp(2));
            return;
        }
        String strGame = GameBoost.game(this);
        for (final String str : listKnown) {
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(0);
            linearLayout2.setGravity(16);
            linearLayout2.addView(text(Profiles.label(this, str) + "\n" + Profiles.summary(this, str), 12, false), new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayout2.addView(sbtn(str.equals(strGame) ? "On now" : "Use these", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda149
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$fillSwapList$134(str, textView, linearLayout, view);
                }
            }));
            linearLayout.addView(linearLayout2, lp(2));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fillSwapList$134(String str, TextView textView, LinearLayout linearLayout, View view) {
        if (str.equals(GameBoost.game(this))) {
            lambda$applyOptNow$6("These are the settings already on");
            return;
        }
        String strApply = Profiles.apply(this, str);
        textView.setText(swapNowLine());
        fillSwapList(linearLayout, textView);
        lambda$applyOptNow$6("Switched to " + Profiles.label(this, str));
        Activator.log("Settings switched by hand to " + str + ": " + strApply.replace('\n', ' '));
    }

    void snapCard() {
        LinearLayout linearLayoutCard = card("Snap points (fixed moves)", "A snap point is one drag from the middle of the screen to a place you put, by the same distance every time. It is not tracking anything: nothing here looks at the game, nothing follows anything that moves, and nothing fires by itself.");
        final LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayoutCard.addView(linearLayout, lp(6));
        linearLayoutCard.addView(btn("Add a snap point", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda303
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$snapCard$135(view);
            }
        }), lp(10));
        linearLayoutCard.addView(sbtn("Refresh the list", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda304
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$snapCard$136(linearLayout, view);
            }
        }), lp(6));
        linearLayoutCard.addView(text("Add puts it in the middle of the screen. In the drawer, Snap points, drag its handle where you want it and tap the handle to snap; KEY there binds its key. Saved per game, like the spots.", 11, false), lp(8));
        fillSnapList(linearLayout);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$snapCard$135(View view) {
        askSnapName(null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$snapCard$136(LinearLayout linearLayout, View view) {
        fillSnapList(linearLayout);
    }

    void fillSnapList(LinearLayout linearLayout) {
        linearLayout.removeAllViews();
        final String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            linearLayout.addView(text("Choose the game in GAMING first.", 12, false));
            return;
        }
        List<Snaps.S> listLoad = Snaps.load(this, strGame);
        if (listLoad.isEmpty()) {
            linearLayout.addView(text("No snap point yet.", 12, false));
            return;
        }
        for (final Snaps.S s : listLoad) {
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(0);
            linearLayout2.setGravity(16);
            linearLayout2.addView(text(Snaps.line(s), 12, false), new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayout2.addView(sbtn("Rename", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda127
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$fillSnapList$137(s, view);
                }
            }), new LinearLayout.LayoutParams(dp(112), -2));
            linearLayout2.addView(sbtn("Delete", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda128
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$fillSnapList$138(strGame, s, view);
                }
            }), new LinearLayout.LayoutParams(dp(104), -2));
            linearLayout.addView(linearLayout2, lp(6));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fillSnapList$137(Snaps.S s, View view) {
        askSnapName(s);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fillSnapList$138(String str, Snaps.S s, View view) {
        List<Snaps.S> listLoad = Snaps.load(this, str);
        for (int i = 0; i < listLoad.size(); i++) {
            if (listLoad.get(i).name.equals(s.name)) {
                listLoad.remove(i);
                break;
            }
        }
        Snaps.save(this, str, listLoad);
        lambda$applyOptNow$6("\"" + s.name + "\" deleted");
        safeTab(this.currentTab);
    }

    void askSnapName(final Snaps.S s) {
        final String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            lambda$applyOptNow$6("Choose the game in GAMING first");
            return;
        }
        final Dialog dialog = new Dialog(this);
        try {
            dialog.requestWindowFeature(1);
        } catch (Throwable thc) {
            Trace.swallow("snapName", thc);
        }
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(this.CARD);
        linearLayout.setPadding(dp(28), dp(24), dp(28), dp(20));
        linearLayout.addView(text(s == null ? "Name this snap point" : "Rename this snap point", 22, true));
        linearLayout.addView(text("The name is what you see on its handle on the screen.", 13, false), lp(6));
        final EditText editText = new EditText(this);
        editText.setText(s == null ? BuildConfig.FLAVOR : s.name);
        editText.setHint("for example: door, window, roof");
        editText.setTextSize(20.0f);
        editText.setTextColor(this.TXT);
        editText.setBackground(round(this.BG, 12));
        editText.setPadding(dp(12), dp(12), dp(12), dp(12));
        linearLayout.addView(editText, lp(12));
        linearLayout.addView(btn("Save", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda328
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$askSnapName$139(editText, strGame, s, dialog, view);
            }
        }), lp(10));
        linearLayout.addView(sbtn("Cancel", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda329
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                dialog.dismiss();
            }
        }), lp(6));
        dialog.setContentView(linearLayout);
        dialog.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$askSnapName$139(EditText editText, String str, Snaps.S s, Dialog dialog, View view) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            lambda$applyOptNow$6("Give it a name first");
            return;
        }
        List<Snaps.S> listLoad = Snaps.load(this, str);
        if (s == null) {
            Snaps.S s2 = new Snaps.S();
            s2.x = getResources().getDisplayMetrics().widthPixels / 2;
            s2.y = getResources().getDisplayMetrics().heightPixels / 2;
            s2.name = strTrim;
            listLoad.add(s2);
            lambda$applyOptNow$6("Added \"" + strTrim + "\" in the middle. Drag its handle in the drawer.");
        } else {
            for (Snaps.S s3 : listLoad) {
                if (s3.name.equals(s.name)) {
                    s3.name = strTrim;
                }
            }
            lambda$applyOptNow$6("Renamed to \"" + strTrim + "\"");
        }
        Snaps.save(this, str, listLoad);
        dialog.dismiss();
        safeTab(this.currentTab);
    }

    void controlsCard() {
        LinearLayout linearLayoutCard = card("Controls (keyboard and mouse)", "Place a movement pad, click points, buttons, a swipe, a drag and the recoil circle on the game screen. Each one gets a key or mouse button, a size and a position, and everything is saved per game.");
        linearLayoutCard.addView(btn("Edit the controls on the game screen", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda165
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$controlsCard$141(view);
            }
        }), lp(8));
        final LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayoutCard.addView(linearLayout, lp(6));
        fillMapList(linearLayout);
        linearLayoutCard.addView(sbtn("Refresh the list", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda166
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$controlsCard$142(linearLayout, view);
            }
        }), lp(6));
        linearLayoutCard.addView(btn("Open the key and mouse screen", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda167
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$controlsCard$143(view);
            }
        }), lp(10));
        linearLayoutCard.addView(text("The pad takes four keys, one per direction. A tap is one press for one tap. A hold stays down while the key is down. The recoil circle pulls straight down inside itself. Every press is an ordinary injected touch through the same bridge, and a press never repeats by itself.", 11, false), lp(8));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$controlsCard$141(View view) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            lambda$applyOptNow$6("Choose the game in GAMING first");
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            lambda$applyOptNow$6("Allow display over other apps first");
        } else {
            if (!MappingBridge.running()) {
                lambda$applyOptNow$6("Start the bridge below first: the editor needs it to read your keys");
                return;
            }
            MappingBridge.mode(true);
            startForegroundService(new Intent(this, (Class<?>) FpsOverlayService.class).setAction("com.tb.factoryreset.EDIT_MAP"));
            lambda$applyOptNow$6("Place, drag and size a control, then press Bind a key");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$controlsCard$142(LinearLayout linearLayout, View view) {
        fillMapList(linearLayout);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$controlsCard$143(View view) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            lambda$applyOptNow$6("Choose a game in GAMING first");
            return;
        }
        try {
            startActivity(new Intent(this, (Class<?>) BindingsActivity.class));
        } catch (Throwable thc) {
            lambda$applyOptNow$6("The screen could not open: " + thc.getClass().getSimpleName());
        }
    }

    void startGgPull(final String str, final TextView textView, final Button button) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda157
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$startGgPull$147(textView, str, button);
            }
        }, "ggpull").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startGgPull$147(final TextView textView, String str, final Button button) {
        final StringBuilder sb = new StringBuilder();
        Consumer consumer = new Consumer() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda276
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                MainActivity.this.lambda$startGgPull$145(sb, textView, (String) obj);
            }
        };
        consumer.accept("Pulling " + str);
        final String strPull = GgPull.pull(this, str, consumer);
        Activator.log("GG pull " + str + ": " + strPull.replace('\n', ' '));
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda277
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$startGgPull$146(textView, strPull, button);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startGgPull$145(StringBuilder sb, final TextView textView, String str) {
        sb.append(str).append('\n');
        final String string = sb.toString();
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda170
            @Override // java.lang.Runnable
            public final void run() {
                textView.setText(string);
            }
        });
    }

    static /* synthetic */ void lambda$startGgPull$146(TextView textView, String str, Button button) {
        textView.setText(str);
        button.setEnabled(!GgPull.lastLink.isEmpty());
    }

    void showGaming() {
        int iMax;
        tabPage("GAMING", 1);
        this.boostScreen = true;
        GameBoost.ensureDefaults(this);
        this.root.addView(text("Everything runs on this phone. Each item says what it really does, and the ones Android cannot do are left out.", 13, false), lp(4));
        gameCards();
        controlsCard();
        snapCard();
        swapCard();
        advisorCard();
        if (DisplayTweaks.modified(this)) {
            LinearLayout linearLayoutCard = card("The screen is still changed", "The resolution or colour is still set from the last game. Nothing is put back by itself, so opening the app never undoes your own settings.");
            linearLayoutCard.addView(btn("Put the screen back to normal", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda180
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$showGaming$150(view);
                }
            }), lp(10));
            linearLayoutCard.addView(text("Only this button, Put the screen back in the side drawer, and RELEASE put it back. Leaving the app or the game no longer does.", 12, false), lp(8));
        }
        final TextView textViewText = text(Adb.statusLine(this), 12, false);
        textViewText.setTextColor(Adb.connected() ? this.ACC : this.WARN);
        final TextView textViewText2 = text(LAST_RESULT.isEmpty() ? "Nothing run yet." : LAST_RESULT, 12, false);
        textViewText2.setTypeface(Typeface.MONOSPACE);
        textViewText2.setTextIsSelectable(true);
        this.lastActionTv = textViewText2;
        LinearLayout linearLayoutCard2 = card("Connection", "Game Mode, lower resolution, frame rate, animation scales and stopping apps all use the phone's own adb over Wireless debugging. The app connects by itself with the pairing it saved, reconnects once if the connection drops, and reuses it for every action.");
        linearLayoutCard2.addView(textViewText, lp(8));
        linearLayoutCard2.addView(text("Last action", 12, true), lp(16));
        linearLayoutCard2.addView(textViewText2, lp(6));
        if (Adb.autoConnectDue() && Activator.isPaired(this)) {
            this.ui.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda191
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$showGaming$151(textViewText, textViewText2);
                }
            }, 400L);
        }
        LinearLayout linearLayoutCard3 = card("When a game opens", "The order is fixed: the screen values saved for this game, then game mode, then the actions below, then Do Not Disturb, and only then the game. Each step is written to the log with the phone's own answer, and the screen is put back when you leave the game.");
        for (final String[] strArr : GameBoost.LAUNCH_ACTIONS) {
            Switch r15 = new Switch(this);
            r15.setText(strArr[1]);
            r15.setTextColor(this.TXT);
            r15.setTextSize(14.0f);
            r15.setChecked(GameBoost.launchOn(this, strArr[0]));
            styleSwitch(r15);
            r15.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda202
                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                    MainActivity.this.lambda$showGaming$152(strArr, compoundButton, z);
                }
            });
            linearLayoutCard3.addView(r15, lp(8));
        }
        Switch r2 = new Switch(this);
        r2.setText("Clean launch: open the game with none of this app's changes");
        r2.setTextColor(this.TXT);
        r2.setTextSize(14.0f);
        r2.setChecked(GameBoost.cleanLaunch(this));
        styleSwitch(r2);
        r2.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda213
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.lambda$showGaming$153(compoundButton, z);
            }
        });
        linearLayoutCard3.addView(r2, lp(8));
        linearLayoutCard3.addView(text("ON: no screen size, no game mode, no launch actions, no refresh lock, no Do Not Disturb. Play once with it ON and once OFF and compare the FPS. The LOG line starting LAUNCH CHANGES says what each launch changed.", 12, false), lp(8));
        Switch r3 = new Switch(this);
        r3.setText("Lock the screen to its highest refresh rate during the game");
        r3.setTextColor(this.TXT);
        r3.setTextSize(14.0f);
        r3.setChecked(GameBoost.hzBoostOn(this));
        styleSwitch(r3);
        r3.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda220
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.lambda$showGaming$154(compoundButton, z);
            }
        });
        linearLayoutCard3.addView(r3, lp(8));
        Switch r4 = new Switch(this);
        r4.setText("Game mode: close every app I installed except the game");
        r4.setTextColor(this.TXT);
        r4.setTextSize(14.0f);
        r4.setChecked(GameBoost.gameMode(this));
        styleSwitch(r4);
        r4.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda221
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.lambda$showGaming$155(compoundButton, z);
            }
        });
        linearLayoutCard3.addView(r4, lp(8));
        linearLayoutCard3.addView(text("Android's own apps are never touched, and the game, this app, the keyboard and anything on your keep list stay open. Android can start an app again by itself, so this is a clean start, not a wall: without root nothing can prevent that, and the log says so.", 11, false), lp(6));
        Switch r5 = new Switch(this);
        r5.setText("Do Not Disturb before the game, off when I leave it");
        r5.setTextColor(this.TXT);
        r5.setTextSize(14.0f);
        r5.setChecked(GameBoost.dndAuto(this));
        styleSwitch(r5);
        r5.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda222
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.lambda$showGaming$156(compoundButton, z);
            }
        });
        linearLayoutCard3.addView(r5, lp(8));
        if (!GameBoost.dndAllowed(this)) {
            TextView textViewText3 = text("Do Not Disturb is not allowed yet. ACTIVATE ALL on Home asks for it, and its report says whether the phone gave it.", 12, false);
            textViewText3.setTextColor(this.WARN);
            linearLayoutCard3.addView(textViewText3, lp(8));
        }
        int iMaxHz = DisplayTweaks.maxHz(this);
        LinearLayout linearLayoutCard4 = card("Frame rate and load", "The levers this phone really has for a steadier frame rate. Every line reports what the phone answered. It does not promise a number and it cannot raise the game's own cap. Panel: up to " + iMaxHz + " Hz, using " + DisplayTweaks.currentHz(this) + " Hz now.");
        final TextView textViewText4 = text("Not applied.", 12, false);
        textViewText4.setTypeface(Typeface.MONOSPACE);
        textViewText4.setTextIsSelectable(true);
        linearLayoutCard4.addView(btn("Apply: screen maximum (" + iMaxHz + " Hz)", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda223
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$157(textViewText4, view);
            }
        }), lp(10));
        linearLayoutCard4.addView(sbtn("Apply: 60 Hz", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda224
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$158(textViewText4, view);
            }
        }), lp(8));
        linearLayoutCard4.addView(sbtn("Cap the game at 60 fps (throttles, never raises)", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda225
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$159(textViewText4, view);
            }
        }), lp(8));
        linearLayoutCard4.addView(sbtn("Put it back", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda181
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$160(textViewText4, view);
            }
        }), lp(8));
        linearLayoutCard4.addView(textViewText4, lp(10));
        linearLayoutCard4.addView(text("What actually moves frames here: fewer background processes, a lower render resolution, Android's own game-mode interventions for that package, and a refresh rate that does not keep changing. What does not: the app cannot raise PUBG's own frame cap, cannot stop thermal throttling when the tablet gets hot, and does not use fixed performance mode (Android documents it as a lower, sustainable clock, not maximum performance).", 11, false), lp(10));
        LinearLayout linearLayoutCard5 = card("Animation speed", "The phone's three animation scales, set together: window, transition and animator. It applies the moment you tap it, no restart and no reboot. This is the same value a game start uses, so the two can no longer undo each other.");
        final TextView textViewText5 = text("Now: " + GameBoost.animLabel(this), 14, true);
        linearLayoutCard5.addView(textViewText5, lp(8));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        float[] fArr = {0.5f, 1.0f, 0.0f};
        String[] strArr2 = {"0.5x", "1x", "Off"};
        Button[] buttonArr = new Button[3];
        int i = 0;
        for (int i2 = 3; i < i2; i2 = 3) {
            buttonArr[i] = i == 0 ? btn(strArr2[i], null) : sbtn(strArr2[i], null);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            if (i > 0) {
                layoutParams.leftMargin = dp(6);
            }
            linearLayout.addView(buttonArr[i], layoutParams);
            i++;
        }
        linearLayoutCard5.addView(linearLayout, lp(10));
        final TextView textViewText6 = text(BuildConfig.FLAVOR, 12, false);
        textViewText6.setTextColor(this.SUB);
        linearLayoutCard5.addView(textViewText6, lp(8));
        int i3 = 0;
        while (i3 < 3) {
            final float f = fArr[i3];
            float[] fArr2 = fArr;
            final String str = strArr2[i3];
            buttonArr[i3].setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda182
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$showGaming$161(f, textViewText5, textViewText6, str, view);
                }
            });
            i3++;
            fArr = fArr2;
        }
        LinearLayout linearLayoutCard6 = card("Keyboard and mouse", "Saved for the chosen game. The app applies them when you open that game from My games (above) or start the overlay, and puts the phone back when you stop the overlay.");
        final TextView textViewText7 = text(inputText(), 12, false);
        linearLayoutCard6.addView(textViewText7, lp(8));
        final TextView textViewText8 = text(speedText(), 13, true);
        linearLayoutCard6.addView(textViewText8, lp(14));
        SeekBar seekBar = new SeekBar(this);
        seekBar.setMax(6);
        int iInSpeed = GameBoost.inSpeed(this, GameBoost.game(this));
        if (iInSpeed > 0) {
            iMax = Math.max(0, Math.min(6, iInSpeed - 1));
        } else {
            iMax = 3;
        }
        seekBar.setProgress(iMax);
        linearLayoutCard6.addView(seekBar, lp(4));
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: com.tb.factoryreset.MainActivity.3
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar2, int i4, boolean z) {
                if (z) {
                    GameBoost.setInSpeed(MainActivity.this, GameBoost.game(MainActivity.this), i4 + 1);
                    textViewText8.setText(MainActivity.this.speedText());
                }
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar2) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar2) {
            }
        });
        Switch r6 = new Switch(this);
        r6.setText("Natural (reverse) scrolling");
        r6.setTextColor(this.TXT);
        r6.setTextSize(14.0f);
        r6.setChecked(GameBoost.inNatural(this, GameBoost.game(this)) == 1);
        r6.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda183
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.lambda$showGaming$162(textViewText7, compoundButton, z);
            }
        });
        linearLayoutCard6.addView(r6, lp(10));
        linearLayoutCard6.addView(sbtn("Apply now to this phone", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda184
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$163(textViewText7, view);
            }
        }), lp(10));
        linearLayoutCard6.addView(sbtn("Put the phone back", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda185
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$164(textViewText7, view);
            }
        }), lp(8));
        final TextView textViewText9 = text("Not tested yet.", 11, false);
        textViewText9.setTypeface(Typeface.MONOSPACE);
        textViewText9.setTextIsSelectable(true);
        final TextView textViewText10 = text(ShizukuState.report(this), 12, false);
        textViewText10.setTypeface(Typeface.MONOSPACE);
        textViewText10.setTextIsSelectable(true);
        linearLayoutCard6.addView(textViewText10, lp(10));
        linearLayoutCard6.addView(sbtn("Set up Shizuku (the shell route)", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda186
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$165(textViewText10, view);
            }
        }), lp(6));
        linearLayoutCard6.addView(sbtn("Read the Shizuku state again", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda187
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$166(textViewText10, view);
            }
        }), lp(6));
        linearLayoutCard6.addView(sbtn("Test what this phone allows for mapping", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda188
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$169(textViewText9, view);
            }
        }), lp(12));
        textViewText9.setText(Probe.tested(this) ? Probe.text(this) : "Not tested yet. Press the button above once; the result is kept.");
        linearLayoutCard6.addView(textViewText9, lp(8));
        linearLayoutCard6.addView(sbtn("Copy the test result", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda189
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$170(textViewText9, view);
            }
        }), lp(6));
        linearLayoutCard6.addView(text("Pointer speed and scrolling above are the phone's own settings. The mapping below is separate: a small helper runs as the shell user, reads the keyboard and mouse straight from the phone's input devices and re-sends them as touches where you put the spots. It is not an accessibility service and it asks for no accessibility permission.", 11, false), lp(10));
        LinearLayout linearLayoutCard7 = card("Keyboard and mouse mapping", "Choose the game in GAMING first. Then start the bridge, place the spots on the screen and press the key for each one. Saved per game.");
        final TextView textViewText11 = text(mapStatusText(), 12, false);
        linearLayoutCard7.addView(textViewText11, lp(8));
        linearLayoutCard7.addView(sbtn("Connection: the shell and the permissions", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda190
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$171(view);
            }
        }), lp(6));
        linearLayoutCard7.addView(sbtn("REPAIR THE BRIDGE", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda192
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$174(textViewText11, view);
            }
        }), lp(10));
        linearLayoutCard7.addView(sbtn("Test one touch through the helper", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda193
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$177(textViewText11, view);
            }
        }), lp(8));
        final LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        final TextView textViewText12 = text(GgPull.lastLink.isEmpty() ? "GG Mouse: not tried yet. This reads the installed app, never changes it." : "Link: " + GgPull.lastLink, 11, false);
        textViewText12.setTextIsSelectable(true);
        final Button buttonSbtn = sbtn("Copy the link", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda194
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$178(view);
            }
        });
        buttonSbtn.setEnabled(!GgPull.lastLink.isEmpty());
        linearLayoutCard7.addView(sbtn("Pull GG Mouse and upload it", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda195
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$183(textViewText12, linearLayout2, buttonSbtn, view);
            }
        }), lp(8));
        linearLayoutCard7.addView(buttonSbtn, lp(6));
        linearLayoutCard7.addView(textViewText12, lp(8));
        linearLayoutCard7.addView(linearLayout2, lp(2));
        linearLayoutCard7.addView(sbtn("Injection mode: " + (GameBoost.injMode(this) == 2 ? "waits for the system (recommended)" : "cheap, does not wait"), new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda196
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$184(view);
            }
        }), lp(8));
        linearLayoutCard7.addView(sbtn("Check the helper", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda197
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$187(textViewText11, view);
            }
        }), lp(8));
        linearLayoutCard7.addView(sbtn("Stop the bridge", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda198
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$188(textViewText11, view);
            }
        }), lp(8));
        linearLayoutCard7.addView(sbtn("Place spots on the screen", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda199
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$189(view);
            }
        }), lp(8));
        final TextView textViewText13 = text(lookText(), 13, true);
        linearLayoutCard7.addView(textViewText13, lp(14));
        SeekBar seekBar2 = new SeekBar(this);
        seekBar2.setMax(25);
        seekBar2.setProgress(Math.max(0, Math.min(25, Math.round(GameBoost.mapSens(this, GameBoost.game(this)) * 10.0f) - 5)));
        seekBar2.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: com.tb.factoryreset.MainActivity.4
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar3, int i4, boolean z) {
                int i5;
                if (z) {
                    String strGame = GameBoost.game(MainActivity.this);
                    String[] strArrSplit = GameBoost.mapLook(MainActivity.this, strGame).split(",");
                    int i6 = 540;
                    int i7 = 1200;
                    try {
                        i6 = Integer.parseInt(strArrSplit[0].trim());
                        i7 = Integer.parseInt(strArrSplit[1].trim());
                        i5 = Integer.parseInt(strArrSplit[2].trim());
                    } catch (Throwable thc) {
                        Trace.swallow("MainActivity:1509", thc);
                        i5 = 300;
                    }
                    GameBoost.setMapLook(MainActivity.this, strGame, i6, i7, i5, (i4 + 5) / 10.0f);
                    MappingBridge.send("LOOK " + GameBoost.mapLook(MainActivity.this, strGame));
                    textViewText13.setText(MainActivity.this.lookText());
                }
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar3) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar3) {
            }
        });
        linearLayoutCard7.addView(seekBar2, lp(4));
        linearLayoutCard7.addView(text("Look area is set inside the spot editor with the \"Look area\" button. Higher sensitivity turns the camera further for the same mouse movement.", 11, false), lp(10));
        final Button buttonSbtn2 = sbtn("Mouse polling rate: " + GameBoost.pollHz(this) + " Hz   (tap for the next step)", null);
        buttonSbtn2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda200
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$190(buttonSbtn2, view);
            }
        });
        linearLayoutCard7.addView(buttonSbtn2, lp(8));
        linearLayoutCard7.addView(text("Polling rate is how often the helper reads the mouse. Above 250 Hz it costs battery and changes nothing you can see on a phone screen.", 11, false), lp(4));
        linearLayoutCard7.addView(sbtn("Share these controls as a code", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda201
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$191(textViewText11, view);
            }
        }), lp(8));
        final EditText editTextField = field("Paste a code from someone else", false);
        linearLayoutCard7.addView(editTextField, lp(8));
        linearLayoutCard7.addView(sbtn("Import the code into this game", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda203
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$192(editTextField, textViewText11, view);
            }
        }), lp(8));
        final LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        linearLayoutCard7.addView(text("Saved keys for this game", 13, true), lp(10));
        linearLayoutCard7.addView(linearLayout3, lp(4));
        fillMapList(linearLayout3);
        linearLayoutCard7.addView(sbtn("Refresh the list", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda204
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$193(linearLayout3, view);
            }
        }), lp(6));
        LinearLayout linearLayoutCard8 = card("Keep it alive in the background", "Allows this app and every game in MY GAMES to keep running with the screen off: battery allow-list, background permission and the active standby bucket, each read back. The overlay and the background service also come back by themselves after a swipe from recents, a kill or a restart.");
        final TextView textViewText14 = text("Not run yet in this session.\nBackground service: " + (KeepAliveService.RUNNING ? "running" : "not running") + ". Overlay wanted: " + (Background.overlayWanted(this) ? "yes" : "no") + ".", 11, false);
        textViewText14.setTypeface(Typeface.MONOSPACE);
        textViewText14.setTextIsSelectable(true);
        linearLayoutCard8.addView(sbtn("Make the background solid", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda205
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$196(textViewText14, view);
            }
        }), lp(8));
        linearLayoutCard8.addView(textViewText14, lp(6));
        LinearLayout linearLayoutCard9 = card("Screen recording when adb is not connected", "The fallback recorder: it uses Android's own permission dialog, so it works with no adb and no Shizuku. The main recorder, with the 100 MB budget, is in PLUGINS on Home. A notification with a STOP button stays up the whole time. The file is saved in Movies/TAB. Video only: no microphone, and the game's sound is not captured.");
        final TextView textViewText15 = text(ScreenRecorderService.last, 12, false);
        linearLayoutCard9.addView(textViewText15, lp(8));
        linearLayoutCard9.addView(sbtn("Start recording", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda206
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$197(textViewText15, view);
            }
        }), lp(10));
        linearLayoutCard9.addView(sbtn("Stop recording", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda207
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$199(textViewText15, view);
            }
        }), lp(8));
        linearLayoutCard9.addView(sbtn("Show the result", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda208
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                textViewText15.setText((ScreenRecorderService.RECORDING ? "Recording now. " : BuildConfig.FLAVOR) + ScreenRecorderService.last);
            }
        }), lp(6));
        linearLayoutCard9.addView(sbtn("Open the last recording", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda209
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$201(view);
            }
        }), lp(6));
        LinearLayout linearLayoutCard10 = card("Live monitor", "Updates every 2 seconds while this screen is open.");
        final TextView textViewText16 = text("Reading ...", 13, false);
        textViewText16.setTypeface(Typeface.MONOSPACE);
        linearLayoutCard10.addView(textViewText16, lp(10));
        final TextView textViewText17 = text(BuildConfig.FLAVOR, 13, false);
        linearLayoutCard10.addView(sbtn("Read frame rate over adb", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda210
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$202(textViewText17, view);
            }
        }), lp(10));
        linearLayoutCard10.addView(sbtn("Frame counter test (every reading, copies the report)", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda211
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$203(view);
            }
        }), lp(8));
        linearLayoutCard10.addView(sbtn("Frame rate report (copies the whole text)", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda212
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$204(view);
            }
        }), lp(8));
        linearLayoutCard10.addView(textViewText17, lp(10));
        final Runnable[] runnableArr = new Runnable[1];
        final boolean[] zArr = new boolean[1];
        runnableArr[0] = new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda214
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showGaming$207(zArr, textViewText16, runnableArr);
            }
        };
        this.ui.postDelayed(runnableArr[0], 200L);
        LinearLayout linearLayoutCard11 = card("FPS overlay", "A small draggable readout over the game. It reads the system's own frame timings for the game's layer every 1.5 seconds, so it lags a stutter by a moment and it is not the game's internal counter. When that reading is not available it says why instead of showing a number.");
        final TextView textViewText18 = text(overlayState(), 13, false);
        textViewText18.setTextColor(Settings.canDrawOverlays(this) ? this.TXT : this.WARN);
        linearLayoutCard11.addView(textViewText18, lp(8));
        linearLayoutCard11.addView(btn("Start overlay", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda215
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$208(textViewText18, view);
            }
        }), lp(10));
        linearLayoutCard11.addView(sbtn("Stop overlay", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda216
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$209(textViewText18, view);
            }
        }), lp(8));
        LinearLayout linearLayoutCard12 = card("Network", "Real measurements from this phone. No VPN and no rerouting: a GearUP-style route needs servers this app does not have.");
        final EditText editTextField2 = field("Host or IP", false);
        editTextField2.setText(GameBoost.host(this));
        final EditText editTextField3 = field("Port", true);
        editTextField3.setText(String.valueOf(GameBoost.port(this)));
        linearLayoutCard12.addView(editTextField2, lp(10));
        linearLayoutCard12.addView(editTextField3, lp(8));
        final TextView textViewText19 = text("Not measured yet.", 13, false);
        linearLayoutCard12.addView(btn("Measure latency", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda217
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$210(editTextField2, editTextField3, textViewText19, view);
            }
        }), lp(12));
        linearLayoutCard12.addView(textViewText19, lp(12));
        linearLayoutCard12.addView(text("This is the round trip to that host right now, measured with real TCP connect times. Your game server may be further away, and this says nothing about the game's own tick rate.", 11, false), lp(10));
        LinearLayout linearLayoutCard13 = card("Game Mode (adb)", "Android's own per-game tools. The app asks the system, so the answer is real.");
        final TextView textViewText20 = text("Not checked yet.", 12, false);
        textViewText20.setTypeface(Typeface.MONOSPACE);
        linearLayoutCard13.addView(sbtn("Check what this phone supports", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda218
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$211(textViewText20, view);
            }
        }), lp(10));
        linearLayoutCard13.addView(textViewText20, lp(10));
        LinearLayout linearLayoutCard14 = card("Background apps", GameBoost.autoStopRule());
        final TextView textViewText21 = text("Not done yet.", 13, false);
        linearLayoutCard14.addView(textViewText21, lp(8));
        linearLayoutCard14.addView(btn("Free the background now", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda219
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showGaming$212(textViewText21, view);
            }
        }), lp(10));
        LinearLayout linearLayoutCard15 = card("Real, and not real", null);
        linearLayoutCard15.addView(text("Real: Wi-Fi low-latency lock (less jitter), Do Not Disturb, animation scales, Android's own game performance mode and lower render resolution, stopping background apps, and every number this screen shows. The frame rate comes from the system's own frame timings over adb; when the system will not give them, the overlay says so and shows no number.", 12, false), lp(6));
        linearLayoutCard15.addView(text("Not offered, because Android does not allow it or it does nothing: raising a game's frame-rate cap, changing its graphics settings, touching its files or memory, stopping thermal throttling, overclocking, RAM cleaners that kill everything, and any ping optimizer or VPN route. This app has no servers, so it cannot shorten the path to a game server the way GearUP does; what it can do is keep the Wi-Fi link from adding jitter and show you the real numbers.", 12, false), lp(8));
        linearLayoutCard15.addView(text("The adb items need Wireless debugging. The app switches it on by itself once ACTIVATE has connected one time.", 12, false), lp(8));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$150(View view) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda308
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showGaming$149();
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$149() {
        final String str;
        AdbManager adbManager = Adb.get(this);
        if (Shell.ready(adbManager)) {
            String strRestoreResolution = DisplayTweaks.restoreResolution(adbManager, this);
            DisplayTweaks.setColor(this, -1);
            DisplayTweaks.setInvert(this, false);
            str = "Resolution: " + strRestoreResolution + ". Colour and inversion: back to normal.";
        } else {
            str = "Not put back: no adb connection. Run ACTIVATE or connect in Settings, then try again.";
        }
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda89
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showGaming$148(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$148(String str) {
        lambda$applyOptNow$6(str);
        safeTab(this.currentTab);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$151(TextView textView, TextView textView2) {
        if (this.boostScreen) {
            connectAdb(textView, textView2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$152(String[] strArr, CompoundButton compoundButton, boolean z) {
        GameBoost.setLaunch(this, strArr[0], z);
        Activator.log("Game launch setting: " + strArr[1] + " = " + (z ? "ON" : "OFF"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$153(CompoundButton compoundButton, boolean z) {
        GameBoost.setCleanLaunch(this, z);
        Activator.log("Clean launch = " + (z ? "ON" : "OFF"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$154(CompoundButton compoundButton, boolean z) {
        GameBoost.setHzBoost(this, z);
        Activator.log("Refresh lock = " + (z ? "ON" : "OFF"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$155(CompoundButton compoundButton, boolean z) {
        GameBoost.setGameMode(this, z);
        Activator.log("Game mode = " + (z ? "ON" : "OFF"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$156(CompoundButton compoundButton, boolean z) {
        GameBoost.setDndAuto(this, z);
        Activator.log("Do Not Disturb around games = " + (z ? "ON" : "OFF"));
        if (!z || GameBoost.dndAllowed(this)) {
            return;
        }
        lambda$applyOptNow$6("Do Not Disturb needs the access below before it can turn itself on.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$157(TextView textView, View view) {
        runLoad(textView, 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$158(TextView textView, View view) {
        runLoad(textView, 60);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$159(TextView textView, View view) {
        capFps(textView, 60);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$160(TextView textView, View view) {
        undoLoad(textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$161(float f, TextView textView, TextView textView2, String str, View view) {
        String strAnimSet = GameBoost.animSet(this, f);
        textView.setText("Now: " + GameBoost.animLabel(this));
        if (strAnimSet == null) {
            textView2.setText("Set to " + str + ". A game start applies and keeps this same value.");
            lambda$applyOptNow$6("Animation speed: " + GameBoost.animLabel(this));
        } else {
            textView2.setText(strAnimSet + "\nYour choice (" + str + ") is saved anyway, so BOOST uses it.");
            lambda$applyOptNow$6(strAnimSet);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$162(TextView textView, CompoundButton compoundButton, boolean z) {
        GameBoost.setInNatural(this, GameBoost.game(this), z ? 1 : 0);
        textView.setText(inputText());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$163(TextView textView, View view) {
        String strApplyInput = GameBoost.applyInput(this, GameBoost.game(this));
        textView.setText(strApplyInput + "\n" + inputText());
        lambda$applyOptNow$6(strApplyInput);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$164(TextView textView, View view) {
        String strRestoreInput = GameBoost.restoreInput(this);
        textView.setText(strRestoreInput + "\n" + inputText());
        lambda$applyOptNow$6(strRestoreInput);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$165(TextView textView, View view) {
        textView.setText(ShizukuState.fix(this) + "\n\n" + ShizukuState.report(this));
        lambda$applyOptNow$6(firstLine(ShizukuState.action(this).isEmpty() ? "Shizuku is ready." : ShizukuState.action(this)));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$166(TextView textView, View view) {
        textView.setText(ShizukuState.report(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$169(final TextView textView, View view) {
        textView.setText("Testing the hardware and every injection route ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda24
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showGaming$168(textView);
            }
        }, "probe").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$168(final TextView textView) {
        String strRun;
        try {
            strRun = Probe.run(this);
        } catch (Throwable thc) {
            strRun = "The test itself failed: " + thc.getClass().getName() + " - " + thc.getMessage();
        }
        final String strRunF = strRun;
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda147
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showGaming$167(textView, strRunF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$167(TextView textView, String str) {
        textView.setText(str);
        lambda$applyOptNow$6("Test finished: " + Probe.route(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$170(TextView textView, View view) {
        copy("input test", textView.getText().toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$171(View view) {
        safeTab(8);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$174(final TextView textView, View view) {
        textView.setText("Repairing the bridge. The steps go to LOG as they finish; the result shows here.");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda302
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showGaming$173(textView);
            }
        }, "bridge-start").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$173(final TextView textView) {
        Throwable th = null;
        String str;
        String strStart;
        try {
            strStart = MappingBridge.start(this);
        } catch (Throwable thc) {
            String name = thc.getClass().getName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = " - " + th.getMessage();
            }
            strStart = "The repair itself failed: " + name + str;
        }
        try {
            if (MappingBridge.running()) {
                KeepAliveService.setWantsBridge(this, true);
                MappingBridge.push(this, GameBoost.game(this));
                MappingBridge.mode(false);
            }
        } catch (Throwable th2) {
            Activator.log("After the repair: " + String.valueOf(th2));
        }
        final String strStartF = strStart;
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda42
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showGaming$172(textView, strStartF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$172(TextView textView, String str) {
        textView.setText(str + "\n" + mapStatusText());
        lambda$applyOptNow$6(firstLine(str));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$177(final TextView textView, View view) {
        if (!MappingBridge.running()) {
            textView.setText("The helper is not connected. Run REPAIR THE BRIDGE first.");
            return;
        }
        int i = getResources().getDisplayMetrics().widthPixels;
        int i2 = getResources().getDisplayMetrics().heightPixels;
        MappingBridge.lastAck = BuildConfig.FLAVOR;
        MappingBridge.send("TEST " + (i / 2) + "," + (i2 / 2));
        this.ui.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda124
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showGaming$176(textView);
            }
        }, 1000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$176(final TextView textView) {
        final String str = MappingBridge.lastAck;
        MappingBridge.askDiag();
        this.ui.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda318
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$showGaming$175(textView, str);
            }
        }, 900L);
    }

    static /* synthetic */ void lambda$showGaming$175(TextView textView, String str) {
        String str2 = MappingBridge.lastAck;
        String str3 = str.isEmpty() ? "The helper did not answer the test within a second; its log is in INFO." : "Helper answered: " + str;
        if (!str2.startsWith("DIAG")) {
            str2 = "The helper did not answer the diagnostic.";
        }
        textView.setText(str3 + "\n" + str2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$178(View view) {
        if (GgPull.lastLink.isEmpty()) {
            lambda$applyOptNow$6("No link yet: press Pull GG Mouse and upload it first.");
            return;
        }
        try {
            ((ClipboardManager) getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText("GG Mouse zip link", GgPull.lastLink));
            lambda$applyOptNow$6("Link copied");
        } catch (Throwable thc) {
            lambda$applyOptNow$6("The clipboard refused: " + thc.getClass().getSimpleName());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$183(final TextView textView, final LinearLayout linearLayout, final Button button, View view) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showGaming$182(textView, linearLayout, button);
            }
        }, "ggfind").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$182(final TextView textView, final LinearLayout linearLayout, final Button button) {
        final List<String[]> listCandidates = GgPull.candidates(this);
        if (listCandidates.isEmpty()) {
            final String str = "No installed package name matches zjx, ggmouse, gg_mouse or ztezscreenshot, so nothing was pulled and nothing was uploaded.\n" + GgPull.survey(this);
            Activator.log("GG pull: " + str);
            runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda172
                @Override // java.lang.Runnable
                public final void run() {
                    textView.setText(str);
                }
            });
            return;
        }
        if (listCandidates.size() > 1) {
            StringBuilder sb = new StringBuilder("More than one package matches. Press the one that is GG Mouse:\n");
            for (String[] strArr : listCandidates) {
                sb.append("  ").append(strArr[0]).append("   ").append(strArr[1]).append('\n');
            }
            final String string = sb.toString();
            Activator.log("GG pull: " + listCandidates.size() + " candidates");
            runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda173
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$showGaming$181(textView, string, listCandidates, linearLayout, button);
                }
            });
            return;
        }
        startGgPull(listCandidates.get(0)[0], textView, button);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$181(final TextView textView, String str, List list, LinearLayout linearLayout, final Button button) {
        textView.setText(str);
        Iterator it = list.iterator();
        while (it.hasNext()) {
            final String[] strArr = (String[]) it.next();
            linearLayout.addView(sbtn("Use " + strArr[0], new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda164
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$showGaming$180(strArr, textView, button, view);
                }
            }), lp(6));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$180(String[] strArr, TextView textView, Button button, View view) {
        startGgPull(strArr[0], textView, button);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$184(View view) {
        int i = GameBoost.injMode(this) == 2 ? 0 : 2;
        GameBoost.setInjMode(this, i);
        MappingBridge.injMode(i);
        lambda$applyOptNow$6(i == 2 ? "The helper now waits for the system to take each touch, so a refusal is named." : "The helper now hands each touch over and does not wait. A refusal can be missed in this mode.");
        safeTab(this.currentTab);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$187(final TextView textView, View view) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda284
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showGaming$186(textView);
            }
        }, "bridge-check").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$186(final TextView textView) {
        final String strHelperState = MappingBridge.helperState(this);
        final String str = MappingBridge.lastReport.isEmpty() ? "No repair has been run yet in this session." : MappingBridge.lastReport;
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda244
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showGaming$185(textView, strHelperState, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$185(TextView textView, String str, String str2) {
        textView.setText(str + "\n\nLast repair:\n" + str2);
        lambda$applyOptNow$6(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$188(TextView textView, View view) {
        MappingBridge.stop();
        KeepAliveService.setWantsBridge(this, false);
        textView.setText(mapStatusText());
        lambda$applyOptNow$6("Bridge stopped");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$189(View view) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            lambda$applyOptNow$6("Choose the game in GAMING first");
            return;
        }
        if (!MappingBridge.running()) {
            lambda$applyOptNow$6("Start the bridge first");
        } else {
            if (!Settings.canDrawOverlays(this)) {
                lambda$applyOptNow$6("Allow display over other apps, then try again");
                return;
            }
            MappingBridge.mode(true);
            startForegroundService(new Intent(this, (Class<?>) FpsOverlayService.class).setAction("com.tb.factoryreset.EDIT_MAP"));
            lambda$applyOptNow$6("Tap a spot, then press its key");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$190(Button button, View view) {
        String str;
        int[] iArr = {125, 250, 500, 1000};
        int iPollHz = GameBoost.pollHz(this);
        int i = 0;
        int i2 = iArr[0];
        while (i < 4) {
            int i3 = iArr[i];
            i++;
            if (i3 == iPollHz) {
                i2 = iArr[i % 4];
                break;
            }
        }
        GameBoost.setPollHz(this, i2);
        MappingBridge.send("RATE " + i2);
        button.setText("Mouse polling rate: " + i2 + " Hz   (tap for the next step)");
        if (i2 > 250) {
            str = i2 + " Hz: the helper wakes " + i2 + " times a second. That is more battery for no gain on a phone screen; 125 or 250 is enough.";
        } else {
            str = i2 + " Hz set";
        }
        lambda$applyOptNow$6(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$191(TextView textView, View view) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            lambda$applyOptNow$6("Choose the game in GAMING first");
            return;
        }
        List<Controls.C> listLoad = Controls.load(this, strGame);
        if (listLoad.isEmpty()) {
            lambda$applyOptNow$6("This game has no controls yet, so there is nothing to share");
            return;
        }
        String strShareCode = Controls.shareCode(listLoad);
        if (strShareCode.isEmpty()) {
            lambda$applyOptNow$6("The code could not be made");
            return;
        }
        copy("controls code", strShareCode);
        textView.setText("Code for " + listLoad.size() + " control(s). It is on the clipboard, so he can paste it anywhere:\n\n" + strShareCode);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$192(EditText editText, TextView textView, View view) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            lambda$applyOptNow$6("Choose the game in GAMING first");
            return;
        }
        List<Controls.C> code = Controls.readCode(editText.getText().toString());
        if (code.isEmpty()) {
            textView.setText("That is not one of this app's codes. Nothing was changed.");
            lambda$applyOptNow$6("Not a code this app made");
            return;
        }
        Controls.save(this, strGame, code);
        MappingBridge.push(this, strGame);
        textView.setText("Imported " + code.size() + " control(s) into " + strGame + ". The bridge has them now.");
        lambda$applyOptNow$6("Imported " + code.size() + " control(s)");
        safeTab(this.currentTab);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$193(LinearLayout linearLayout, View view) {
        fillMapList(linearLayout);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$196(final TextView textView, View view) {
        textView.setText("Working ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda81
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showGaming$195(textView);
            }
        }, "bg-harden").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$195(final TextView textView) {
        final String strHarden = Background.harden(this);
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda341
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showGaming$194(textView, strHarden);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$194(TextView textView, String str) {
        textView.setText(str);
        copy("background", str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$197(TextView textView, View view) {
        Throwable th = null;
        String str;
        if (ScreenRecorderService.RECORDING) {
            textView.setText("Already recording.");
            return;
        }
        try {
            startActivityForResult(((MediaProjectionManager) getSystemService("media_projection")).createScreenCaptureIntent(), REQ_REC);
            textView.setText("Waiting for Android's recording dialog ...");
        } catch (Throwable thc) {
            String name = thc.getClass().getName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = " - " + th.getMessage();
            }
            textView.setText("The dialog could not open: " + name + str);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$199(final TextView textView, View view) {
        if (ScreenRecorderService.RECORDING) {
            startService(new Intent(this, (Class<?>) ScreenRecorderService.class).setAction("com.tb.factoryreset.REC_STOP"));
            this.ui.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda248
                @Override // java.lang.Runnable
                public final void run() {
                    textView.setText(ScreenRecorderService.last);
                }
            }, 1200L);
        } else {
            textView.setText("Not recording. " + ScreenRecorderService.last);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$201(View view) {
        Uri uri = ScreenRecorderService.lastUri;
        if (uri == null) {
            lambda$applyOptNow$6("No finished recording yet");
            return;
        }
        try {
            startActivity(new Intent("android.intent.action.VIEW").setDataAndType(uri, "video/mp4").addFlags(1));
        } catch (Throwable thc) {
            lambda$applyOptNow$6("No player opened it: " + thc.getClass().getSimpleName());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$202(TextView textView, View view) {
        readFps(textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$203(View view) {
        runFpsProof();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$204(View view) {
        runFpsReport();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$207(final boolean[] zArr, final TextView textView, Runnable[] runnableArr) {
        if (this.boostScreen) {
            if (!zArr[0]) {
                zArr[0] = true;
                try {
                    new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda282
                        @Override // java.lang.Runnable
                        public final void run() {
                            MainActivity.this.lambda$showGaming$206(zArr, textView);
                        }
                    }, "live-monitor").start();
                } catch (Throwable thc) {
                    zArr[0] = false;
                }
            }
            this.ui.postDelayed(runnableArr[0], 2000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$206(final boolean[] zArr, final TextView textView) {
        String strMonitorText;
        try {
            strMonitorText = monitorText();
        } catch (Throwable thc) {
            strMonitorText = "Monitor stopped: " + thc.getClass().getSimpleName();
        }
        final String strMonitorTextF = strMonitorText;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda78
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$showGaming$205(zArr, textView, strMonitorTextF);
            }
        });
    }

    static /* synthetic */ void lambda$showGaming$205(boolean[] zArr, TextView textView, String str) {
        zArr[0] = false;
        try {
            textView.setText(str);
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:1695", thc);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$208(TextView textView, View view) {
        startOverlay(textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$209(TextView textView, View view) {
        stopOverlay(textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$210(EditText editText, EditText editText2, TextView textView, View view) {
        measure(editText, editText2, textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$211(TextView textView, View view) {
        checkGameMode(textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showGaming$212(TextView textView, View view) {
        stopChosen(textView);
    }

    void applyPreset(int i, List<Switch> list, TextView textView, TextView textView2) {
        boolean[] zArr;
        int i2 = 100;
        if (i == 0) {
            zArr = new boolean[]{true, true, true, true, false, false};
        } else if (i == 1) {
            zArr = new boolean[]{true, true, true, true, true, true};
            i2 = 85;
        } else {
            zArr = new boolean[]{true, true, true, false, false, true};
        }
        for (int i3 = 0; i3 < GameBoost.OPT_KEYS.length && i3 < list.size(); i3++) {
            list.get(i3).setChecked(zArr[i3]);
            GameBoost.setOpt(this, GameBoost.OPT_KEYS[i3], zArr[i3]);
        }
        GameBoost.setDres(this, i2);
        lambda$applyOptNow$6("Saved. Nothing on the phone changes until you open the game.");
        if (textView != null) {
            textView.setText("Preset saved for the chosen game.\nThe screen and the game settings are applied when you open the game, and put back when you come back to the app.");
        }
    }

    String monitorText() {
        String str;
        String str2;
        GameBoost.Monitor monitor = GameBoost.monitor(this);
        StringBuilder sb = new StringBuilder();
        StringBuilder sbAppend = sb.append("battery: ");
        String str3 = "unknown";
        if (monitor.batteryPct < 0) {
            str = "unknown";
        } else {
            str = monitor.batteryPct + "%";
        }
        sbAppend.append(str);
        if (monitor.batteryTempC >= 0.0d) {
            sb.append("   ").append(String.format(Locale.US, "%.1f", Double.valueOf(monitor.batteryTempC))).append(" C");
        }
        if (monitor.charging) {
            sb.append("   charging");
        }
        sb.append('\n').append("thermal: ").append(monitor.thermal);
        StringBuilder sbAppend2 = sb.append('\n').append("screen: ");
        if (monitor.refreshHz < 0.0d) {
            str2 = "unknown";
        } else {
            str2 = String.format(Locale.US, "%.0f", Double.valueOf(monitor.refreshHz)) + " Hz";
        }
        sbAppend2.append(str2);
        StringBuilder sbAppend3 = sb.append('\n').append("RAM free: ");
        if (monitor.availMb >= 0) {
            str3 = monitor.availMb + " of " + monitor.totalMb + " MB";
        }
        sbAppend3.append(str3);
        sb.append('\n').append("wireless debugging: ").append(Wireless.isOn(this) ? "on" : "off");
        if (monitor.linkMbps > 0) {
            sb.append("   link ").append(monitor.linkMbps).append(" Mbps");
        }
        String strIp = Wireless.ip(this);
        if (strIp != null) {
            sb.append('\n').append("address: ").append(strIp);
        }
        sb.append('\n').append("boost: ").append(GameBoost.active(this) ? "on" : "off");
        return sb.toString();
    }

    String overlayState() {
        if (Settings.canDrawOverlays(this)) {
            return FpsOverlayService.RUNNING ? "Running. Drag the box where you want it." : "Ready. Draw-over-apps is allowed.";
        }
        return "Needs the draw-over-apps permission (one tap, then start).";
    }

    void startOverlay(final TextView textView) {
        if (!Settings.canDrawOverlays(this)) {
            try {
                startActivity(new Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION", Uri.parse("package:" + getPackageName())));
                lambda$applyOptNow$6("Allow display over other apps, then start again");
                return;
            } catch (Exception e) {
                lambda$applyOptNow$6("Open Settings > Apps > Special access > Display over other apps");
                return;
            }
        }
        try {
            startForegroundService(new Intent(this, (Class<?>) FpsOverlayService.class));
            lambda$applyOptNow$6("Overlay starting");
        } catch (Throwable thc) {
            lambda$applyOptNow$6("Could not start the overlay: " + thc.getMessage());
        }
        this.ui.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda335
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$startOverlay$213(textView);
            }
        }, 800L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startOverlay$213(TextView textView) {
        textView.setText(overlayState());
        textView.setTextColor(Settings.canDrawOverlays(this) ? this.TXT : this.WARN);
    }

    void stopOverlay(final TextView textView) {
        Background.setOverlayWanted(this, false);
        try {
            stopService(new Intent(this, (Class<?>) FpsOverlayService.class));
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:1798", thc);
        }
        lambda$applyOptNow$6("Overlay stopped");
        this.ui.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda295
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$stopOverlay$214(textView);
            }
        }, 500L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$stopOverlay$214(TextView textView) {
        textView.setText(overlayState());
        textView.setTextColor(Settings.canDrawOverlays(this) ? this.TXT : this.WARN);
    }

    String savedDresText(int i) {
        return i >= 100 ? "Saved: no change. The screen stays as it is when a game opens." : "Saved: " + i + "%. It is applied when a game opens, and put back when you come back to this app.";
    }

    void endGameSession() {
        String strSession = GameBoost.session(this);
        if ((strSession == null || strSession.isEmpty()) && !GameBoost.dndByApp(this)) {
            return;
        }
        if (strSession == null || strSession.isEmpty()) {
            strSession = "the game";
        }
        GameBoost.setSession(this, BuildConfig.FLAVOR);
        final boolean z = DisplayTweaks.modified(this) || GameBoost.dres(this) < 100;
        final boolean zDndByApp = GameBoost.dndByApp(this);
        GameBoost.setDres(this, 100);
        if (z || zDndByApp) {
            final String strSessionF = strSession;
            new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda281
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$endGameSession$216(z, zDndByApp, strSessionF);
                }
            }, "screen-back").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$endGameSession$216(boolean z, boolean z2, final String str) {
        String strRestoreResolution = z ? DisplayTweaks.restoreResolution(Adb.get(this), this) : "the screen had not been changed";
        if (z2) {
            strRestoreResolution = strRestoreResolution + "\nDo Not Disturb: " + GameBoost.dndRestoreOpen(this);
        }
        Activator.log("Screen put back after " + str + ": " + strRestoreResolution.replace('\n', ' '));
        final String strRestoreResolutionF = strRestoreResolution;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda168
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$endGameSession$215(str, strRestoreResolutionF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$endGameSession$215(String str, String str2) {
        lambda$applyOptNow$6("Back from " + str + ": " + str2);
    }

    void restoreDisplayNow(final TextView textView) {
        textView.setText("Restoring ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda251
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$restoreDisplayNow$217(textView);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$restoreDisplayNow$217(TextView textView) {
        AdbManager adbManager = Adb.get(this);
        String strRestoreAll = DisplayTweaks.restoreAll(adbManager, this);
        if (!Shell.ready(adbManager)) {
            strRestoreAll = "Resolution could not be restored over adb: " + Adb.lastError + "\n" + strRestoreAll;
        }
        GameBoost.setDres(this, 100);
        report(textView, strRestoreAll);
    }

    void applyProfile(String str, List<Switch> list) {
        Set<String> setProfile = GameBoost.profile(this, str);
        if (setProfile.isEmpty()) {
            return;
        }
        for (String str2 : setProfile) {
            try {
                if (str2.startsWith("dres:")) {
                    GameBoost.setDres(this, Integer.parseInt(str2.substring(5)));
                } else if (str2.startsWith("dden:")) {
                    GameBoost.setDden(this, Integer.parseInt(str2.substring(5)));
                }
            } catch (Exception e) {
                Trace.swallow("MainActivity:1862", e);
            }
        }
        for (int i = 0; i < GameBoost.OPT_KEYS.length && i < list.size(); i++) {
            list.get(i).setChecked(setProfile.contains(GameBoost.OPT_KEYS[i]));
        }
    }

    void saveProfile(List<Switch> list) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            lambda$applyOptNow$6("Choose a game first");
            return;
        }
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        for (int i = 0; i < GameBoost.OPT_KEYS.length && i < list.size(); i++) {
            if (list.get(i).isChecked()) {
                linkedHashSet.add(GameBoost.OPT_KEYS[i]);
            }
        }
        if (GameBoost.dres(this) < 100) {
            linkedHashSet.add("dres:" + GameBoost.dres(this));
        }
        GameBoost.saveProfile(this, strGame, linkedHashSet);
        lambda$applyOptNow$6("Saved for " + strGame);
    }

    void readFps(final TextView textView) {
        final String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            lambda$applyOptNow$6("Choose a game first");
        } else {
            textView.setText("Asking the system for frame timings ...");
            new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda300
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$readFps$218(strGame, textView);
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$readFps$218(String str, TextView textView) {
        String str2;
        AdbManager adbManager = Adb.get(this);
        if (Shell.ready(adbManager)) {
            GameBoost.Fps fpsFpsNow = GameBoost.fpsNow(adbManager, str);
            if (fpsFpsNow.ok()) {
                str2 = "about " + Math.round(fpsFpsNow.fps) + " fps\nsource: " + fpsFpsNow.source + ", over adb\n(a short sample, not the game's internal counter)";
            } else {
                str2 = "Frame rate is not available right now.\n" + fpsFpsNow.note + "\n\nThe app will not show a number it cannot measure. Start the game, make sure it is on screen, and tap this again; the overlay shows the same reason while it waits.";
            }
        } else {
            str2 = "Frame rate: not read - no adb connection (" + Adb.lastError + ")";
        }
        report(textView, str2);
    }

    void refreshUsers(LinearLayout linearLayout, LinearLayout linearLayout2) {
        List<String[]> listSecondUsers = Activator.secondUsers();
        if (listSecondUsers.isEmpty()) {
            linearLayout.setVisibility(8);
            return;
        }
        linearLayout.setVisibility(0);
        StringBuilder sb = new StringBuilder();
        Iterator<String[]> it = listSecondUsers.iterator();
        while (it.hasNext()) {
            sb.append(it.next()[1]).append(',');
        }
        if (sb.toString().equals(linearLayout2.getTag())) {
            return;
        }
        linearLayout2.setTag(sb.toString());
        linearLayout2.removeAllViews();
        for (String[] strArr : listSecondUsers) {
            final int i = Integer.parseInt(strArr[1]);
            final String str = strArr[2];
            final String strUserKind = Diag.userKind(strArr[0]);
            linearLayout2.addView(text("User " + i + " (" + str + "): " + userKindName(strUserKind), 13, true), lp(6));
            linearLayout2.addView(btn("Remove user " + i, new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda237
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$refreshUsers$219(i, str, strUserKind, view);
                }
            }), lp(8));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshUsers$219(int i, String str, String str2, View view) {
        confirmRemoveUser(i, str, str2);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:23:0x0044  */
    String userKindName(String str) {
        switch (str) {
            case "dual":
                return "Samsung Dual Messenger";
            case "secure":
                return "Secure Folder";
            case "private":
                return "Private space";
            case "work":
                return "a work profile";
            case "guest":
                return "a guest user";
            case "clone":
                return "a cloned app";
            default:
                return "an extra user";
        }
    }

    void confirmRemoveUser(final int i, final String str, String str2) {
        new AlertDialog.Builder(this).setTitle("Remove user " + i + "?").setMessage("This runs pm remove-user " + i + " on the phone over adb.\n\nUser " + i + " is " + userKindName(str2) + ". Removing it deletes that second copy of every app inside it and all of its data, including its chats and files. It cannot be undone, so it is your call.\n\nAfter it finishes the phone check runs again by itself and shows what is left.").setPositiveButton("Remove it", new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda313
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                MainActivity.this.lambda$confirmRemoveUser$220(i, str, dialogInterface, i2);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmRemoveUser$220(int i, String str, DialogInterface dialogInterface, int i2) {
        runRemoveUser(i, str);
    }

    void runRemoveUser(final int i, final String str) {
        lambda$applyOptNow$6("Removing user " + i + " ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda279
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$runRemoveUser$222(i, str);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runRemoveUser$222(int i, String str) {
        final String strRemoveUser = Activator.removeUser(this, i, str);
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda263
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$runRemoveUser$221(strRemoveUser);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runRemoveUser$221(String str) {
        lambda$applyOptNow$6(str);
        Runnable runnable = Activator.listener;
        if (runnable != null) {
            try {
                runnable.run();
            } catch (Throwable thc) {
                Trace.swallow("MainActivity:1950", thc);
            }
        }
    }

    String firstLine(String str) {
        if (str == null || str.isEmpty()) {
            return "(nothing)";
        }
        int iIndexOf = str.indexOf(10);
        if (iIndexOf >= 0) {
            str = str.substring(0, iIndexOf);
        }
        if (str.length() <= 90) {
            return str;
        }
        return str.substring(0, 90) + "...";
    }

    String firstLines(String str, int i) {
        if (str == null) {
            return BuildConfig.FLAVOR;
        }
        String[] strArrSplit = str.split("\n");
        StringBuilder sb = new StringBuilder();
        for (int i2 = 0; i2 < strArrSplit.length && i2 < i; i2++) {
            sb.append(strArrSplit[i2].trim()).append('\n');
        }
        return sb.toString().trim();
    }

    void checkGameMode(final TextView textView) {
        textView.setText("Asking ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda239
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$checkGameMode$223(textView);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checkGameMode$223(TextView textView) {
        Throwable th = null;
        String str;
        String string;
        try {
            AdbManager adbManager = Adb.get(this);
            if (Shell.ready(adbManager)) {
                String strTrim = Shell.run(adbManager, "cmd game").trim();
                String strGame = GameBoost.game(this);
                StringBuilder sb = new StringBuilder();
                if (strTrim.isEmpty()) {
                    sb.append("cmd game gave no output, so this build may not have the game service.\n");
                } else {
                    sb.append(firstLines(strTrim, 6)).append('\n');
                }
                if (strGame != null && !strGame.isEmpty()) {
                    String strTrim2 = Shell.run(adbManager, GameBoost.gameMode(strGame, true)).trim();
                    StringBuilder sbAppend = sb.append("performance mode: ");
                    if (strTrim2.isEmpty()) {
                        strTrim2 = "(accepted, no output)";
                    }
                    sbAppend.append(strTrim2).append('\n');
                }
                string = sb.toString();
            } else {
                string = "Game Mode: not checked - " + Adb.lastError;
            }
        } catch (Throwable thc) {
            String simpleName = thc.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = ": " + th.getMessage();
            }
            string = "Game Mode: the check failed - " + simpleName + str;
        }
        report(textView, string);
    }

    void stopChosen(final TextView textView) {
        textView.setText("Closing background processes ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda152
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$stopChosen$224(textView);
            }
        }, "free-background").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$stopChosen$224(TextView textView) {
        String string;
        long jMemMb = memMb();
        if (Shell.ready(Adb.get(this))) {
            StringBuilder sb = new StringBuilder();
            Iterator<String> it = GameBoost.stopCmds(this).iterator();
            while (it.hasNext()) {
                String strRun = Adb.run(this, it.next());
                String strTrim = strRun == null ? "no answer" : strRun.trim();
                if (strTrim.isEmpty()) {
                    strTrim = "done";
                }
                sb.append(strTrim);
            }
            string = sb.toString();
        } else {
            string = "not done - " + Adb.lastError;
        }
        long jMemMb2 = memMb();
        String str = "Background: " + string + "\nFree RAM " + jMemMb + " -> " + jMemMb2 + " MB";
        if (string.equals("done") && jMemMb2 <= jMemMb) {
            str = str + "\nNothing was in the background worth closing, so nothing changed.";
        }
        Activator.log("Free the background: " + str.replace('\n', ' '));
        report(textView, str);
    }

    String gameName() {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            return "No game chosen";
        }
        try {
            return String.valueOf(this.pm.getApplicationLabel(this.pm.getApplicationInfo(strGame, 0))) + "\n" + strGame;
        } catch (Throwable thc) {
            return strGame;
        }
    }

    void chooseGame(final TextView textView, List<Switch> list) {
        lambda$applyOptNow$6("Loading games ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda236
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$chooseGame$229(textView, list);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseGame$229(final TextView textView, List list) {
        final ArrayList arrayList = new ArrayList();
        final ArrayList arrayList2 = new ArrayList();
        try {
            for (ApplicationInfo applicationInfo : this.pm.getInstalledApplications(0)) {
                if (!applicationInfo.packageName.equals(getPackageName()) && this.pm.getLaunchIntentForPackage(applicationInfo.packageName) != null) {
                    if (applicationInfo.category == 0) {
                        arrayList.add(applicationInfo);
                    } else {
                        arrayList2.add(applicationInfo);
                    }
                }
            }
            Comparator comparator = new Comparator() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda98
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return MainActivity.this.lambda$chooseGame$225((ApplicationInfo) obj, (ApplicationInfo) obj2);
                }
            };
            Collections.sort(arrayList, comparator);
            Collections.sort(arrayList2, comparator);
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:2064", thc);
        }
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda99
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$chooseGame$228(arrayList, arrayList2, textView, list);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ int lambda$chooseGame$225(ApplicationInfo applicationInfo, ApplicationInfo applicationInfo2) {
        String string;
        String string2;
        try {
            string = this.pm.getApplicationLabel(applicationInfo).toString();
        } catch (Throwable thc) {
            string = applicationInfo.packageName;
        }
        try {
            string2 = this.pm.getApplicationLabel(applicationInfo2).toString();
        } catch (Throwable th2) {
            string2 = applicationInfo2.packageName;
        }
        return string.compareToIgnoreCase(string2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseGame$228(List list, List list2, final TextView textView, final List list3) {
        if (isDestroyed() || !this.boostScreen) {
            return;
        }
        ArrayList arrayList = new ArrayList(list);
        arrayList.addAll(list2);
        if (arrayList.isEmpty()) {
            lambda$applyOptNow$6("No apps with a launcher found on this phone");
        } else {
            showAppMultiPicker("Choose the game (tick as many as you like)", arrayList, new AppPickList() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda176
                @Override // com.tb.factoryreset.MainActivity.AppPickList
                public final void picked(List list4) {
                    MainActivity.this.lambda$chooseGame$226(textView, list3, list4);
                }
            }, new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda177
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$chooseGame$227(textView, list3);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseGame$226(TextView textView, List list, List list2) {
        String str;
        String str2 = ((ApplicationInfo) list2.get(0)).packageName;
        GameBoost.setGame(this, str2);
        textView.setText(gameName());
        textView.setTextColor(this.TXT);
        applyProfile(str2, list);
        Iterator it = list2.iterator();
        while (it.hasNext()) {
            GameBoost.addMyGame(this, ((ApplicationInfo) it.next()).packageName);
        }
        if (list2.size() == 1) {
            str = "Chosen: " + str2;
        } else {
            str = "Chosen: " + str2 + ", and " + list2.size() + " apps added to My games";
        }
        lambda$applyOptNow$6(str);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* JADX INFO: renamed from: askPackage, reason: merged with bridge method [inline-methods] */
    public void lambda$chooseGame$227(final TextView textView, List<Switch> list) {
        final EditText editTextField = field("com.example.game", false);
        dlg().setTitle("Package name").setMessage("The package name is the app's own id, for example com.tencent.ig. Android shows it at the bottom of the app's info page.").setView(editTextField).setPositiveButton("Use it", new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda20
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.lambda$askPackage$230(editTextField, textView, list, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$askPackage$230(EditText editText, TextView textView, List list, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        GameBoost.setGame(this, strTrim);
        textView.setText(gameName());
        textView.setTextColor(this.TXT);
        applyProfile(strTrim, list);
    }

    void showApps() {
        tabPage("App Manager", 0);
        this.root.addView(text("App Manager", 26, true));
        this.root.addView(text("The apps on this tablet: tap one for its options, long press to freeze or unfreeze. Games, the My games grid, the game picker and each game's settings are on the Gaming tab.", 12, false), lp(8));
        LinearLayout linearLayout = this.root;
        section("Apps on this phone");
        if (!isOwner()) {
            TextView textViewText = text("Not activated yet: view only. Freeze and uninstall block need Device Owner.", 13, true);
            textViewText.setTextColor(this.WARN);
            textViewText.setBackground(round(this.CARD, 12));
            textViewText.setPadding(dp(14), dp(10), dp(14), dp(10));
            linearLayout.addView(textViewText, lp(10));
        }
        EditText editText = new EditText(this);
        editText.setHint("Search apps");
        editText.setHintTextColor(this.SUB);
        editText.setTextColor(this.TXT);
        editText.setSingleLine(true);
        editText.setBackground(round(this.CARD, 12));
        editText.setPadding(dp(14), dp(12), dp(14), dp(12));
        linearLayout.addView(editText, lp(10));
        this.progress = new ProgressBar(this);
        this.progress.setIndeterminate(true);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(48), dp(48));
        layoutParams.gravity = 1;
        layoutParams.topMargin = dp(40);
        linearLayout.addView(this.progress, layoutParams);
        this.emptyMsg = text("Loading apps...", 14, false);
        this.emptyMsg.setGravity(17);
        linearLayout.addView(this.emptyMsg, lp(8));
        ListView listView = new ListView(this);
        listView.setDividerHeight(0);
        listView.setSelector(android.R.color.transparent);
        listView.setVisibility(8);
        listView.setNestedScrollingEnabled(true);
        listView.setOnTouchListener(new View.OnTouchListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda319
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return MainActivity.lambda$showApps$231(view, motionEvent);
            }
        });
        linearLayout.addView(listView, new LinearLayout.LayoutParams(-1, (int) (getResources().getDisplayMetrics().heightPixels * 0.8f)));
        isOwner();
        this.adapter = new AnonymousClass5(this, android.R.layout.simple_list_item_1, new ArrayList());
        listView.setAdapter((ListAdapter) this.adapter);
        this.filter = BuildConfig.FLAVOR;
        editText.addTextChangedListener(new TextWatcher() { // from class: com.tb.factoryreset.MainActivity.6
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                MainActivity.this.filter = editable.toString().toLowerCase();
                MainActivity.this.refreshList();
            }
        });
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda320
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                MainActivity.this.lambda$showApps$232(adapterView, view, i, j);
            }
        });
        listView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda321
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return MainActivity.this.lambda$showApps$233(adapterView, view, i, j);
            }
        });
        linearLayout.addView(text("Tap an app for options. Long press to freeze (red) or unfreeze.", 12, false), linearLayout.indexOfChild(editText) + 1, lp(6));
        this.frozenOnly = false;
        Button buttonSbtn = sbtn("Show frozen apps only", null);
        this.appsFzBtn = buttonSbtn;
        buttonSbtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda322
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showApps$234(view);
            }
        });
        linearLayout.addView(buttonSbtn, linearLayout.indexOfChild(editText) + 1, lp(6));
        loadApps(listView, editText);
    }

    static /* synthetic */ boolean lambda$showApps$231(View view, MotionEvent motionEvent) {
        int actionMasked = motionEvent.getActionMasked();
        view.getParent().requestDisallowInterceptTouchEvent((actionMasked == 1 || actionMasked == 3) ? false : true);
        return false;
    }

    /* JADX INFO: renamed from: com.tb.factoryreset.MainActivity$5, reason: invalid class name */
    class AnonymousClass5 extends ArrayAdapter<String> {
        AnonymousClass5(Context context, int i, List list) {
            super(context, i, list);
        }

        @Override // android.widget.ArrayAdapter, android.widget.Adapter
        public int getCount() {
            return MainActivity.this.shown.size();
        }

        @Override // android.widget.ArrayAdapter, android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            Throwable th = null;
            try {
                return rowView(i, view);
            } catch (Throwable thc) {
                try {
                    CrashLog.write(MainActivity.this, Thread.currentThread(), thc);
                } catch (Throwable th2) {
                    Trace.swallow("MainActivity:2132", th2);
                }
                TextView textView = new TextView(MainActivity.this);
                textView.setText("Could not draw this row: " + th.getClass().getSimpleName());
                textView.setTextColor(MainActivity.this.WARN);
                textView.setPadding(MainActivity.this.dp(14), MainActivity.this.dp(12), MainActivity.this.dp(14), MainActivity.this.dp(12));
                return textView;
            }
        }

        View rowView(int i, View view) {
            int i2;
            Drawable drawable;
            final ApplicationInfo applicationInfo = MainActivity.this.shown.get(i);
            View view2 = view;
            if (view == null) {
                FrameLayout frameLayout = new FrameLayout(MainActivity.this);
                frameLayout.setPadding(0, MainActivity.this.dp(3), 0, MainActivity.this.dp(3));
                LinearLayout linearLayout = new LinearLayout(MainActivity.this);
                linearLayout.setOrientation(0);
                linearLayout.setGravity(16);
                linearLayout.setBackground(MainActivity.this.round(MainActivity.this.CARD, 12));
                linearLayout.setPadding(MainActivity.this.dp(14), MainActivity.this.dp(10), MainActivity.this.dp(14), MainActivity.this.dp(10));
                ImageView imageView = new ImageView(MainActivity.this);
                imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
                imageView.setId(1001);
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MainActivity.this.dp(42), MainActivity.this.dp(42));
                layoutParams.rightMargin = MainActivity.this.dp(14);
                LinearLayout linearLayout2 = new LinearLayout(MainActivity.this);
                linearLayout2.setOrientation(1);
                TextView textViewText = MainActivity.this.text(BuildConfig.FLAVOR, 15, true);
                textViewText.setId(1002);
                textViewText.setPadding(0, 0, 0, 0);
                TextView textViewText2 = MainActivity.this.text(BuildConfig.FLAVOR, 12, false);
                textViewText2.setId(1003);
                textViewText2.setPadding(0, 0, 0, 0);
                linearLayout2.addView(textViewText);
                linearLayout2.addView(textViewText2);
                linearLayout.addView(imageView, layoutParams);
                linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
                frameLayout.addView(linearLayout);
                view2 = frameLayout;
            }
            final ImageView imageView2 = (ImageView) view2.findViewById(1001);
            TextView textView = (TextView) view2.findViewById(1002);
            TextView textView2 = (TextView) view2.findViewById(1003);
            final String str = applicationInfo.packageName;
            boolean zContains = MainActivity.this.frozen.contains(str);
            View childAt = ((FrameLayout) view2).getChildAt(0);
            MainActivity mainActivity = MainActivity.this;
            MainActivity mainActivity2 = MainActivity.this;
            if (zContains) {
                i2 = mainActivity2.night ? -11918810 : -469033;
            } else {
                i2 = mainActivity2.CARD;
            }
            childAt.setBackground(mainActivity.round(i2, 12));
            String str2 = MainActivity.this.labels.get(str);
            if (str2 == null) {
                str2 = str;
            }
            textView.setText((zContains ? "FROZEN  " : BuildConfig.FLAVOR) + str2);
            textView.setTextColor(MainActivity.this.TXT);
            textView2.setText(str);
            imageView2.setTag(str);
            synchronized (MainActivity.this.icons) {
                drawable = MainActivity.this.icons.get(str);
            }
            if (drawable != null) {
                imageView2.setImageDrawable(drawable);
            } else {
                imageView2.setImageDrawable(null);
                MainActivity.this.pool.execute(new Runnable() { // from class: com.tb.factoryreset.MainActivity$5$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        AnonymousClass5.this.lambda$rowView$1(applicationInfo, str, imageView2);
                    }
                });
            }
            return view2;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$rowView$1(ApplicationInfo applicationInfo, final String str, final ImageView imageView) {
            Drawable defaultActivityIcon;
            try {
                defaultActivityIcon = MainActivity.this.pm.getApplicationIcon(applicationInfo);
            } catch (Throwable thc) {
                defaultActivityIcon = MainActivity.this.pm.getDefaultActivityIcon();
            }
            synchronized (MainActivity.this.icons) {
                MainActivity.this.icons.put(str, defaultActivityIcon);
            }
            final ImageView imageViewF = imageView;
            final Drawable defaultActivityIconF = defaultActivityIcon;
            MainActivity.this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$5$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.AnonymousClass5.lambda$rowView$0(str, imageViewF, defaultActivityIconF);
                }
            });
        }

        static /* synthetic */ void lambda$rowView$0(String str, ImageView imageView, Drawable drawable) {
            if (str.equals(imageView.getTag())) {
                imageView.setImageDrawable(drawable);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showApps$232(AdapterView adapterView, View view, int i, long j) {
        ApplicationInfo applicationInfoAppAt = appAt(i);
        if (applicationInfoAppAt != null) {
            appMenu(applicationInfoAppAt);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$showApps$233(AdapterView adapterView, View view, int i, long j) {
        ApplicationInfo applicationInfoAppAt = appAt(i);
        if (applicationInfoAppAt == null) {
            return true;
        }
        toggleFreeze(applicationInfoAppAt);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showApps$234(View view) {
        this.frozenOnly = !this.frozenOnly;
        refreshList();
    }

    void gameCards() {
        final TextView textViewText = text(BuildConfig.FLAVOR, 12, false);
        textViewText.setTypeface(Typeface.MONOSPACE);
        textViewText.setTextIsSelectable(true);
        final TextView textViewText2 = text(GameBoost.active(this) ? "Boost is on" : "Boost is off", 13, true);
        final ArrayList arrayList = new ArrayList();
        LinearLayout linearLayoutCard = card("My games", "Add any app here and tap its icon to play it. Opening one applies that game's profile and mouse settings and starts the side drawer. Hold an icon for the other actions.");
        final TextView textViewText3 = text(gameName(), 14, true);
        textViewText3.setTextColor(GameBoost.game(this).isEmpty() ? this.WARN : this.TXT);
        linearLayoutCard.addView(textViewText3, lp(8));
        linearLayoutCard.addView(sbtn("Choose the game", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda256
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$gameCards$235(textViewText3, arrayList, view);
            }
        }), lp(10));
        final LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayoutCard.addView(linearLayout, lp(10));
        final Runnable[] runnableArr = new Runnable[1];
        runnableArr[0] = new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda257
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$gameCards$236(linearLayout, runnableArr);
            }
        };
        runnableArr[0].run();
        this.myGamesRefreshNow = runnableArr[0];
        linearLayoutCard.addView(sbtn("Add an app", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda258
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$gameCards$237(runnableArr, view);
            }
        }), lp(12));
        linearLayoutCard.addView(sbtn("Save these options as this game's profile", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda259
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$gameCards$238(arrayList, view);
            }
        }), lp(8));
        linearLayoutCard.addView(text("Tap an icon to play it, hold it to make it the chosen game, load its saved profile or remove it. The drawer is a small tab on the right edge while you play: clear cache, free RAM, close background apps, put the screen back.", 11, false), lp(10));
        LinearLayout linearLayoutCard2 = card("Options", "What a game start turns on. Unchecked items are left alone.");
        String[] strArr = {"Wi-Fi low-latency lock (real: less Wi-Fi jitter, not more speed)", "Do Not Disturb: priority only (real)", "Animation speed from the card below (real: phone UI only, not game FPS)", "Game Mode: performance profile (adb, Android 12+)", "Lower render resolution for the game (adb, Android 13+)", "Free the background (adb, safe close)"};
        for (int i = 0; i < GameBoost.OPT_KEYS.length; i++) {
            Switch switchGswitch = gswitch(strArr[i], GameBoost.OPT_KEYS[i]);
            linearLayoutCard2.addView(switchGswitch);
            arrayList.add(switchGswitch);
        }
        if (!GameBoost.dndAllowed(this)) {
            TextView textViewText4 = text("Do Not Disturb is not allowed yet. ACTIVATE ALL on Home asks for it once and reports what the phone gave.", 12, false);
            textViewText4.setTextColor(this.WARN);
            linearLayoutCard2.addView(textViewText4, lp(10));
        }
        LinearLayout linearLayoutCard3 = card("Presets", "Fixed settings, not a guess. Pick one, then adjust anything by hand.");
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        String[] strArr2 = {"Balanced", "Performance", "Battery saver"};
        final Button[] buttonArr = new Button[3];
        int i2 = 0;
        for (int i3 = 3; i2 < i3; i3 = 3) {
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            if (i2 > 0) {
                layoutParams.leftMargin = dp(6);
            }
            Button buttonSbtn = sbtn(strArr2[i2], null);
            buttonArr[i2] = buttonSbtn;
            styleSel(buttonSbtn, GameBoost.p(this).getInt("preset", -1) == i2);
            final int i2F = i2;
            buttonSbtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda260
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$gameCards$239(i2F, arrayList, textViewText, textViewText2, buttonArr, view);
                }
            });
            linearLayout2.addView(buttonSbtn, layoutParams);
            i2++;
        }
        linearLayoutCard3.addView(linearLayout2, lp(10));
        linearLayoutCard3.addView(text("Balanced: Wi-Fi lock, Do Not Disturb, animations off, Game Mode performance.\nPerformance: all of the above plus lower render resolution, background apps stopped, and 85% screen resolution.\nBattery saver: Wi-Fi lock, Do Not Disturb, animations off, background apps stopped, no performance mode.", 11, false), lp(10));
        LinearLayout linearLayoutCard4 = card("Screen resolution", "The system's own resolution setting, changed over adb. No game file or memory is touched. Picking one here only saves it: it is applied when a game opens and put back when you come back to this app.");
        final TextView textViewText5 = text(BuildConfig.FLAVOR, 12, false);
        boolean z = true;
        textViewText5.setTextIsSelectable(true);
        linearLayoutCard4.addView(text("Resolution", 12, false), lp(10));
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        int[] iArr = {100, 85, 75, 65};
        String[] strArr3 = {"Off", "85%", "75%", "65%"};
        int i4 = 4;
        final Button[] buttonArr2 = new Button[4];
        int i5 = 0;
        while (i5 < i4) {
            final int i6 = iArr[i5];
            boolean z2 = GameBoost.dres(this) == i6 ? z : false;
            final int i5F = i5;
            Button buttonSbtn2 = sbtn(strArr3[i5F], new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda261
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$gameCards$240(i6, textViewText5, buttonArr2, i5F, view);
                }
            });
            buttonArr2[i5] = buttonSbtn2;
            styleSel(buttonSbtn2, z2);
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
            if (i5 > 0) {
                layoutParams2.leftMargin = dp(6);
            }
            linearLayout3.addView(buttonSbtn2, layoutParams2);
            i5++;
            i4 = 4;
            z = true;
        }
        linearLayoutCard4.addView(linearLayout3, lp(8));
        linearLayoutCard4.addView(sbtn("Restore display now", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda262
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$gameCards$241(textViewText5, view);
            }
        }), lp(10));
        linearLayoutCard4.addView(textViewText5, lp(10));
        linearLayoutCard4.addView(text("These stay until you put them back. Leaving the app, opening a game or locking the screen no longer undoes them: that was what made the graphics settings look like they switch off by themselves. Put them back here, from the side drawer while playing, or with: adb shell wm size reset", 11, false), lp(10));
        this.root.addView(text("Adding a game: tick as many as you like in one go. Opening a game applies its saved settings and starts the side drawer; coming back to the app puts the screen back.", 11, false), lp(10));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$gameCards$235(TextView textView, List list, View view) {
        chooseGame(textView, list);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$gameCards$237(Runnable[] runnableArr, View view) {
        chooseMyGame(runnableArr[0]);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$gameCards$238(List list, View view) {
        saveProfile(list);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$gameCards$239(int i, List list, TextView textView, TextView textView2, Button[] buttonArr, View view) {
        applyPreset(i, list, textView, textView2);
        GameBoost.p(this).edit().putInt("preset", i).commit();
        int i2 = 0;
        while (i2 < buttonArr.length) {
            styleSel(buttonArr[i2], i2 == i);
            i2++;
        }
        for (int i3 = 0; i3 < GameBoost.OPT_KEYS.length && i3 < list.size(); i3++) {
            applyOptNow(GameBoost.OPT_KEYS[i3], GameBoost.opt(this, GameBoost.OPT_KEYS[i3]));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$gameCards$240(int i, TextView textView, Button[] buttonArr, int i2, View view) {
        GameBoost.setDres(this, i);
        textView.setText(savedDresText(i));
        int i3 = 0;
        while (i3 < buttonArr.length) {
            styleSel(buttonArr[i3], i3 == i2);
            i3++;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$gameCards$241(TextView textView, View view) {
        restoreDisplayNow(textView);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* JADX INFO: renamed from: fillMyGames, reason: merged with bridge method [inline-methods] */
    public void lambda$gameCards$236(LinearLayout linearLayout, final Runnable[] runnableArr) {
        linearLayout.removeAllViews();
        Iterator it = new ArrayList(GameBoost.myGames(this)).iterator();
        while (true) {
            boolean z = true;
            if (!it.hasNext()) {
                break;
            }
            String str = (String) it.next();
            try {
                this.pm.getApplicationInfo(str, 0);
            } catch (Throwable thc) {
                z = false;
            }
            if (!z) {
                GameBoost.removeMyGame(this, str);
                Activator.log("Removed " + str + " from My games: it is no longer installed.");
            }
        }
        List<String> listMyGames = GameBoost.myGames(this);
        if (listMyGames.isEmpty()) {
            linearLayout.addView(text("No apps added yet. Tap Add an app, pick anything installed on the phone, and its icon appears here.", 12, false));
            return;
        }
        LinearLayout linearLayout2 = null;
        for (int i = 0; i < listMyGames.size(); i++) {
            final String str2 = listMyGames.get(i);
            if (i % 6 == 0) {
                linearLayout2 = new LinearLayout(this);
                linearLayout2.setOrientation(0);
                linearLayout.addView(linearLayout2, lp(6));
            }
            FrameLayout frameLayout = new FrameLayout(this);
            GradientDrawable gradientDrawableRound = round(this.CARD2, dp(16));
            if (str2.equals(GameBoost.game(this))) {
                gradientDrawableRound.setStroke(dp(3), this.ACC);
            }
            frameLayout.setBackground(gradientDrawableRound);
            ImageView imageView = new ImageView(this);
            try {
                imageView.setImageDrawable(this.pm.getApplicationIcon(str2));
            } catch (Throwable th2) {
                imageView.setImageResource(android.R.drawable.sym_def_app_icon);
            }
            imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(dp(44), dp(44));
            layoutParams.gravity = 17;
            frameLayout.addView(imageView, layoutParams);
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(dp(64), dp(64));
            layoutParams2.rightMargin = dp(12);
            layoutParams2.bottomMargin = dp(6);
            frameLayout.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda338
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$fillMyGames$242(str2, view);
                }
            });
            frameLayout.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda339
                @Override // android.view.View.OnLongClickListener
                public final boolean onLongClick(View view) {
                    return MainActivity.this.lambda$fillMyGames$243(str2, runnableArr, view);
                }
            });
            linearLayout2.addView(frameLayout, layoutParams2);
        }
        linearLayout.addView(text(listMyGames.size() + (listMyGames.size() == 1 ? " app" : " apps") + ". Tap one to play it, hold it for more.", 11, false), lp(10));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fillMyGames$242(String str, View view) {
        openGame(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$fillMyGames$243(String str, Runnable[] runnableArr, View view) {
        gameMenu(str, runnableArr[0]);
        return true;
    }

    void gameMenu(final String str, final Runnable runnable) {
        String string;
        try {
            string = this.pm.getApplicationLabel(this.pm.getApplicationInfo(str, 0)).toString();
        } catch (Throwable thc) {
            string = str;
        }
        final String stringF = string;
        dlg().setTitle(stringF).setItems(new String[]{"Open and play", "Open side by side", "Play time and info", "Make this the chosen game", "Load its saved profile", "Set as the side app", "Remove from My games"}, new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda278
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.lambda$gameMenu$244(str, stringF, runnable, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$gameMenu$244(String str, String str2, Runnable runnable, DialogInterface dialogInterface, int i) {
        if (i != 0) {
            if (i != 1) {
                if (i != 2) {
                    if (i != 3) {
                        if (i == 4) {
                            GameBoost.setGame(this, str);
                            lambda$applyOptNow$6("Chosen: " + str2 + ". Its saved profile is applied when you open it.");
                            safeTab(this.currentTab);
                            return;
                        } else if (i != 5) {
                            GameBoost.removeMyGame(this, str);
                            runnable.run();
                            lambda$applyOptNow$6("Removed");
                            return;
                        } else {
                            GameBoost.setSideApp(this, str);
                            lambda$applyOptNow$6(str2 + " is the side-by-side app");
                            return;
                        }
                    }
                    GameBoost.setGame(this, str);
                    lambda$applyOptNow$6("Chosen: " + str2);
                    safeTab(this.currentTab);
                    return;
                }
                gameInfo(str, str2);
                return;
            }
            openSideBySide(str);
            return;
        }
        openGame(str);
    }

    void openGame(String str) {
        try {
            Intent launchIntentForPackage = this.pm.getLaunchIntentForPackage(str);
            if (launchIntentForPackage == null) {
                lambda$applyOptNow$6("This app has no screen that can be opened");
                return;
            }
            GameBoost.setGame(this, str);
            Activator.log("Opening " + str + " from GAMING. Mouse settings: " + GameBoost.applyInput(this, str));
            if (!Settings.canDrawOverlays(this)) {
                launchIntentForPackage.addFlags(268435456);
                lambda$applyOptNow$6("Display over other apps is off, so the saved screen, game mode and the launch actions cannot run. Opening the game as it is.");
                startActivity(launchIntentForPackage);
                return;
            }
            startForegroundService(new Intent(this, (Class<?>) FpsOverlayService.class).setAction("com.tb.factoryreset.LAUNCH_GAME").putExtra("pkg", str));
            lambda$applyOptNow$6("Opening it: the saved screen, game mode, the launch actions and Do Not Disturb run first. Each one is in the log.");
            if (HudService.guidesOn(this) || HudService.counterOn(this) || HudService.panelOn(this)) {
                try {
                    startForegroundService(new Intent(this, (Class<?>) HudService.class));
                } catch (Throwable thc) {
                    Activator.log("Plugins could not start: " + thc.getMessage());
                }
            }
        } catch (Throwable th2) {
            lambda$applyOptNow$6("Could not open: " + th2.getClass().getSimpleName());
        }
    }

    long memMb() {
        try {
            ActivityManager activityManager = (ActivityManager) getSystemService("activity");
            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
            activityManager.getMemoryInfo(memoryInfo);
            return memoryInfo.availMem / 1048576;
        } catch (Throwable thc) {
            return -1L;
        }
    }

    String runCmd(String str) {
        String strRun = Adb.run(this, str);
        if (strRun == null) {
            return "no adb connection";
        }
        String strTrim = strRun.trim();
        return strTrim.isEmpty() ? "done" : strTrim;
    }

    void runLoad(final TextView textView, final int i) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            lambda$applyOptNow$6("Choose the game first");
        } else {
            textView.setText("Applying ...");
            new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda238
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$runLoad$245(textView, i);
                }
            }, "frame-load").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runLoad$245(TextView textView, int i) {
        AdbManager adbManager = Adb.get(this);
        if (!Shell.ready(adbManager)) {
            report(textView, "No adb connection: " + Adb.lastError + "\nNothing was applied.");
            return;
        }
        int iMaxHz = DisplayTweaks.maxHz(this);
        int iMin = i <= 0 ? iMaxHz : Math.min(i, iMaxHz);
        StringBuilder sb = new StringBuilder("FRAME RATE AND LOAD\n");
        sb.append("Panel: up to ").append(iMaxHz).append(" Hz, using ").append(DisplayTweaks.currentHz(this)).append(" Hz now\n");
        String strDisplayState = GameBoost.displayState(adbManager, this);
        sb.append("Display BEFORE: ").append(strDisplayState).append('\n');
        sb.append("Refresh rate locked to ").append(iMin).append(" Hz: ").append(runCmd(GameBoost.hzLockCmd(iMin))).append('\n');
        sb.append("Nothing else is changed by this button: no resolution, density, scaling, Game Mode, background apps or RAM.\n");
        try {
            Thread.sleep(800L);
        } catch (InterruptedException e) {
            Trace.swallow("runLoad", e);
        }
        String strDisplayState2 = GameBoost.displayState(adbManager, this);
        sb.append("Display AFTER:  ").append(strDisplayState2).append('\n');
        sb.append(strDisplayState.substring(0, Math.max(0, strDisplayState.indexOf("; mode:"))).equals(strDisplayState2.substring(0, Math.max(0, strDisplayState2.indexOf("; mode:")))) ? "Resolution and density did NOT move.\n" : "WARNING: resolution or density changed. Press Put it back.\n");
        Activator.log("Refresh rate button " + i + ": " + sb.toString().replace('\n', ' '));
        report(textView, sb.toString());
    }

    void capFps(final TextView textView, final int i) {
        final String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            lambda$applyOptNow$6("Choose the game first");
        } else {
            textView.setText("Asking the platform for a " + i + " fps cap ...");
            new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda126
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$capFps$246(strGame, i, textView);
                }
            }, "fps-cap").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$capFps$246(String str, int i, TextView textView) {
        report(textView, "Cap at " + i + " fps: " + runCmd(GameBoost.gameFpsCap(str, i)) + "\n\nThis asks the platform to hold the game at that rate. It cannot lift a game that is running slower than that.");
    }

    void undoLoad(final TextView textView) {
        final String strGame = GameBoost.game(this);
        textView.setText("Putting things back ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda245
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$undoLoad$247(textView, strGame);
            }
        }, "undo-load").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$undoLoad$247(TextView textView, String str) {
        StringBuilder sb = new StringBuilder("UNDO\n");
        AdbManager adbManager = Adb.get(this);
        if (!Shell.ready(adbManager)) {
            report(textView, "No adb connection: " + Adb.lastError);
            return;
        }
        sb.append("Refresh rate unlocked: ").append(runCmd(GameBoost.hzUnlockCmd())).append('\n');
        if (str != null && !str.isEmpty()) {
            sb.append("Game Mode back to default: ").append(runCmd(GameBoost.gameMode(str, false))).append('\n');
            sb.append("Game interventions reset: ").append(runCmd(GameBoost.gameReset(str))).append('\n');
            sb.append("Removed from the Doze whitelist: ").append(runCmd("cmd deviceidle whitelist -" + str)).append('\n');
        }
        sb.append("Screen resolution back: ").append(DisplayTweaks.restoreResolution(adbManager, this)).append('\n');
        GameBoost.setDres(this, 100);
        report(textView, sb.toString());
    }

    void showAppPicker(String str, List<ApplicationInfo> list, AppPick appPick) {
        showAppPicker(str, list, appPick, null);
    }

    void showAppPicker(String str, List<ApplicationInfo> list, final AppPick appPick, final Runnable runnable) {
        final String[] strArr = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            try {
                strArr[i] = this.pm.getApplicationLabel(list.get(i)).toString();
            } catch (Throwable thc) {
                strArr[i] = list.get(i).packageName;
            }
        }
        ListView listView = new ListView(this);
        listView.setDivider(null);
        listView.setAdapter((ListAdapter) new BaseAdapter() { // from class: com.tb.factoryreset.MainActivity.7
            @Override // android.widget.Adapter
            public int getCount() {
                return list.size();
            }

            @Override // android.widget.Adapter
            public Object getItem(int i2) {
                return list.get(i2);
            }

            @Override // android.widget.Adapter
            public long getItemId(int i2) {
                return i2;
            }

            @Override // android.widget.Adapter
            public View getView(int i2, View view, ViewGroup viewGroup) {
                LinearLayout linearLayout = new LinearLayout(MainActivity.this);
                linearLayout.setOrientation(0);
                linearLayout.setGravity(16);
                linearLayout.setPadding(MainActivity.this.dp(16), MainActivity.this.dp(9), MainActivity.this.dp(16), MainActivity.this.dp(9));
                ImageView imageView = new ImageView(MainActivity.this);
                try {
                    imageView.setImageDrawable(MainActivity.this.pm.getApplicationIcon((ApplicationInfo) list.get(i2)));
                } catch (Throwable th2) {
                    imageView.setImageResource(android.R.drawable.sym_def_app_icon);
                }
                linearLayout.addView(imageView, new LinearLayout.LayoutParams(MainActivity.this.dp(38), MainActivity.this.dp(38)));
                TextView textViewText = MainActivity.this.text(strArr[i2], 14, false);
                textViewText.setTextColor(MainActivity.this.TXT);
                textViewText.setPadding(MainActivity.this.dp(16), 0, 0, 0);
                linearLayout.addView(textViewText, new LinearLayout.LayoutParams(0, -2, 1.0f));
                return linearLayout;
            }
        });
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setLayoutParams(new ViewGroup.LayoutParams(-1, dp(420)));
        listView.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        frameLayout.addView(listView);
        AlertDialog.Builder negativeButton = dlg().setTitle(str).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null);
        if (runnable != null) {
            negativeButton.setNeutralButton("Type the package name", new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda5
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i2) {
                    runnable.run();
                }
            });
        }
        final AlertDialog alertDialogCreate = negativeButton.create();
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda6
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i2, long j) {
                MainActivity.lambda$showAppPicker$249(alertDialogCreate, appPick, list, adapterView, view, i2, j);
            }
        });
        alertDialogCreate.setView(frameLayout);
        alertDialogCreate.show();
    }

    static /* synthetic */ void lambda$showAppPicker$249(AlertDialog alertDialog, AppPick appPick, List list, AdapterView adapterView, View view, int i, long j) {
        try {
            alertDialog.dismiss();
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:2555", thc);
        }
        appPick.picked((ApplicationInfo) list.get(i));
    }

    void showAppMultiPicker(String str, List<ApplicationInfo> list, AppPickList appPickList) {
        showAppMultiPicker(str, list, appPickList, null);
    }

    void showAppMultiPicker(String str, List<ApplicationInfo> list, final AppPickList appPickList, final Runnable runnable) {
        final String[] strArr = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            try {
                strArr[i] = this.pm.getApplicationLabel(list.get(i)).toString();
            } catch (Throwable thc) {
                strArr[i] = list.get(i).packageName;
            }
        }
        final boolean[] zArr = new boolean[list.size()];
        final ListView listView = new ListView(this);
        listView.setDivider(null);
        listView.setAdapter((ListAdapter) new BaseAdapter() { // from class: com.tb.factoryreset.MainActivity.8
            @Override // android.widget.Adapter
            public int getCount() {
                return list.size();
            }

            @Override // android.widget.Adapter
            public Object getItem(int i2) {
                return list.get(i2);
            }

            @Override // android.widget.Adapter
            public long getItemId(int i2) {
                return i2;
            }

            @Override // android.widget.Adapter
            public View getView(int i2, View view, ViewGroup viewGroup) {
                LinearLayout linearLayout = new LinearLayout(MainActivity.this);
                linearLayout.setOrientation(0);
                linearLayout.setGravity(16);
                linearLayout.setPadding(MainActivity.this.dp(16), MainActivity.this.dp(8), MainActivity.this.dp(16), MainActivity.this.dp(8));
                CheckBox checkBox = new CheckBox(MainActivity.this);
                checkBox.setChecked(zArr[i2]);
                checkBox.setClickable(false);
                checkBox.setFocusable(false);
                linearLayout.addView(checkBox, new LinearLayout.LayoutParams(MainActivity.this.dp(40), MainActivity.this.dp(40)));
                ImageView imageView = new ImageView(MainActivity.this);
                try {
                    imageView.setImageDrawable(MainActivity.this.pm.getApplicationIcon((ApplicationInfo) list.get(i2)));
                } catch (Throwable th2) {
                    imageView.setImageResource(android.R.drawable.sym_def_app_icon);
                }
                linearLayout.addView(imageView, new LinearLayout.LayoutParams(MainActivity.this.dp(34), MainActivity.this.dp(34)));
                TextView textViewText = MainActivity.this.text(strArr[i2], 14, false);
                textViewText.setTextColor(MainActivity.this.TXT);
                textViewText.setPadding(MainActivity.this.dp(14), 0, 0, 0);
                linearLayout.addView(textViewText, new LinearLayout.LayoutParams(0, -2, 1.0f));
                return linearLayout;
            }
        });
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setLayoutParams(new ViewGroup.LayoutParams(-1, dp(440)));
        listView.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        frameLayout.addView(listView);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda252
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i2, long j) {
                MainActivity.lambda$showAppMultiPicker$250(zArr, listView, adapterView, view, i2, j);
            }
        });
        AlertDialog.Builder negativeButton = dlg().setTitle(str).setPositiveButton("Add the chosen", new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda253
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                MainActivity.this.lambda$showAppMultiPicker$251(list, zArr, appPickList, dialogInterface, i2);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null);
        if (runnable != null) {
            negativeButton.setNeutralButton("Type the package name", new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda254
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i2) {
                    runnable.run();
                }
            });
        }
        AlertDialog alertDialogCreate = negativeButton.create();
        alertDialogCreate.setView(frameLayout);
        alertDialogCreate.show();
    }

    static /* synthetic */ void lambda$showAppMultiPicker$250(boolean[] zArr, ListView listView, AdapterView adapterView, View view, int i, long j) {
        zArr[i] = !zArr[i];
        try {
            ((BaseAdapter) listView.getAdapter()).notifyDataSetChanged();
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:2610", thc);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAppMultiPicker$251(List list, boolean[] zArr, AppPickList appPickList, DialogInterface dialogInterface, int i) {
        ArrayList arrayList = new ArrayList();
        for (int i2 = 0; i2 < list.size(); i2++) {
            if (zArr[i2]) {
                arrayList.add((ApplicationInfo) list.get(i2));
            }
        }
        if (arrayList.isEmpty()) {
            lambda$applyOptNow$6("Nothing ticked");
        } else {
            appPickList.picked(arrayList);
        }
    }

    void chooseMyGame(final Runnable runnable) {
        lambda$applyOptNow$6("Loading apps ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda178
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$chooseMyGame$256(runnable);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseMyGame$256(final Runnable runnable) {
        final ArrayList arrayList = new ArrayList();
        try {
            for (ApplicationInfo applicationInfo : this.pm.getInstalledApplications(0)) {
                if (!applicationInfo.packageName.equals(getPackageName()) && this.pm.getLaunchIntentForPackage(applicationInfo.packageName) != null) {
                    arrayList.add(applicationInfo);
                }
            }
            Collections.sort(arrayList, new Comparator() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda52
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return MainActivity.this.lambda$chooseMyGame$253((ApplicationInfo) obj, (ApplicationInfo) obj2);
                }
            });
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:2642", thc);
        }
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda53
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$chooseMyGame$255(arrayList, runnable);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ int lambda$chooseMyGame$253(ApplicationInfo applicationInfo, ApplicationInfo applicationInfo2) {
        String string;
        String string2;
        try {
            string = this.pm.getApplicationLabel(applicationInfo).toString();
        } catch (Throwable thc) {
            string = applicationInfo.packageName;
        }
        try {
            string2 = this.pm.getApplicationLabel(applicationInfo2).toString();
        } catch (Throwable th2) {
            string2 = applicationInfo2.packageName;
        }
        return string.compareToIgnoreCase(string2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseMyGame$255(List list, final Runnable runnable) {
        if (isDestroyed() || !this.boostScreen) {
            return;
        }
        if (list.isEmpty()) {
            lambda$applyOptNow$6("No apps with a launcher found on this phone");
        } else {
            showAppMultiPicker("Add apps to My games", list, new AppPickList() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda297
                @Override // com.tb.factoryreset.MainActivity.AppPickList
                public final void picked(List list2) {
                    MainActivity.this.lambda$chooseMyGame$254(runnable, list2);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseMyGame$254(Runnable runnable, List list) {
        Iterator it = list.iterator();
        while (it.hasNext()) {
            GameBoost.addMyGame(this, ((ApplicationInfo) it.next()).packageName);
        }
        runnable.run();
        int size = GameBoost.myGames(this).size();
        lambda$applyOptNow$6("Added " + list.size() + ". " + size + (size == 1 ? " app" : " apps") + " in My games now.");
    }

    String inputText() {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            return "No game chosen yet: the settings below are saved once a game is chosen in Game profile.";
        }
        int iInSpeed = GameBoost.inSpeed(this, strGame);
        int iInNatural = GameBoost.inNatural(this, strGame);
        StringBuilder sb = new StringBuilder();
        sb.append("Saved for ").append(strGame).append(':').append('\n');
        String str = "not set";
        sb.append("pointer speed: ").append(iInSpeed > 0 ? String.valueOf(iInSpeed) : "not set").append('\n');
        StringBuilder sbAppend = sb.append("natural scrolling: ");
        if (iInNatural >= 0) {
            str = iInNatural == 1 ? "on" : "off";
        }
        sbAppend.append(str);
        return sb.toString();
    }

    String speedText() {
        String strValueOf;
        int iInSpeed = GameBoost.inSpeed(this, GameBoost.game(this));
        try {
            strValueOf = String.valueOf(Settings.System.getInt(getContentResolver(), "pointer_speed", -1));
        } catch (Throwable thc) {
            strValueOf = "unknown";
        }
        return "Pointer speed: " + (iInSpeed > 0 ? iInSpeed + " of 7" : "not set") + "   (phone now: " + strValueOf + ")";
    }

    void runMdm(boolean z, TextView textView) {
        runMdm(z, false, textView);
    }

    void runMdm(boolean z, boolean z2, TextView textView) {
        runMdm(z, z2, textView, null);
    }

    void runMdm(final boolean z, final boolean z2, final TextView textView, final Runnable runnable) {
        if (!isOwner()) {
            needActivation();
        } else {
            textView.setText(z ? "Setting ..." : "Removing ...");
            new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda247
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$runMdm$258(z, z2, textView, runnable);
                }
            }, "mdm").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runMdm$258(final boolean z, boolean z2, final TextView textView, final Runnable runnable) {
        final String strRun = MdmRun.run(this, z, z2);
        Activator.log((z ? "SET MDM: " : "REMOVE MDM: ") + strRun.replace('\n', ' '));
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda56
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$runMdm$257(textView, strRun, z, runnable);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runMdm$257(TextView textView, String str, boolean z, Runnable runnable) {
        textView.setText(str + "\n\n" + Mdm.summary(this));
        lambda$applyOptNow$6(z ? "SET MDM done" : "REMOVE MDM done");
        if (runnable != null) {
            try {
                runnable.run();
            } catch (Throwable thc) {
                Activator.log("The next step after MDM failed: " + String.valueOf(thc));
            }
        }
    }

    void attachSetup(final TextView textView, boolean z) {
        String str;
        detachSetup();
        if (z) {
            str = "Reattached to the set-up that is already running. Current step: " + (SetupState.STEP.isEmpty() ? "starting" : SetupState.STEP);
        } else {
            str = "Running in the background: you can close the app and it carries on. The notification shows the step.";
        }
        textView.setText(str + "\nEvery line is in LOG.");
        this.setupListener = new SetupState.Listener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda347
            @Override // com.tb.factoryreset.SetupState.Listener
            public final void line(String str2) {
                MainActivity.this.lambda$attachSetup$260(textView, str2);
            }
        };
        SetupState.LISTENERS.add(this.setupListener);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$attachSetup$260(final TextView textView, String str) {
        final String strTrim = str.trim();
        if (strTrim.startsWith("Step") || strTrim.startsWith("Link ") || strTrim.startsWith("Installing") || strTrim.startsWith("SET UP") || strTrim.startsWith("Audio:")) {
            runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda307
                @Override // java.lang.Runnable
                public final void run() {
                    textView.setText(strTrim + "\nEvery line is in LOG.");
                }
            });
        }
    }

    void detachSetup() {
        if (this.setupListener != null) {
            SetupState.LISTENERS.remove(this.setupListener);
            this.setupListener = null;
        }
    }

    void doEverything() {
        if (!isOwner()) {
            needActivation();
            return;
        }
        TextView textView = this.mdmAllOut;
        if (textView == null) {
            return;
        }
        attachSetup(textView, !SetupService.start(this, "everything", this.mdmLink == null ? BuildConfig.FLAVOR : this.mdmLink.getText().toString().trim()));
    }

    void undoEverything() {
        if (!isOwner()) {
            needActivation();
            return;
        }
        final TextView textView = this.mdmAllOut;
        if (textView == null) {
            return;
        }
        textView.setText("Undoing everything.\n");
        runMdm(false, true, textView, new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$undoEverything$263(textView);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$undoEverything$263(final TextView textView) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda340
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$undoEverything$262(textView);
            }
        }, "undo-wifi").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$undoEverything$262(final TextView textView) {
        final String strRemove = WifiSetup.remove(this);
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda323
            @Override // java.lang.Runnable
            public final void run() {
                textView.append("\nEnrollment network:\n" + strRemove + "\n\nUNDO IS DONE\n");
            }
        });
    }

    void fillMapList(final LinearLayout linearLayout) {
        linearLayout.removeAllViews();
        final String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            linearLayout.addView(text("Choose a game in GAMING first.", 12, false), lp(2));
            return;
        }
        List<Controls.C> listLoad = Controls.load(this, strGame);
        if (listLoad.isEmpty()) {
            linearLayout.addView(text("No controls saved for this game yet. Press Edit the controls on the game screen.", 12, false), lp(2));
            return;
        }
        for (int i = 0; i < listLoad.size(); i++) {
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(0);
            linearLayout2.setGravity(16);
            linearLayout2.addView(text(Controls.line(listLoad.get(i)), 12, false), new LinearLayout.LayoutParams(0, -2, 1.0f));
            final int iF = i;
            linearLayout2.addView(sbtn("Delete", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda305
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.lambda$fillMapList$264(strGame, iF, linearLayout, view);
                }
            }));
            linearLayout.addView(linearLayout2, lp(2));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fillMapList$264(String str, int i, LinearLayout linearLayout, View view) {
        List<Controls.C> listLoad = Controls.load(this, str);
        if (i < listLoad.size()) {
            listLoad.remove(i);
        }
        Controls.save(this, str, listLoad);
        if (MappingBridge.running()) {
            MappingBridge.send("CTRL " + Controls.serialize(listLoad));
        }
        fillMapList(linearLayout);
    }

    static String resultName(int i) {
        if (i == -1) {
            return "RESULT_OK";
        }
        return i == 0 ? "RESULT_CANCELED (closed or refused without a list)" : "result " + i;
    }

    static String addName(int i) {
        if (i == 0) {
            return "ADD_WIFI_RESULT_SUCCESS (0)";
        }
        if (i == 1) {
            return "ADD_WIFI_RESULT_ADD_OR_UPDATE_FAILED (1): Android could not add or update the network";
        }
        if (i == 2) {
            return "ADD_WIFI_RESULT_ALREADY_EXISTS (2)";
        }
        return i == -99 ? "no list returned" : "result " + i;
    }

    void wifiApprove(TextView textView, Runnable runnable) {
        Throwable th = null;
        if (this.wifiAsking) {
            return;
        }
        this.wifiAsking = true;
        this.wifiNext = runnable;
        if (textView != null) {
            this.wifiOut = textView;
        }
        if (this.wifiOut != null) {
            this.wifiOut.append("\nThe Enrollment network needs your approval" + (this.wifiTofu ? " (trust-on-first-use version)" : BuildConfig.FLAVOR) + ". Android's own screen opens now: tap SAVE on it.\n");
        }
        try {
            Intent intent = new Intent("android.settings.WIFI_ADD_NETWORKS");
            intent.putParcelableArrayListExtra("android.provider.extra.WIFI_NETWORK_LIST", WifiSetup.screenList(this.wifiTofu));
            startActivityForResult(intent, REQ_WIFI);
        } catch (Throwable thc) {
            this.wifiAsking = false;
            wifiApproveDone(false, "Android's approval screen could not be opened: " + WifiSetup.why(th));
        }
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        ArrayList<Integer> integerArrayListExtra = null;
        super.onActivityResult(i, i2, intent);
        if (i == REQ_ACTIVATE) {
            Activator.log("ACTIVATE ALL: back from a system screen (result " + i2 + ").");
            this.ui.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda357
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.activateStep();
                }
            }, 700L);
            return;
        }
        if (i == REQ_REC) {
            if (i2 != -1 || intent == null) {
                ScreenRecorderService.last = "Not recorded: Android's dialog was " + (i2 == 0 ? "cancelled" : "closed with code " + i2) + ".";
                lambda$applyOptNow$6(ScreenRecorderService.last);
                return;
            } else {
                ScreenRecorderService.pendingCode = i2;
                ScreenRecorderService.pendingData = intent;
                startForegroundService(new Intent(this, (Class<?>) ScreenRecorderService.class).setAction("com.tb.factoryreset.REC_START"));
                lambda$applyOptNow$6("Recording started. Stop it from the notification.");
                return;
            }
        }
        if (i != REQ_WIFI) {
            return;
        }
        boolean z = false;
        this.wifiAsking = false;
        int iIntValue = -99;
        if (intent == null) {
            integerArrayListExtra = null;
        } else {
            try {
                integerArrayListExtra = intent.getIntegerArrayListExtra("android.provider.extra.WIFI_NETWORK_RESULT_LIST");
            } catch (Throwable thc) {
                Trace.swallow("MainActivity:2832", thc);
            }
        }
        if (integerArrayListExtra != null && !integerArrayListExtra.isEmpty()) {
            iIntValue = integerArrayListExtra.get(0).intValue();
        }
        if (iIntValue == 0 || iIntValue == 2) {
            z = true;
        }
        String str = "Android's add-network screen answered: " + resultName(i2) + "; network: " + addName(iIntValue);
        if (!z && !this.wifiTofu) {
            this.wifiTofu = true;
            if (this.wifiOut != null) {
                this.wifiOut.append("Wi-Fi: " + str + "\nTrying once more with trust-on-first-use (no certificate set, Android shows it once to accept).\n");
            }
            this.ui.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda358
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$onActivityResult$265();
                }
            }, 400L);
            return;
        }
        wifiApproveDone(z, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResult$265() {
        wifiApprove(null, this.wifiNext);
    }

    void wifiApproveDone(boolean z, String str) {
        TextView textView = this.wifiOut;
        Runnable runnable = this.wifiNext;
        this.wifiOut = null;
        this.wifiNext = null;
        this.wifiTofu = false;
        this.wifiAsking = false;
        SetupState.wifiPending(this, false);
        String strListedLine = WifiSetup.listedLine(this);
        if (textView != null) {
            textView.append("Wi-Fi: " + str + "\nRead back: " + strListedLine + "\n");
        }
        if (!z) {
            dlg().setTitle("Enrollment network NOT saved").setMessage(str + "\n\nAdd it by hand:\n\n" + WifiSetup.manualSteps()).setNegativeButton("Close", (DialogInterface.OnClickListener) null).setPositiveButton("Open Wi-Fi settings", new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda96
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    MainActivity.this.lambda$wifiApproveDone$266(dialogInterface, i);
                }
            }).show();
        }
        if (runnable != null) {
            runnable.run();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$wifiApproveDone$266(DialogInterface dialogInterface, int i) {
        try {
            startActivity(new Intent("android.settings.WIFI_SETTINGS"));
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:2856", thc);
        }
    }

    void confirmRemoveMdm(final TextView textView) {
        if (!isOwner()) {
            needActivation();
        } else {
            final List<String> listInstalledByMdm = Mdm.installedByMdm(this);
            dlg().setTitle("Remove the MDM set?").setMessage("Every policy SET MDM changed goes back to the value recorded before it was set. Nothing is wiped and the device owner stays.").setNegativeButton("Keep it", (DialogInterface.OnClickListener) null).setPositiveButton("Remove", new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda226
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    MainActivity.this.lambda$confirmRemoveMdm$269(listInstalledByMdm, textView, dialogInterface, i);
                }
            }).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmRemoveMdm$269(List list, final TextView textView, DialogInterface dialogInterface, int i) {
        String str;
        if (list.isEmpty()) {
            str = "SET MDM has not installed any app, so there is nothing else to remove.";
        } else {
            str = "SET MDM installed " + list.size() + " app" + (list.size() == 1 ? BuildConfig.FLAVOR : "s") + ":\n\n" + joinLines(list) + "\n\nUninstall " + (list.size() == 1 ? "it" : "them") + " too? Nothing that was on the tablet before is touched.";
        }
        AlertDialog.Builder negativeButton = dlg().setTitle("Also uninstall the apps SET MDM installed?").setMessage(str).setNegativeButton(list.isEmpty() ? "Close" : "Keep the apps", new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda285
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface2, int i2) {
                MainActivity.this.lambda$confirmRemoveMdm$267(textView, dialogInterface2, i2);
            }
        });
        if (!list.isEmpty()) {
            negativeButton.setPositiveButton("Uninstall " + (list.size() != 1 ? "them" : "it"), new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda286
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface2, int i2) {
                    MainActivity.this.lambda$confirmRemoveMdm$268(textView, dialogInterface2, i2);
                }
            });
        }
        negativeButton.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmRemoveMdm$267(TextView textView, DialogInterface dialogInterface, int i) {
        runMdm(false, false, textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmRemoveMdm$268(TextView textView, DialogInterface dialogInterface, int i) {
        runMdm(false, true, textView);
    }

    static String joinLines(List<String> list) {
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = list.iterator();
        while (it.hasNext()) {
            sb.append("• ").append(it.next()).append('\n');
        }
        return sb.toString().trim();
    }

    void startKeepAlive() {
        try {
            startForegroundService(new Intent(this, (Class<?>) KeepAliveService.class));
        } catch (Throwable thc) {
            lambda$applyOptNow$6("Could not start the background service: " + thc.getMessage());
        }
    }

    void stopKeepAlive() {
        try {
            stopService(new Intent(this, (Class<?>) KeepAliveService.class));
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:2897", thc);
        }
    }

    String backgroundText() {
        return (KeepAliveService.RUNNING ? "Running." : "Not running.") + "\nBattery exemption: " + (KeepAliveService.batteryFree(this) ? "allowed" : "not allowed") + "\nBridge wanted in the background: " + (KeepAliveService.wantsBridge(this) ? "yes" : "no") + "\nPlugins wanted in the background: " + (KeepAliveService.wantsPlugins(this) ? "yes" : "no");
    }

    void startHud() {
        KeepAliveService.setWantsPlugins(this, true);
        try {
            startForegroundService(new Intent(this, (Class<?>) HudService.class));
        } catch (Throwable thc) {
            lambda$applyOptNow$6("Could not start the plugins: " + thc.getMessage());
        }
    }

    void openSideBySide(String str) {
        String strSideApp = GameBoost.sideApp(this);
        if (strSideApp == null || strSideApp.isEmpty()) {
            lambda$applyOptNow$6("Choose the second app first: hold an app in My games, then Set as the side app");
            return;
        }
        Intent launchIntentForPackage = getPackageManager().getLaunchIntentForPackage(str);
        if (launchIntentForPackage == null) {
            lambda$applyOptNow$6("This app has no way to open it");
            return;
        }
        launchIntentForPackage.addFlags(268435456);
        try {
            startActivity(launchIntentForPackage);
            Intent launchIntentForPackage2 = getPackageManager().getLaunchIntentForPackage(strSideApp);
            if (launchIntentForPackage2 == null) {
                lambda$applyOptNow$6("The second app is not installed any more");
                return;
            }
            launchIntentForPackage2.addFlags(402657280);
            try {
                startActivity(launchIntentForPackage2);
                lambda$applyOptNow$6("Opened both. If they are not side by side, drag the game into split screen once and it remembers");
            } catch (Throwable thc) {
                lambda$applyOptNow$6("Opened the game. The second app did not open.");
            }
        } catch (Throwable th2) {
            lambda$applyOptNow$6("Could not open it: " + th2.getClass().getSimpleName());
        }
    }

    void gameInfo(final String str, final String str2) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda334
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$gameInfo$271(str, str2);
            }
        }, "game-info").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$gameInfo$271(String str, final String str2) {
        StringBuilder sb = new StringBuilder();
        try {
            PackageInfo packageInfo = this.pm.getPackageInfo(str, 0);
            sb.append("Version ").append(packageInfo.versionName).append(" (").append(packageInfo.versionCode).append(")\n");
            sb.append("Installed ").append(new SimpleDateFormat("d MMM yyyy", Locale.US).format(new Date(packageInfo.firstInstallTime))).append("\n");
            sb.append("APK ").append(String.format(Locale.US, "%.1f", Double.valueOf(new File(this.pm.getApplicationInfo(str, 0).sourceDir).length() / 1048576.0d))).append(" MB\n");
        } catch (Throwable thc) {
            sb.append("Could not read the package info\n");
        }
        sb.append(GameBoost.playtimeText(this, str)).append("\n");
        sb.append("Controls: ").append(Controls.load(this, str).size());
        final String string = sb.toString();
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda243
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$gameInfo$270(str2, string);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$gameInfo$270(String str, String str2) {
        dlg().setTitle(str).setMessage(str2).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    String mapStatusText() {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            return "No game chosen in GAMING yet.";
        }
        return (MappingBridge.running() ? "Bridge: running." : "Bridge: stopped.") + "\nGame: " + strGame + "\nControls: " + Controls.load(this, strGame).size();
    }

    String lookText() {
        return "Mouse look sensitivity: " + String.format(Locale.US, "%.1f", Float.valueOf(GameBoost.mapSens(this, GameBoost.game(this))));
    }

    void runFpsProof() {
        lambda$applyOptNow$6("Frame counter test starts in 8 seconds. Switch to the game now and keep it in front (about 25 s).");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda327
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$runFpsProof$273();
            }
        }, "fps-proof").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runFpsProof$273() {
        String strFpsProof;
        try {
            Thread.sleep(8000L);
        } catch (InterruptedException e) {
            Trace.swallow("fps-proof", e);
        }
        try {
            strFpsProof = GameBoost.fpsProof(Adb.get(this), GameBoost.game(this));
        } catch (Throwable thc) {
            strFpsProof = "Frame counter test failed: " + thc.getClass().getName() + " - " + thc.getMessage();
        }
        Activator.log(BuildConfig.FLAVOR);
        for (String str : strFpsProof.split("\n")) {
            Activator.log(str);
        }
        final String strFpsProofF = strFpsProof;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda150
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$runFpsProof$272(strFpsProofF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runFpsProof$272(String str) {
        copy("frame counter test", str);
        lambda$applyOptNow$6("Copied the whole report. Paste it here.");
    }

    void runFpsReport() {
        final String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            lambda$applyOptNow$6("Choose a game first");
        } else {
            lambda$applyOptNow$6("Reading the phone's frame-timing output ...");
            new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda61
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$runFpsReport$275(strGame);
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runFpsReport$275(String str) {
        final String strFpsDiagnostic = GameBoost.fpsDiagnostic(Adb.get(this), str);
        Activator.log(BuildConfig.FLAVOR);
        for (String str2 : strFpsDiagnostic.split("\n")) {
            Activator.log(str2);
        }
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda298
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$runFpsReport$274(strFpsDiagnostic);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runFpsReport$274(String str) {
        copy("frame rate report", str);
        lambda$applyOptNow$6("Copied. Send it here and the exact cause is in it.");
    }

    void measure(EditText editText, EditText editText2, final TextView textView) {
        final String strTrim = editText.getText().toString().trim();
        final int iNum = num(editText2);
        if (strTrim.isEmpty()) {
            lambda$applyOptNow$6("Type a host");
            return;
        }
        if (iNum <= 0 || iNum > 65535) {
            lambda$applyOptNow$6("Type a port, for example 53 or 443");
            return;
        }
        GameBoost.setHost(this, strTrim, iNum);
        textView.setText("Measuring " + strTrim + ":" + iNum + " ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda246
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$measure$277(strTrim, iNum, textView);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$measure$277(String str, int i, final TextView textView) {
        final String str2;
        GameBoost.Ping ping = GameBoost.ping(str, i, 4);
        if (ping.samples == 0) {
            str2 = "No answer from " + str + ":" + i + " (" + (ping.error == null ? "timeout" : ping.error) + "). The port may be closed, or the network blocks it.";
        } else {
            str2 = str + ":" + i + "\n  replies: " + ping.samples + " of " + (ping.samples + ping.lost) + "   lost: " + ping.lost + "\n  min " + Math.round(ping.min) + " ms   avg " + Math.round(ping.avg) + " ms   max " + Math.round(ping.max) + " ms\n  jitter " + Math.round(ping.jitter) + " ms";
        }
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda337
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$measure$276(textView, str2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$measure$276(TextView textView, String str) {
        if (this.boostScreen) {
            textView.setText(str);
        }
    }

    void addRestrictionSwitch(String str, final String str2) {
        Switch switchSw = sw(str);
        if (isOwner()) {
            switchSw.setChecked(this.dpm.getUserRestrictions(this.admin).getBoolean(str2, false));
        }
        switchSw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda255
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.lambda$addRestrictionSwitch$278(str2, compoundButton, z);
            }
        });
        this.target.addView(switchSw);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addRestrictionSwitch$278(String str, CompoundButton compoundButton, boolean z) {
        setRestriction(str, z);
    }

    void setRestriction(String str, boolean z) {
        try {
            if (z) {
                this.dpm.addUserRestriction(this.admin, str);
            } else {
                this.dpm.clearUserRestriction(this.admin, str);
            }
        } catch (Exception e) {
            lambda$applyOptNow$6("Failed: " + e.getMessage());
        }
    }

    void releaseOwner(final TextView textView) {
        if (!isOwner()) {
            needActivation();
            return;
        }
        if (textView != null) {
            textView.setText("Releasing ... this checks every installed app, so it can take a few seconds.");
        }
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda91
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$releaseOwner$280(textView);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$releaseOwner$280(TextView textView) {
        List<ApplicationInfo> arrayList;
        StringBuilder sb = new StringBuilder("RELEASE\n");
        boolean zIsDeviceOwnerApp = true;
        Persistence.markRelease(this, true);
        String[] strArr = {"no_usb_file_transfer", "no_bluetooth", "no_install_unknown_sources", "no_set_wallpaper", "no_safe_boot", "no_factory_reset", "no_config_wifi"};
        for (int i = 0; i < 7; i++) {
            String str = strArr[i];
            String strSubstring = str.startsWith("no_") ? str.substring(3) : str;
            try {
                this.dpm.clearUserRestriction(this.admin, str);
                sb.append("Restriction cleared: ").append(strSubstring).append('\n');
            } catch (Throwable thc) {
                sb.append("Restriction ").append(strSubstring).append(": ").append(reason(thc)).append('\n');
            }
        }
        progress(textView, sb);
        try {
            this.dpm.setCameraDisabled(this.admin, false);
            sb.append("Camera: back on\n");
        } catch (Throwable th2) {
            sb.append("Camera: ").append(reason(th2)).append('\n');
        }
        try {
            this.dpm.setScreenCaptureDisabled(this.admin, false);
            sb.append("Screen capture: back on\n");
        } catch (Throwable th3c) {
            sb.append("Screen capture: ").append(reason(th3c)).append('\n');
        }
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                this.dpm.setUsbDataSignalingEnabled(true);
                sb.append("USB data: back on\n");
            } catch (Throwable th4) {
                sb.append("USB data: ").append(reason(th4)).append('\n');
            }
        }
        progress(textView, sb);
        try {
            arrayList = this.pm.getInstalledApplications(0);
        } catch (Throwable th5) {
            arrayList = new ArrayList<>();
        }
        List<ApplicationInfo> list = arrayList;
        Iterator<ApplicationInfo> it = list.iterator();
        int i2 = 0;
        int i3 = 0;
        int i4 = 0;
        int i5 = 0;
        while (it.hasNext()) {
            String str2 = it.next().packageName;
            int i6 = i2 + 1;
            if (i6 % 40 == 0) {
                progress(textView, sb.append("Checking apps: ").append(i6).append(" of ").append(list.size()).append("\n"));
            }
            try {
                if (this.dpm.isApplicationHidden(this.admin, str2)) {
                    this.dpm.setApplicationHidden(this.admin, str2, false);
                    i3++;
                }
            } catch (Throwable th6) {
                i5++;
            }
            try {
                if (this.dpm.isUninstallBlocked(this.admin, str2)) {
                    this.dpm.setUninstallBlocked(this.admin, str2, false);
                    i4++;
                }
            } catch (Throwable th7) {
                i5++;
            }
            i2 = i6;
        }
        sb.append("Apps: ").append(i3).append(" unhidden, ").append(i4).append(" unblocked");
        if (i5 > 0) {
            sb.append(", ").append(i5).append(" call(s) the phone refused");
        }
        sb.append('\n');
        progress(textView, sb);
        try {
            this.dpm.clearDeviceOwnerApp(getPackageName());
            sb.append("Device Owner: released\n");
        } catch (Throwable th8) {
            sb.append("Device Owner: the phone refused: ").append(reason(th8)).append('\n');
        }
        try {
            zIsDeviceOwnerApp = this.dpm.isDeviceOwnerApp(getPackageName());
        } catch (Throwable th9) {
            Trace.swallow("MainActivity:3198", th9);
        }
        sb.append(zIsDeviceOwnerApp ? "The phone still reports this app as Device Owner." : "The phone no longer reports this app as Device Owner.");
        if (!zIsDeviceOwnerApp) {
            Persistence.markRelease(this, false);
        }
        String string = sb.toString();
        Activator.log(string);
        report(textView, string);
        final boolean zIsDeviceOwnerAppF = zIsDeviceOwnerApp;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda146
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$releaseOwner$279(zIsDeviceOwnerAppF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$releaseOwner$279(boolean z) {
        lambda$applyOptNow$6(z ? "Release did not complete. The lines above say why." : "Released");
        try {
            safeTab(this.currentTab);
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:3208", thc);
        }
    }

    void progress(final TextView textView, StringBuilder sb) {
        final String string = sb.toString();
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda309
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$progress$281(textView, string);
            }
        });
    }

    static /* synthetic */ void lambda$progress$281(TextView textView, String str) {
        if (textView != null) {
            try {
                textView.setText(str);
            } catch (Throwable thc) {
                Trace.swallow("MainActivity:3216", thc);
            }
        }
    }

    String reason(Throwable th) {
        if (th == null) {
            return "failed";
        }
        String message = th.getMessage();
        return th.getClass().getSimpleName() + ((message == null || message.isEmpty()) ? BuildConfig.FLAVOR : ": " + message);
    }

    ScrollView page(String str) {
        this.onHome = false;
        this.boostScreen = false;
        Activator.listener = null;
        Activator.pairedListener = null;
        applyBars();
        int scrollY = (this.pageSv == null || str == null || !str.equals(this.lastPageTitle)) ? 0 : this.pageSv.getScrollY();
        this.lastPageTitle = str;
        this.tabSvTab = -1;
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(this.BG);
        this.pageSv = scrollView;
        keepScroll(scrollView, scrollY);
        this.root = new LinearLayout(this);
        this.root.setOrientation(1);
        this.root.setPadding(dp(20), dp(18), dp(20), dp(24));
        scrollView.addView(this.root);
        mount(scrollView, this.currentTab);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        this.root.addView(linearLayout);
        linearLayout.addView(text(str, 24, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button buttonSbtn = sbtn("Exit", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda101
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$page$282(view);
            }
        });
        buttonSbtn.setTextSize(12.0f);
        buttonSbtn.setBackground(round(this.CARD2, 10));
        Button buttonSbtn2 = sbtn("← Back", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda102
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$page$283(view);
            }
        });
        buttonSbtn2.setTextSize(12.0f);
        buttonSbtn2.setBackground(round(this.CARD2, 10));
        linearLayout.addView(buttonSbtn2, 0, new LinearLayout.LayoutParams(-2, -2));
        linearLayout.addView(buttonSbtn, new LinearLayout.LayoutParams(-2, -2));
        return scrollView;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$page$282(View view) {
        finishAndRemoveTask();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$page$283(View view) {
        lambda$onCreate$0();
    }

    void kv(LinearLayout linearLayout, String str, String str2) {
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(0, dp(5), 0, dp(5));
        TextView textViewText = text(str, 13, false);
        TextView textViewText2 = text(str2, 13, true);
        textViewText2.setGravity(8388613);
        linearLayout2.addView(textViewText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout2.addView(textViewText2, new LinearLayout.LayoutParams(0, -2, 1.3f));
        linearLayout.addView(linearLayout2);
    }

    String gb(long j) {
        return String.format(Locale.US, "%.1f GB", Double.valueOf(j / 1.073741824E9d));
    }

    void showInfo() {
        boolean z;
        float refreshRate;
        String str;
        page("Device info");
        StringBuilder sb = new StringBuilder();
        LinearLayout linearLayoutCard = card("Device", null);
        String[][] strArr = {new String[]{"Model", Build.MODEL}, new String[]{"Brand", Build.BRAND}, new String[]{"Manufacturer", Build.MANUFACTURER}, new String[]{"Device", Build.DEVICE}, new String[]{"Hardware", Build.HARDWARE}, new String[]{"Board", Build.BOARD}, new String[]{"CPU ABIs", TextUtils.join(", ", Build.SUPPORTED_ABIS)}};
        for (int i = 0; i < 7; i++) {
            String[] strArr2 = strArr[i];
            kv(linearLayoutCard, strArr2[0], strArr2[1]);
            sb.append(strArr2[0]).append(": ").append(strArr2[1]).append("\n");
        }
        LinearLayout linearLayoutCard2 = card("Android", null);
        String[][] strArr3 = {new String[]{"Version", Build.VERSION.RELEASE}, new String[]{"API level", String.valueOf(Build.VERSION.SDK_INT)}, new String[]{"Security patch", Build.VERSION.SECURITY_PATCH}, new String[]{"Build", Build.DISPLAY}, new String[]{"Kernel", String.valueOf(System.getProperty("os.version"))}, new String[]{"Uptime", (SystemClock.elapsedRealtime() / 3600000) + " h " + ((SystemClock.elapsedRealtime() / 60000) % 60) + " min"}, new String[]{"Device Owner", isOwner() ? "Yes" : "No"}};
        for (int i2 = 0; i2 < 7; i2++) {
            String[] strArr4 = strArr3[i2];
            kv(linearLayoutCard2, strArr4[0], strArr4[1]);
            sb.append(strArr4[0]).append(": ").append(strArr4[1]).append("\n");
        }
        LinearLayout linearLayoutCard3 = card("Battery", null);
        try {
            Intent intentRegisterReceiver = registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            int intExtra = intentRegisterReceiver.getIntExtra("level", -1);
            int intExtra2 = intentRegisterReceiver.getIntExtra("scale", 100);
            int intExtra3 = intentRegisterReceiver.getIntExtra("status", -1);
            int intExtra4 = intentRegisterReceiver.getIntExtra("plugged", 0);
            int intExtra5 = intentRegisterReceiver.getIntExtra("health", 0);
            String[] strArr5 = {"Unknown", "Unknown", "Charging", "Discharging", "Not charging", "Full"};
            String[] strArr6 = {"Unknown", "Unknown", "Good", "Overheat", "Dead", "Over voltage", "Failure", "Cold"};
            String[] strArr7 = {"Level", ((intExtra * 100) / Math.max(intExtra2, 1)) + "%"};
            String str2 = "Unknown";
            String[] strArr8 = {"Status", (intExtra3 < 0 || intExtra3 >= 6) ? "Unknown" : strArr5[intExtra3]};
            if (intExtra4 == 0) {
                str = "Battery";
            } else if (intExtra4 == 1) {
                str = "AC";
            } else if (intExtra4 == 2) {
                str = "USB";
            } else {
                str = intExtra4 == 4 ? "Wireless" : "Other";
            }
            String[] strArr9 = {"Power source", str};
            if (intExtra5 >= 0 && intExtra5 < 8) {
                str2 = strArr6[intExtra5];
            }
            String[][] strArr10 = {strArr7, strArr8, strArr9, new String[]{"Health", str2}, new String[]{"Temperature", (((double) intentRegisterReceiver.getIntExtra("temperature", 0)) / 10.0d) + " C"}, new String[]{"Voltage", intentRegisterReceiver.getIntExtra("voltage", 0) + " mV"}, new String[]{"Technology", String.valueOf(intentRegisterReceiver.getStringExtra("technology"))}};
            for (int i3 = 0; i3 < 7; i3++) {
                String[] strArr11 = strArr10[i3];
                kv(linearLayoutCard3, strArr11[0], strArr11[1]);
                sb.append(strArr11[0]).append(": ").append(strArr11[1]).append("\n");
            }
        } catch (Throwable thc) {
            kv(linearLayoutCard3, "Battery", "unavailable");
        }
        LinearLayout linearLayoutCard4 = card("Memory and storage", null);
        try {
            ActivityManager activityManager = (ActivityManager) getSystemService("activity");
            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
            activityManager.getMemoryInfo(memoryInfo);
            StatFs statFs = new StatFs(Environment.getDataDirectory().getPath());
            z = true;
            try {
                String[][] strArr12 = {new String[]{"RAM total", gb(memoryInfo.totalMem)}, new String[]{"RAM free", gb(memoryInfo.availMem)}, new String[]{"Storage total", gb(statFs.getTotalBytes())}, new String[]{"Storage free", gb(statFs.getAvailableBytes())}};
                for (int i4 = 0; i4 < 4; i4++) {
                    String[] strArr13 = strArr12[i4];
                    kv(linearLayoutCard4, strArr13[0], strArr13[1]);
                    sb.append(strArr13[0]).append(": ").append(strArr13[1]).append("\n");
                }
            } catch (Throwable th2) {
                kv(linearLayoutCard4, "Memory", "unavailable");
            }
        } catch (Throwable th3c) {
            z = true;
        }
        LinearLayout linearLayoutCard5 = card("Processor", "Real load read through the shell. Cleaning is the one OPTIMIZE button on Home; it closes background apps and trims caches and shows a reading before and after.");
        final TextView textViewText = text("Not read yet. Press Read processor.", 12, false);
        textViewText.setTypeface(Typeface.MONOSPACE);
        textViewText.setTextIsSelectable(z);
        linearLayoutCard5.addView(sbtn("Read processor", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda314
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showInfo$286(textViewText, view);
            }
        }), lp(8));
        linearLayoutCard5.addView(textViewText, lp(6));
        LinearLayout linearLayoutCard6 = card("Screen", null);
        try {
            Rect bounds = getWindowManager().getMaximumWindowMetrics().getBounds();
            int i5 = getResources().getDisplayMetrics().densityDpi;
            try {
                refreshRate = getDisplay().getRefreshRate();
            } catch (Throwable th4) {
                Trace.swallow("MainActivity:3288", th4);
                refreshRate = 0.0f;
            }
            String[][] strArr14 = {new String[]{"Resolution", bounds.width() + " x " + bounds.height()}, new String[]{"Density", i5 + " dpi"}, new String[]{"Refresh rate", refreshRate > 0.0f ? String.format(Locale.US, "%.0f Hz", Float.valueOf(refreshRate)) : "n/a"}, new String[]{"Language", Locale.getDefault().toString()}, new String[]{"Time zone", TimeZone.getDefault().getID()}};
            for (int i6 = 0; i6 < 5; i6++) {
                String[] strArr15 = strArr14[i6];
                kv(linearLayoutCard6, strArr15[0], strArr15[1]);
                sb.append(strArr15[0]).append(": ").append(strArr15[1]).append("\n");
            }
        } catch (Throwable th5) {
            kv(linearLayoutCard6, "Screen", "unavailable");
        }
        final String string = sb.toString();
        this.root.addView(btn("Copy all", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda315
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showInfo$287(string, view);
            }
        }), lp(14));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showInfo$286(final TextView textView, View view) {
        textView.setText("Reading for about 2 seconds ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda84
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showInfo$285(textView);
            }
        }, "cpu-read").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showInfo$285(final TextView textView) {
        String strSample;
        try {
            strSample = Cpu.sample(this, Adb.get(this));
        } catch (Throwable thc) {
            strSample = "CPU read failed: " + thc.getClass().getName() + " - " + thc.getMessage();
        }
        final String strSampleF = strSample;
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                textView.setText(strSampleF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showInfo$287(String str, View view) {
        copy("device info", str);
    }

    void showCaps() {
        page("What this app can and cannot do");
        this.root.addView(text("This is a local tool. It only acts on the phone it is installed on.", 13, false), lp(4));
        LinearLayout linearLayoutCard = card("Can do (with Device Owner)", null);
        String[] strArr = {"Freeze and unfreeze apps (hide and disable them).", "Block or allow uninstalling a chosen app.", "Block USB data while charging (Secure Charge).", "Turn on or off: USB file transfer, Bluetooth, unknown-app installs, wallpaper changes, safe mode, factory reset from Settings, Wi-Fi changes.", "Disable the camera and block screen capture.", "Read the list of installed apps and the permissions each one asks for.", "Show device info (model, battery, storage, memory, screen).", "Release its own Device Owner status and undo everything it changed."};
        for (int i = 0; i < 8; i++) {
            TextView textViewText = text("+  " + strArr[i], 13, false);
            textViewText.setTextColor(this.TXT);
            textViewText.setPadding(0, dp(4), 0, dp(4));
            linearLayoutCard.addView(textViewText);
        }
        LinearLayout linearLayoutCard2 = card("Cannot do", null);
        String[] strArr2 = {"Network use, exactly: this phone's own Wireless debugging (127.0.0.1) during activation, plus the APPS catalog you set yourself - it downloads that one JSON file and the APKs you tap, only over https, and checks each APK's SHA-256 before handing it to Android's installer. There is no other server, no account, no analytics, no advertising, and no AI service.", "No remote control. Nobody else can control this phone with it.", "No wipe or factory reset button. Android's owner rights technically allow a wipe, but this app contains no code that does it.", "Cannot read your messages, photos, files, passwords or accounts.", "Cannot unlock, bypass or change your screen lock, PIN or Google account.", "Cannot lock the screen or change your passcode.", "Does nothing until Device Owner is granted, apart from showing info and permissions."};
        for (int i2 = 0; i2 < 7; i2++) {
            TextView textViewText2 = text("-  " + strArr2[i2], 13, false);
            textViewText2.setTextColor(this.TXT);
            textViewText2.setPadding(0, dp(4), 0, dp(4));
            linearLayoutCard2.addView(textViewText2);
        }
        card("Device Admin prompt", "The system only shows its admin prompt when you add this app as a plain Device Admin. Device Owner set through adb shows no prompt. As a plain admin it can only disable the camera, and Android blocks uninstalling until you deactivate it.").addView(btn("Request plain Device Admin", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda159
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showCaps$288(view);
            }
        }), lp(6));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showCaps$288(View view) {
        try {
            Intent intent = new Intent("android.app.action.ADD_DEVICE_ADMIN");
            intent.putExtra("android.app.extra.DEVICE_ADMIN", this.admin);
            intent.putExtra("android.app.extra.ADD_EXPLANATION", getString(R.string.admin_explanation));
            startActivity(intent);
        } catch (Exception e) {
            lambda$applyOptNow$6("Failed: " + e.getMessage());
        }
    }

    void openAccountsSettings() {
        this.awaitingAccounts = true;
        Activator.log("Opened the phone's accounts screen. Remove the account named above, then come back: the check runs again by itself.");
        try {
            startActivity(new Intent("android.settings.SYNC_SETTINGS"));
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:3341", thc);
            try {
                startActivity(new Intent("android.settings.SETTINGS"));
            } catch (Throwable th2) {
                lambda$applyOptNow$6("Open Settings > Passwords and accounts by hand");
            }
        }
    }

    void shareLog() {
        try {
            String strLogForCopy = logForCopy();
            if (strLogForCopy != null && !strLogForCopy.trim().isEmpty()) {
                Intent intent = new Intent("android.intent.action.SEND");
                intent.setType("text/plain");
                intent.putExtra("android.intent.extra.SUBJECT", "TAB UNLOCKER MDM log");
                intent.putExtra("android.intent.extra.TEXT", strLogForCopy);
                startActivity(Intent.createChooser(intent, "Share the log"));
                return;
            }
            lambda$applyOptNow$6("The log is empty");
        } catch (Throwable thc) {
            lambda$applyOptNow$6("Could not open the share sheet: " + thc.getMessage());
        }
    }

    void copy(String str, String str2) {
        ((ClipboardManager) getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText(str, str2));
        lambda$applyOptNow$6("Copied");
    }

    String logForCopy() {
        StringBuilder sb = new StringBuilder();
        try {
            PackageInfo packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            sb.append("TAB UNLOCKER MDM ").append(packageInfo.versionName).append(" (").append(packageInfo.versionCode).append(")\n");
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:3395", thc);
        }
        sb.append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append(", Android ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("Copied ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date())).append("\n\n");
        sb.append(Log.newestFirst());
        return sb.toString();
    }

    void copyLog(View... viewArr) {
        if (Log.size() == 0) {
            lambda$applyOptNow$6("The log is empty");
            return;
        }
        String strLogForCopy = logForCopy();
        try {
            ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
            if (clipboardManager == null) {
                lambda$applyOptNow$6("This phone has no clipboard service");
                return;
            }
            clipboardManager.setPrimaryClip(ClipData.newPlainText("activation log", strLogForCopy));
            lambda$applyOptNow$6("Copied the whole log (" + strLogForCopy.split("\n", -1).length + " lines)");
            for (View view : viewArr) {
                if (view instanceof Button) {
                    flashCopied((Button) view);
                }
            }
        } catch (Throwable thc) {
            lambda$applyOptNow$6("Could not copy: " + (thc.getMessage() == null ? thc.getClass().getSimpleName() : thc.getMessage()));
        }
    }

    void flashCopied(final Button button) {
        final String string = button.getText().toString();
        button.setText("Copied");
        button.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity.9
            @Override // java.lang.Runnable
            public void run() {
                try {
                    button.setText(string);
                } catch (Throwable thc) {
                    Trace.swallow("MainActivity:3426", thc);
                }
            }
        }, 1600L);
    }

    EditText field(String str, boolean z) {
        EditText editText = new EditText(this);
        editText.setHint(str);
        editText.setHintTextColor(this.SUB);
        editText.setTextColor(this.TXT);
        editText.setSingleLine(true);
        if (z) {
            editText.setInputType(2);
        }
        editText.setBackground(round(this.BG, 10));
        editText.setPadding(dp(12), dp(10), dp(12), dp(10));
        return editText;
    }

    void openWireless() {
        try {
            Intent intent = new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS");
            intent.putExtra(":settings:fragment_args_key", "toggle_adb_wireless");
            Bundle bundle = new Bundle();
            bundle.putString(":settings:fragment_args_key", "toggle_adb_wireless");
            intent.putExtra(":settings:show_fragment_args", bundle);
            startActivity(intent);
            Activator.log("Opened Developer options. Tap Wireless debugging, then Pair device with pairing code.");
        } catch (Throwable thc) {
            try {
                startActivity(new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS"));
                Activator.log("Opened Developer options. Tap Wireless debugging.");
            } catch (Throwable th2) {
                Activator.log("Could not open Developer options: " + th2.getMessage() + ". Open Settings > Developer options > Wireless debugging by hand.");
            }
        }
    }

    int num(EditText editText) {
        try {
            return Integer.parseInt(editText.getText().toString().trim());
        } catch (Exception e) {
            return 0;
        }
    }

    String pairStatus() {
        boolean zIsPaired = Activator.isPaired(this);
        String str = zIsPaired ? "Pairing: paired" : "Pairing: not paired yet";
        String strPairedWhen = Activator.pairedWhen(this);
        if (zIsPaired && !strPairedWhen.isEmpty()) {
            str = str + " (" + strPairedWhen + ")";
        }
        return isOwner() ? str + "   |   Device Owner: active" : str;
    }

    void startPair() {
        Activator.log(BuildConfig.FLAVOR);
        Activator.log("PAIR pressed.");
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
            Activator.log("Asking for permission to show notifications...");
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7);
        } else {
            continuePair();
        }
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i == 9001) {
            Activator.log(iArr.length > 0 && iArr[0] == 0 ? "Notification permission granted for the charge alert." : "Notification permission denied: the charge alert cannot show a notification.");
            Runnable runnable = this.chargeAlertRefresh;
            if (runnable != null) {
                try {
                    runnable.run();
                    return;
                } catch (Throwable thc) {
                    Trace.swallow("chargealert.refresh", thc);
                    return;
                }
            }
            return;
        }
        if (i == 8) {
            Activator.log(iArr.length > 0 && iArr[0] == 0 ? "Nearby Wi-Fi devices permission granted." : "Nearby Wi-Fi devices permission denied. Port discovery will probably come back empty; the port fields still work, and the tablet shows both ports on its Wireless debugging screen.");
            Runnable runnable2 = this.afterNearbyGrant;
            this.afterNearbyGrant = null;
            if (runnable2 != null) {
                runnable2.run();
                return;
            }
            return;
        }
        if (i != 7) {
            return;
        }
        Activator.log(iArr.length > 0 && iArr[0] == 0 ? "Notification permission granted." : "Notification permission denied. The notification will not show; type the code in the fields on this screen instead.");
        continuePair();
    }

    void continuePair() {
        Throwable th3 = null;
        try {
            if (!((NotificationManager) getSystemService("notification")).areNotificationsEnabled()) {
                Activator.log("Notifications are blocked for this app. Opening its notification settings: turn them on, then tap PAIR again. Or type the code in the fields on this screen.");
                try {
                    startActivity(new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE", getPackageName()));
                    return;
                } catch (Throwable thc) {
                    Trace.swallow("MainActivity:3481", thc);
                    return;
                }
            }
            Activator.log("Starting the pairing watcher...");
            try {
                Activator.startPairingWatch(this);
            } catch (Throwable th2) {
                Activator.log("Could not start discovery: " + th2.getClass().getSimpleName() + ": " + th2.getMessage() + ". Use the fields on this screen.");
            }
            Activator.log(Activator.post(this, "Pairing code needed", "Open Wireless debugging > Pair device with pairing code, then tap Enter pairing code.", true) ? "Notification posted. After the pairing popup opens, pull down the notification shade and tap Enter pairing code." : "The notification did not show. Type the code in the fields on this screen.");
            openWireless();
            return;
        } catch (Throwable th3c) {
            Activator.log("PAIR failed to start: " + th3c.getClass().getSimpleName() + ": " + th3c.getMessage());
        }
        Activator.log("PAIR failed to start: " + th3.getClass().getSimpleName() + ": " + th3.getMessage());
    }

    String wirelessLine() {
        String str;
        String str2;
        if (Wireless.wifiConnected(this)) {
            if (Wireless.ip(this) == null) {
                str2 = BuildConfig.FLAVOR;
            } else {
                str2 = " (" + Wireless.ip(this) + ")";
            }
            str = "Wi-Fi: connected" + str2;
        } else {
            str = "Wi-Fi: not connected";
        }
        return "Wireless debugging: " + (Wireless.isOn(this) ? "ON" : "OFF") + "   ·   " + str;
    }

    String wirelessPermLine() {
        if (Wireless.canWrite(this)) {
            return "The app may switch Wireless debugging on by itself.";
        }
        return !Wireless.devOptions(this) ? "Developer options is off, so Android will not start adb from that setting. Turn Developer options on first." : "Right to switch it on: not granted yet. The app grants itself that on the first successful ACTIVATE (Android gives it only over adb).";
    }

    void showConnect() {
        this.currentTab = 8;
        page("Connection");
        this.root.addView(text("Live state and actions for this tablet.", 13, false), lp(6));
        LinearLayout linearLayoutCard = card("Where it stands now", null);
        final TextView textViewText = text(connectionStateLine(), 16, true);
        textViewText.setTextColor((Adb.connected() || Shell.shizukuReady()) ? this.ACC : this.WARN);
        linearLayoutCard.addView(textViewText, lp(6));
        final TextView textViewText2 = text(connectionAbility(), 12, false);
        linearLayoutCard.addView(textViewText2, lp(6));
        final TextView textViewText3 = text(shellLines(), 12, false);
        textViewText3.setTypeface(Typeface.MONOSPACE);
        linearLayoutCard.addView(textViewText3, lp(8));
        linearLayoutCard.addView(btn("CHECK AGAIN (opens a session if the pairing is on record)", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda129
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showConnect$291(view);
            }
        }), lp(10));
        LinearLayout linearLayoutCard2 = card("Wireless debugging", "Live status.");
        final TextView textViewText4 = text(wirelessLine(), 13, true);
        textViewText4.setTextColor(Wireless.isOn(this) ? this.TXT : this.WARN);
        linearLayoutCard2.addView(textViewText4, lp(6));
        final TextView textViewText5 = text(wirelessPermLine(), 12, false);
        linearLayoutCard2.addView(textViewText5, lp(4));
        final TextView textViewText6 = text(Connect.permissionLine(this), 12, false);
        final TextView textViewText7 = text(BuildConfig.FLAVOR, 12, false);
        LinearLayout linearLayoutCard3 = card("Pairing", "PAIR opens Android and asks for the 6-digit code.");
        final TextView textViewText8 = text(pairLineText(), 13, true);
        textViewText8.setTextColor(Activator.isPaired(this) ? this.ACC : this.WARN);
        linearLayoutCard3.addView(textViewText8, lp(6));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams2.leftMargin = dp(8);
        Button buttonBtn = btn("PAIR", null);
        Button buttonSbtn = sbtn("FORGET THE PAIRING", null);
        linearLayout.addView(buttonBtn, layoutParams);
        linearLayout.addView(buttonSbtn, layoutParams2);
        linearLayoutCard3.addView(linearLayout, lp(10));
        LinearLayout linearLayoutCard4 = card("Connect", "Automatic when paired. Manual fallback available.");
        final TextView textViewText9 = text(Connect.addressOrder(this), 12, false);
        textViewText9.setTypeface(Typeface.MONOSPACE);
        linearLayoutCard4.addView(textViewText9, lp(6));
        final TextView textViewText10 = text(Adb.connected() ? "Connected." : "Waiting for a saved pairing and active Wireless debugging.", 12, false);
        linearLayoutCard4.addView(textViewText10, lp(8));
        final Button buttonBtn2 = btn("CONNECT", null);
        linearLayoutCard4.addView(buttonBtn2, lp(10));
        LinearLayout linearLayoutCard5 = card("Touch gate", "Live state.");
        final TextView textViewText11 = text("Nothing read yet.", 12, false);
        textViewText11.setTypeface(Typeface.MONOSPACE);
        final Button buttonSbtn2 = sbtn("SET THE TOUCH GATE TO 0", null);
        linearLayoutCard5.addView(buttonSbtn2, lp(10));
        linearLayoutCard5.addView(textViewText11, lp(8));
        final TextView textViewText12 = text(BuildConfig.FLAVOR, 12, false);
        final Button buttonSbtn3 = sbtn(BuildConfig.FLAVOR, null);
        LinearLayout linearLayoutCard6 = card("The touch test", "Send one tap.");
        final TextView textViewText13 = text("Nothing sent yet.", 12, false);
        textViewText13.setTypeface(Typeface.MONOSPACE);
        final Button buttonBtn3 = btn("SEND ONE TAP AT THE CENTRE", null);
        linearLayoutCard6.addView(buttonBtn3, lp(8));
        linearLayoutCard6.addView(textViewText13, lp(8));
        LinearLayout linearLayoutCard7 = card("Permissions", "Live state.");
        final TextView textViewText14 = text(Connect.permissions(this), 12, false);
        textViewText14.setTypeface(Typeface.MONOSPACE);
        linearLayoutCard7.addView(textViewText14, lp(8));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams4.leftMargin = dp(8);
        layoutParams5.leftMargin = dp(8);
        linearLayout2.addView(sbtn("Overlay", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda135
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showConnect$292(view);
            }
        }), layoutParams3);
        linearLayout2.addView(sbtn("Notifications", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda136
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showConnect$293(view);
            }
        }), layoutParams4);
        linearLayout2.addView(sbtn("Battery", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda137
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showConnect$294(view);
            }
        }), layoutParams5);
        linearLayoutCard7.addView(linearLayout2, lp(10));
        LinearLayout linearLayoutCard8 = card("Test everything", "Run all diagnostics.");
        final Button buttonBtn4 = btn("TEST EVERYTHING", null);
        linearLayoutCard8.addView(buttonBtn4, lp(8));
        final TextView textViewText15 = text("Nothing run yet. The run takes about a minute and needs the tablet awake. Every check line goes to LOG; the result shows here.", 12, false);
        textViewText15.setTypeface(Typeface.MONOSPACE);
        textViewText15.setTextIsSelectable(true);
        linearLayoutCard8.addView(textViewText15, lp(10));
        buttonBtn4.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda138
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showConnect$297(buttonBtn4, textViewText15, view);
            }
        });
        final AtomicBoolean atomicBoolean = new AtomicBoolean(false);
        final AtomicBoolean atomicBoolean2 = new AtomicBoolean(false);
        final Runnable[] runnableArr = new Runnable[1];
        runnableArr[0] = new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda139
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showConnect$302(textViewText7, textViewText10, runnableArr, atomicBoolean, atomicBoolean2, buttonSbtn3);
            }
        };
        this.connectionDiscovery = runnableArr[0];
        buttonBtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda140
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showConnect$303(view);
            }
        });
        buttonSbtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda141
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showConnect$304(view);
            }
        });
        buttonBtn2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda142
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showConnect$307(buttonBtn2, textViewText10, buttonSbtn3, view);
            }
        });
        buttonSbtn2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda143
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showConnect$309(textViewText11, buttonSbtn2, view);
            }
        });
        buttonSbtn3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda130
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showConnect$311(textViewText12, buttonSbtn3, view);
            }
        });
        buttonBtn3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda131
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showConnect$313(textViewText13, buttonBtn3, view);
            }
        });
        this.connectionRefresh = new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda132
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showConnect$314(textViewText, textViewText2, textViewText3, textViewText4, textViewText5, textViewText6, textViewText8, textViewText9, textViewText14);
            }
        };
        Activator.listener = new MainActivity$$ExternalSyntheticLambda133(this);
        Activator.pairedListener = this.connectionDiscovery;
        refreshConnection();
        if (Wireless.devOptions(this) && Wireless.isOn(this)) {
            this.ui.post(runnableArr[0]);
        }
        if (Adb.connected()) {
            buttonSbtn3.performClick();
        }
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda134
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showConnect$316(textViewText11);
            }
        }, "gate-read").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$291(View view) {
        final Button button = (Button) view;
        button.setEnabled(false);
        button.setText("CHECKING ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda294
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showConnect$290(button);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$290(final Button button) {
        if (Adb.get(getApplicationContext()) == null) {
            Activator.log("CHECK AGAIN: no session opened, the pairing is not on record or the port moved.");
        }
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda228
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showConnect$289(button);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$289(Button button) {
        button.setEnabled(true);
        button.setText("CHECK AGAIN (opens a session if the pairing is on record)");
        refreshConnection();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$292(View view) {
        openOverlay();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$293(View view) {
        openNotifications();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$294(View view) {
        openBattery();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$297(final Button button, final TextView textView, View view) {
        button.setEnabled(false);
        button.setText("TESTING ...");
        textView.setText("Running. Keep the app in front; the run uses this tablet for about a minute.");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda63
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showConnect$296(button, textView);
            }
        }, "test-all").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$296(final Button button, final TextView textView) {
        Throwable th = null;
        String str;
        String strRun;
        try {
            strRun = TestAll.run(getApplicationContext());
        } catch (Throwable thc) {
            String simpleName = thc.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = ": " + th.getMessage();
            }
            strRun = "The run itself stopped: " + simpleName + str;
        }
        final String strRunF = strRun;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda151
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showConnect$295(button, textView, strRunF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$295(Button button, TextView textView, String str) {
        button.setEnabled(true);
        button.setText("TEST EVERYTHING");
        textView.setText(str);
        lambda$applyOptNow$6(str.contains("FAIL: 0") ? "Every check passed" : "A check failed: its reason is on its line");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$302(final TextView textView, final TextView textView2, final Runnable[] runnableArr, final AtomicBoolean atomicBoolean, final AtomicBoolean atomicBoolean2, final Button button) {
        String[] strArr;
        if (this.currentTab != 8) {
            return;
        }
        if (!Wireless.devOptions(this) || !Wireless.isOn(this)) {
            textView.setText("Port discovery is idle until Wireless debugging is on.");
            return;
        }
        if (Activator.isPaired(this) && Adb.connected()) {
            textView2.setText("Connected with the saved pairing.");
            return;
        }
        if (Build.VERSION.SDK_INT >= 33 && !Connect.canDiscover(this)) {
            textView.setText("Nearby Wi-Fi devices permission is needed for automatic port discovery.");
            if (!this.nearbyAsked) {
                this.nearbyAsked = true;
                this.afterNearbyGrant = runnableArr[0];
                if (Build.VERSION.SDK_INT >= 37) {
                    strArr = new String[]{"android.permission.NEARBY_WIFI_DEVICES", "android.permission.ACCESS_LOCAL_NETWORK"};
                } else {
                    strArr = new String[]{"android.permission.NEARBY_WIFI_DEVICES"};
                }
                requestPermissions(strArr, 8);
                return;
            }
            return;
        }
        if (!atomicBoolean.compareAndSet(false, true)) {
            atomicBoolean2.set(true);
        } else {
            textView.setText("Finding pairing and connect ports ...");
            new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda57
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$showConnect$301(textView2, textView, atomicBoolean, atomicBoolean2, runnableArr, button);
                }
            }, "connection-discovery").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$301(final TextView textView, final TextView textView2, final AtomicBoolean atomicBoolean, final AtomicBoolean atomicBoolean2, final Runnable[] runnableArr, final Button button) {
        String str;
        String str2;
        final boolean zConnect;
        try {
            Connect.findPorts(getApplicationContext(), 8000L);
            Connect.stopWatches();
            str2 = null;
        } catch (Throwable thc) {
            try {
                String simpleName = thc.getClass().getSimpleName();
                if (thc.getMessage() == null) {
                    str = BuildConfig.FLAVOR;
                } else {
                    str = ": " + thc.getMessage();
                }
                str2 = simpleName + str;
                Activator.log("Automatic port discovery failed: " + str2);
                Connect.stopWatches();
            } catch (Throwable th2) {
                Connect.stopWatches();
                throw th2;
            }
        }
        final String str3 = str2;
        final int i = Connect.pairingPort;
        int i2 = Connect.connectPort;
        boolean z = Activator.isPaired(getApplicationContext()) && Wireless.devOptions(getApplicationContext()) && Wireless.isOn(getApplicationContext()) && i2 > 0 && !Adb.connected() && str3 == null;
        boolean zConnected = Adb.connected();
        if (!z) {
            zConnect = zConnected;
        } else {
            this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda265
                @Override // java.lang.Runnable
                public final void run() {
                    textView.setText("Pairing is saved. Connecting to Wireless debugging ...");
                }
            });
            zConnect = Connect.connect(getApplicationContext(), i2);
        }
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda266
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showConnect$300(textView2, str3, i, i2, textView, zConnect, atomicBoolean, atomicBoolean2, runnableArr, button);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$300(TextView textView, String str, int i, int i2, TextView textView2, boolean z, AtomicBoolean atomicBoolean, AtomicBoolean atomicBoolean2, Runnable[] runnableArr, Button button) {
        String str2;
        String str3;
        if (str != null) {
            str2 = "Port discovery failed: " + str;
        } else if (i > 0 || i2 > 0) {
            str2 = "Port discovery complete.";
        } else {
            str2 = "No ports found. Open Pair device with pairing code, or check Wireless debugging.";
        }
        textView.setText(str2);
        if (z) {
            str3 = "Connected with the saved pairing.";
        } else {
            str3 = Activator.isPaired(this) ? "Not connected. Retrying by itself." : "Pair once to enable automatic connection.";
        }
        textView2.setText(str3);
        atomicBoolean.set(false);
        refreshConnection();
        if (atomicBoolean2.getAndSet(false)) {
            this.ui.postDelayed(runnableArr[0], 300L);
        }
        if (z) {
            button.performClick();
            new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda346
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$showConnect$299();
                }
            }, "bridge-auto").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$299() {
        try {
            if (MappingBridge.running()) {
                return;
            }
            MappingBridge.start(getApplicationContext());
        } catch (Throwable thc) {
            Trace.swallow("conn.bridge", thc);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$303(View view) {
        startPair();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$304(View view) {
        lambda$applyOptNow$6(Connect.forget(this));
        refreshConnection();
        lambda$applyOptNow$6("The pairing is forgotten");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$307(final Button button, final TextView textView, final Button button2, View view) {
        button.setEnabled(false);
        button.setText("CONNECTING ...");
        textView.setText("Connecting ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda326
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showConnect$306(button, textView, button2);
            }
        }, "connect-now").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$306(final Button button, final TextView textView, final Button button2) {
        boolean zConnect;
        try {
            if (Connect.connectPort <= 0) {
                try {
                    Connect.findPorts(getApplicationContext(), 8000L);
                } catch (Throwable thc) {
                    try {
                        Activator.log("CONNECT: port discovery failed: " + thc.getClass().getSimpleName());
                    } catch (Throwable th2) {
                        Connect.stopWatches();
                        throw th2;
                    }
                }
                Connect.stopWatches();
            }
            zConnect = Connect.connect(getApplicationContext(), Connect.connectPort);
        } catch (Throwable th3c) {
            Activator.log("CONNECT failed: " + th3c.getClass().getSimpleName());
            zConnect = false;
        }
        final boolean z = zConnect;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda85
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showConnect$305(button, textView, z, button2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$305(Button button, TextView textView, boolean z, Button button2) {
        String str;
        button.setEnabled(true);
        button.setText("CONNECT");
        if (z) {
            str = "Connected with the saved pairing.";
        } else {
            str = "Not connected. " + (Activator.isPaired(this) ? "Check that Wireless debugging is on, then press CONNECT again." : "Pair once first.");
        }
        textView.setText(str);
        refreshConnection();
        if (z) {
            button2.performClick();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$showConnect$308() {
        return TouchGate.setOff(getApplicationContext()) + "\n" + TouchGate.info(getApplicationContext());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$309(TextView textView, Button button, View view) {
        runOffUi(textView, button, "SETTING ...", new Supplier() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda179
            @Override // java.util.function.Supplier
            public final Object get() {
                return MainActivity.this.lambda$showConnect$308();
            }
        }, new MainActivity$$ExternalSyntheticLambda133(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$311(TextView textView, Button button, View view) {
        runOffUi(textView, button, "READING ...", new Supplier() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda174
            @Override // java.util.function.Supplier
            public final Object get() {
                return MainActivity.this.lambda$showConnect$310();
            }
        }, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$showConnect$310() {
        String strPidOf;
        AdbManager adbManager = Adb.get(getApplicationContext());
        StringBuilder sb = new StringBuilder();
        StringBuilder sbAppend = sb.append("pid: ");
        if (Shell.ready(adbManager)) {
            strPidOf = MappingBridge.pidOf(adbManager);
        } else {
            strPidOf = "cannot be read: " + Adb.lastError;
        }
        sbAppend.append(strPidOf).append('\n');
        sb.append("port: ").append(47120).append('\n');
        sb.append("listening: ").append(Shell.ready(adbManager) ? MappingBridge.listening(adbManager) : "cannot be read").append('\n');
        sb.append("ping: ").append(MappingBridge.pingLine()).append('\n');
        sb.append("state: ").append(MappingBridge.helperState(getApplicationContext())).append('\n');
        sb.append("its own last lines: ").append(MappingBridge.logTail(getApplicationContext(), 8));
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$showConnect$312() {
        return Connect.touchTest(getApplicationContext());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$313(TextView textView, Button button, View view) {
        runOffUi(textView, button, "SENDING ...", new Supplier() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda92
            @Override // java.util.function.Supplier
            public final Object get() {
                return MainActivity.this.lambda$showConnect$312();
            }
        }, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$314(TextView textView, TextView textView2, TextView textView3, TextView textView4, TextView textView5, TextView textView6, TextView textView7, TextView textView8, TextView textView9) {
        textView.setText(connectionStateLine());
        textView.setTextColor((Adb.connected() || Shell.shizukuReady()) ? this.ACC : this.WARN);
        textView2.setText(connectionAbility());
        textView3.setText(shellLines());
        textView4.setText(wirelessLine());
        textView4.setTextColor(Wireless.isOn(this) ? this.TXT : this.WARN);
        textView5.setText(wirelessPermLine());
        textView6.setText(Connect.permissionLine(this));
        textView6.setTextColor(Connect.canDiscover(this) ? this.SUB : this.WARN);
        textView7.setText(pairLineText());
        textView7.setTextColor(Activator.isPaired(this) ? this.ACC : this.WARN);
        textView8.setText(Connect.addressOrder(this));
        textView9.setText(Connect.permissions(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showConnect$316(final TextView textView) {
        final String strInfo = TouchGate.info(getApplicationContext());
        final boolean zIsOff = TouchGate.isOff(getApplicationContext());
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda317
            @Override // java.lang.Runnable
            public final void run() {
                textView.setText(strInfo + (zIsOff ? BuildConfig.FLAVOR : "\nInjected touches cannot land in the game until this is 0. Press SET THE TOUCH GATE TO 0 (it runs: settings put global block_untrusted_touches 0)."));
            }
        });
    }

    void refreshConnection() {
        try {
            if (this.connectionRefresh != null) {
                this.connectionRefresh.run();
            }
        } catch (Throwable thc) {
            Trace.swallow("conn.refresh", thc);
        }
    }

    String connectionStateLine() {
        boolean zShizukuReady = Shell.shizukuReady();
        String str = BuildConfig.FLAVOR;
        if (zShizukuReady) {
            if (Adb.connected()) {
                str = " (wireless adb is also connected and is the fallback)";
            }
            return "Route in use: Shizuku" + str;
        }
        if (!Adb.connected()) {
            return "Not connected: no shell yet";
        }
        if (Shell.shizukuInstalled()) {
            str = " (Shizuku is not ready: " + ShizukuState.action(this).split("\\.")[0] + ")";
        }
        return "Route in use: wireless adb" + str;
    }

    String connectionAbility() {
        if (Adb.connected() || Shell.shizukuReady()) {
            return "Touch features work now: snap points, macros, recoil, smoothing, the combined press and the joystick all send through " + Injector.name(this) + ".";
        }
        return "Touch features need a shell. Pair once; when Wireless debugging is on, this page finds the port and reconnects automatically. It reconnects by itself.";
    }

    void runOffUi(final TextView textView, final Button button, String str, final Supplier<String> supplier, final Runnable runnable) {
        final String string = button == null ? BuildConfig.FLAVOR : button.getText().toString();
        if (button != null) {
            button.setEnabled(false);
            button.setText(str);
        }
        textView.setText(str);
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda312
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$runOffUi$318(supplier, textView, button, string, runnable);
            }
        }, "connection-action").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runOffUi$318(Supplier supplier, final TextView textView, final Button button, final String str, final Runnable runnable) {
        Throwable th = null;
        String str2;
        String str3;
        try {
            str3 = (String) supplier.get();
        } catch (Throwable thc) {
            String simpleName = thc.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str2 = BuildConfig.FLAVOR;
            } else {
                str2 = ": " + th.getMessage();
            }
            str3 = "failed: " + simpleName + str2;
        }
        final String str3F = str3;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda264
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$runOffUi$317(textView, str3F, button, str, runnable);
            }
        });
    }

    /* JADX WARN: Code duplicated, block: B:5:0x000c  */
    static /* synthetic */ void lambda$runOffUi$317(TextView textView, String str, Button button, String str2, Runnable runnable) {
        if (str != null) {
            try {
                if (str.trim().isEmpty()) {
                    str = "(no answer)";
                }
            } catch (Throwable thc) {
                Trace.swallow("conn.offui", thc);
                return;
            }
        } else {
            str = "(no answer)";
        }
        textView.setText(str);
        if (button != null) {
            button.setEnabled(true);
            button.setText(str2);
        }
        if (runnable != null) {
            runnable.run();
        }
    }

    void openOverlay() {
        try {
            startActivity(new Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION", Uri.parse("package:" + getPackageName())));
        } catch (Throwable thc) {
            lambda$applyOptNow$6("Open Settings > Apps > Display over other apps");
        }
    }

    void openNotifications() {
        try {
            startActivity(new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE", getPackageName()));
        } catch (Throwable thc) {
            lambda$applyOptNow$6("Open Settings > Apps > Notifications");
        }
    }

    void openBattery() {
        try {
            startActivity(new Intent("android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", Uri.parse("package:" + getPackageName())));
        } catch (Throwable thc) {
            lambda$applyOptNow$6("Open Settings > Battery > Battery optimisation");
        }
    }

    String troubleLines() {
        return "Not connected, no shell yet: nothing can inject a touch. Turn Wireless debugging on and pair once on the Connection screen; the app then finds the port and reconnects by itself.\npair ... -> refused: the pairing popup closed or a digit was wrong. Tap PAIR again and enter the new code in the notification.\nconnect ... -> refused on every address: the port changed. Open the Connection screen and wait a few seconds; the app finds the new port by itself. If it stays not connected, turn Wireless debugging off and on.\nNearby Wi-Fi devices: NOT granted: automatic discovery finds nothing. Allow Nearby devices for this app in Android settings.\nblock_untrusted_touches is not 0: Android drops the touch in another app. Press SET THE TOUCH GATE TO 0 on the Connection screen.\nkeyboard and mouse bridge: not connected: touches cannot work. Open Gaming and press REPAIR THE BRIDGE, then read its last lines.\ninput tap ... exit= is not 0: the shell does not hold the permission. Press TEST EVERYTHING on the Connection screen, then open LOG and copy it; it names the step.";
    }

    String shellLines() {
        StringBuilder sb = new StringBuilder();
        sb.append("adb session: ").append(Adb.connected() ? "connected" : "not connected").append('\n');
        sb.append("Shizuku: ").append(ShizukuState.installed(this) ? "installed" : "not installed").append(", ").append(ShizukuState.running() ? "running" : "not running").append(", allowed for this app: ").append(ShizukuState.granted() ? "yes" : "no").append('\n');
        sb.append("route for touches: ").append(Injector.name(this)).append('\n');
        sb.append("wireless debugging: ").append(Wireless.isOn(this) ? "on" : "off").append(", the app may switch it on by itself: ").append(Wireless.canWrite(this) ? "yes" : "no");
        return sb.toString();
    }

    String pairLineText() {
        if (Activator.isPaired(this)) {
            return "Pairing on record: yes, " + Activator.pairedWhen(this) + ".";
        }
        return "Pairing on record: no. Steps 1 to 3 are needed once.";
    }

    void openDev() {
        try {
            startActivity(new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS"));
        } catch (Throwable thc) {
            lambda$applyOptNow$6("Open Settings > Developer options");
        }
    }

    void copyText(String str, View... viewArr) {
        if (str == null || str.trim().isEmpty()) {
            lambda$applyOptNow$6("Nothing to copy yet");
            return;
        }
        try {
            ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
            if (clipboardManager == null) {
                lambda$applyOptNow$6("This tablet has no clipboard service");
                return;
            }
            clipboardManager.setPrimaryClip(ClipData.newPlainText("self test", str));
            lambda$applyOptNow$6("Copied (" + str.split("\n", -1).length + " lines)");
            for (View view : viewArr) {
                if (view instanceof Button) {
                    flashCopied((Button) view);
                }
            }
        } catch (Throwable thc) {
            lambda$applyOptNow$6("Could not copy: " + (thc.getMessage() == null ? thc.getClass().getSimpleName() : thc.getMessage()));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$copyChip$319(String str, View view) {
        copyText(str, view);
    }

    Button copyChip(final String str) {
        Button buttonSbtn = sbtn("⧉", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda171
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$copyChip$319(str, view);
            }
        });
        buttonSbtn.setTextSize(13.0f);
        buttonSbtn.setPadding(dp(4), dp(4), dp(4), dp(4));
        buttonSbtn.setContentDescription("Copy this line");
        return buttonSbtn;
    }

    void shareText(String str) {
        if (str == null || str.trim().isEmpty()) {
            lambda$applyOptNow$6("Nothing to share yet");
            return;
        }
        try {
            Intent intent = new Intent("android.intent.action.SEND");
            intent.setType("text/plain");
            intent.putExtra("android.intent.extra.TEXT", str);
            startActivity(Intent.createChooser(intent, "Send the self test"));
        } catch (Throwable thc) {
            lambda$applyOptNow$6("Could not open the share sheet: " + thc.getClass().getSimpleName());
        }
    }

    void showAuto() {
        page("Activate on this phone");
        this.root.addView(text("Uses Wireless debugging (Android 11 or newer) on this same phone. No computer. Wi-Fi must be connected.", 13, false), lp(4));
        card("This works on this phone", "Device Owner was taken on a Samsung SM-X216B running Android 16 with this flow, so the steps below are not a guess. What it needed on that phone: exactly one user (Samsung Dual Messenger, Secure Folder and a work profile each count as an extra user and block it) and no accounts left on the phone. Both are checked and named below before anything is tried.").addView(text("After Device Owner is taken, the owner-only features in SETTINGS and APPS start working on this phone.", 12, false), lp(8));
        card("1. Remove accounts", "Android only allows Device Owner with no accounts on the phone. Remove Google, Samsung and other accounts first. You can add them back after.").addView(btn("Open accounts settings", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda268
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showAuto$320(view);
            }
        }), lp(6));
        LinearLayout linearLayoutCard = card("2. Wireless debugging", "The app switches this on by itself once it has connected over adb one time. Before that, turn it on here. If Developer options is hidden, tap Build number 7 times in About phone.");
        final TextView textViewText = text(wirelessLine(), 14, true);
        textViewText.setTextColor(Wireless.isOn(this) ? this.TXT : this.WARN);
        textViewText.setPadding(0, dp(6), 0, dp(6));
        linearLayoutCard.addView(textViewText);
        final Button buttonSbtn = sbtn(Wireless.isOn(this) ? "Turn Wireless debugging off" : "Turn Wireless debugging on", null);
        linearLayoutCard.addView(buttonSbtn, lp(6));
        final TextView textViewText2 = text(wirelessPermLine(), 12, false);
        linearLayoutCard.addView(textViewText2, lp(6));
        buttonSbtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda269
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showAuto$322(textViewText, buttonSbtn, view);
            }
        });
        linearLayoutCard.addView(btn("Open Developer options", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda270
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showAuto$323(view);
            }
        }), lp(6));
        LinearLayout linearLayoutCard2 = card("3. Pairing and connecting", "Both live in one place now: the Connection section. Pair there once; it finds the port and reconnects automatically while Wireless debugging is on. ACTIVATE reuses that pairing and never asks for the code.");
        final TextView textViewText3 = text(pairStatus(), 14, true);
        textViewText3.setTextColor(Activator.isPaired(this) ? this.TXT : this.WARN);
        textViewText3.setPadding(0, dp(6), 0, dp(6));
        linearLayoutCard2.addView(textViewText3);
        linearLayoutCard2.addView(btn("Open Connection", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda271
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showAuto$324(view);
            }
        }), lp(8));
        LinearLayout linearLayoutCard3 = card("4. ACTIVATE", "Waits for Wi-Fi, switches Wireless debugging on when it is allowed to, finds the port, connects with the pairing from step 3, then runs set-device-owner. Tap it again as often as you need; it never asks for the pairing code.");
        final Button buttonBtn = btn("ACTIVATE", null);
        linearLayoutCard3.addView(buttonBtn, lp(6));
        final ProgressBar progressBarBusyBar = busyBar();
        linearLayoutCard3.addView(progressBarBusyBar, lp(2));
        final EditText editTextField = field("Connect port (leave empty to find it)", true);
        linearLayoutCard3.addView(editTextField, lp(10));
        LinearLayout linearLayoutCard4 = card("Fix and check again", "When the phone check names something you have to change, do it here and check again. The pairing is kept, so no code is needed.");
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.addView(btn("Check again", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda272
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showAuto$325(view);
            }
        }), new LinearLayout.LayoutParams(-1, -2));
        linearLayoutCard4.addView(linearLayout, lp(8));
        final TextView textViewText4 = text("Removing an account signs you out of that app and can delete its local data, including secret chats. It is your call; add the account back after ACTIVATE succeeds.", 12, false);
        textViewText4.setTextColor(this.SUB);
        linearLayoutCard4.addView(textViewText4, lp(8));
        final LinearLayout linearLayoutCard5 = card("Second user on the phone", "Android refuses device owner while the phone has more than one user. This removes that extra user over adb, from here, after you confirm. It is the same thing as turning Dual Messenger off.");
        final LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayoutCard5.addView(linearLayout2, lp(6));
        linearLayoutCard5.setVisibility(8);
        this.activateAction = new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda273
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showAuto$328(editTextField, buttonBtn, progressBarBusyBar);
            }
        };
        buttonBtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda274
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showAuto$329(view);
            }
        });
        Activator.listener = new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda275
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showAuto$330(linearLayoutCard5, linearLayout2, textViewText3, textViewText, buttonSbtn, textViewText2, buttonBtn, textViewText4);
            }
        };
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAuto$320(View view) {
        try {
            startActivity(new Intent("android.settings.SYNC_SETTINGS"));
        } catch (Exception e) {
            lambda$applyOptNow$6("Open Settings > Accounts");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAuto$322(final TextView textView, final Button button, View view) {
        if (!Wireless.canWrite(this)) {
            Activator.log("Switching Wireless debugging from the app needs the WRITE_SECURE_SETTINGS permission, and Android only gives that over adb once.");
            Activator.log("Turn it on by hand this time: Settings > Developer options > Wireless debugging. Then tap ACTIVATE; once it connects, the app grants itself the permission and can switch it on from then on.");
            lambda$applyOptNow$6("Turn it on in Developer options this once");
            try {
                startActivity(new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS"));
                return;
            } catch (Exception e) {
                lambda$applyOptNow$6("Open Settings > Developer options");
                return;
            }
        }
        boolean zIsOn = Wireless.isOn(this);
        Wireless.setOn(this, !zIsOn);
        Activator.log("Wireless debugging turned " + (!zIsOn ? "on" : "off") + " from the app.");
        this.ui.postDelayed(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda17
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showAuto$321(textView, button);
            }
        }, 700L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAuto$321(TextView textView, Button button) {
        textView.setText(wirelessLine());
        textView.setTextColor(Wireless.isOn(this) ? this.TXT : this.WARN);
        button.setText(Wireless.isOn(this) ? "Turn Wireless debugging off" : "Turn Wireless debugging on");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAuto$323(View view) {
        try {
            startActivity(new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS"));
        } catch (Exception e) {
            lambda$applyOptNow$6("Open Settings > Developer options");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAuto$324(View view) {
        safeTab(8);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAuto$325(View view) {
        Runnable runnable = this.activateAction;
        if (runnable != null) {
            runnable.run();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAuto$328(EditText editText, final Button button, final ProgressBar progressBar) {
        final int iNum = num(editText);
        button.setEnabled(false);
        button.setText("ACTIVATING ...");
        button.animate().alpha(0.6f).setDuration(120L).start();
        progressBar.setVisibility(0);
        Activator.log(BuildConfig.FLAVOR);
        Activator.log("ACTIVATE pressed.");
        if (!Activator.isPaired(this)) {
            Activator.log("No pairing is recorded on this phone. Trying anyway; if the phone asks for pairing, tap PAIR first.");
        }
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda301
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showAuto$327(iNum, button, progressBar);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAuto$327(int i, final Button button, final ProgressBar progressBar) {
        Activator.runActivate(getApplicationContext(), i);
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda227
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.lambda$showAuto$326(button, progressBar);
            }
        });
    }

    static /* synthetic */ void lambda$showAuto$326(Button button, ProgressBar progressBar) {
        button.setEnabled(true);
        button.setText("ACTIVATE");
        button.animate().alpha(1.0f).setDuration(150L).start();
        progressBar.setVisibility(8);
        Runnable runnable = Activator.listener;
        if (runnable != null) {
            runnable.run();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAuto$329(View view) {
        this.activateAction.run();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAuto$330(LinearLayout linearLayout, LinearLayout linearLayout2, TextView textView, TextView textView2, Button button, TextView textView3, Button button2, TextView textView4) {
        refreshUsers(linearLayout, linearLayout2);
        textView.setText(pairStatus());
        textView.setTextColor(Activator.isPaired(this) ? this.TXT : this.WARN);
        textView2.setText(wirelessLine());
        textView2.setTextColor(Wireless.isOn(this) ? this.TXT : this.WARN);
        button.setText(Wireless.isOn(this) ? "Turn Wireless debugging off" : "Turn Wireless debugging on");
        textView3.setText(wirelessPermLine());
        if (isOwner() && button2.isEnabled()) {
            button2.setEnabled(false);
            lambda$applyOptNow$6("Device Owner active");
        }
        textView4.setVisibility(Activator.needAccountsFix ? 0 : 8);
    }

    boolean hidden(String str) {
        try {
            return this.dpm.isApplicationHidden(this.admin, str);
        } catch (Exception e) {
            return false;
        }
    }

    void showMdm() {
        this.onHome = true;
        this.boostScreen = false;
        Activator.listener = null;
        Activator.pairedListener = null;
        applyBars();
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(this.BG);
        final LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(this.BG);
        linearLayout.setPadding(dp(14), dp(12), dp(14), dp(8));
        scrollView.addView(linearLayout);
        this.root = linearLayout;
        mount(scrollView, 5);
        linearLayout.addView(text("MDM  ·  version " + versionName(), 24, true));
        linearLayout.addView(text("The set-up and remove flows, and nothing else. The app list, the games and their per-game settings live in App Manager.", 12, false), lp(6));
        LinearLayout linearLayoutCard = card("SET UP EVERYTHING", "One tap, nothing to pick: Wi-Fi network, the whole policy set (camera, microphone, screenshots, USB, outside installs, factory reset, Bluetooth blocked, Wi-Fi kept on but still switchable between networks), then both built-in apps are downloaded and installed. Every step is printed below.");
        this.mdmAllOut = text("Not started.", 12, false);
        this.mdmAllOut.setTypeface(Typeface.MONOSPACE);
        this.mdmAllOut.setTextIsSelectable(true);
        linearLayoutCard.addView(this.mdmAllOut, lp(8));
        linearLayoutCard.addView(btn("SET UP EVERYTHING", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda25
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$331(view);
            }
        }), lp(12));
        LinearLayout linearLayoutCard2 = card("UNDO EVERYTHING", "One tap, nothing to pick: every policy goes back to what it was before, the apps this app installed are uninstalled, the wallpapers come back and the Enrollment network is removed. Nothing else on the tablet is touched.");
        Button buttonBtn = btn("UNDO EVERYTHING", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda33
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$332(view);
            }
        });
        buttonBtn.setBackground(pressable(-2729382, 14, 1090519039));
        buttonBtn.setTextColor(-1);
        linearLayoutCard2.addView(buttonBtn, lp(12));
        LinearLayout linearLayoutCard3 = card("SET MDM", "One button for the whole set: camera, microphone, screenshots, USB file transfer, installing apps from outside the store, and factory reset. Each policy is read back from the phone and printed below, so a refused one shows up instead of passing silently.");
        final TextView textViewText = text(Mdm.summary(this), 12, false);
        textViewText.setTypeface(Typeface.MONOSPACE);
        textViewText.setTextIsSelectable(true);
        linearLayoutCard3.addView(textViewText, lp(8));
        linearLayoutCard3.addView(btn("SET MDM", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda34
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$333(textViewText, view);
            }
        }), lp(12));
        LinearLayout linearLayoutCard4 = card("REMOVE MDM", "Puts every one of them back to the value this app recorded before SET MDM. It does not guess and it does not flip things the other way.");
        Button buttonBtn2 = btn("REMOVE MDM", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda35
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$334(textViewText, view);
            }
        });
        buttonBtn2.setBackground(pressable(-2729382, 14, 1090519039));
        buttonBtn2.setTextColor(-1);
        linearLayoutCard4.addView(buttonBtn2, lp(6));
        linearLayoutCard4.addView(text("Asks before it does anything, then asks a second time whether to uninstall the apps SET MDM installed. Nothing is wiped, nothing that was on the tablet before is touched, and the device owner stays until RELEASE on the Home screen.", 11, false), lp(10));
        LinearLayout linearLayoutCard5 = card("SET UP FROM A LINK", "Paste a link to a zip of APKs, a direct APK link, or a MediaFire folder. The app lists what it finds, installs each APK with the shell, deletes each file as soon as it is installed, plays the audio while it works, sets the wallpaper, and finishes with SET UP IS DONE. Every app is downloaded from the link first and only that downloaded file is installed; nothing in the Download folder is ever installed.");
        final EditText editText = new EditText(this);
        this.mdmLink = editText;
        editText.setHint("Empty = the 2 built-in links. Paste links here only to use your own instead.");
        editText.setMinLines(2);
        editText.setSingleLine(false);
        editText.setGravity(48);
        editText.setHintTextColor(this.SUB);
        editText.setTextColor(this.TXT);
        editText.setSingleLine(true);
        editText.setInputType(131089);
        editText.setBackground(round(this.CARD, 12));
        editText.setPadding(dp(14), dp(12), dp(14), dp(12));
        linearLayoutCard5.addView(text("Built in, used when the field is empty:\n" + SetupFlow.DEFAULT_LINKS[0] + "\n" + SetupFlow.DEFAULT_LINKS[1], 11, false), lp(6));
        linearLayoutCard5.addView(editText, lp(8));
        final TextView textViewText2 = text("Apps installed by SET MDM so far: " + Mdm.installedByMdm(this).size() + ". Every set-up line goes to LOG.", 12, false);
        textViewText2.setTypeface(Typeface.MONOSPACE);
        textViewText2.setTextIsSelectable(true);
        linearLayoutCard5.addView(textViewText2, lp(8));
        linearLayoutCard5.addView(btn("START SET-UP", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda36
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$335(editText, textViewText2, view);
            }
        }), lp(12));
        Button buttonBtn3 = btn("STOP SET-UP", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda37
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.lambda$showMdm$336(textViewText2, view);
            }
        });
        buttonBtn3.setBackground(pressable(-2729382, 14, 1090519039));
        buttonBtn3.setTextColor(-1);
        linearLayoutCard5.addView(buttonBtn3, lp(6));
        linearLayoutCard5.addView(btn("Test the anasheed (5 s)", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda38
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$339(textViewText2, view);
            }
        }), lp(6));
        linearLayoutCard5.addView(btn("Set the wallpaper now", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda39
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$340(textViewText2, view);
            }
        }), lp(6));
        linearLayoutCard5.addView(text("The nasheed is read from inside the bundle (any .mp3, .m4a, .ogg or .wav), otherwise from /sdcard/Download/tab_setup_nasheed.mp3 (or .m4a, .ogg, .wav). The nasheed IS built into this app (assets/setup_audio.mp3, about 9.3 MB), so nothing needs to be dropped in Download. The Download file is only used if the built-in one is missing.", 11, false), lp(10));
        LinearLayout linearLayoutCard6 = card("WI-FI", "Android refuses to let an app add the network Enrollment (WPA2-Enterprise with no CA certificate): addNetwork and network suggestions are both rejected by the platform itself. So SET MDM does not try; it reads the saved list and prints what to do. REMOVE MDM leaves the network in place, UNDO EVERYTHING removes it.");
        linearLayoutCard6.addView(btn("Show the Wi-Fi steps and check the saved list", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda40
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$344(view);
            }
        }), lp(12));
        linearLayoutCard6.addView(text("The tablet's own MAC is used for this network, not a random one.", 11, false), lp(10));
        try {
            if (SetupState.RUNNING || SetupFlow.RUNNING) {
                attachSetup(this.mdmAllOut, true);
            }
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:3766", thc);
        }
        LinearLayout linearLayoutCard7 = card("EXIT CODE AND LOCK", "The 4-digit code that releases the lock. Save it before locking the tablet.");
        final EditText editText2 = new EditText(this);
        editText2.setHint("4-digit exit code");
        editText2.setHintTextColor(this.SUB);
        editText2.setTextColor(this.TXT);
        editText2.setSingleLine(true);
        editText2.setInputType(2);
        editText2.setBackground(round(this.CARD, 12));
        editText2.setPadding(dp(14), dp(12), dp(14), dp(12));
        linearLayoutCard7.addView(editText2, lp(6));
        linearLayoutCard7.addView(btn("Save the exit code", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda41
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$345(editText2, view);
            }
        }), lp(6));
        linearLayoutCard7.addView(btn("Lock the tablet now", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda26
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$346(editText2, view);
            }
        }), lp(6));
        linearLayoutCard7.addView(btn("EXIT LOCK", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda27
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$348(view);
            }
        }), lp(6));
        LinearLayout linearLayoutCard8 = card("WALLPAPERS", "The gold emblem is the lock screen and the blue one with the silver emblem is the home screen. Switch them here if you want the other way round. SET MDM saves what is on the tablet before it changes anything, and REMOVE MDM puts that copy back.");
        final Button buttonBtn4 = btn("Home screen: " + Wallpaper.LABEL[Wallpaper.pick(this, 1)], null);
        final Button buttonBtn5 = btn("Lock screen: " + Wallpaper.LABEL[Wallpaper.pick(this, 2)], null);
        buttonBtn4.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda28
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$349(buttonBtn4, view);
            }
        });
        buttonBtn5.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda29
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$350(buttonBtn5, view);
            }
        });
        linearLayoutCard8.addView(buttonBtn4, lp(8));
        linearLayoutCard8.addView(buttonBtn5, lp(6));
        linearLayoutCard8.addView(btn("Put the two wallpapers on now", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda30
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$351(view);
            }
        }), lp(12));
        linearLayoutCard8.addView(btn("Put the saved original back", new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda31
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$352(view);
            }
        }), lp(6));
        final LinearLayout[] linearLayoutArr = {linearLayoutCard2, linearLayoutCard3, linearLayoutCard4, linearLayoutCard7, linearLayoutCard6, linearLayoutCard8};
        LinearLayout[] linearLayoutArr2 = {linearLayoutCard2, linearLayoutCard3, linearLayoutCard4, linearLayoutCard5, linearLayoutCard7, linearLayoutCard6, linearLayoutCard8};
        for (int i = 0; i < 7; i++) {
            linearLayout.removeView(linearLayoutArr2[i]);
        }
        final TextView textViewText3 = text("Advanced", 11, false);
        textViewText3.setTextColor(this.SUB);
        textViewText3.setPadding(dp(4), dp(18), dp(4), dp(18));
        textViewText3.setGravity(17);
        final boolean[] zArr = {false};
        textViewText3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda32
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$showMdm$353(zArr, linearLayoutArr, linearLayout, textViewText3, view);
            }
        });
        linearLayout.addView(textViewText3);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$331(View view) {
        doEverything();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$332(View view) {
        undoEverything();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$333(TextView textView, View view) {
        runMdm(true, textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$334(TextView textView, View view) {
        confirmRemoveMdm(textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$335(EditText editText, TextView textView, View view) {
        attachSetup(textView, !SetupService.start(this, "links", editText.getText().toString().trim()));
    }

    static /* synthetic */ void lambda$showMdm$336(TextView textView, View view) {
        SetupFlow.cancel();
        textView.append("Stopped. The audio is off.\n");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$338(final TextView textView, final String str) {
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda241
            @Override // java.lang.Runnable
            public final void run() {
                textView.append(str + "\n");
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$339(final TextView textView, View view) {
        textView.setText(BuildConfig.FLAVOR);
        SetupFlow.testAudio(this, new SetupFlow.Sink() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda234
            @Override // com.tb.factoryreset.SetupFlow.Sink
            public final void say(String str) {
                MainActivity.this.lambda$showMdm$338(textView, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$340(TextView textView, View view) {
        textView.append("Wallpaper: " + SetupFlow.applyBundledWallpaper(this) + "\n");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$344(View view) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda60
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showMdm$343();
            }
        }, "wifi-add").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$343() {
        final String strAdd = WifiSetup.add(this);
        runOnUiThread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda293
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$showMdm$342(strAdd);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$342(String str) {
        dlg().setTitle("Wi-Fi: Enrollment").setMessage(str).setNegativeButton("Close", (DialogInterface.OnClickListener) null).setPositiveButton("Open Wi-Fi settings", new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda242
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.lambda$showMdm$341(dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$341(DialogInterface dialogInterface, int i) {
        try {
            startActivity(new Intent("android.settings.WIFI_SETTINGS"));
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:3760", thc);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$345(EditText editText, View view) {
        String strTrim = editText.getText().toString().trim();
        if (!Kiosk.validPin(strTrim)) {
            lambda$applyOptNow$6("The exit code has to be four digits.");
        } else {
            Kiosk.setPin(this, strTrim);
            lambda$applyOptNow$6("Exit code saved. It is asked for before the lock is released.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$346(EditText editText, View view) {
        String strTrim = editText.getText().toString().trim();
        if (Kiosk.pin(this).isEmpty() && Kiosk.validPin(strTrim)) {
            Kiosk.setPin(this, strTrim);
        }
        if (Kiosk.pin(this).isEmpty()) {
            lambda$applyOptNow$6("Set a 4-digit exit code first.");
        } else {
            dlg().setTitle("Lock").setMessage(Kiosk.engage(this)).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$348(View view) {
        final EditText editText = new EditText(this);
        editText.setHint("4-digit code");
        editText.setInputType(2);
        dlg().setTitle("Exit code").setView(editText).setNegativeButton("Stay locked", (DialogInterface.OnClickListener) null).setPositiveButton("Unlock", new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda316
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.lambda$showMdm$347(editText, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$347(EditText editText, DialogInterface dialogInterface, int i) {
        if (Kiosk.pinMatches(this, editText.getText().toString().trim())) {
            lambda$applyOptNow$6(Kiosk.release(this));
        } else {
            lambda$applyOptNow$6("Wrong code. The tablet stays locked.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$349(Button button, View view) {
        Wallpaper.setPick(this, 1, 1 - Wallpaper.pick(this, 1));
        button.setText("Home screen: " + Wallpaper.LABEL[Wallpaper.pick(this, 1)]);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$350(Button button, View view) {
        Wallpaper.setPick(this, 2, 1 - Wallpaper.pick(this, 2));
        button.setText("Lock screen: " + Wallpaper.LABEL[Wallpaper.pick(this, 2)]);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$351(View view) {
        dlg().setTitle("Wallpapers").setMessage(Wallpaper.saveCurrent(this) + "\n" + Wallpaper.applyBundled(this, null, null)).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$352(View view) {
        dlg().setTitle("Wallpapers").setMessage(Wallpaper.restoreSaved(this)).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showMdm$353(boolean[] zArr, LinearLayout[] linearLayoutArr, LinearLayout linearLayout, TextView textView, View view) {
        if (zArr[0]) {
            for (LinearLayout linearLayout2 : linearLayoutArr) {
                linearLayout.removeView(linearLayout2);
            }
            textView.setText("Advanced");
            zArr[0] = false;
            return;
        }
        int iIndexOfChild = linearLayout.indexOfChild(textView);
        int length = linearLayoutArr.length;
        int i = 0;
        while (i < length) {
            linearLayout.addView(linearLayoutArr[i], iIndexOfChild, lp(12));
            i++;
            iIndexOfChild++;
        }
        textView.setText("Hide advanced");
        zArr[0] = true;
    }

    void loadApps(final ListView listView, final EditText editText) {
        final ProgressBar progressBar = this.progress;
        final TextView textView = this.emptyMsg;
        final boolean zIsOwner = isOwner();
        if (!this.apps.isEmpty()) {
            listView.setVisibility(0);
            if (progressBar != null) {
                progressBar.setVisibility(8);
            }
            if (textView != null) {
                textView.setVisibility(8);
            }
            refreshList();
        } else if (textView != null) {
            textView.setText("Loading apps ...");
        }
        new Thread(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda280
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$loadApps$356(zIsOwner, progressBar, textView, editText, listView);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadApps$356(boolean z, final ProgressBar progressBar, final TextView textView, final EditText editText, final ListView listView) {
        Throwable th = null;
        String str = null;
        List<ApplicationInfo> list = null;
        String str2 = null;
        final HashMap map = new HashMap();
        final HashSet hashSet = new HashSet();
        List<ApplicationInfo> arrayList = null;
        try {
            List<ApplicationInfo> installedApplications = this.pm.getInstalledApplications(0);
            if (installedApplications != null) {
                str2 = null;
                arrayList = installedApplications;
            } else {
                try {
                    arrayList = new ArrayList<>();
                    str2 = "The system returned no list at all.";
                } catch (Throwable th2) {
                    arrayList = installedApplications;
                    str = th.getClass().getSimpleName() + (th.getMessage() == null ? BuildConfig.FLAVOR : ": " + th.getMessage());
                    list = arrayList;
                }
            }
            for (ApplicationInfo applicationInfo : arrayList) {
                try {
                    map.put(applicationInfo.packageName, this.pm.getApplicationLabel(applicationInfo).toString());
                } catch (Throwable th3c) {
                    map.put(applicationInfo.packageName, applicationInfo.packageName);
                }
            }
            Collections.sort(arrayList, new Comparator() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda58
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return MainActivity.lambda$loadApps$354(map, (ApplicationInfo) obj, (ApplicationInfo) obj2);
                }
            });
            if (z) {
                for (ApplicationInfo applicationInfo2 : arrayList) {
                    try {
                        if (hidden(applicationInfo2.packageName)) {
                            hashSet.add(applicationInfo2.packageName);
                        }
                    } catch (Throwable th4) {
                        Trace.swallow("MainActivity:3850", th4);
                    }
                }
            }
            str = str2;
            list = arrayList;
        } catch (Throwable th5) {
        }
        final List<ApplicationInfo> listF = list;
        final String strF = str;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda59
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$loadApps$355(listF, progressBar, textView, strF, map, hashSet, editText, listView);
            }
        });
    }

    static /* synthetic */ int lambda$loadApps$354(HashMap map, ApplicationInfo applicationInfo, ApplicationInfo applicationInfo2) {
        String str = (String) map.get(applicationInfo.packageName);
        String str2 = (String) map.get(applicationInfo2.packageName);
        if (str == null) {
            str = applicationInfo.packageName;
        }
        if (str2 == null) {
            str2 = applicationInfo2.packageName;
        }
        return str.compareToIgnoreCase(str2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadApps$355(List list, ProgressBar progressBar, TextView textView, String str, HashMap map, HashSet hashSet, EditText editText, ListView listView) {
        Throwable th = null;
        try {
            if (isDestroyed()) {
                return;
            }
            if (list == null) {
                if (progressBar != null) {
                    progressBar.setVisibility(8);
                }
                if (textView != null) {
                    textView.setVisibility(0);
                    textView.setText("Could not read the app list: " + str + "\n\nThis is the phone's package manager refusing the request, not a missing permission in the app. The app declares QUERY_ALL_PACKAGES. If it keeps failing, copy this line and send it.");
                    textView.setTextColor(this.WARN);
                    return;
                }
                return;
            }
            this.apps = list;
            this.labels.clear();
            this.labels.putAll(map);
            this.frozen.clear();
            this.frozen.addAll(hashSet);
            if (progressBar != null) {
                progressBar.setVisibility(8);
            }
            if (textView != null) {
                textView.setVisibility(8);
                textView.setTextColor(this.SUB);
            }
            editText.setEnabled(true);
            if (list.isEmpty()) {
                if (textView != null) {
                    textView.setVisibility(0);
                    textView.setTextColor(this.WARN);
                    textView.setText("The system returned an empty list. That usually means package visibility is limited on this Android version.");
                    return;
                }
                return;
            }
            listView.setVisibility(0);
            refreshList();
        } catch (Throwable thc) {
            try {
                CrashLog.write(this, Thread.currentThread(), thc);
            } catch (Throwable th2) {
                Trace.swallow("MainActivity:3888", th2);
            }
            lambda$applyOptNow$6("Showing the app list failed: " + th.getClass().getSimpleName());
        }
    }

    ApplicationInfo appAt(int i) {
        if (i < 0 || i >= this.shown.size()) {
            return null;
        }
        return this.shown.get(i);
    }

    void refreshList() {
        String str;
        if (this.appsFzBtn != null) {
            this.appsFzBtn.setText(this.frozenOnly ? "Showing frozen apps only (" + this.frozen.size() + "). Tap to show all" : "Show frozen apps only");
        }
        this.shown.clear();
        for (ApplicationInfo applicationInfo : this.apps) {
            String str2 = this.labels.get(applicationInfo.packageName);
            if (str2 == null) {
                str2 = applicationInfo.packageName;
            }
            if (this.filter.isEmpty() || str2.toLowerCase().contains(this.filter) || applicationInfo.packageName.toLowerCase().contains(this.filter)) {
                if (!this.frozenOnly || this.frozen.contains(applicationInfo.packageName)) {
                    this.shown.add(applicationInfo);
                }
            }
        }
        try {
            this.adapter.notifyDataSetChanged();
        } catch (Throwable thc) {
            Trace.swallow("MainActivity:3902", thc);
        }
        if (this.emptyMsg != null && !this.apps.isEmpty()) {
            if (this.shown.isEmpty()) {
                this.emptyMsg.setVisibility(0);
                TextView textView = this.emptyMsg;
                if (this.filter.isEmpty()) {
                    str = this.frozenOnly ? "No app is frozen yet. Long press an app in the full list to freeze it." : "No app to show.";
                } else {
                    str = "No app matches \"" + this.filter + "\".";
                }
                textView.setText(str);
                this.emptyMsg.setTextColor(this.SUB);
                return;
            }
            if (this.emptyMsg.getText().toString().startsWith("No app")) {
                this.emptyMsg.setVisibility(8);
            }
        }
    }

    void toggleFreeze(ApplicationInfo applicationInfo) {
        String str;
        String str2 = applicationInfo.packageName;
        if (!isOwner()) {
            needActivation();
            return;
        }
        if (str2.equals(getPackageName())) {
            lambda$applyOptNow$6("That is this app");
            return;
        }
        boolean z = this.frozen.contains(str2) || Do.frozen(this, str2);
        if (!z && isCritical(str2)) {
            lambda$applyOptNow$6("Freezing this system app could break the phone");
            return;
        }
        try {
            String strUnfreeze = z ? Do.unfreeze(this, str2) : Do.freeze(this, str2);
            boolean applicationHidden = (strUnfreeze.isEmpty() || strUnfreeze.contains("did not")) ? false : true;
            if (!applicationHidden) {
                applicationHidden = this.dpm.setApplicationHidden(this.admin, str2, z ? false : true);
                if (applicationHidden) {
                    str = z ? "Unfrozen (hidden only)" : "Frozen (hidden only)";
                } else {
                    str = "Not allowed for this app";
                }
                strUnfreeze = str;
            }
            if (applicationHidden) {
                if (z) {
                    this.frozen.remove(str2);
                } else {
                    this.frozen.add(str2);
                }
            }
            lambda$applyOptNow$6(strUnfreeze);
            refreshList();
        } catch (Exception e) {
            lambda$applyOptNow$6("Failed: " + e.getMessage());
        }
    }

    void appMenu(final ApplicationInfo applicationInfo) {
        final String str = applicationInfo.packageName;
        if (str.equals(getPackageName())) {
            lambda$applyOptNow$6("That is this app");
            return;
        }
        final boolean zContains = this.frozen.contains(str);
        String str2 = isOwner() ? BuildConfig.FLAVOR : " (needs activation)";
        dlg().setTitle(this.pm.getApplicationLabel(applicationInfo)).setItems(new String[]{(zContains ? "Unfreeze" : "Freeze (hide and disable)") + str2, "View permissions", "Open app settings", "Block uninstall: on" + str2, "Block uninstall: off" + str2, "Extract the APK"}, new DialogInterface.OnClickListener() { // from class: com.tb.factoryreset.MainActivity$$ExternalSyntheticLambda23
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.lambda$appMenu$357(str, applicationInfo, zContains, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$appMenu$357(String str, ApplicationInfo applicationInfo, boolean z, DialogInterface dialogInterface, int i) {
        String str2;
        if (i == 5) {
            extractApk(str, String.valueOf(this.pm.getApplicationLabel(applicationInfo)));
            return;
        }
        if (!isOwner() && (i == 0 || i == 3 || i == 4)) {
            needActivation();
            return;
        }
        try {
            if (i == 0) {
                if (!z && isCritical(str)) {
                    lambda$applyOptNow$6("Freezing this system app could break the phone");
                    return;
                }
                String strUnfreeze = z ? Do.unfreeze(this, str) : Do.freeze(this, str);
                boolean applicationHidden = (strUnfreeze.isEmpty() || strUnfreeze.contains("did not")) ? false : true;
                if (!applicationHidden) {
                    applicationHidden = this.dpm.setApplicationHidden(this.admin, str, z ? false : true);
                    if (applicationHidden) {
                        str2 = z ? "Unfrozen (hidden only)" : "Frozen (hidden only)";
                    } else {
                        str2 = "Not allowed for this app";
                    }
                    strUnfreeze = str2;
                }
                if (applicationHidden) {
                    if (z) {
                        this.frozen.remove(str);
                    } else {
                        this.frozen.add(str);
                    }
                }
                lambda$applyOptNow$6(strUnfreeze);
                refreshList();
            } else {
                if (i != 1) {
                    if (i != 2) {
                        if (i != 3) {
                            this.dpm.setUninstallBlocked(this.admin, str, false);
                            return;
                        } else {
                            this.dpm.setUninstallBlocked(this.admin, str, true);
                            lambda$applyOptNow$6("Uninstall blocked");
                            return;
                        }
                    }
                    startActivity(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.parse("package:" + str)));
                    return;
                }
                showPerms(str);
            }
        } catch (Exception e) {
            lambda$applyOptNow$6("Failed: " + e.getMessage());
        }
    }

    boolean isCritical(String str) {
        return isCriticalPkg(str);
    }

    static boolean isCriticalPkg(String str) {
        if (str == null) {
            return true;
        }
        String lowerCase = str.toLowerCase(Locale.US);
        if (lowerCase.equals("android") || lowerCase.contains("launcher") || lowerCase.contains("systemui") || lowerCase.equals("com.android.settings") || lowerCase.equals("com.samsung.android.settings") || lowerCase.contains("packageinstaller") || lowerCase.contains("permissioncontroller") || lowerCase.contains("incallui") || lowerCase.contains("telephonyui") || lowerCase.contains("dialer") || lowerCase.equals("com.android.phone") || lowerCase.equals("com.samsung.android.phone") || lowerCase.equals("com.google.android.gms") || lowerCase.equals("com.android.vending") || lowerCase.contains("providers.settings") || lowerCase.contains("providers.media") || lowerCase.contains("externalstorage") || lowerCase.contains("com.samsung.android.app.contacts")) {
            return true;
        }
        return false;
    }

    void showPerms(String str) {
        try {
            PackageInfo packageInfo = this.pm.getPackageInfo(str, 4096);
            StringBuilder sb = new StringBuilder();
            if (packageInfo.requestedPermissions == null) {
                sb.append("No permissions requested");
            } else {
                for (int i = 0; i < packageInfo.requestedPermissions.length; i++) {
                    sb.append((packageInfo.requestedPermissionsFlags[i] & 2) != 0 ? "[granted] " : "[denied] ").append(packageInfo.requestedPermissions[i].replace("android.permission.", BuildConfig.FLAVOR)).append("\n");
                }
            }
            dlg().setTitle("Permissions").setMessage(sb.toString()).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
        } catch (Exception e) {
            lambda$applyOptNow$6("Failed: " + e.getMessage());
        }
    }
}
