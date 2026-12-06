package com.tb.factoryreset;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.os.Debug;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Process;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.WindowMetrics;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
public class FpsOverlayService extends Service {
    static final String ACTION_EDIT = "com.tb.factoryreset.EDIT_MAP";
    static final String ACTION_LAUNCH = "com.tb.factoryreset.LAUNCH_GAME";
    static final String ACTION_STOP = "com.tb.factoryreset.STOP_OVERLAY";
    private static final String CHANNEL = "overlay";
    static final String EXTRA_PKG = "pkg";
    private static final int NOTIF = 4712;
    private TextView advOut;
    private Button aimModeBtn;
    private Runnable aimPoll;
    private TextView aimStrTv;
    private TextView aimTestTv;
    private LinearLayout appsBox;
    private LinearLayout appsList;
    private Button appsToggle;
    private Snaps.S bindingSnap;
    private LinearLayout content;
    private LinearLayout ctrlBox;
    private LinearLayout ctrlList;
    private TextView ctrlSum;
    private Button ctrlToggle;
    private Button ctrlTypeBtn;
    private Button dotBtn;
    private View dotView;
    private float dragOffX;
    private float dragOffY;
    private Runnable drawChips;
    private Runnable drawSheet;
    private View editCanvas;
    private TextView editHint;
    private TextView editStrip;
    private FrameLayout editView;
    private View fireMarker;
    private View firePreview;
    private TextView fireSizeTv;
    private View fireWin;
    private TextView fpsNote;
    private TextView fpsVal;
    private float gDx;
    private float gDy;
    private float gMx;
    private float gMy;
    private Button gestureBtn;
    private LinearLayout gridBox;
    private TextView handleSizeTv;
    private LinearLayout keysBox;
    private LinearLayout keysList;
    private Button keysToggle;
    private View lineView;
    private WindowManager.LayoutParams lp;
    private LinearLayout macroBox;
    private LinearLayout macroList;
    private TextView macroNote;
    private FrameLayout markerLayer;
    private Button modeBtn;
    private LinearLayout mouseBox;
    private TextView mouseSummary;
    private Button mouseToggle;
    private LinearLayout pageHost;
    private LinearLayout panel;
    private WindowManager.LayoutParams panelLp;
    private ScrollView panelScroll;
    private TextView panelStatus;
    private LinearLayout pickList;
    private boolean pullOn;
    private Runnable pullRun;
    private Button recBtn;
    private TextView recNote;
    private TextView recQualityTv;
    private LinearLayout recoilBox;
    private TextView recoilDistTv;
    private TextView recoilInj;
    private LinearLayout recoilList;
    private TextView recoilNote;
    private TextView recoilRoute;
    private TextView recoilStrTv;
    private Button recoilToggle;
    private View recoilTouch;
    private View scrim;
    private WindowManager.LayoutParams scrimLp;
    private LinearLayout sensBox;
    private LinearLayout sensList;
    private TextView sensNote;
    private LinearLayout snapBox;
    private LinearLayout snapList;
    private TextView snapNote;
    private LinearLayout swapBox;
    private LinearLayout swapList;
    private TextView swapNow;
    private Button swapToggle;
    private TextView tab;
    private WindowManager.LayoutParams tabLp;
    private LinearLayout tasksBox;
    private LinearLayout tasksList;
    private TextView tasksStatus;
    private Button typeBtn;
    private TextView view;
    private WindowManager wm;
    private Thread worker;
    static volatile boolean RUNNING = false;
    static final int[] HANDLE_COLORS = {3718648, 16777215, 3729568, 16762967, 16739210, 11766015};
    static volatile String FRONT = null;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private int editType = 0;
    private int pendingX2 = -1;
    private int pendingY2 = -1;
    private int pendingType = 0;
    private boolean gDown = false;
    private boolean editLook = false;
    private int pendingX = -1;
    private int pendingY = -1;
    private volatile boolean running = true;
    private boolean panelOpen = false;
    private long panelOpenedAt = 0;
    private boolean openAtDown = false;
    private int lastFpsColor = -7695194;
    private String lastSwitched = BuildConfig.FLAVOR;
    private final Handler pullH = new Handler(Looper.getMainLooper());
    private final List<View> snapViews = new ArrayList();
    private String snapSig = BuildConfig.FLAVOR;
    private int bindingSecond = -1;
    private int bindingSens = -1;
    private String recoilTouchSig = BuildConfig.FLAVOR;
    private volatile String fireSig = BuildConfig.FLAVOR;
    private int holdPullIdx = -1;
    private boolean pullHolding = false;
    private boolean pickSystem = false;
    private String aimLastVerdict = BuildConfig.FLAVOR;
    private volatile String restoredFor = null;
    private volatile long launchedAt = 0;
    private volatile boolean seenFront = false;
    private int leaveChecks = 0;
    private int dndTries = 0;
    private boolean screenDone = false;
    private boolean dndDone = false;
    private List<Controls.C> ctrlData = new ArrayList();
    private int selIdx = -1;
    private int newType = 0;
    private int bindSlot = 0;
    private int dragIdx = -1;
    private boolean binding = false;
    private String lastLoggedNote = BuildConfig.FLAVOR;
    private String lastLaunched = null;
    private volatile String frontPkg = null;
    private String launcherPkg = null;
    private int fpsFails = 0;
    private double lastFpsVal = -1.0d;
    private long lastFpsSameSince = 0;
    private int seenGen = 0;
    private long costAt = 0;
    private long costCpu = 0;

    static boolean floatingToo(Context context) {
        return context.getSharedPreferences(CHANNEL, 0).getBoolean("floating", true);
    }

    private GradientDrawable glass(int i, int i2, int i3, int i4) {
        GradientDrawable gradientDrawable = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{i2, i3});
        gradientDrawable.setCornerRadius(dp(i));
        gradientDrawable.setStroke(dp(1), i4);
        return gradientDrawable;
    }

    private int fpsColor(int i) {
        if (i >= 55) {
            return -13047648;
        }
        return i >= 30 ? -14249 : -38037;
    }

    int dp(int i) {
        return (int) (i * getResources().getDisplayMetrics().density);
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public void onTaskRemoved(Intent intent) {
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        try {
            return onStartCommand0(intent, i, i2);
        } catch (Throwable th) {
            boolean zFailed = Guard.failed(this, "FpsOverlayService.onStartCommand", th);
            if (!zFailed) {
                try {
                    stopSelf();
                } catch (Throwable th2) {
                    Trace.swallow("guard.stop", th2);
                }
            }
            return zFailed ? 1 : 2;
        }
    }

    private int onStartCommand0(Intent intent, int i, int i2) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            Background.setOverlayWanted(this, false);
            stopSelf();
            return 2;
        }
        if (intent != null && ACTION_EDIT.equals(intent.getAction())) {
            startInForeground();
            startControlsEditor(-1, -1);
            return 2;
        }
        if (intent != null && ACTION_LAUNCH.equals(intent.getAction())) {
            RUNNING = true;
            startInForeground();
            if (this.view == null) {
                addOverlay();
            }
            if (this.worker == null) {
                this.worker = new Thread(new FpsOverlayService$$ExternalSyntheticLambda44(this), "fps-overlay");
                this.worker.setDaemon(true);
                this.worker.start();
            }
            final String stringExtra = intent.getStringExtra(EXTRA_PKG);
            new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda45
                @Override // java.lang.Runnable
                public final void run() {
                    FpsOverlayService.this.lambda$onStartCommand0$0(stringExtra);
                }
            }, "game-launch").start();
            return 2;
        }
        RUNNING = true;
        installKeySink();
        this.ui.postDelayed(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda46
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$onStartCommand0$2();
            }
        }, 9000L);
        if (intent == null || !ACTION_EDIT.equals(intent.getAction())) {
            Background.setOverlayWanted(this, true);
        }
        startInForeground();
        if (this.view == null) {
            addOverlay();
        }
        if (this.worker == null) {
            this.worker = new Thread(new FpsOverlayService$$ExternalSyntheticLambda44(this), "fps-overlay");
            this.worker.setDaemon(true);
            this.worker.start();
        }
        return 2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStartCommand0$2() {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda139
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$onStartCommand0$1();
            }
        }, "self-repair-auto").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStartCommand0$1() {
        try {
            Repair.run(this);
        } catch (Throwable th) {
            Trace.swallow("repair.auto", th);
        }
    }

    private void startInForeground() {
        ((NotificationManager) getSystemService("notification")).createNotificationChannel(new NotificationChannel(CHANNEL, "Game overlay", 2));
        Notification notificationBuild = new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Game overlay running").setContentText("Frame rate and the side drawer. Tap to stop.").setOngoing(true).addAction(new Notification.Action.Builder((Icon) null, "Stop", PendingIntent.getService(this, 3, new Intent(this, (Class<?>) FpsOverlayService.class).setAction(ACTION_STOP), (Build.VERSION.SDK_INT >= 31 ? 67108864 : 0) | 134217728)).build()).build();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF, notificationBuild, 1073741824);
            } else {
                startForeground(NOTIF, notificationBuild);
            }
        } catch (Throwable th) {
            Activator.log("Overlay service could not go to the foreground: " + th.getMessage());
        }
    }

    private void addOverlay() {
        this.wm = (WindowManager) getSystemService("window");
        this.view = new TextView(this);
        this.view.setText("FPS  --");
        this.view.setTextColor(-1);
        this.view.setTextSize(13.0f);
        this.view.setTypeface(Typeface.DEFAULT);
        this.view.setBackground(glass(14, -435482080, -434427327, 1429782008));
        this.view.setPadding(dp(14), dp(8), dp(14), dp(8));
        this.view.setElevation(dp(6));
        this.view.setTextIsSelectable(false);
        this.lp = new WindowManager.LayoutParams(-2, -2, 2038, 552, -3);
        this.lp.gravity = 8388659;
        this.lp.x = dp(16);
        this.lp.y = dp(140);
        this.view.setOnTouchListener(new View.OnTouchListener() { // from class: com.tb.factoryreset.FpsOverlayService.1
            float downX;
            float downY;
            int startX;
            int startY;

            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view, MotionEvent motionEvent) {
                switch (motionEvent.getActionMasked()) {
                    case 0:
                        this.downX = motionEvent.getRawX();
                        this.downY = motionEvent.getRawY();
                        this.startX = FpsOverlayService.this.lp.x;
                        this.startY = FpsOverlayService.this.lp.y;
                        return true;
                    case 1:
                    default:
                        return false;
                    case 2:
                        FpsOverlayService.this.lp.x = this.startX + ((int) (motionEvent.getRawX() - this.downX));
                        FpsOverlayService.this.lp.y = this.startY + ((int) (motionEvent.getRawY() - this.downY));
                        try {
                            FpsOverlayService.this.wm.updateViewLayout(FpsOverlayService.this.view, FpsOverlayService.this.lp);
                            break;
                        } catch (Throwable th) {
                            Trace.swallow("FpsOverlayService:165", th);
                        }
                        return true;
                }
                return true;
            }
        });
        if (floatingToo(this)) {
            try {
                this.wm.addView(this.view, this.lp);
            } catch (Throwable th) {
                Activator.log("Overlay could not be added: " + th.getMessage());
                stopSelf();
            }
        }
        addTab();
        buildPanel();
    }

    private void addTab() {
        this.tab = new TextView(this);
        this.tab.setText(BuildConfig.FLAVOR);
        this.tab.setBackground(tabBg());
        this.tabLp = new WindowManager.LayoutParams(handleThickness(), handleLength(), 2038, 552, -3);
        this.tabLp.gravity = (drawerSideLeft(this) ? 8388611 : 8388613) | 16;
        this.tabLp.x = 0;
        this.tabLp.y = 0;
        this.tab.setOnTouchListener(new View.OnTouchListener() { // from class: com.tb.factoryreset.FpsOverlayService.2
            int decided = 0;
            float downX;
            float downY;
            boolean mode;
            int startY;

            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view, MotionEvent motionEvent) {
                switch (motionEvent.getActionMasked()) {
                    case 0:
                        this.downX = motionEvent.getRawX();
                        this.downY = motionEvent.getRawY();
                        this.startY = FpsOverlayService.this.tabLp.y;
                        this.decided = 0;
                        FpsOverlayService.this.openAtDown = FpsOverlayService.this.panelOpen;
                        return true;
                    case 1:
                        if (this.decided == 0) {
                            if (FpsOverlayService.this.openAtDown) {
                                FpsOverlayService.this.hidePanel();
                            } else {
                                FpsOverlayService.this.showPanel();
                            }
                        } else if (this.decided == 2) {
                            if ((FpsOverlayService.this.panel != null ? 1.0f - (Math.abs(FpsOverlayService.this.panel.getTranslationX()) / FpsOverlayService.this.dp(276)) : 0.0f) > 0.35f) {
                                FpsOverlayService.this.slideIn();
                            } else {
                                FpsOverlayService.this.slideOut();
                            }
                        }
                        return true;
                    case 2:
                        float rawX = motionEvent.getRawX() - this.downX;
                        float rawY = motionEvent.getRawY() - this.downY;
                        boolean zDrawerSideLeft = FpsOverlayService.drawerSideLeft(FpsOverlayService.this);
                        if (this.decided == 0 && (Math.abs(rawX) > FpsOverlayService.this.dp(8) || Math.abs(rawY) > FpsOverlayService.this.dp(8))) {
                            this.decided = (zDrawerSideLeft ? rawX : -rawX) > Math.abs(rawY) ? 2 : 1;
                        }
                        if (this.decided == 1) {
                            FpsOverlayService.this.tabLp.y = this.startY + ((int) rawY);
                            try {
                                FpsOverlayService.this.wm.updateViewLayout(FpsOverlayService.this.tab, FpsOverlayService.this.tabLp);
                            } catch (Throwable th) {
                                Trace.swallow("FpsOverlayService:213", th);
                            }
                            break;
                        } else if (this.decided == 2) {
                            int iDrawerOffX = FpsOverlayService.this.drawerOffX();
                            if (FpsOverlayService.this.panel != null && FpsOverlayService.this.panel.getParent() == null) {
                                FpsOverlayService.this.panel.setTranslationX(iDrawerOffX);
                                FpsOverlayService.this.showPanelNoAnim();
                            }
                            if (FpsOverlayService.this.panel != null) {
                                float f = iDrawerOffX + rawX;
                                FpsOverlayService.this.panel.setTranslationX(zDrawerSideLeft ? Math.min(0.0f, f) : Math.max(0.0f, f));
                                FpsOverlayService.this.showScrim(1.0f - (Math.abs(FpsOverlayService.this.panel.getTranslationX()) / FpsOverlayService.this.dp(276)));
                            }
                        }
                        return true;
                    case 3:
                        if (this.decided == 2) {
                            FpsOverlayService.this.slideOut();
                        }
                        return true;
                    default:
                        return false;
                }
                return true;
            }
        });
        try {
            this.wm.addView(this.tab, this.tabLp);
        } catch (Throwable th) {
            Activator.log("Drawer tab could not be added: " + th.getMessage());
            this.tab = null;
        }
    }

    static boolean drawerSideLeft(Context context) {
        return GameBoost.p(context).getBoolean("drawer_left", false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int drawerOffX() {
        return drawerSideLeft(this) ? -dp(276) : dp(276);
    }

    static int handleColor(Context context) {
        return HANDLE_COLORS[Math.max(0, Math.min(HANDLE_COLORS.length - 1, GameBoost.p(context).getInt("handle_color", 0)))];
    }

    static int handleSizeDp(Context context) {
        return Math.max(6, Math.min(26, GameBoost.p(context).getInt("handle_size", 10)));
    }

    private int handleThickness() {
        return dp(handleSizeDp(this));
    }

    private int handleLength() {
        return Math.max(dp(44), handleThickness() * 8);
    }

    private GradientDrawable tabBg() {
        int iHandleColor = handleColor(this);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(0);
        int i = iHandleColor & 16777215;
        gradientDrawable.setColor((-2013265920) | i);
        gradientDrawable.setCornerRadius(handleThickness() / 2.0f);
        gradientDrawable.setStroke(Math.max(1, dp(1)), i | 1711276032);
        return gradientDrawable;
    }

    private void applyHandleLook() {
        try {
            if (this.handleSizeTv != null) {
                this.handleSizeTv.setText("Handle size: " + handleSizeDp(this) + " dp");
            }
            if (this.tab != null && this.tabLp != null) {
                this.tabLp.width = handleThickness();
                this.tabLp.height = handleLength();
                this.tab.setBackground(tabBg());
                if (this.tab.getParent() != null) {
                    this.wm.updateViewLayout(this.tab, this.tabLp);
                }
            }
        } catch (Throwable th) {
            Trace.swallow("handle.look", th);
        }
    }

    private void stepHandleSize(int i) {
        int iMax = Math.max(6, Math.min(26, handleSizeDp(this) + i));
        GameBoost.p(this).edit().putInt("handle_size", iMax).commit();
        applyHandleLook();
        setPanelStatus("Edge handle size: " + iMax + " dp.");
    }

    private void applyDrawerSide() {
        boolean zDrawerSideLeft = drawerSideLeft(this);
        int i = 8388611;
        try {
            if (this.panel != null && this.panelLp != null && this.panel.getParent() != null) {
                this.panelLp.gravity = (zDrawerSideLeft ? 8388611 : 8388613) | 16;
                this.wm.updateViewLayout(this.panel, this.panelLp);
            }
        } catch (Throwable th) {
            Trace.swallow("drawer.side.panel", th);
        }
        try {
            if (this.tab != null && this.tabLp != null && this.tab.getParent() != null) {
                WindowManager.LayoutParams layoutParams = this.tabLp;
                if (!zDrawerSideLeft) {
                    i = 8388613;
                }
                layoutParams.gravity = i | 16;
                this.tab.setBackground(tabBg());
                this.tab.setText(BuildConfig.FLAVOR);
                this.wm.updateViewLayout(this.tab, this.tabLp);
            }
        } catch (Throwable th2) {
            Trace.swallow("drawer.side.tab", th2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int usableHeight() {
        try {
            WindowMetrics currentWindowMetrics = this.wm.getCurrentWindowMetrics();
            Insets insetsIgnoringVisibility = currentWindowMetrics.getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            return (currentWindowMetrics.getBounds().height() - insetsIgnoringVisibility.top) - insetsIgnoringVisibility.bottom;
        } catch (Throwable th) {
            Trace.swallow("usableHeight", th);
            return getResources().getDisplayMetrics().heightPixels - dp(48);
        }
    }

    private void buildPanel() {
        int i;
        this.panel = new LinearLayout(this);
        this.content = new LinearLayout(this);
        this.content.setOrientation(1);
        ScrollView scrollView = new ScrollView(this) { // from class: com.tb.factoryreset.FpsOverlayService.3
            @Override // android.widget.ScrollView, android.widget.FrameLayout, android.view.View
            protected void onMeasure(int i2, int i3) {
                super.onMeasure(i2, View.MeasureSpec.makeMeasureSpec(Math.max(FpsOverlayService.this.dp(160), FpsOverlayService.this.usableHeight() - FpsOverlayService.this.dp(48)), Integer.MIN_VALUE));
            }
        };
        this.content.setPadding(this.content.getPaddingLeft(), this.content.getPaddingTop(), this.content.getPaddingRight(), this.content.getPaddingBottom() + dp(40));
        this.panelScroll = scrollView;
        scrollView.setVerticalScrollBarEnabled(true);
        scrollView.setOverScrollMode(0);
        scrollView.addView(this.content, new FrameLayout.LayoutParams(-1, -2));
        this.panel.addView(scrollView, new LinearLayout.LayoutParams(-1, -2));
        this.panel.setOrientation(1);
        this.panel.setBackground(glass(22, -267774684, -267113914, 1712513224));
        this.panel.setPadding(dp(14), dp(14), dp(14), dp(14));
        this.panel.setElevation(dp(12));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(glass(14, 859356664, 288931320, 1144569336));
        linearLayout.setPadding(dp(12), dp(8), dp(12), dp(8));
        TextView textView = new TextView(this);
        textView.setText("FRAMES PER SECOND");
        textView.setTextColor(-7363649);
        textView.setTextSize(10.0f);
        textView.setLetterSpacing(0.12f);
        this.fpsVal = new TextView(this);
        this.fpsVal.setText("--");
        this.fpsVal.setTextSize(38.0f);
        this.fpsVal.setTypeface(Typeface.DEFAULT_BOLD);
        this.fpsVal.setTextColor(this.lastFpsColor);
        this.fpsNote = new TextView(this);
        this.fpsNote.setText("waiting for a reading");
        this.fpsNote.setTextColor(-4339496);
        this.fpsNote.setTextSize(11.0f);
        linearLayout.addView(textView);
        linearLayout.addView(this.fpsVal);
        this.content.addView(linearLayout, new LinearLayout.LayoutParams(-1, -2));
        this.modeBtn = new Button(this);
        this.modeBtn.setAllCaps(false);
        this.modeBtn.setTextSize(12.0f);
        styleButton(this.modeBtn, true);
        this.modeBtn.setText(floatingToo(this) ? "Counter: in the panel and outside" : "Counter: in the panel only");
        this.modeBtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda113
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildPanel$3(view);
            }
        });
        this.content.addView(this.modeBtn, new LinearLayout.LayoutParams(-1, -2));
        TextView textView2 = new TextView(this);
        textView2.setText("DRAWER");
        textView2.setTextColor(-1);
        textView2.setTextSize(12.0f);
        textView2.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.addView(textView2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView textView3 = new TextView(this);
        textView3.setText("✕");
        textView3.setTextColor(-1);
        textView3.setTextSize(20.0f);
        textView3.setGravity(17);
        textView3.setBackground(glass(18, 872415231, 872415231, 0));
        textView3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda116
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildPanel$4(view);
            }
        });
        linearLayout2.addView(textView3, new LinearLayout.LayoutParams(dp(40), dp(40)));
        this.content.addView(linearLayout2, 0);
        this.panelStatus = new TextView(this);
        this.panelStatus.setTextColor(-4342339);
        this.panelStatus.setTextSize(11.0f);
        this.panelStatus.setText("Ready.");
        this.recBtn = new Button(this);
        this.recBtn.setAllCaps(false);
        this.recBtn.setTextSize(12.0f);
        styleButton(this.recBtn, false);
        this.recBtn.setText(HudService.recBtnText());
        HudService.recUiHookA = new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda117
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildPanel$6();
            }
        };
        this.recBtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda118
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildPanel$9(view);
            }
        });
        this.content.addView(this.recBtn, new LinearLayout.LayoutParams(-1, -2));
        this.recNote = statusText(HudService.recLine(this));
        this.recNote.setTextColor(-4339496);
        this.content.addView(this.recNote, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setGravity(16);
        this.recQualityTv = smallText("Quality: " + shortQuality());
        this.recQualityTv.setTextColor(-1);
        this.recQualityTv.setTextSize(12.0f);
        this.recQualityTv.setMaxLines(2);
        linearLayout3.addView(this.recQualityTv, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button = new Button(this);
        button.setText("−");
        button.setAllCaps(false);
        styleButton(button, false);
        Button button2 = new Button(this);
        button2.setText("+");
        button2.setAllCaps(false);
        styleButton(button2, false);
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda119
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildPanel$10(view);
            }
        });
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda120
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildPanel$11(view);
            }
        });
        linearLayout3.addView(button, new LinearLayout.LayoutParams(dp(52), dp(44)));
        linearLayout3.addView(button2, new LinearLayout.LayoutParams(dp(52), dp(44)));
        this.content.addView(linearLayout3, new LinearLayout.LayoutParams(-1, -2));
        final Button button3 = new Button(this);
        button3.setAllCaps(false);
        button3.setTextSize(12.0f);
        styleButton(button3, false);
        button3.setText(drawerSideLeft(this) ? "Drawer side: left (tap to switch)" : "Drawer side: right (tap to switch)");
        button3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda121
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildPanel$12(button3, view);
            }
        });
        this.content.addView(button3, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(1);
        TextView textView4 = new TextView(this);
        textView4.setText("Edge handle colour and size");
        textView4.setTextColor(-4339496);
        textView4.setTextSize(11.0f);
        linearLayout4.addView(textView4);
        LinearLayout linearLayout5 = new LinearLayout(this);
        linearLayout5.setOrientation(0);
        linearLayout5.setPadding(0, dp(6), 0, dp(6));
        for (int i2 = 0; i2 < HANDLE_COLORS.length; i2++) {
            View view = new View(this);
            GradientDrawable gradientDrawable = new GradientDrawable();
            gradientDrawable.setShape(1);
            gradientDrawable.setColor((HANDLE_COLORS[i2] & 16777215) | (-872415232));
            view.setBackground(gradientDrawable);
            final int i2F = i2;
            view.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda122
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    FpsOverlayService.this.lambda$buildPanel$13(i2F, view2);
                }
            });
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(26), dp(26));
            layoutParams.rightMargin = dp(8);
            linearLayout5.addView(view, layoutParams);
        }
        linearLayout4.addView(linearLayout5, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout linearLayout6 = new LinearLayout(this);
        linearLayout6.setOrientation(0);
        linearLayout6.setGravity(16);
        this.handleSizeTv = new TextView(this);
        this.handleSizeTv.setTextColor(-1);
        this.handleSizeTv.setTextSize(12.0f);
        this.handleSizeTv.setText("Handle size: " + handleSizeDp(this) + " dp");
        linearLayout6.addView(this.handleSizeTv, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button4 = new Button(this);
        button4.setText("−");
        button4.setAllCaps(false);
        styleButton(button4, false);
        Button button5 = new Button(this);
        button5.setText("+");
        button5.setAllCaps(false);
        styleButton(button5, false);
        button4.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda123
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                FpsOverlayService.this.lambda$buildPanel$14(view2);
            }
        });
        button5.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda124
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                FpsOverlayService.this.lambda$buildPanel$15(view2);
            }
        });
        linearLayout6.addView(button4, new LinearLayout.LayoutParams(dp(52), dp(44)));
        linearLayout6.addView(button5, new LinearLayout.LayoutParams(dp(52), dp(44)));
        linearLayout4.addView(linearLayout6, new LinearLayout.LayoutParams(-1, -2));
        this.content.addView(linearLayout4, new LinearLayout.LayoutParams(-1, -2));
        final Button button6 = new Button(this);
        button6.setAllCaps(false);
        button6.setTextSize(12.0f);
        button6.setText("SELF-REPAIR - check and fix this app");
        styleButton(button6, false);
        button6.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda114
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                FpsOverlayService.this.lambda$buildPanel$18(button6, view2);
            }
        });
        this.content.addView(button6, new LinearLayout.LayoutParams(-1, -2));
        this.content.addView(this.panelStatus, new LinearLayout.LayoutParams(-1, -2));
        int childCount = this.content.getChildCount();
        buildAimHoldSection();
        int childCount2 = this.content.getChildCount();
        buildOneHandSection();
        int childCount3 = this.content.getChildCount();
        int childCount4 = this.content.getChildCount();
        addPanelButton("Clear app caches", "cache");
        addPanelButton("Free RAM", "ram");
        addPanelButton("Close background apps", "close");
        addPanelButton("Frame counter test", "proof");
        addPanelButton("Processor load", "cpu");
        addPanelButton("Optimize (before / after)", "opt");
        addPanelButton("Put the screen back", "display");
        int childCount5 = this.content.getChildCount();
        buildSwapSection();
        int childCount6 = this.content.getChildCount();
        buildControlsSection();
        int childCount7 = this.content.getChildCount();
        buildRecoilSection();
        int childCount8 = this.content.getChildCount();
        buildSnapSection();
        int childCount9 = this.content.getChildCount();
        buildMacroSection();
        int childCount10 = this.content.getChildCount();
        buildSensSection();
        int childCount11 = this.content.getChildCount();
        buildMouseSection();
        int childCount12 = this.content.getChildCount();
        buildAppsSection();
        int childCount13 = this.content.getChildCount();
        addPanelButton("Stop the drawer", "stop");
        List<View> listTakeFrom = takeFrom(childCount);
        int i3 = childCount2 - childCount;
        List<View> listSubList = listTakeFrom.subList(0, i3);
        List<View> listSubList2 = listTakeFrom.subList(i3, childCount3 - childCount);
        int i4 = childCount5 - childCount;
        List<View> listSubList3 = listTakeFrom.subList(childCount4 - childCount, i4);
        int i5 = childCount6 - childCount;
        List<View> listSubList4 = listTakeFrom.subList(i4, i5);
        int i6 = childCount7 - childCount;
        List<View> listSubList5 = listTakeFrom.subList(i5, i6);
        int i7 = childCount8 - childCount;
        List<View> listSubList6 = listTakeFrom.subList(i6, i7);
        int i8 = childCount9 - childCount;
        List<View> listSubList7 = listTakeFrom.subList(i7, i8);
        int i9 = childCount10 - childCount;
        List<View> listSubList8 = listTakeFrom.subList(i8, i9);
        int i10 = childCount11 - childCount;
        List<View> listSubList9 = listTakeFrom.subList(i9, i10);
        int i11 = childCount12 - childCount;
        List<View> listSubList10 = listTakeFrom.subList(i10, i11);
        List<View> listSubList11 = listTakeFrom.subList(i11, childCount13 - childCount);
        View view2 = listTakeFrom.get(listTakeFrom.size() - 1);
        this.content.removeAllViews();
        this.content.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
        this.content.addView(linearLayout, new LinearLayout.LayoutParams(-1, -2));
        this.content.addView(this.panelStatus, new LinearLayout.LayoutParams(-1, -2));
        this.gridBox = new LinearLayout(this);
        this.gridBox.setOrientation(1);
        this.pageHost = new LinearLayout(this);
        this.pageHost.setOrientation(1);
        this.pageHost.setVisibility(8);
        this.content.addView(this.gridBox, new LinearLayout.LayoutParams(-1, -2));
        this.content.addView(this.pageHost, new LinearLayout.LayoutParams(-1, -2));
        ArrayList arrayList = new ArrayList();
        arrayList.add(this.modeBtn);
        arrayList.add(this.recNote);
        arrayList.add(this.recBtn);
        arrayList.add(linearLayout3);
        ArrayList arrayList2 = new ArrayList();
        arrayList2.add(button3);
        arrayList2.add(linearLayout4);
        arrayList2.add(button6);
        ArrayList arrayList3 = new ArrayList();
        arrayList3.add(view2);
        ArrayList arrayList4 = new ArrayList();
        ArrayList arrayList5 = new ArrayList();
        ArrayList arrayList6 = new ArrayList();
        ArrayList arrayList7 = new ArrayList();
        addTileDef(arrayList4, arrayList5, arrayList6, arrayList7, "AIM", 0, -15540024, listSubList);
        addTileDef(arrayList4, arrayList5, arrayList6, arrayList7, "RECORD", 1, -1292135, arrayList);
        addTileDef(arrayList4, arrayList5, arrayList6, arrayList7, "HANDLE", 11, -12743683, arrayList2);
        addTileDef(arrayList4, arrayList5, arrayList6, arrayList7, "ONE HAND", 9, -7643914, listSubList2);
        addTileDef(arrayList4, arrayList5, arrayList6, arrayList7, "CONTROLS", 5, -14498466, listSubList5);
        addTileDef(arrayList4, arrayList5, arrayList6, arrayList7, "RECOIL", 3, -680437, listSubList6);
        addTileDef(arrayList4, arrayList5, arrayList6, arrayList7, "SNAP", 8, -16337196, listSubList7);
        addTileDef(arrayList4, arrayList5, arrayList6, arrayList7, "MACRO", 7, -429290, listSubList8);
        addTileDef(arrayList4, arrayList5, arrayList6, arrayList7, "MOUSE", 4, -15540024, listSubList10);
        addTileDef(arrayList4, arrayList5, arrayList6, arrayList7, "APPS", 5, -12743683, listSubList11);
        addTileDef(arrayList4, arrayList5, arrayList6, arrayList7, "TOOLS", 11, -7643914, listSubList3);
        addTileDef(arrayList4, arrayList5, arrayList6, arrayList7, "SWAP", 7, -14498466, listSubList4);
        addTileDef(arrayList4, arrayList5, arrayList6, arrayList7, "SENS", 3, -1292135, listSubList9);
        addTileDef(arrayList4, arrayList5, arrayList6, arrayList7, "STOP", 10, -1096636, arrayList3);
        int i12 = 0;
        while (i12 < arrayList4.size()) {
            LinearLayout linearLayout7 = new LinearLayout(this);
            linearLayout7.setOrientation(0);
            linearLayout7.setPadding(0, 0, 0, dp(10));
            int i13 = i12;
            while (true) {
                i = i12 + 2;
                if (i13 >= Math.min(i, arrayList4.size())) {
                    break;
                }
                final String str = (String) arrayList4.get(i13);
                final List list = (List) arrayList7.get(i13);
                View viewTile = tile(str, ((Integer) arrayList5.get(i13)).intValue(), ((Integer) arrayList6.get(i13)).intValue(), new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda115
                    @Override // java.lang.Runnable
                    public final void run() {
                        FpsOverlayService.this.lambda$buildPanel$19(str, list);
                    }
                });
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
                if (i13 > i12) {
                    layoutParams2.leftMargin = dp(10);
                }
                linearLayout7.addView(viewTile, layoutParams2);
                i13++;
            }
            if (arrayList4.size() - i12 == 1) {
                View view3 = new View(this);
                LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, dp(1), 1.0f);
                layoutParams3.leftMargin = dp(10);
                linearLayout7.addView(view3, layoutParams3);
            }
            this.gridBox.addView(linearLayout7, new LinearLayout.LayoutParams(-1, -2));
            i12 = i;
        }
        this.panel.setOnTouchListener(new View.OnTouchListener() { // from class: com.tb.factoryreset.FpsOverlayService.4
            float dx0;
            float dy0;
            boolean swiping;

            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view4, MotionEvent motionEvent) {
                boolean z = false;
                switch (motionEvent.getActionMasked()) {
                    case 0:
                        this.dx0 = motionEvent.getRawX();
                        this.dy0 = motionEvent.getRawY();
                        this.swiping = false;
                        return false;
                    case 1:
                    case 3:
                    default:
                        return false;
                    case 2:
                        float rawX = motionEvent.getRawX() - this.dx0;
                        if (!(!FpsOverlayService.drawerSideLeft(FpsOverlayService.this) ? rawX <= ((float) FpsOverlayService.this.dp(40)) : (-rawX) <= ((float) FpsOverlayService.this.dp(40))) || Math.abs(motionEvent.getRawY() - this.dy0) >= FpsOverlayService.this.dp(60)) {
                            return false;
                        }
                        this.swiping = true;
                        FpsOverlayService.this.slideOut();
                        return true;
                    case 4:
                        if (FpsOverlayService.this.pullHolding) {
                            return true;
                        }
                        int i14 = FpsOverlayService.this.getResources().getDisplayMetrics().widthPixels;
                        if (!FpsOverlayService.drawerSideLeft(FpsOverlayService.this) ? motionEvent.getRawX() > i14 - FpsOverlayService.this.dp(44) : motionEvent.getRawX() < FpsOverlayService.this.dp(44)) {
                            z = true;
                        }
                        if (!z && System.currentTimeMillis() - FpsOverlayService.this.panelOpenedAt > 400) {
                            FpsOverlayService.this.hidePanel();
                        }
                        return true;
                }
            }
        });
        this.panelLp = new WindowManager.LayoutParams(dp(230), -2, 2038, 262184, -3);
        this.panelLp.gravity = (drawerSideLeft(this) ? 8388611 : 8388613) | 16;
        this.panelLp.x = dp(40);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$3(View view) {
        toggleCounterMode();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$4(View view) {
        hidePanel();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$5() {
        try {
            updateRecUi();
        } catch (Throwable th) {
            Trace.swallow("rec.ui", th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$6() {
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda92
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildPanel$5();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$9(View view) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda80
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildPanel$8();
            }
        }, "drawer-record").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$8() {
        String str;
        String strStopRecording;
        try {
            strStopRecording = HudService.RECORDING ? HudService.stopRecording(this) : HudService.startRecording(this);
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = ": " + th.getMessage();
            }
            strStopRecording = "The recorder failed: " + simpleName + str;
            try {
                HudService.recAbort(strStopRecording);
            } catch (Throwable th2) {
                Trace.swallow("rec.abort", th2);
            }
        }
        final String strStopRecordingF = strStopRecording;
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda108
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildPanel$7(strStopRecordingF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$7(String str) {
        updateRecUi();
        setPanelStatus(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$10(View view) {
        stepRecQuality(-1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$11(View view) {
        stepRecQuality(1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$12(Button button, View view) {
        boolean zDrawerSideLeft = drawerSideLeft(this);
        GameBoost.p(this).edit().putBoolean("drawer_left", !zDrawerSideLeft).commit();
        button.setText(!zDrawerSideLeft ? "Drawer side: left (tap to switch)" : "Drawer side: right (tap to switch)");
        applyDrawerSide();
        setPanelStatus(!zDrawerSideLeft ? "The drawer is on the left edge now." : "The drawer is on the right edge now.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$13(int i, View view) {
        GameBoost.p(this).edit().putInt("handle_color", i).commit();
        applyHandleLook();
        setPanelStatus("Edge handle colour changed.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$14(View view) {
        stepHandleSize(-1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$15(View view) {
        stepHandleSize(1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$18(final Button button, View view) {
        button.setEnabled(false);
        setPanelStatus("Checking the app for faults ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda131
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildPanel$17(button);
            }
        }, "self-repair").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$17(final Button button) {
        String strRun;
        try {
            strRun = Repair.run(this);
        } catch (Throwable th) {
            strRun = "The repair run itself failed: " + th.getClass().getSimpleName();
        }
        final String strRunF = strRun;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda49
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildPanel$16(button, strRunF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$16(Button button, String str) {
        button.setEnabled(true);
        setPanelStatus(str);
    }

    private String cleaningLabel(String str) {
        if ("cache".equals(str)) {
            return "Clearing app caches";
        }
        if ("ram".equals(str)) {
            return "Freeing RAM";
        }
        if ("close".equals(str)) {
            return "Closing background apps";
        }
        return "opt".equals(str) ? "Optimizing" : "Cleaning";
    }

    private String shortLine(String str) {
        String strTrim;
        String strTrim2;
        int iIndexOf;
        if (str == null || str.trim().isEmpty()) {
            return "Done.";
        }
        String[] strArrSplit = str.split("\n");
        int length = strArrSplit.length;
        int i = 0;
        while (true) {
            if (i >= length) {
                strTrim = BuildConfig.FLAVOR;
                break;
            }
            String str2 = strArrSplit[i];
            if (!str2.trim().isEmpty()) {
                strTrim = str2.trim();
                break;
            }
            i++;
        }
        int iIndexOf2 = str.indexOf("then ");
        if (iIndexOf2 > 0 && (iIndexOf = (strTrim2 = str.substring(iIndexOf2 + 5).trim()).indexOf(32)) > 0) {
            strTrim = strTrim + " " + strTrim2.substring(0, iIndexOf + 3).trim();
        }
        return strTrim.length() > 96 ? strTrim.substring(0, 94) + ".." : strTrim;
    }

    private void buildSwapSection() {
        this.swapToggle = new Button(this);
        this.swapToggle.setAllCaps(false);
        this.swapToggle.setTextSize(13.0f);
        styleButton(this.swapToggle, true);
        this.swapToggle.setText("Swap the settings");
        this.content.addView(this.swapToggle, new LinearLayout.LayoutParams(-1, -2));
        this.swapBox = new LinearLayout(this);
        this.swapBox.setOrientation(1);
        this.swapBox.setVisibility(8);
        this.swapNow = smallText(BuildConfig.FLAVOR);
        this.swapNow.setTextColor(-1);
        this.swapBox.addView(this.swapNow, new LinearLayout.LayoutParams(-1, -2));
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(12.0f);
        styleButton(button, true);
        button.setText("Switch to the next game");
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda64
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildSwapSection$20(view);
            }
        });
        this.swapBox.addView(button, new LinearLayout.LayoutParams(-1, -2));
        ScrollView scrollView = new ScrollView(this);
        this.swapList = new LinearLayout(this);
        this.swapList.setOrientation(1);
        scrollView.addView(this.swapList);
        this.swapBox.addView(scrollView, new LinearLayout.LayoutParams(-1, dp(150)));
        this.content.addView(this.swapBox, new LinearLayout.LayoutParams(-1, -2));
        this.swapToggle.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda65
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildSwapSection$21(view);
            }
        });
        refreshSwap();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSwapSection$20(View view) {
        String next = Profiles.next(this);
        if (next == null || next.isEmpty()) {
            setPanelStatus("No game has settings saved yet, so there is nothing to switch to.");
            return;
        }
        String strApply = Profiles.apply(this, next);
        this.lastSwitched = next;
        for (String str : strApply.split("\n")) {
            Activator.log("Switched by hand: " + str);
        }
        setPanelStatus("Switched to " + Profiles.label(this, next) + ". " + Profiles.summary(this, next) + ".");
        refreshSwap();
        refreshControls();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSwapSection$21(View view) {
        boolean z = this.swapBox.getVisibility() != 0;
        this.swapBox.setVisibility(z ? 0 : 8);
        if (z) {
            refreshSwap();
        }
    }

    private void refreshSwap() {
        if (this.swapList == null) {
            return;
        }
        this.swapList.removeAllViews();
        String strGame = GameBoost.game(this);
        if (this.swapNow != null) {
            this.swapNow.setText((strGame == null || strGame.isEmpty()) ? "Now on: nothing chosen yet." : "Now on: " + Profiles.label(this, strGame) + " - " + Profiles.summary(this, strGame) + ".");
        }
        List<String> listKnown = Profiles.known(this);
        if (listKnown.isEmpty()) {
            this.swapList.addView(smallText("No game has settings saved yet. Set one up in the controls editor and it appears here."));
            return;
        }
        for (int i = 0; i < listKnown.size(); i++) {
            final String str = listKnown.get(i);
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(0);
            linearLayout.setGravity(16);
            TextView textView = new TextView(this);
            textView.setText(Profiles.label(this, str) + "\n" + Profiles.summary(this, str));
            textView.setTextColor(str.equals(strGame) ? -340971 : -1);
            textView.setTextSize(11.0f);
            linearLayout.addView(textView, new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button button = new Button(this);
            button.setAllCaps(false);
            button.setTextSize(10.0f);
            styleButton(button, false);
            button.setText(str.equals(strGame) ? "On now" : "Use");
            button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda97
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshSwap$22(str, view);
                }
            });
            linearLayout.addView(button, new LinearLayout.LayoutParams(dp(64), dp(34)));
            this.swapList.addView(linearLayout);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshSwap$22(String str, View view) {
        if (str.equals(GameBoost.game(this))) {
            setPanelStatus("These are the settings already on.");
            return;
        }
        String strApply = Profiles.apply(this, str);
        this.lastSwitched = str;
        for (String str2 : strApply.split("\n")) {
            Activator.log("Switched by hand: " + str2);
        }
        setPanelStatus("Switched to " + Profiles.label(this, str) + ". " + Profiles.summary(this, str) + ".");
        refreshSwap();
        refreshControls();
    }

    private void buildControlsSection() {
        this.ctrlToggle = new Button(this);
        this.ctrlToggle.setAllCaps(false);
        this.ctrlToggle.setTextSize(13.0f);
        styleButton(this.ctrlToggle, false);
        this.ctrlToggle.setText("Controls for this game");
        this.content.addView(this.ctrlToggle, new LinearLayout.LayoutParams(-1, -2));
        this.ctrlBox = new LinearLayout(this);
        this.ctrlBox.setOrientation(1);
        this.ctrlBox.setVisibility(8);
        this.ctrlSum = smallText(BuildConfig.FLAVOR);
        this.ctrlSum.setTextColor(-1);
        this.ctrlBox.addView(this.ctrlSum, new LinearLayout.LayoutParams(-1, -2));
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(12.0f);
        styleButton(button, true);
        button.setText("Edit the controls on the game screen");
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda70
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildControlsSection$23(view);
            }
        });
        this.ctrlBox.addView(button, new LinearLayout.LayoutParams(-1, -2));
        Button button2 = new Button(this);
        button2.setAllCaps(true);
        button2.setTextSize(14.0f);
        styleButton(button2, true);
        button2.setText("PUT RECOIL");
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda71
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildControlsSection$24(view);
            }
        });
        this.ctrlBox.addView(button2, new LinearLayout.LayoutParams(-1, dp(52)));
        Button button3 = new Button(this);
        button3.setAllCaps(false);
        button3.setTextSize(12.0f);
        styleButton(button3, false);
        button3.setText("Set this game up by rules");
        button3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda72
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildControlsSection$25(view);
            }
        });
        this.ctrlBox.addView(button3, new LinearLayout.LayoutParams(-1, -2));
        this.advOut = smallText(BuildConfig.FLAVOR);
        this.ctrlBox.addView(this.advOut, new LinearLayout.LayoutParams(-1, -2));
        ScrollView scrollView = new ScrollView(this);
        this.ctrlList = new LinearLayout(this);
        this.ctrlList.setOrientation(1);
        scrollView.addView(this.ctrlList);
        this.ctrlBox.addView(scrollView, new LinearLayout.LayoutParams(-1, dp(150)));
        Button button4 = new Button(this);
        button4.setAllCaps(false);
        button4.setTextSize(11.0f);
        styleButton(button4, false);
        button4.setText("Delete every control for this game");
        button4.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda73
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildControlsSection$26(view);
            }
        });
        this.ctrlBox.addView(button4, new LinearLayout.LayoutParams(-1, -2));
        this.content.addView(this.ctrlBox, new LinearLayout.LayoutParams(-1, -2));
        this.ctrlToggle.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda74
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildControlsSection$27(view);
            }
        });
        refreshControls();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildControlsSection$23(View view) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            setPanelStatus("Choose the game in GAMING first.");
        } else {
            if (!MappingBridge.running()) {
                setPanelStatus("The bridge is not running. Start it in GAMING first.");
                return;
            }
            hidePanelNow();
            MappingBridge.mode(true);
            startControlsEditor(-1, -1);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildControlsSection$24(View view) {
        placeRecoilNow();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildControlsSection$25(View view) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            setPanelStatus("Choose the game in GAMING first.");
            return;
        }
        Advisor.Plan plan = Advisor.plan(this, strGame);
        String strReport = Advisor.report(this, plan);
        if (plan.hasWork()) {
            String strApply = Advisor.apply(this, plan);
            strReport = strReport + "\n\nDone:\n" + strApply;
            for (String str : strApply.split("\n")) {
                Activator.log("Rules set up " + strGame + ": " + str);
            }
        }
        if (this.advOut != null) {
            this.advOut.setText(strReport);
        }
        setPanelStatus(plan.hasWork() ? "Filled what was missing for " + Profiles.label(this, strGame) + "." : "Nothing is missing for this game.");
        refreshControls();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildControlsSection$26(View view) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            setPanelStatus("Choose the game in GAMING first.");
            return;
        }
        Controls.save(this, strGame, new ArrayList());
        if (MappingBridge.running()) {
            MappingBridge.send("CTRL ");
        }
        setPanelStatus("Every control for " + strGame + " is deleted.");
        refreshControls();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildControlsSection$27(View view) {
        boolean z = this.ctrlBox.getVisibility() != 0;
        this.ctrlBox.setVisibility(z ? 0 : 8);
        if (z) {
            refreshControls();
        }
    }

    private void refreshControls() {
        if (this.ctrlList == null) {
            return;
        }
        this.ctrlList.removeAllViews();
        final String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            if (this.ctrlSum != null) {
                this.ctrlSum.setText("No game chosen in GAMING.");
            }
            this.ctrlList.addView(smallText("Choose a game in GAMING first."));
            return;
        }
        List<Controls.C> listLoad = Controls.load(this, strGame);
        if (this.ctrlSum != null) {
            this.ctrlSum.setText(listLoad.size() + (listLoad.size() == 1 ? " control" : " controls") + " for " + strGame + ". Look area: " + GameBoost.mapLook(this, strGame).replace(",", ", ") + ".");
        }
        if (listLoad.isEmpty()) {
            this.ctrlList.addView(smallText("Nothing saved yet. Open the editor, pick a type, place it and bind a key."));
            return;
        }
        for (int i = 0; i < listLoad.size(); i++) {
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(0);
            linearLayout.setGravity(16);
            TextView textView = new TextView(this);
            textView.setText(Controls.line(listLoad.get(i)));
            textView.setTextColor(-1);
            textView.setTextSize(11.0f);
            final int iF = i;
            textView.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda42
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshControls$28(iF, view);
                }
            });
            linearLayout.addView(textView, new LinearLayout.LayoutParams(0, -2, 1.0f));
            TextView textView2 = new TextView(this);
            textView2.setText("\u2715");
            textView2.setTextColor(-30070);
            textView2.setTextSize(18.0f);
            textView2.setGravity(17);
            final int iF2 = i;
            textView2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda43
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshControls$29(strGame, iF2, view);
                }
            });
            linearLayout.addView(textView2, new LinearLayout.LayoutParams(dp(36), dp(36)));
            this.ctrlList.addView(linearLayout);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshControls$28(int i, View view) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            setPanelStatus("Choose the game in GAMING first.");
        } else {
            if (!MappingBridge.running()) {
                setPanelStatus("The bridge is not running. Start it in GAMING first.");
                return;
            }
            hidePanelNow();
            MappingBridge.mode(true);
            startControlsEditor(i, -1);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshControls$29(String str, int i, View view) {
        List<Controls.C> listLoad = Controls.load(this, str);
        String str2 = i < listLoad.size() ? Controls.SHORT[listLoad.get(i).type] : "control";
        if (i < listLoad.size()) {
            listLoad.remove(i);
        }
        Controls.save(this, str, listLoad);
        if (MappingBridge.running()) {
            MappingBridge.send("CTRL " + Controls.serialize(listLoad));
        }
        setPanelStatus("Deleted the " + str2 + ". " + listLoad.size() + " left for this game.");
        refreshControls();
    }

    private String snapPkg() {
        String strGame = GameBoost.game(this);
        String str = this.frontPkg;
        if (str != null && !str.isEmpty() && !ignorableFront(str)) {
            strGame = str;
        }
        return strGame == null ? BuildConfig.FLAVOR : strGame;
    }

    private void buildSnapSection() {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(13.0f);
        styleButton(button, false);
        button.setText("Snap points (fixed moves)");
        this.content.addView(button, new LinearLayout.LayoutParams(-1, -2));
        this.snapBox = new LinearLayout(this);
        this.snapBox.setOrientation(1);
        this.snapBox.setVisibility(8);
        Button button2 = new Button(this);
        button2.setAllCaps(true);
        button2.setTextSize(13.0f);
        styleButton(button2, true);
        button2.setText("ADD A SNAP POINT");
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda18
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildSnapSection$30(view);
            }
        });
        this.snapBox.addView(button2, new LinearLayout.LayoutParams(-1, dp(48)));
        Button button3 = new Button(this);
        button3.setAllCaps(false);
        button3.setTextSize(12.0f);
        styleButton(button3, false);
        button3.setText("SNAP BACK (undo the last snap)");
        button3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda19
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildSnapSection$33(view);
            }
        });
        this.snapBox.addView(button3, new LinearLayout.LayoutParams(-1, -2));
        this.snapList = new LinearLayout(this);
        this.snapList.setOrientation(1);
        this.snapBox.addView(this.snapList, new LinearLayout.LayoutParams(-1, -2));
        this.snapNote = new TextView(this);
        this.snapNote.setTextColor(-15253);
        this.snapNote.setTextSize(12.0f);
        this.snapBox.addView(this.snapNote, new LinearLayout.LayoutParams(-1, -2));
        this.snapBox.addView(smallText("Rename a point in GAMING > Snap points. Drag its handle on the screen to move it; tap the handle to snap."), new LinearLayout.LayoutParams(-1, -2));
        this.content.addView(this.snapBox, new LinearLayout.LayoutParams(-1, -2));
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda20
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildSnapSection$34(view);
            }
        });
        refreshSnaps();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSnapSection$30(View view) {
        addSnapNow();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSnapSection$33(View view) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda133
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildSnapSection$32();
            }
        }, "snap-back").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSnapSection$32() {
        final String strBack = Snaps.back(this, snapPkg(), getResources().getDisplayMetrics().widthPixels / 2, getResources().getDisplayMetrics().heightPixels / 2);
        Activator.log("Snap back: " + strBack);
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda106
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildSnapSection$31(strBack);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSnapSection$34(View view) {
        boolean z = this.snapBox.getVisibility() != 0;
        this.snapBox.setVisibility(z ? 0 : 8);
        if (z) {
            refreshSnaps();
        }
    }

    private void buildOneHandSection() {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(13.0f);
        styleButton(button, false);
        button.setText("One-handed layout");
        this.content.addView(button, new LinearLayout.LayoutParams(-1, -2));
        final LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setVisibility(8);
        final Button button2 = new Button(this);
        button2.setAllCaps(false);
        button2.setTextSize(12.0f);
        styleButton(button2, false);
        button2.setText("One-handed mode: " + (GameBoost.oneHand(this) ? "on" : "off"));
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda81
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildOneHandSection$35(button2, view);
            }
        });
        linearLayout.addView(button2, new LinearLayout.LayoutParams(-1, -2));
        Button button3 = new Button(this);
        button3.setAllCaps(true);
        button3.setTextSize(12.0f);
        styleButton(button3, true);
        button3.setText("BRING EVERY CONTROL TO ONE THUMB");
        button3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda82
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildOneHandSection$36(view);
            }
        });
        linearLayout.addView(button3, new LinearLayout.LayoutParams(-1, dp(48)));
        this.content.addView(linearLayout, new LinearLayout.LayoutParams(-1, -2));
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda83
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                LinearLayout linearLayout2 = linearLayout;
                linearLayout2.setVisibility(linearLayout2.getVisibility() != 0 ? 0 : 8);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildOneHandSection$35(Button button, View view) {
        String str;
        GameBoost.setOneHand(this, !GameBoost.oneHand(this));
        button.setText("One-handed mode: " + (GameBoost.oneHand(this) ? "on" : "off"));
        if (GameBoost.oneHand(this)) {
            str = "One-handed mode on. Bring the controls over when you are ready; nothing moves until you press it.";
        } else {
            str = "One-handed mode off.";
        }
        setPanelStatus(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildOneHandSection$36(View view) {
        String strGamePkg = gamePkg();
        if (strGamePkg.isEmpty()) {
            setPanelStatus("Choose the game in GAMING first.");
            return;
        }
        int iReach = Controls.reach(this, strGamePkg);
        if (MappingBridge.running()) {
            MappingBridge.push(this, strGamePkg);
        }
        refreshControls();
        this.snapSig = BuildConfig.FLAVOR;
        syncSnaps();
        this.recoilTouchSig = BuildConfig.FLAVOR;
        try {
            syncRecoilTouch();
        } catch (Throwable th) {
            Trace.swallow("reach.recoil", th);
        }
        refreshRecoil();
        setPanelStatus(iReach == 0 ? "No controls to move yet." : iReach + " control(s) moved into the bottom-right, where one thumb reaches.");
    }

    private void buildMacroSection() {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(13.0f);
        styleButton(button, false);
        button.setText("Macros (short sequences)");
        this.content.addView(button, new LinearLayout.LayoutParams(-1, -2));
        this.macroBox = new LinearLayout(this);
        this.macroBox.setOrientation(1);
        this.macroBox.setVisibility(8);
        Button button2 = new Button(this);
        button2.setAllCaps(true);
        button2.setTextSize(12.0f);
        styleButton(button2, true);
        button2.setText("ADD A MACRO FROM MY SNAP POINTS");
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda89
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildMacroSection$38(view);
            }
        });
        this.macroBox.addView(button2, new LinearLayout.LayoutParams(-1, dp(48)));
        this.macroList = new LinearLayout(this);
        this.macroList.setOrientation(1);
        this.macroBox.addView(this.macroList, new LinearLayout.LayoutParams(-1, -2));
        this.macroNote = new TextView(this);
        this.macroNote.setTextColor(-15253);
        this.macroNote.setTextSize(12.0f);
        this.macroBox.addView(this.macroNote, new LinearLayout.LayoutParams(-1, -2));
        this.content.addView(this.macroBox, new LinearLayout.LayoutParams(-1, -2));
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda90
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildMacroSection$39(view);
            }
        });
        refreshMacros();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMacroSection$38(View view) {
        String strGamePkg = gamePkg();
        if (strGamePkg.isEmpty()) {
            setPanelStatus("Choose the game in GAMING first.");
            return;
        }
        List<Snaps.S> listLoad = Snaps.load(this, strGamePkg);
        if (listLoad.isEmpty()) {
            setPanelStatus("There are no snap points yet, and a macro is built from them.");
            return;
        }
        List<Macros.M> listLoad2 = Macros.load(this, strGamePkg);
        Macros.M m = new Macros.M();
        m.name = "Macro " + (listLoad2.size() + 1);
        Iterator<Snaps.S> it = listLoad.iterator();
        while (it.hasNext()) {
            m.steps.add(it.next().name);
        }
        listLoad2.add(m);
        Macros.save(this, strGamePkg, listLoad2);
        refreshMacros();
        setPanelStatus("\"" + m.name + "\" added with " + m.steps.size() + " step(s), in the order your snap points are listed.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMacroSection$39(View view) {
        boolean z = this.macroBox.getVisibility() != 0;
        this.macroBox.setVisibility(z ? 0 : 8);
        if (z) {
            refreshMacros();
        }
    }

    private LinearLayout.LayoutParams lp0() {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.bottomMargin = dp(6);
        return layoutParams;
    }

    private void fitRow(LinearLayout linearLayout) {
        for (int i = 0; i < linearLayout.getChildCount(); i++) {
            View childAt = linearLayout.getChildAt(i);
            ViewGroup.LayoutParams layoutParams = childAt.getLayoutParams();
            if ((layoutParams instanceof LinearLayout.LayoutParams) && layoutParams.width > 0) {
                LinearLayout.LayoutParams layoutParams2 = (LinearLayout.LayoutParams) layoutParams;
                layoutParams2.weight = layoutParams2.width;
                layoutParams2.width = 0;
                childAt.setLayoutParams(layoutParams2);
            }
        }
    }

    private void refreshMacros() {
        if (this.macroList == null) {
            return;
        }
        this.macroList.removeAllViews();
        final String strGamePkg = gamePkg();
        if (strGamePkg.isEmpty()) {
            this.macroList.addView(smallText("No game chosen in GAMING, and nothing in front."));
            return;
        }
        List<Macros.M> listLoad = Macros.load(this, strGamePkg);
        if (listLoad.isEmpty()) {
            this.macroList.addView(smallText("No macro yet."));
            return;
        }
        for (final Macros.M m : listLoad) {
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(1);
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(0);
            linearLayout2.setGravity(16);
            TextView textView = new TextView(this);
            textView.setText(Macros.line(m));
            textView.setTextColor(-1);
            textView.setTextSize(11.0f);
            textView.setSingleLine(false);
            if (textView.getText().length() > 0) {
                linearLayout.addView(textView, new LinearLayout.LayoutParams(-1, -2));
            }
            Button button = new Button(this);
            button.setAllCaps(false);
            button.setTextSize(11.0f);
            styleButton(button, false);
            button.setText("RUN");
            button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda125
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshMacros$42(strGamePkg, m, view);
                }
            });
            linearLayout2.addView(button, new LinearLayout.LayoutParams(dp(70), dp(40)));
            TextView textView2 = new TextView(this);
            textView2.setText("✕");
            textView2.setTextColor(-30070);
            textView2.setTextSize(18.0f);
            textView2.setGravity(17);
            textView2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda126
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshMacros$43(strGamePkg, m, view);
                }
            });
            linearLayout2.addView(textView2, new LinearLayout.LayoutParams(dp(36), dp(36)));
            fitRow(linearLayout2);
            linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
            this.macroList.addView(linearLayout, lp0());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshMacros$42(final String str, final Macros.M m, View view) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda35
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$refreshMacros$41(str, m);
            }
        }, "macro-run").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshMacros$41(String str, Macros.M m) {
        final String strRun = Macros.run(this, str, m);
        Activator.log("Macro: " + strRun);
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda76
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$refreshMacros$40(strRun);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshMacros$40(String str) {
        if (this.macroNote != null) {
            this.macroNote.setText(str);
        }
        setPanelStatus(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshMacros$43(String str, Macros.M m, View view) {
        List<Macros.M> listLoad = Macros.load(this, str);
        for (int i = 0; i < listLoad.size(); i++) {
            if (listLoad.get(i).name.equals(m.name)) {
                listLoad.remove(i);
                break;
            }
        }
        Macros.save(this, str, listLoad);
        refreshMacros();
        if (this.macroNote != null) {
            this.macroNote.setText("\"" + m.name + "\" deleted.");
        }
    }

    private void buildSensSection() {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(13.0f);
        styleButton(button, false);
        button.setText("Sensitivity per weapon (you switch it)");
        this.content.addView(button, new LinearLayout.LayoutParams(-1, -2));
        this.sensBox = new LinearLayout(this);
        this.sensBox.setOrientation(1);
        this.sensBox.setVisibility(8);
        Button button2 = new Button(this);
        button2.setAllCaps(true);
        button2.setTextSize(12.0f);
        styleButton(button2, true);
        button2.setText("ADD A SENSITIVITY PROFILE");
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda36
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildSensSection$44(view);
            }
        });
        this.sensBox.addView(button2, new LinearLayout.LayoutParams(-1, dp(48)));
        this.sensList = new LinearLayout(this);
        this.sensList.setOrientation(1);
        this.sensBox.addView(this.sensList, new LinearLayout.LayoutParams(-1, -2));
        this.sensNote = new TextView(this);
        this.sensNote.setTextColor(-15253);
        this.sensNote.setTextSize(12.0f);
        this.sensBox.addView(this.sensNote, new LinearLayout.LayoutParams(-1, -2));
        this.content.addView(this.sensBox, new LinearLayout.LayoutParams(-1, -2));
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda37
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildSensSection$45(view);
            }
        });
        refreshSens();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSensSection$44(View view) {
        String strGamePkg = gamePkg();
        if (strGamePkg.isEmpty()) {
            setPanelStatus("Choose the game in GAMING first.");
            return;
        }
        List<Sens.P> listLoad = Sens.load(this, strGamePkg);
        Sens.P p = new Sens.P();
        p.name = "Weapon " + (listLoad.size() + 1);
        p.value = 1.2f;
        listLoad.add(p);
        Sens.save(this, strGamePkg, listLoad);
        refreshSens();
        sensSay("\"" + p.name + "\" added at 1.20x. Tap the value to change it, KEY to bind it.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSensSection$45(View view) {
        boolean z = this.sensBox.getVisibility() != 0;
        this.sensBox.setVisibility(z ? 0 : 8);
        if (z) {
            refreshSens();
        }
    }

    private void sensSay(String str) {
        if (this.sensNote != null) {
            this.sensNote.setText(str);
        }
        setPanelStatus(str);
    }

    private void refreshSens() {
        if (this.sensList == null) {
            return;
        }
        this.sensList.removeAllViews();
        final String strGamePkg = gamePkg();
        if (strGamePkg.isEmpty()) {
            this.sensList.addView(smallText("No game chosen in GAMING, and nothing in front."));
            return;
        }
        List<Sens.P> listLoad = Sens.load(this, strGamePkg);
        if (listLoad.isEmpty()) {
            this.sensList.addView(smallText("No profile yet."));
            return;
        }
        for (int i = 0; i < listLoad.size(); i++) {
            final Sens.P p = listLoad.get(i);
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(1);
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(0);
            linearLayout2.setGravity(16);
            TextView textView = new TextView(this);
            textView.setText(Sens.line(p));
            textView.setTextColor(-1);
            textView.setTextSize(11.0f);
            textView.setSingleLine(false);
            if (textView.getText().length() > 0) {
                linearLayout.addView(textView, new LinearLayout.LayoutParams(-1, -2));
            }
            Button button = new Button(this);
            button.setAllCaps(false);
            button.setTextSize(11.0f);
            styleButton(button, false);
            button.setText("USE");
            button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda101
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshSens$46(strGamePkg, p, view);
                }
            });
            linearLayout2.addView(button, new LinearLayout.LayoutParams(dp(62), dp(40)));
            Button button2 = new Button(this);
            button2.setAllCaps(false);
            button2.setTextSize(11.0f);
            styleButton(button2, false);
            button2.setText("+");
            final int iFF = i;
            button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda102
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshSens$47(strGamePkg, iFF, view);
                }
            });
            linearLayout2.addView(button2, new LinearLayout.LayoutParams(dp(40), dp(40)));
            Button button3 = new Button(this);
            button3.setAllCaps(false);
            button3.setTextSize(11.0f);
            styleButton(button3, false);
            button3.setText("−");
            final int iF = i;
            button3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda103
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshSens$48(strGamePkg, iF, view);
                }
            });
            linearLayout2.addView(button3, new LinearLayout.LayoutParams(dp(40), dp(40)));
            Button button4 = new Button(this);
            button4.setAllCaps(false);
            button4.setTextSize(10.0f);
            styleButton(button4, false);
            button4.setText(p.key > 0 ? "key " + p.key : "KEY");
            button4.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda104
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshSens$49(iFF, p, view);
                }
            });
            linearLayout2.addView(button4, new LinearLayout.LayoutParams(dp(74), dp(40)));
            TextView textView2 = new TextView(this);
            textView2.setText("✕");
            textView2.setTextColor(-30070);
            textView2.setTextSize(18.0f);
            textView2.setGravity(17);
            textView2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda105
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshSens$50(strGamePkg, iF, view);
                }
            });
            linearLayout2.addView(textView2, new LinearLayout.LayoutParams(dp(34), dp(34)));
            fitRow(linearLayout2);
            linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
            this.sensList.addView(linearLayout, lp0());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshSens$46(String str, Sens.P p, View view) {
        useSens(str, p);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshSens$47(String str, int i, View view) {
        List<Sens.P> listLoad = Sens.load(this, str);
        if (i < listLoad.size()) {
            listLoad.get(i).value = Math.min(3.0f, Math.round((listLoad.get(i).value + 0.1f) * 10.0f) / 10.0f);
            Sens.save(this, str, listLoad);
        }
        refreshSens();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshSens$48(String str, int i, View view) {
        List<Sens.P> listLoad = Sens.load(this, str);
        if (i < listLoad.size()) {
            listLoad.get(i).value = Math.max(0.1f, Math.round((listLoad.get(i).value - 0.1f) * 10.0f) / 10.0f);
            Sens.save(this, str, listLoad);
        }
        refreshSens();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshSens$49(int i, Sens.P p, View view) {
        if (!MappingBridge.running()) {
            sensSay("The bridge is not running, so a key cannot be read. GAMING > REPAIR THE BRIDGE, then press KEY again.");
            return;
        }
        this.bindingSens = i;
        this.bindingSnap = null;
        sensSay("Press the key you want for \"" + p.name + "\" now.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshSens$50(String str, int i, View view) {
        List<Sens.P> listLoad = Sens.load(this, str);
        if (i < listLoad.size()) {
            listLoad.remove(i);
        }
        Sens.save(this, str, listLoad);
        refreshSens();
    }

    private void useSens(String str, Sens.P p) {
        int i;
        String[] strArrSplit = GameBoost.mapLook(this, str).split(",");
        int i2 = 540;
        int i3 = 1200;
        try {
            i2 = Integer.parseInt(strArrSplit[0].trim());
            i3 = Integer.parseInt(strArrSplit[1].trim());
            i = Integer.parseInt(strArrSplit[2].trim());
        } catch (Throwable th) {
            Trace.swallow("sens.look", th);
            i = 300;
        }
        int i4 = i;
        int i5 = i2;
        int i6 = i3;
        GameBoost.setMapLook(this, str, i5, i6, i4, p.value);
        if (MappingBridge.running()) {
            MappingBridge.send("LOOK " + i5 + "," + i6 + "," + i4 + "," + p.value);
        }
        sensSay("\"" + p.name + "\" is live: sensitivity " + String.format(Locale.US, "%.2f", Float.valueOf(p.value)) + "x" + (MappingBridge.running() ? "." : ", but the helper is not connected, so the mouse look does not run yet."));
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: snapSay, reason: merged with bridge method [inline-methods] */
    public void lambda$buildSnapSection$31(String str) {
        if (this.snapNote != null) {
            this.snapNote.setText(str);
        }
        setPanelStatus(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshSnaps() {
        if (this.snapList == null) {
            return;
        }
        this.snapList.removeAllViews();
        final String strSnapPkg = snapPkg();
        if (strSnapPkg.isEmpty()) {
            this.snapList.addView(smallText("No game chosen in GAMING, and nothing in front."));
            return;
        }
        List<Snaps.S> listLoad = Snaps.load(this, strSnapPkg);
        if (listLoad.isEmpty()) {
            this.snapList.addView(smallText("No snap point yet. ADD A SNAP POINT puts one in the middle of the screen; drag it where you want it."));
            return;
        }
        Iterator<Snaps.S> it = listLoad.iterator();
        while (it.hasNext()) {
            final Snaps.S next = it.next();
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(1);
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(0);
            linearLayout2.setGravity(16);
            TextView textView = new TextView(this);
            textView.setText(Snaps.line(next));
            textView.setTextColor(-1);
            textView.setTextSize(11.0f);
            textView.setSingleLine(false);
            if (textView.getText().length() > 0) {
                linearLayout.addView(textView, new LinearLayout.LayoutParams(-1, -2));
            }
            Button button = new Button(this);
            button.setAllCaps(false);
            button.setTextSize(11.0f);
            styleButton(button, false);
            button.setText("SNAP");
            button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda39
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshSnaps$51(strSnapPkg, next, view);
                }
            });
            linearLayout2.addView(button, new LinearLayout.LayoutParams(dp(70), dp(40)));
            Button button2 = new Button(this);
            button2.setAllCaps(false);
            button2.setTextSize(10.0f);
            styleButton(button2, false);
            button2.setText(this.bindingSnap == next ? "press a key" : "KEY");
            button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda40
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshSnaps$52(next, view);
                }
            });
            linearLayout2.addView(button2, new LinearLayout.LayoutParams(dp(88), dp(40)));
            TextView textView2 = new TextView(this);
            textView2.setText("✕");
            textView2.setTextColor(-30070);
            textView2.setTextSize(18.0f);
            textView2.setGravity(17);
            textView2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda41
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshSnaps$53(strSnapPkg, next, view);
                }
            });
            linearLayout2.addView(textView2, new LinearLayout.LayoutParams(dp(36), dp(36)));
            fitRow(linearLayout2);
            linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
            this.snapList.addView(linearLayout, lp0());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshSnaps$51(String str, Snaps.S s, View view) {
        fireSnap(str, s);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshSnaps$52(Snaps.S s, View view) {
        if (!MappingBridge.running()) {
            lambda$buildSnapSection$31("The bridge is not running, so a key cannot be read. GAMING > REPAIR THE BRIDGE, then press KEY again.");
            return;
        }
        this.bindingSnap = s;
        lambda$buildSnapSection$31("Press the key you want for \"" + s.name + "\" now.");
        refreshSnaps();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshSnaps$53(String str, Snaps.S s, View view) {
        List<Snaps.S> listLoad = Snaps.load(this, str);
        for (int i = 0; i < listLoad.size(); i++) {
            if (listLoad.get(i).name.equals(s.name)) {
                listLoad.remove(i);
                break;
            }
        }
        Snaps.save(this, str, listLoad);
        this.snapSig = BuildConfig.FLAVOR;
        refreshSnaps();
        syncSnaps();
        lambda$buildSnapSection$31("\"" + s.name + "\" deleted.");
    }

    private void addSnapNow() {
        String strSnapPkg = snapPkg();
        if (strSnapPkg.isEmpty()) {
            lambda$buildSnapSection$31("Choose the game in GAMING first, or open it.");
            return;
        }
        int i = getResources().getDisplayMetrics().widthPixels;
        int i2 = getResources().getDisplayMetrics().heightPixels;
        List<Snaps.S> listLoad = Snaps.load(this, strSnapPkg);
        Snaps.S s = new Snaps.S();
        s.x = i / 2;
        s.y = i2 / 2;
        Iterator<Snaps.S> it = listLoad.iterator();
        int i3 = 1;
        while (it.hasNext()) {
            if (it.next().name.startsWith("Point ")) {
                i3++;
            }
        }
        s.name = "Point " + i3;
        listLoad.add(s);
        Snaps.save(this, strSnapPkg, listLoad);
        this.snapSig = BuildConfig.FLAVOR;
        refreshSnaps();
        syncSnaps();
        lambda$buildSnapSection$31("\"" + s.name + "\" added in the middle. Drag its handle where you want it, then bind a key.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void fireSnap(final String str, final Snaps.S s) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda136
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$fireSnap$55(str, s);
            }
        }, "snap-fire").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fireSnap$55(String str, final Snaps.S s) {
        String str2;
        String strFire;
        try {
            strFire = Snaps.fire(this, str, s, getResources().getDisplayMetrics().widthPixels / 2, getResources().getDisplayMetrics().heightPixels / 2);
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str2 = BuildConfig.FLAVOR;
            } else {
                str2 = ": " + th.getMessage();
            }
            strFire = "failed: " + simpleName + str2;
        }
        Activator.log("Snap \"" + s.name + "\": " + strFire);
        final String strFireF = strFire;
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda61
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$fireSnap$54(s, strFireF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fireSnap$54(Snaps.S s, String str) {
        lambda$buildSnapSection$31(s.name + ": " + str);
    }

    private void syncSnaps() {
        String strSnapPkg = snapPkg();
        List<Snaps.S> arrayList = strSnapPkg.isEmpty() ? new ArrayList() : Snaps.load(this, strSnapPkg);
        StringBuilder sbAppend = new StringBuilder(strSnapPkg).append('|').append(this.editView == null).append('|');
        for (Snaps.S s : arrayList) {
            sbAppend.append(s.name).append(s.x).append(',').append(s.y).append(';');
        }
        if (sbAppend.toString().equals(this.snapSig)) {
            return;
        }
        this.snapSig = sbAppend.toString();
        for (View view : this.snapViews) {
            try {
                if (view.getParent() != null) {
                    this.wm.removeView(view);
                }
            } catch (Throwable th) {
                Trace.swallow("snap.remove", th);
            }
        }
        this.snapViews.clear();
        if (this.editView != null) {
            return;
        }
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            addSnapHandle(strSnapPkg, (Snaps.S) it.next());
        }
    }

    /* JADX WARN: Type inference incomplete: some casts might be missing */
    private void addSnapHandle(final String str, final Snaps.S s) {
        TextView textView = new TextView(this);
        textView.setText(s.name);
        textView.setTextSize(11.0f);
        textView.setTextColor(-1);
        textView.setGravity(17);
        textView.setPadding(dp(10), dp(6), dp(10), dp(6));
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(1728023101);
        gradientDrawable.setStroke(dp(2), -30147);
        gradientDrawable.setCornerRadius(dp(999));
        textView.setBackground(gradientDrawable);
        final WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(-2, -2, 2038, 296, -3);
        layoutParams.gravity = 8388659;
        layoutParams.x = Math.max(0, s.x - dp(30));
        layoutParams.y = Math.max(0, s.y - dp(16));
        final float[] fArr = new float[2];
        final boolean[] zArr = {false};
        textView.setOnTouchListener(new View.OnTouchListener() { // from class: com.tb.factoryreset.FpsOverlayService.5
            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view, MotionEvent motionEvent) {
                switch (motionEvent.getActionMasked()) {
                    case 0:
                        fArr[0] = motionEvent.getRawX();
                        fArr[1] = motionEvent.getRawY();
                        zArr[0] = false;
                        break;
                    case 1:
                        if (zArr[0]) {
                            int iDp = layoutParams.x + FpsOverlayService.this.dp(30);
                            int iDp2 = layoutParams.y + FpsOverlayService.this.dp(16);
                            List<Snaps.S> listLoad = Snaps.load(FpsOverlayService.this, str);
                            for (Snaps.S s2 : listLoad) {
                                if (s2.name.equals(s.name)) {
                                    s2.x = iDp;
                                    s2.y = iDp2;
                                }
                            }
                            Snaps.save(FpsOverlayService.this, str, listLoad);
                            FpsOverlayService.this.snapSig = BuildConfig.FLAVOR;
                            FpsOverlayService.this.refreshSnaps();
                            FpsOverlayService.this.lambda$buildSnapSection$31("\"" + s.name + "\" moved to " + iDp + "," + iDp2 + ".");
                        } else {
                            FpsOverlayService.this.fireSnap(str, s);
                        }
                        break;
                    case 2:
                        float rawX = motionEvent.getRawX() - fArr[0];
                        float rawY = motionEvent.getRawY() - fArr[1];
                        if (Math.abs(rawX) > FpsOverlayService.this.dp(8) || Math.abs(rawY) > FpsOverlayService.this.dp(8)) {
                            zArr[0] = true;
                        }
                        if (zArr[0]) {
                            layoutParams.x = Math.max(0, (int) ((s.x - FpsOverlayService.this.dp(30)) + rawX));
                            layoutParams.y = Math.max(0, (int) ((s.y - FpsOverlayService.this.dp(16)) + rawY));
                            try {
                                FpsOverlayService.this.wm.updateViewLayout(view, layoutParams);
                            } catch (Throwable th) {
                                Trace.swallow("snap.drag", th);
                            }
                        }
                        break;
                }
                return true;
            }
        });
        try {
            this.wm.addView(textView, layoutParams);
            this.snapViews.add(textView);
        } catch (Throwable th) {
            Trace.swallow("snap.add", th);
        }
    }

    private void installKeySink() {
        MappingBridge.keySink = new MappingBridge.KeySink() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda129
            @Override // com.tb.factoryreset.MappingBridge.KeySink
            public final void onKey(int i, boolean z) {
                FpsOverlayService.this.lambda$installKeySink$56(i, z);
            }
        };
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$installKeySink$56(int i, boolean z) {
        if (this.editView != null) {
            if (z) {
                onEditKey(i);
                return;
            }
            return;
        }
        if (z) {
            if (this.bindingSnap != null) {
                Snaps.S s = this.bindingSnap;
                this.bindingSnap = null;
                String strSnapPkg = snapPkg();
                List<Snaps.S> listLoad = Snaps.load(this, strSnapPkg);
                for (Snaps.S s2 : listLoad) {
                    if (s2.name.equals(s.name)) {
                        s2.key = i;
                    }
                }
                Snaps.save(this, strSnapPkg, listLoad);
                this.snapSig = BuildConfig.FLAVOR;
                refreshSnaps();
                lambda$buildSnapSection$31("\"" + s.name + "\" now answers to key " + i + ".");
                return;
            }
            String strSnapPkg2 = snapPkg();
            for (Snaps.S s3 : Snaps.load(this, strSnapPkg2)) {
                if (s3.key >= 0 && s3.key == i) {
                    fireSnap(strSnapPkg2, s3);
                    return;
                }
            }
            for (Sens.P p : Sens.load(this, strSnapPkg2)) {
                if (p.key > 0 && p.key == i) {
                    useSens(strSnapPkg2, p);
                    return;
                }
            }
        }
    }

    private void buildRecoilSection() {
        this.recoilToggle = new Button(this);
        this.recoilToggle.setAllCaps(false);
        this.recoilToggle.setTextSize(13.0f);
        styleButton(this.recoilToggle, false);
        this.recoilToggle.setText("Recoil circle");
        this.content.addView(this.recoilToggle, new LinearLayout.LayoutParams(-1, -2));
        this.recoilBox = new LinearLayout(this);
        this.recoilBox.setOrientation(1);
        this.recoilBox.setVisibility(8);
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(12.0f);
        styleButton(button, false);
        button.setText(triggerLabel());
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda51
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildRecoilSection$57(view);
            }
        });
        this.recoilBox.addView(button, new LinearLayout.LayoutParams(-1, -2));
        this.recoilInj = statusText(Injector.line(this));
        this.recoilInj.setTextColor(-4339496);
        this.recoilBox.addView(this.recoilInj, new LinearLayout.LayoutParams(-1, -2));
        this.recoilRoute = statusText(routeLine());
        this.recoilRoute.setTextColor(-8530948);
        this.recoilBox.addView(this.recoilRoute, new LinearLayout.LayoutParams(-1, -2));
        Button button2 = new Button(this);
        button2.setAllCaps(false);
        button2.setTextSize(12.0f);
        styleButton(button2, false);
        button2.setText("REPAIR THE BRIDGE");
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda52
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildRecoilSection$60(view);
            }
        });
        this.recoilBox.addView(button2, new LinearLayout.LayoutParams(-1, -2));
        Button button3 = new Button(this);
        button3.setAllCaps(true);
        button3.setTextSize(15.0f);
        styleButton(button3, true);
        button3.setText("PUT RECOIL");
        button3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda53
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildRecoilSection$61(view);
            }
        });
        this.recoilBox.addView(button3, new LinearLayout.LayoutParams(-1, dp(56)));
        this.recoilNote = new TextView(this);
        this.recoilNote.setTextColor(-30070);
        this.recoilNote.setTextSize(12.0f);
        this.recoilBox.addView(this.recoilNote, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        this.recoilDistTv = smallText("Pull distance");
        this.recoilDistTv.setTextColor(-1);
        linearLayout.addView(this.recoilDistTv, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button4 = new Button(this);
        button4.setText("-");
        button4.setAllCaps(false);
        styleButton(button4, false);
        Button button5 = new Button(this);
        button5.setText("+");
        button5.setAllCaps(false);
        styleButton(button5, false);
        button4.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda54
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildRecoilSection$62(view);
            }
        });
        button5.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda55
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildRecoilSection$63(view);
            }
        });
        linearLayout.addView(button4, new LinearLayout.LayoutParams(dp(48), dp(40)));
        linearLayout.addView(button5, new LinearLayout.LayoutParams(dp(48), dp(40)));
        this.recoilBox.addView(linearLayout, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        this.recoilStrTv = smallText("Strength");
        this.recoilStrTv.setTextColor(-1);
        linearLayout2.addView(this.recoilStrTv, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button6 = new Button(this);
        button6.setText("-");
        button6.setAllCaps(false);
        styleButton(button6, false);
        Button button7 = new Button(this);
        button7.setText("+");
        button7.setAllCaps(false);
        styleButton(button7, false);
        button6.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda56
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildRecoilSection$64(view);
            }
        });
        button7.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda57
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildRecoilSection$65(view);
            }
        });
        linearLayout2.addView(button6, new LinearLayout.LayoutParams(dp(48), dp(40)));
        linearLayout2.addView(button7, new LinearLayout.LayoutParams(dp(48), dp(40)));
        this.recoilBox.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
        Switch r1 = new Switch(this);
        r1.setText("Hold steady while firing (pulls again and again while the key is held)");
        r1.setTextSize(12.0f);
        r1.setTextColor(-1);
        r1.setChecked(GameBoost.recoilRepeat(this));
        r1.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda58
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                FpsOverlayService.this.lambda$buildRecoilSection$66(compoundButton, z);
            }
        });
        this.recoilBox.addView(r1, new LinearLayout.LayoutParams(-1, -2));
        final Button button8 = new Button(this);
        button8.setAllCaps(false);
        button8.setTextSize(12.0f);
        styleButton(button8, false);
        button8.setText("Pull: " + Controls.DIRS[GameBoost.recoilDir(this)]);
        button8.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda59
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildRecoilSection$67(button8, view);
            }
        });
        this.recoilBox.addView(button8, new LinearLayout.LayoutParams(-1, -2));
        ScrollView scrollView = new ScrollView(this);
        this.recoilList = new LinearLayout(this);
        this.recoilList.setOrientation(1);
        scrollView.addView(this.recoilList);
        this.recoilBox.addView(scrollView, new LinearLayout.LayoutParams(-1, dp(110)));
        this.content.addView(this.recoilBox, new LinearLayout.LayoutParams(-1, -2));
        this.recoilToggle.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda60
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildRecoilSection$69(view);
            }
        });
        recoilSummary();
        buildTasksBox(this.content);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildRecoilSection$57(View view) {
        cycleAimMode();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildRecoilSection$60(View view) {
        recoilSay("Repairing the bridge. Each step is printed when it finishes.");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda98
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildRecoilSection$59();
            }
        }, "bridge-repair").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildRecoilSection$59() {
        String strStart;
        try {
            strStart = MappingBridge.start(this);
        } catch (Throwable th) {
            strStart = "Repair failed: " + th.getClass().getSimpleName() + (th.getMessage() == null ? BuildConfig.FLAVOR : ": " + th.getMessage());
        }
        for (String str : strStart.split("\n")) {
            Activator.log("Repair: " + str);
        }
        final String strStartF = strStart;
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda127
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildRecoilSection$58(strStartF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildRecoilSection$58(String str) {
        if (this.recoilInj != null) {
            this.recoilInj.setText(str);
        }
        recoilSay(MappingBridge.running() ? "The bridge is connected." : "The bridge is still not connected. The steps above say where it stopped.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildRecoilSection$61(View view) {
        placeRecoilNow();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildRecoilSection$62(View view) {
        setRecoilDist(GameBoost.recoilDist(this) - 25);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildRecoilSection$63(View view) {
        setRecoilDist(GameBoost.recoilDist(this) + 25);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildRecoilSection$64(View view) {
        stepStrength(-1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildRecoilSection$65(View view) {
        stepStrength(1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildRecoilSection$66(CompoundButton compoundButton, boolean z) {
        GameBoost.setRecoilRepeat(this, z);
        applyRecoilToCircles(z ? "Repeating pull" : "One pull per press");
        recoilSummary();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildRecoilSection$67(Button button, View view) {
        int iRecoilDir = (GameBoost.recoilDir(this) + 1) % 3;
        GameBoost.setRecoilDir(this, iRecoilDir);
        button.setText("Pull: " + Controls.DIRS[iRecoilDir]);
        applyRecoilToCircles("Pull direction: " + Controls.DIRS[iRecoilDir]);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildRecoilSection$69(View view) {
        boolean z = this.recoilBox.getVisibility() != 0;
        this.recoilBox.setVisibility(z ? 0 : 8);
        if (z) {
            recoilSummary();
            refreshRecoil();
            final LinearLayout linearLayout = this.recoilBox;
            if (this.panelScroll != null) {
                this.panelScroll.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda21
                    @Override // java.lang.Runnable
                    public final void run() {
                        FpsOverlayService.this.lambda$buildRecoilSection$68(linearLayout);
                    }
                });
            }
            setPanelStatus("Recoil circle: the place button is the first button in this section.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildRecoilSection$68(View view) {
        try {
            this.panelScroll.smoothScrollTo(0, Math.max(0, view.getTop() - dp(8)));
        } catch (Throwable th) {
            Trace.swallow("panel.scroll", th);
        }
    }

    private void buildTasksBox(LinearLayout linearLayout) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(13.0f);
        styleButton(button, false);
        button.setText("Tasks");
        linearLayout.addView(button, new LinearLayout.LayoutParams(-1, -2));
        this.tasksBox = new LinearLayout(this);
        this.tasksBox.setOrientation(1);
        this.tasksBox.setVisibility(8);
        this.tasksStatus = smallText("Running apps, biggest memory first.");
        this.tasksBox.addView(this.tasksStatus, new LinearLayout.LayoutParams(-1, -2));
        Button button2 = new Button(this);
        button2.setAllCaps(false);
        button2.setTextSize(12.0f);
        styleButton(button2, false);
        button2.setText("Refresh");
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda77
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildTasksBox$70(view);
            }
        });
        this.tasksBox.addView(button2, new LinearLayout.LayoutParams(-1, dp(44)));
        ScrollView scrollView = new ScrollView(this);
        this.tasksList = new LinearLayout(this);
        this.tasksList.setOrientation(1);
        scrollView.addView(this.tasksList);
        this.tasksBox.addView(scrollView, new LinearLayout.LayoutParams(-1, dp(220)));
        linearLayout.addView(this.tasksBox, new LinearLayout.LayoutParams(-1, -2));
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda78
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildTasksBox$71(view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildTasksBox$70(View view) {
        loadTasks();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildTasksBox$71(View view) {
        boolean z = this.tasksBox.getVisibility() != 0;
        this.tasksBox.setVisibility(z ? 0 : 8);
        if (z) {
            loadTasks();
        }
    }

    private void loadTasks() {
        this.tasksStatus.setText("Reading the running apps ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda91
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$loadTasks$73();
            }
        }, "tasks-read").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadTasks$73() {
        String simpleName;
        List<TaskList.Row> list = null;
        try {
            simpleName = null;
            list = TaskList.read(getApplicationContext());
        } catch (Throwable th) {
            simpleName = th.getMessage() == null ? th.getClass().getSimpleName() : th.getMessage();
        }
        final String simpleNameF = simpleName;
        final List<TaskList.Row> listF = list;
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda62
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$loadTasks$72(simpleNameF, listF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadTasks$72(String str, List list) {
        if (this.tasksList == null) {
            return;
        }
        this.tasksList.removeAllViews();
        if (str != null) {
            this.tasksStatus.setText(str);
            return;
        }
        this.tasksStatus.setText(list.size() + " running apps, biggest first. Tap one for actions.");
        Iterator it = list.iterator();
        while (it.hasNext()) {
            this.tasksList.addView(taskRow((TaskList.Row) it.next()));
        }
    }

    private View taskRow(final TaskList.Row row) {
        final LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        TextView textViewSmallText = smallText(row.label + "   " + String.format(Locale.US, "%.0f MB", Double.valueOf(row.kb / 1024.0d)));
        textViewSmallText.setTextColor(-1);
        textViewSmallText.setPadding(0, dp(8), 0, dp(8));
        linearLayout.addView(textViewSmallText);
        final LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setVisibility(8);
        linearLayout.addView(linearLayout2);
        textViewSmallText.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda38
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$taskRow$75(linearLayout2, row, linearLayout, view);
            }
        });
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$taskRow$75(LinearLayout linearLayout, TaskList.Row row, LinearLayout linearLayout2, View view) {
        if (linearLayout.getVisibility() == 0) {
            linearLayout.setVisibility(8);
            return;
        }
        linearLayout.removeAllViews();
        String strRefuse = TaskList.refuse(this, row.pkg);
        if (strRefuse != null) {
            linearLayout.addView(smallText(strRefuse));
            linearLayout.setVisibility(0);
            return;
        }
        int i = 0;
        while (i < TaskList.ACTIONS.length) {
            Button button = new Button(this);
            button.setAllCaps(false);
            button.setTextSize(11.0f);
            styleButton(button, false);
            button.setText(TaskList.ACTIONS[i]);
            final int ci = i;
            final LinearLayout linearLayout3 = linearLayout;
            final TaskList.Row row2 = row;
            final LinearLayout linearLayout4 = linearLayout2;
            button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda67
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    FpsOverlayService.this.lambda$taskRow$74(linearLayout4, linearLayout3, ci, row2, view2);
                }
            });
            linearLayout3.addView(button, new LinearLayout.LayoutParams(0, dp(40), 1.0f));
            i++;
            linearLayout2 = linearLayout4;
            linearLayout = linearLayout3;
            row = row2;
        }
        linearLayout.setVisibility(0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$taskRow$74(LinearLayout linearLayout, LinearLayout linearLayout2, int i, TaskList.Row row, View view) {
        confirmTask(linearLayout, linearLayout2, i, row);
    }

    private void confirmTask(LinearLayout linearLayout, final LinearLayout linearLayout2, final int i, final TaskList.Row row) {
        linearLayout2.removeAllViews();
        linearLayout2.addView(smallText(TaskList.ACTIONS[i] + " " + row.label + "?"), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(11.0f);
        styleButton(button, true);
        button.setText("Yes");
        Button button2 = new Button(this);
        button2.setAllCaps(false);
        button2.setTextSize(11.0f);
        styleButton(button2, false);
        button2.setText("No");
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda68
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                linearLayout2.setVisibility(8);
            }
        });
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda69
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$confirmTask$79(linearLayout2, i, row, view);
            }
        });
        linearLayout2.addView(button, new LinearLayout.LayoutParams(dp(64), dp(40)));
        linearLayout2.addView(button2, new LinearLayout.LayoutParams(dp(64), dp(40)));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmTask$79(LinearLayout linearLayout, final int i, final TaskList.Row row, View view) {
        linearLayout.setVisibility(8);
        this.tasksStatus.setText(TaskList.ACTIONS[i] + " " + row.label + " ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda66
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$confirmTask$78(i, row);
            }
        }, "task-act").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmTask$78(final int i, final TaskList.Row row) {
        String str;
        String strAct;
        try {
            strAct = TaskList.act(getApplicationContext(), i, row.pkg);
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = ": " + th.getMessage();
            }
            strAct = "failed: " + simpleName + str;
        }
        final String strActF = strAct;
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda128
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$confirmTask$77(i, row, strActF);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmTask$77(int i, TaskList.Row row, String str) {
        this.tasksStatus.setText(TaskList.ACTIONS[i] + " " + row.label + ": " + str);
        loadTasks();
    }

    private String routeLine() {
        if (MappingBridge.running()) {
            return "Route: the bridge helper, which streams the pull and reads the key.";
        }
        return "Route: " + Injector.name(this) + ", because the helper is not connected. One command per pull, and the circle itself is the trigger: put a finger on it.";
    }

    private void syncRecoilTouch() {
        String str;
        String str2;
        String strGame = GameBoost.game(this);
        String str3 = this.frontPkg;
        if (str3 != null && !str3.isEmpty() && !ignorableFront(str3)) {
            strGame = str3;
        }
        int iRecoilMode = GameBoost.recoilMode(this);
        List arrayList = (strGame == null || strGame.isEmpty()) ? new ArrayList() : Controls.load(this, strGame);
        int i = 0;
        while (true) {
            if (i >= arrayList.size()) {
                i = -1;
                break;
            } else if (((Controls.C) arrayList.get(i)).isRecoil()) {
                break;
            } else {
                i++;
            }
        }
        if (i < 0) {
            str = "-";
        } else {
            str = ((Controls.C) arrayList.get(i)).cx + "," + ((Controls.C) arrayList.get(i)).cy + "," + ((Controls.C) arrayList.get(i)).r + "," + ((Controls.C) arrayList.get(i)).p[3];
        }
        String str4 = iRecoilMode + "|" + strGame + "|" + i + "|" + str + "|" + Injector.path(this) + "|" + (this.editView == null);
        if (str4.equals(this.recoilTouchSig)) {
            return;
        }
        this.recoilTouchSig = str4;
        removeRecoilTouch();
        boolean zRunning = MappingBridge.running();
        if (iRecoilMode != 2) {
            if ((iRecoilMode != 1 && zRunning) || i < 0 || !Injector.any(this) || this.editView != null) {
                return;
            }
            final Controls.C c = (Controls.C) arrayList.get(i);
            View view = new View(this);
            view.setClickable(true);
            final int iF = i;
            view.setOnTouchListener(new View.OnTouchListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda112
                @Override // android.view.View.OnTouchListener
                public final boolean onTouch(View view2, MotionEvent motionEvent) {
                    return FpsOverlayService.this.lambda$syncRecoilTouch$80(iF, c, view2, motionEvent);
                }
            });
            WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(Math.max(dp(48), c.r * 2), Math.max(dp(48), c.r * 2), 2038, 808, -3);
            layoutParams.layoutInDisplayCutoutMode = 1;
            layoutParams.gravity = 8388659;
            layoutParams.x = Math.max(0, c.cx - c.r);
            layoutParams.y = Math.max(0, c.cy - c.r);
            try {
                this.wm.addView(view, layoutParams);
                this.recoilTouch = view;
                Activator.log("Touch recoil armed on " + strGame + " at (" + c.cx + "," + c.cy + "): a finger on the circle pulls " + Controls.DIRS[Math.max(0, Math.min(2, c.p[3]))] + " " + c.p[0] + " px at " + c.p[1] + " px/s, no key needed.");
            } catch (Throwable th) {
                String simpleName = th.getClass().getSimpleName();
                if (th.getMessage() == null) {
                    str2 = BuildConfig.FLAVOR;
                } else {
                    str2 = " - " + th.getMessage();
                }
                Activator.log("Touch recoil could not arm: " + simpleName + str2);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$syncRecoilTouch$80(int i, Controls.C c, View view, MotionEvent motionEvent) {
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 0) {
            recoilFingerDown(i, c);
            return true;
        }
        if (actionMasked != 1 && actionMasked != 3) {
            return true;
        }
        recoilFingerUp(i);
        return true;
    }

    private void startPull(Controls.C c) {
        startPull(c, GameBoost.recoilRepeat(this));
    }

    private void startPull(final Controls.C c, final boolean z) {
        stopPull();
        final int iMin = Math.min(c.r, Math.max(10, GameBoost.recoilDist(this)));
        final int iMax = Math.max(0, Math.min(2, GameBoost.recoilDir(this)));
        final int iMax2 = Math.max(80, Math.min(800, (iMin * 1000) / Math.max(40, GameBoost.recoilStrength(this))));
        this.pullOn = true;
        this.pullRun = new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService.6
            @Override // java.lang.Runnable
            public void run() {
                boolean zStroke;
                if (FpsOverlayService.this.pullOn) {
                    if (iMax == 1) {
                        zStroke = Injector.stroke(FpsOverlayService.this, c.cx, c.cy, c.cx, c.cy - iMin, iMax2);
                    } else {
                        zStroke = Injector.stroke(FpsOverlayService.this, c.cx, c.cy, c.cx, iMin + c.cy, iMax2);
                    }
                    if (iMax == 2) {
                        Injector.stroke(FpsOverlayService.this, c.cx, c.cy, c.cx, c.cy - iMin, iMax2);
                    }
                    if (!zStroke) {
                        Activator.log("A pull could not be sent: the input command refused it.");
                        FpsOverlayService.this.pullOn = false;
                    } else if (z) {
                        FpsOverlayService.this.pullH.postDelayed(this, iMax2 + 60);
                    }
                }
            }
        };
        new Thread(this.pullRun, "recoil-pull").start();
        String str = "input swipe " + c.cx + " " + c.cy + " " + c.cx + " " + (iMax == 1 ? c.cy - iMin : c.cy + iMin) + " " + iMax2;
        Activator.log("Recoil pull: " + str + " (" + Controls.DIRS[iMax] + ", " + iMin + " px, " + iMax2 + " ms" + (z ? ", again and again while held" : ", once per touch") + ", route: " + Injector.name(this) + ").");
        recoilSay("Pull sent: " + str + "\n" + routeLine());
    }

    private void recoilFingerDown(int i, Controls.C c) {
        if (!MappingBridge.running()) {
            startPull(c);
        } else {
            MappingBridge.recoil(i, true);
        }
    }

    private void recoilFingerUp(int i) {
        if (!MappingBridge.running()) {
            stopPull();
        } else {
            MappingBridge.recoil(i, false);
        }
    }

    private String activeGame() {
        String strGame = GameBoost.game(this);
        String str = this.frontPkg;
        if (str != null && !str.isEmpty() && !ignorableFront(str)) {
            strGame = str;
        }
        return strGame == null ? BuildConfig.FLAVOR : strGame;
    }

    private int winType() {
        return 2038;
    }

    private void removeFireWin() {
        if (this.fireWin == null) {
            return;
        }
        try {
            if (this.fireWin.getParent() != null) {
                this.wm.removeView(this.fireWin);
            }
        } catch (Throwable th) {
            Trace.swallow("fire.remove", th);
        }
        this.fireWin = null;
    }

    private void removeFireMarker() {
        if (this.fireMarker == null) {
            return;
        }
        try {
            if (this.fireMarker.getParent() != null) {
                this.wm.removeView(this.fireMarker);
            }
        } catch (Throwable th) {
            Trace.swallow("firemarker.remove", th);
        }
        this.fireMarker = null;
    }

    private void removeDot() {
        if (this.dotView == null) {
            return;
        }
        try {
            if (this.dotView.getParent() != null) {
                this.wm.removeView(this.dotView);
            }
        } catch (Throwable th) {
            Trace.swallow("dot.remove", th);
        }
        this.dotView = null;
    }

    private void syncFireTouch() {
        Throwable th = null;
        int i;
        int rotation;
        int i2 = 0;
        String str;
        String str2;
        String strActiveGame = activeGame();
        int iRecoilMode = GameBoost.recoilMode(this);
        String strFire = strActiveGame.isEmpty() ? BuildConfig.FLAVOR : GameBoost.fire(this, strActiveGame);
        if (!strActiveGame.isEmpty()) {
            List<Controls.C> listLoad = Controls.load(this, strActiveGame);
            i = 0;
            while (true) {
                if (i >= listLoad.size()) {
                    i = -1;
                    break;
                } else if (listLoad.get(i).isRecoil()) {
                    break;
                } else {
                    i++;
                }
            }
        } else {
            i = -1;
        }
        boolean z = iRecoilMode == 2 && !strFire.isEmpty() && i >= 0 && MappingBridge.running() && this.editView == null && this.fireMarker == null;
        try {
            Display display = ((DisplayManager) getSystemService("display")).getDisplay(0);
            rotation = display.getRotation();
            try {
                DisplayMetrics displayMetrics = new DisplayMetrics();
                display.getRealMetrics(displayMetrics);
                i2 = displayMetrics.widthPixels;
            } catch (Throwable thc) {
                thc = thc;
                Trace.swallow("fire.rot", th);
                i2 = 0;
            }
        } catch (Throwable th2) {
            th = th2;
            rotation = 0;
        }
        if (z) {
            str = strActiveGame + "|" + strFire + "|" + GameBoost.fireRef(this, strActiveGame) + "|" + i + "|" + rotation + "|" + i2;
        } else {
            str = "off";
        }
        if (str.equals(this.fireSig)) {
            return;
        }
        this.fireSig = str;
        removeFireWin();
        if (!z) {
            if (MappingBridge.running()) {
                MappingBridge.fireArea(0, 0, 0, 0, 0, 0, -1);
                return;
            }
            return;
        }
        int[] iArrFireNow = fireNow(strActiveGame);
        if (iArrFireNow == null) {
            return;
        }
        MappingBridge.fireArea(iArrFireNow[0], iArrFireNow[1], iArrFireNow[2], iArrFireNow[3], iArrFireNow[4], iArrFireNow[5], index2(i));
        autoAimCheck();
        Activator.log("Aim hold armed on " + strActiveGame + ": the helper watches the real touchscreen for a finger on the fire button at (" + iArrFireNow[0] + "," + iArrFireNow[1] + ") r" + iArrFireNow[2] + " (counts out to r" + Math.round(((double) iArrFireNow[2]) * 1.15d) + "), screen " + iArrFireNow[3] + "x" + iArrFireNow[4] + " rotation " + iArrFireNow[5] + ". Nothing covers the button. If no 'Helper: OK touch' line follows when you touch the screen, the helper is not seeing the touchscreen.");
        if (GameBoost.fireRef(this, strActiveGame).isEmpty()) {
            str2 = "Fire circle: placed before 2.12, so it is used as saved (place it again once to make it follow rotation and resolution).";
        } else {
            str2 = "Fire circle: saved on screen " + GameBoost.fireRef(this, strActiveGame) + " (rotation,width,height).";
        }
        Activator.log(str2);
    }

    private int[] fireNow(String str) {
        int rotation;
        float f;
        try {
            String[] strArrSplit = GameBoost.fire(this, str).split(",");
            float f2 = Float.parseFloat(strArrSplit[0].trim());
            float f3 = Float.parseFloat(strArrSplit[1].trim());
            float fMin = Float.parseFloat(strArrSplit[2].trim());
            DisplayMetrics displayMetrics = new DisplayMetrics();
            try {
                Display display = ((DisplayManager) getSystemService("display")).getDisplay(0);
                display.getRealMetrics(displayMetrics);
                rotation = display.getRotation();
            } catch (Throwable th) {
                displayMetrics = getResources().getDisplayMetrics();
                rotation = 0;
            }
            String[] strArrSplit2 = GameBoost.fireRef(this, str).split(",");
            if (strArrSplit2.length == 3) {
                int i = Integer.parseInt(strArrSplit2[0]);
                int i2 = Integer.parseInt(strArrSplit2[1]);
                int i3 = Integer.parseInt(strArrSplit2[2]);
                float f4 = f2 / i2;
                float f5 = f3 / i3;
                switch (i) {
                    case 1:
                        f = 1.0f - f5;
                        break;
                    case 2:
                        float f6 = 1.0f - f4;
                        f4 = 1.0f - f5;
                        f = f6;
                        break;
                    case 3:
                        f4 = 1.0f - f4;
                        f = f5;
                        break;
                    default:
                        f = f4;
                        f4 = f5;
                        break;
                }
                switch (rotation) {
                    case 1:
                        f = 1.0f - f;
                        break;
                    case 2:
                        f = 1.0f - f;
                        f4 = 1.0f - f4;
                        float f7 = f4;
                        f4 = f;
                        f = f7;
                        break;
                    case 3:
                        f4 = 1.0f - f4;
                        break;
                    default:
                        float f8 = f4;
                        f4 = f;
                        f = f8;
                        break;
                }
                f2 = f4 * displayMetrics.widthPixels;
                f3 = displayMetrics.heightPixels * f;
                fMin = (fMin * Math.min(displayMetrics.widthPixels, displayMetrics.heightPixels)) / Math.min(i2, i3);
            }
            return new int[]{Math.round(f2), Math.round(f3), Math.max(8, Math.round(fMin)), displayMetrics.widthPixels, displayMetrics.heightPixels, rotation};
        } catch (Throwable th2) {
            Trace.swallow("fireNow", th2);
            return null;
        }
    }

    private void previewFire() {
        String strActiveGame = activeGame();
        int[] iArrFireNow = strActiveGame.isEmpty() ? null : fireNow(strActiveGame);
        if (iArrFireNow == null) {
            setPanelStatus("Place the fire button first.");
            return;
        }
        if (this.firePreview != null) {
            try {
                this.wm.removeView(this.firePreview);
            } catch (Throwable th) {
                Trace.swallow("firepreview.rm", th);
            }
            this.firePreview = null;
        }
        int iRound = Math.round(iArrFireNow[2] * 2.0f * 1.15f);
        final View view = new View(this);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(1);
        gradientDrawable.setColor(872364848);
        gradientDrawable.setStroke(dp(2), -50384);
        view.setBackground(gradientDrawable);
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(iRound, iRound, winType(), 792, -3);
        layoutParams.layoutInDisplayCutoutMode = 3;
        layoutParams.gravity = 8388659;
        int i = iRound / 2;
        layoutParams.x = iArrFireNow[0] - i;
        layoutParams.y = iArrFireNow[1] - i;
        try {
            this.wm.addView(view, layoutParams);
            this.firePreview = view;
            this.ui.postDelayed(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    FpsOverlayService.this.lambda$previewFire$81(view);
                }
            }, 2500L);
        } catch (Throwable th2) {
            Trace.swallow("firepreview", th2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$previewFire$81(View view) {
        if (this.firePreview == view) {
            try {
                this.wm.removeView(view);
            } catch (Throwable th) {
                Trace.swallow("firepreview.rm2", th);
            }
            this.firePreview = null;
        }
    }

    private void stepFireSize(int i) {
        String strActiveGame = activeGame();
        int iMin = 0;
        String[] strArrSplit = strActiveGame.isEmpty() ? new String[0] : GameBoost.fire(this, strActiveGame).split(",");
        if (strArrSplit.length < 3) {
            setPanelStatus("Place the fire button first, then change its size.");
            return;
        }
        int i2 = Integer.parseInt(strArrSplit[2].trim());
        try {
            String[] strArrSplit2 = GameBoost.fireRef(this, strActiveGame).split(",");
            iMin = Math.min(Integer.parseInt(strArrSplit2[1]), Integer.parseInt(strArrSplit2[2]));
        } catch (Throwable th) {
            Trace.swallow("fire.ref", th);
        }
        if (iMin <= 0) {
            DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
            iMin = Math.min(displayMetrics.widthPixels, displayMetrics.heightPixels);
        }
        float f = iMin;
        int iMax = Math.max(Math.round(0.04f * f), Math.min(Math.round(0.4f * f), Math.round(i > 0 ? i2 * 1.2f : i2 / 1.2f)));
        GameBoost.setFireR(this, strActiveGame, iMax);
        this.fireSig = BuildConfig.FLAVOR;
        if (this.fireSizeTv != null) {
            this.fireSizeTv.setText("Fire circle size: " + Math.round((iMax * 100.0f) / (f * 0.2f)) + "%");
        }
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda152
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$stepFireSize$82();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$stepFireSize$82() {
        try {
            syncFireTouch();
            previewFire();
        } catch (Throwable th) {
            Trace.swallow("fire.size", th);
        }
    }

    private int index2(int i) {
        return i;
    }

    private void placeFireMarker() {
        int i;
        int i2;
        final String strActiveGame = activeGame();
        if (strActiveGame.isEmpty()) {
            setPanelStatus("Open the game first, then place the fire button.");
            return;
        }
        removeFireMarker();
        removeFireWin();
        this.fireSig = BuildConfig.FLAVOR;
        final int iDp = dp(100);
        int i3 = getResources().getDisplayMetrics().widthPixels;
        int i4 = getResources().getDisplayMetrics().heightPixels;
        String strFire = GameBoost.fire(this, strActiveGame);
        int i5 = (int) (((double) i3) * 0.85d);
        int i6 = (int) (((double) i4) * 0.62d);
        if (strFire.isEmpty()) {
            i = i5;
            i2 = i6;
        } else {
            String[] strArrSplit = strFire.split(",");
            int i7 = Integer.parseInt(strArrSplit[0].trim());
            i2 = Integer.parseInt(strArrSplit[1].trim());
            i = i7;
        }
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(1);
        TextView textView = new TextView(this);
        textView.setText("FIRE");
        textView.setTextColor(-1);
        textView.setTextSize(13.0f);
        textView.setGravity(17);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(1);
        gradientDrawable.setColor(1728002864);
        gradientDrawable.setStroke(dp(2), -50384);
        textView.setBackground(gradientDrawable);
        linearLayout.addView(textView, new LinearLayout.LayoutParams(iDp, iDp));
        TextView textView2 = new TextView(this);
        textView2.setText("SAVE");
        textView2.setTextColor(-1);
        textView2.setTextSize(14.0f);
        textView2.setGravity(17);
        textView2.setBackground(glass(12, -266655167, -266655167, -13058568));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(100), dp(40));
        layoutParams.topMargin = dp(6);
        linearLayout.addView(textView2, layoutParams);
        final WindowManager.LayoutParams layoutParams2 = new WindowManager.LayoutParams(iDp, -2, winType(), 808, -3);
        layoutParams2.layoutInDisplayCutoutMode = 3;
        layoutParams2.gravity = 8388659;
        int i8 = iDp / 2;
        layoutParams2.x = i - i8;
        layoutParams2.y = i2 - i8;
        final float[] fArr = new float[2];
        final int[] iArr = new int[2];
        textView.setOnTouchListener(new View.OnTouchListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda99
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return FpsOverlayService.this.lambda$placeFireMarker$83(fArr, iArr, layoutParams2, view, motionEvent);
            }
        });
        textView2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda100
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$placeFireMarker$85(layoutParams2, iDp, strActiveGame, view);
            }
        });
        this.fireMarker = linearLayout;
        try {
            this.wm.addView(linearLayout, layoutParams2);
            setPanelStatus("Drag FIRE over your fire button, then tap SAVE.");
            hidePanel();
        } catch (Throwable th) {
            this.fireMarker = null;
            setPanelStatus("Could not show the marker: " + th.getClass().getSimpleName());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$placeFireMarker$83(float[] fArr, int[] iArr, WindowManager.LayoutParams layoutParams, View view, MotionEvent motionEvent) {
        switch (motionEvent.getActionMasked()) {
            case 0:
                fArr[0] = motionEvent.getRawX();
                fArr[1] = motionEvent.getRawY();
                iArr[0] = layoutParams.x;
                iArr[1] = layoutParams.y;
                break;
            case 2:
                layoutParams.x = iArr[0] + ((int) (motionEvent.getRawX() - fArr[0]));
                layoutParams.y = iArr[1] + ((int) (motionEvent.getRawY() - fArr[1]));
                try {
                    this.wm.updateViewLayout(this.fireMarker, layoutParams);
                } catch (Throwable th) {
                    Trace.swallow("firemarker.drag", th);
                }
                break;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$placeFireMarker$85(WindowManager.LayoutParams layoutParams, int i, String str, View view) {
        int i2 = i / 2;
        int i3 = layoutParams.x + i2;
        int i4 = layoutParams.y + i2;
        GameBoost.setFire(this, str, i3, i4, i2);
        try {
            Display display = ((DisplayManager) getSystemService("display")).getDisplay(0);
            DisplayMetrics displayMetrics = new DisplayMetrics();
            display.getRealMetrics(displayMetrics);
            GameBoost.setFireRef(this, str, display.getRotation(), displayMetrics.widthPixels, displayMetrics.heightPixels);
        } catch (Throwable th) {
            Trace.swallow("fire.ref.save", th);
        }
        removeFireMarker();
        this.fireSig = BuildConfig.FLAVOR;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda109
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$placeFireMarker$84();
            }
        });
        setPanelStatus("Fire button saved at (" + i3 + ", " + i4 + "). " + (MappingBridge.running() ? "Aim hold is on." : "Connect the helper for it to work."));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$placeFireMarker$84() {
        try {
            syncFireTouch();
        } catch (Throwable th) {
            Trace.swallow("fire.sync2", th);
        }
    }

    private String dotLabel() {
        return "Centre dot: " + (GameBoost.dotOn(this, activeGame()) ? "ON" : "OFF");
    }

    private void toggleDot() {
        String strActiveGame = activeGame();
        if (strActiveGame.isEmpty()) {
            setPanelStatus("Open the game first.");
            return;
        }
        GameBoost.setDotOn(this, strActiveGame, !GameBoost.dotOn(this, strActiveGame));
        syncDot();
        if (this.dotBtn != null) {
            this.dotBtn.setText(dotLabel());
        }
    }

    private void syncDot() {
        boolean z;
        String strActiveGame = activeGame();
        String str = this.frontPkg;
        if (!GameBoost.dotOn(this, strActiveGame)) {
            z = false;
        } else if (str == null || str.isEmpty() || str.equals(strActiveGame)) {
            z = true;
        } else {
            ignorableFront(str);
            z = false;
        }
        if (z == (this.dotView != null)) {
            if (this.dotBtn != null) {
                this.dotBtn.setText(dotLabel());
                return;
            }
            return;
        }
        if (!z) {
            removeDot();
            if (this.dotBtn != null) {
                this.dotBtn.setText(dotLabel());
                return;
            }
            return;
        }
        View view = new View(this);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(1);
        gradientDrawable.setColor(-855688400);
        gradientDrawable.setStroke(1, -1728053248);
        view.setBackground(gradientDrawable);
        int iMax = Math.max(6, dp(6));
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(iMax, iMax, winType(), 792, -3);
        layoutParams.layoutInDisplayCutoutMode = 3;
        layoutParams.gravity = 17;
        try {
            this.wm.addView(view, layoutParams);
            this.dotView = view;
        } catch (Throwable th) {
            Activator.log("Centre dot could not be added: " + th.getClass().getSimpleName());
        }
        if (this.dotBtn != null) {
            this.dotBtn.setText(dotLabel());
        }
    }

    private int recoilIndex(String str) {
        if (str == null || str.isEmpty()) {
            return -1;
        }
        List<Controls.C> listLoad = Controls.load(this, str);
        for (int i = 0; i < listLoad.size(); i++) {
            if (listLoad.get(i).isRecoil()) {
                return i;
            }
        }
        return -1;
    }

    private void holdPullDown(Button button) {
        String strActiveGame = activeGame();
        if (strActiveGame.isEmpty()) {
            setPanelStatus("Open the game first, then hold PULL.");
            return;
        }
        int iRecoilIndex = recoilIndex(strActiveGame);
        if (iRecoilIndex < 0) {
            setPanelStatus("Place the pull spot first (Pull spot), then hold PULL.");
            return;
        }
        if (!Injector.any(this)) {
            setPanelStatus("Nothing can send a touch yet: " + ((Adb.lastError == null || Adb.lastError.isEmpty()) ? "no helper and no shell" : Adb.lastError));
            return;
        }
        this.holdPullIdx = iRecoilIndex;
        this.pullHolding = true;
        scrimTouchable(false);
        if (MappingBridge.running()) {
            MappingBridge.recoil(index2(iRecoilIndex), true);
            setPanelStatus("Pulling while you hold it. Lift to stop.");
        } else {
            startPull(Controls.load(this, strActiveGame).get(iRecoilIndex), true);
            setPanelStatus("Pulling while you hold it, one command per pull (" + Injector.name(this) + "). Lift to stop.");
        }
        button.setText("PULLING - lift to stop");
        Activator.log("PULL button held: the pull runs from the circle at index " + iRecoilIndex + ", route " + Injector.name(this) + ".");
    }

    private void holdPullUp(Button button) {
        this.pullHolding = false;
        scrimTouchable(true);
        if (this.holdPullIdx >= 0 && MappingBridge.running()) {
            MappingBridge.recoil(index2(this.holdPullIdx), false);
        }
        this.holdPullIdx = -1;
        stopPull();
        button.setText("PULL - hold this");
    }

    private void buildAimHoldSection() {
        final Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(15.0f);
        button.setText("PULL - hold this");
        styleButton(button, true);
        button.setOnTouchListener(new View.OnTouchListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda140
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return FpsOverlayService.this.lambda$buildAimHoldSection$86(button, view, motionEvent);
            }
        });
        this.content.addView(button, new LinearLayout.LayoutParams(-1, dp(66)));
        TextView textView = new TextView(this);
        textView.setText("AIM HOLD");
        textView.setTextColor(-7363649);
        textView.setTextSize(10.0f);
        textView.setLetterSpacing(0.12f);
        textView.setPadding(0, dp(8), 0, dp(2));
        this.content.addView(textView, new LinearLayout.LayoutParams(-1, -2));
        this.aimModeBtn = new Button(this);
        this.aimModeBtn.setAllCaps(false);
        this.aimModeBtn.setTextSize(12.0f);
        styleButton(this.aimModeBtn, true);
        this.aimModeBtn.setText(triggerLabel());
        this.aimModeBtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda141
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildAimHoldSection$87(view);
            }
        });
        this.content.addView(this.aimModeBtn, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        this.aimStrTv = smallText("Hold strength");
        this.aimStrTv.setTextColor(-1);
        this.aimStrTv.setTextSize(12.0f);
        linearLayout.addView(this.aimStrTv, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button2 = new Button(this);
        button2.setText("−");
        button2.setAllCaps(false);
        styleButton(button2, false);
        Button button3 = new Button(this);
        button3.setText("+");
        button3.setAllCaps(false);
        styleButton(button3, false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda142
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildAimHoldSection$88(view);
            }
        });
        button3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda143
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildAimHoldSection$89(view);
            }
        });
        linearLayout.addView(button2, new LinearLayout.LayoutParams(dp(52), dp(44)));
        linearLayout.addView(button3, new LinearLayout.LayoutParams(dp(52), dp(44)));
        this.content.addView(linearLayout, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        Button button4 = new Button(this);
        button4.setText("Fire button");
        button4.setAllCaps(false);
        button4.setTextSize(12.0f);
        styleButton(button4, false);
        button4.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda144
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildAimHoldSection$90(view);
            }
        });
        Button button5 = new Button(this);
        button5.setText("Pull spot");
        button5.setAllCaps(false);
        button5.setTextSize(12.0f);
        styleButton(button5, false);
        button5.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda145
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildAimHoldSection$91(view);
            }
        });
        linearLayout2.addView(button4, new LinearLayout.LayoutParams(0, dp(44), 1.0f));
        linearLayout2.addView(button5, new LinearLayout.LayoutParams(0, dp(44), 1.0f));
        this.content.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setGravity(16);
        this.fireSizeTv = smallText("Fire circle size");
        this.fireSizeTv.setTextColor(-1);
        this.fireSizeTv.setTextSize(12.0f);
        linearLayout3.addView(this.fireSizeTv, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button6 = new Button(this);
        button6.setText("−");
        button6.setAllCaps(false);
        styleButton(button6, false);
        Button button7 = new Button(this);
        button7.setText("+");
        button7.setAllCaps(false);
        styleButton(button7, false);
        button6.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda146
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildAimHoldSection$92(view);
            }
        });
        button7.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda147
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildAimHoldSection$93(view);
            }
        });
        linearLayout3.addView(button6, new LinearLayout.LayoutParams(dp(52), dp(44)));
        linearLayout3.addView(button7, new LinearLayout.LayoutParams(dp(52), dp(44)));
        this.content.addView(linearLayout3, new LinearLayout.LayoutParams(-1, -2));
        Button button8 = new Button(this);
        button8.setText("Test fire detection (20 s)");
        button8.setAllCaps(false);
        button8.setTextSize(12.0f);
        styleButton(button8, false);
        button8.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda148
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildAimHoldSection$94(view);
            }
        });
        this.content.addView(button8, new LinearLayout.LayoutParams(-1, dp(44)));
        this.aimTestTv = new TextView(this);
        this.aimTestTv.setTextSize(15.0f);
        this.aimTestTv.setTypeface(Typeface.DEFAULT_BOLD);
        this.aimTestTv.setTextColor(-1);
        this.aimTestTv.setPadding(dp(10), dp(8), dp(10), dp(8));
        this.aimTestTv.setBackgroundColor(855638016);
        this.aimTestTv.setMaxLines(6);
        this.aimTestTv.setText(this.aimLastVerdict.isEmpty() ? "Fire test: the result appears here by itself, and in the small FPS box." : this.aimLastVerdict);
        if (!this.aimLastVerdict.isEmpty()) {
            this.aimTestTv.setTextColor(this.aimLastVerdict.startsWith("Verdict: everything") ? -13047648 : -14249);
        }
        this.content.addView(this.aimTestTv, new LinearLayout.LayoutParams(-1, -2));
        this.dotBtn = new Button(this);
        this.dotBtn.setAllCaps(false);
        this.dotBtn.setTextSize(12.0f);
        styleButton(this.dotBtn, false);
        this.dotBtn.setText(dotLabel());
        this.dotBtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda149
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildAimHoldSection$95(view);
            }
        });
        this.content.addView(this.dotBtn, new LinearLayout.LayoutParams(-1, dp(44)));
        recoilSummary();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$buildAimHoldSection$86(Button button, View view, MotionEvent motionEvent) {
        int actionMasked = motionEvent.getActionMasked();
        try {
            if (actionMasked == 0) {
                holdPullDown(button);
                return true;
            }
            if (actionMasked != 1 && actionMasked != 3) {
                return true;
            }
            holdPullUp(button);
            return true;
        } catch (Throwable th) {
            Trace.swallow("pullbtn", th);
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAimHoldSection$87(View view) {
        cycleAimMode();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAimHoldSection$88(View view) {
        stepStrength(-1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAimHoldSection$89(View view) {
        stepStrength(1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAimHoldSection$90(View view) {
        placeFireMarker();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAimHoldSection$91(View view) {
        placeRecoilNow();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAimHoldSection$92(View view) {
        stepFireSize(-1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAimHoldSection$93(View view) {
        stepFireSize(1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAimHoldSection$94(View view) {
        if (!MappingBridge.running()) {
            if (this.aimTestTv != null) {
                this.aimTestTv.setText("The helper is not running, so the touchscreen cannot be read. Start it first.");
                this.aimTestTv.setTextColor(-38037);
            }
            setPanelStatus("The helper is not running, so the touchscreen cannot be read. Start it first.");
            return;
        }
        MappingBridge.aimTestBegin();
        MappingBridge.touchTest();
        startAimPoll();
        setPanelStatus("20 s test. Touch the fire button. If this panel covers it, close the panel: the small FPS box keeps showing the same line.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAimHoldSection$95(View view) {
        toggleDot();
    }

    private List<View> takeFrom(int i) {
        ArrayList arrayList = new ArrayList();
        for (int i2 = i; i2 < this.content.getChildCount(); i2++) {
            arrayList.add(this.content.getChildAt(i2));
        }
        this.content.removeViews(i, this.content.getChildCount() - i);
        return arrayList;
    }

    private void stopPull() {
        this.pullOn = false;
        if (this.pullRun != null) {
            this.pullH.removeCallbacks(this.pullRun);
            this.pullRun = null;
        }
    }

    private void removeRecoilTouch() {
        if (this.recoilTouch == null) {
            return;
        }
        try {
            if (this.recoilTouch.getParent() != null) {
                this.wm.removeView(this.recoilTouch);
            }
        } catch (Throwable th) {
            Trace.swallow("recoilTouch.remove", th);
        }
        this.recoilTouch = null;
    }

    private void recoilSay(String str) {
        if (this.recoilNote != null) {
            this.recoilNote.setText(str);
        }
        setPanelStatus(str);
        say(str);
    }

    private void placeRecoilNow() {
        String str;
        String strGame = GameBoost.game(this);
        if ((strGame == null || strGame.isEmpty()) && (str = this.frontPkg) != null && !str.isEmpty() && !ignorableFront(str)) {
            GameBoost.setGame(this, str);
            Activator.log("Recoil circle: no game was chosen, so the app in front is used: " + str + " (" + Profiles.label(this, str) + ").");
            strGame = str;
        }
        if (strGame == null || strGame.isEmpty()) {
            recoilSay("Recoil circle not placed: open the game first, or choose it in GAMING.");
            return;
        }
        if (!Injector.any(this)) {
            recoilSay("Recoil circle not placed for " + Profiles.label(this, strGame) + ": there is no way to touch the screen. Press REPAIR THE BRIDGE in the keyboard and mouse card, then try again.");
            return;
        }
        int i = getResources().getDisplayMetrics().widthPixels;
        int i2 = getResources().getDisplayMetrics().heightPixels;
        List<Controls.C> listLoad = Controls.load(this, strGame);
        Controls.C cFresh = Controls.fresh(5, i, i2);
        cFresh.p[0] = Math.min(cFresh.r, Math.max(10, GameBoost.recoilDist(this)));
        cFresh.p[1] = GameBoost.recoilStrength(this);
        cFresh.p[2] = GameBoost.recoilRepeat(this) ? 1 : 0;
        cFresh.p[3] = GameBoost.recoilDir(this);
        listLoad.add(cFresh);
        Controls.save(this, strGame, listLoad);
        if (MappingBridge.running()) {
            MappingBridge.push(this, strGame);
        }
        int size = listLoad.size() - 1;
        recoilSay("Recoil circle placed at (" + cFresh.cx + "," + cFresh.cy + "), " + cFresh.r + " px across, for " + Profiles.label(this, strGame) + ". It will pull through " + Injector.name(this) + ". Drag it where you want it.");
        refreshRecoil();
        refreshControls();
        hidePanelNow();
        MappingBridge.mode(true);
        startControlsEditor(size, 5);
    }

    private void setRecoilDist(int i) {
        GameBoost.setRecoilDist(this, i);
        applyRecoilToCircles("Pull distance");
        recoilSummary();
    }

    private void stepStrength(int i) {
        setRecoilStrength(GameBoost.STR_STEPS[Math.max(0, Math.min(GameBoost.STR_STEPS.length - 1, GameBoost.strStep(this) + i))]);
    }

    private void setRecoilStrength(int i) {
        GameBoost.setRecoilStrength(this, i);
        applyRecoilToCircles("Strength");
        recoilSummary();
    }

    private void cycleAimMode() {
        int iRecoilMode = GameBoost.recoilMode(this);
        int i = 1;
        if (iRecoilMode != 2) {
            i = iRecoilMode == 1 ? 0 : 2;
        }
        GameBoost.setRecoilMode(this, i);
        this.recoilTouchSig = BuildConfig.FLAVOR;
        this.fireSig = BuildConfig.FLAVOR;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda107
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$cycleAimMode$96();
            }
        });
        if (this.aimModeBtn != null) {
            this.aimModeBtn.setText(triggerLabel());
        }
        setPanelStatus(triggerLabel() + ".");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$cycleAimMode$96() {
        try {
            syncRecoilTouch();
            syncFireTouch();
        } catch (Throwable th) {
            Trace.swallow("mode.sync", th);
        }
    }

    private String triggerLabel() {
        int iRecoilMode = GameBoost.recoilMode(this);
        if (iRecoilMode == 2) {
            return "Aim hold: from the FIRE button";
        }
        return iRecoilMode == 1 ? "Aim hold: finger on the circle" : "Aim hold: from a key";
    }

    private void recoilSummary() {
        if (this.recoilDistTv != null) {
            this.recoilDistTv.setText("Pull distance: " + GameBoost.recoilDist(this) + " px");
        }
        String str = "Hold strength: " + (GameBoost.strStep(this) + 1) + " of " + GameBoost.STR_STEPS.length + " (" + GameBoost.recoilStrength(this) + ")";
        if (this.recoilStrTv != null) {
            this.recoilStrTv.setText(str);
        }
        if (this.aimStrTv != null) {
            this.aimStrTv.setText(str);
        }
    }

    private void applyRecoilToCircles(String str) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            setPanelStatus("Choose the game in GAMING first.");
            return;
        }
        List<Controls.C> listLoad = Controls.load(this, strGame);
        int i = 0;
        for (Controls.C c : listLoad) {
            if (c.isRecoil()) {
                c.p[0] = Math.min(c.r, Math.max(10, GameBoost.recoilDist(this)));
                c.p[1] = GameBoost.recoilStrength(this);
                c.p[2] = GameBoost.recoilRepeat(this) ? 1 : 0;
                c.p[3] = GameBoost.recoilDir(this);
                i++;
            }
        }
        Controls.save(this, strGame, listLoad);
        if (MappingBridge.running()) {
            MappingBridge.send("CTRL " + Controls.serialize(listLoad));
        }
        setPanelStatus(str + ": " + (i == 0 ? "saved. It applies to the next circle you place." : "applied to " + i + " circle" + (i == 1 ? BuildConfig.FLAVOR : "s") + "."));
        refreshRecoil();
    }

    private void refreshRecoil() {
        if (this.recoilRoute != null) {
            this.recoilRoute.setText(routeLine());
        }
        if (this.recoilList == null) {
            return;
        }
        this.recoilList.removeAllViews();
        final String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            this.recoilList.addView(smallText("No game chosen in GAMING."));
            return;
        }
        int i = 0;
        for (final Controls.C c : Controls.load(this, strGame)) {
            if (c.isRecoil()) {
                i++;
                LinearLayout linearLayout = new LinearLayout(this);
                linearLayout.setOrientation(1);
                LinearLayout linearLayout2 = new LinearLayout(this);
                linearLayout2.setOrientation(0);
                linearLayout2.setGravity(16);
                TextView textView = new TextView(this);
                textView.setText(Controls.line(c));
                textView.setTextColor(-1);
                textView.setTextSize(11.0f);
                textView.setSingleLine(false);
                if (textView.getText().length() > 0) {
                    linearLayout.addView(textView, new LinearLayout.LayoutParams(-1, -2));
                }
                TextView textView2 = new TextView(this);
                textView2.setText("✕");
                textView2.setTextColor(-30070);
                textView2.setTextSize(18.0f);
                textView2.setGravity(17);
                textView2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda134
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        FpsOverlayService.this.lambda$refreshRecoil$97(strGame, c, view);
                    }
                });
                TextView textView3 = new TextView(this);
                textView3.setText("TEST");
                textView3.setTextColor(-8530948);
                textView3.setTextSize(12.0f);
                textView3.setGravity(17);
                textView3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda135
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        FpsOverlayService.this.lambda$refreshRecoil$99(strGame, c, view);
                    }
                });
                linearLayout2.addView(textView3, new LinearLayout.LayoutParams(dp(48), dp(36)));
                linearLayout2.addView(textView2, new LinearLayout.LayoutParams(dp(36), dp(36)));
                fitRow(linearLayout2);
                linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
                this.recoilList.addView(linearLayout, lp0());
            }
        }
        if (i == 0) {
            this.recoilList.addView(smallText("No recoil circle yet. Place one and bind its key."));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshRecoil$97(String str, Controls.C c, View view) {
        List<Controls.C> listLoad = Controls.load(this, str);
        for (int i = 0; i < listLoad.size(); i++) {
            if (listLoad.get(i) == c) {
                listLoad.remove(i);
                break;
            }
        }
        Controls.save(this, str, listLoad);
        if (MappingBridge.running()) {
            MappingBridge.send("CTRL " + Controls.serialize(listLoad));
        }
        setPanelStatus("Recoil circle deleted.");
        refreshRecoil();
        refreshControls();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshRecoil$99(String str, Controls.C c, View view) {
        List<Controls.C> listLoad = Controls.load(this, str);
        int i = 0;
        while (true) {
            if (i >= listLoad.size()) {
                i = -1;
                break;
            } else if (listLoad.get(i).isRecoil() && listLoad.get(i).cx == c.cx && listLoad.get(i).cy == c.cy) {
                break;
            } else {
                i++;
            }
        }
        final int i2 = i;
        if (i2 < 0) {
            setPanelStatus("Test pull: the circle was not found.");
            return;
        }
        if (!MappingBridge.running() && !Injector.any(this)) {
            setPanelStatus("Test pull: nothing can send a touch yet. Open Gaming and press REPAIR THE BRIDGE.");
            return;
        }
        final Controls.C c2 = listLoad.get(i2);
        this.recoilTouchSig = BuildConfig.FLAVOR;
        syncRecoilTouch();
        final View view2 = this.recoilTouch;
        boolean z = view2 != null;
        setPanelStatus("Test pull running for 2 s: one finger at (" + c.cx + ", " + c.cy + ") pulls " + Controls.DIRS[Math.max(0, Math.min(2, c.p[3]))] + " by " + Math.min(c.r, Math.max(10, c.p[0])) + " px, again and again. " + TouchGate.info(this));
        if (z) {
            long jUptimeMillis = SystemClock.uptimeMillis();
            MotionEvent motionEventObtain = MotionEvent.obtain(jUptimeMillis, jUptimeMillis, 0, c2.cx, c2.cy, 0);
            try {
                view2.dispatchTouchEvent(motionEventObtain);
                motionEventObtain.recycle();
            } catch (Throwable th) {
                motionEventObtain.recycle();
                throw th;
            }
        } else {
            recoilFingerDown(i2, c2);
            Activator.log("Test pull: the circle's touch window is not armed (key trigger mode or no touch route), so the pull was started directly.");
        }
        final boolean z2 = z;
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda63
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$refreshRecoil$98(z2, view2, c2, i2);
            }
        }, 2000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshRecoil$98(boolean z, View view, Controls.C c, int i) {
        if (z && view.getParent() != null) {
            long jUptimeMillis = SystemClock.uptimeMillis();
            MotionEvent motionEventObtain = MotionEvent.obtain(jUptimeMillis, jUptimeMillis, 1, c.cx, c.cy, 0);
            try {
                view.dispatchTouchEvent(motionEventObtain);
                motionEventObtain.recycle();
            } catch (Throwable th) {
                motionEventObtain.recycle();
                throw th;
            }
        } else {
            recoilFingerUp(i);
        }
        setPanelStatus((z ? "Test pull (touch window) finished." : "Test pull (direct, window not armed) finished.") + " If the aim did not move in the game and the touch gate is not 0, set it to 0 on the Connection screen.");
    }

    private TextView statusText(String str) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextColor(-4339496);
        textView.setTextSize(11.0f);
        return textView;
    }

    private String shortQuality() {
        int iRecStep = HudService.recStep(this);
        if (iRecStep == 0) {
            return "Small 480p";
        }
        return iRecStep == 2 ? "Sharp 1080p" : "Balanced 720p";
    }

    private TextView smallText(String str) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextColor(-4339496);
        textView.setTextSize(11.0f);
        if (str != null && str.length() > 110) {
            textView.setVisibility(8);
        }
        return textView;
    }

    private String gamePkg() {
        String strGame = GameBoost.game(this);
        return strGame == null ? BuildConfig.FLAVOR : strGame;
    }

    private String mouseSummaryText() {
        String strGamePkg = gamePkg();
        if (strGamePkg.isEmpty()) {
            return "No game chosen in GAMING.";
        }
        int iInSpeed = GameBoost.inSpeed(this, strGamePkg);
        int iInNatural = GameBoost.inNatural(this, strGamePkg);
        String[] strArrSplit = GameBoost.mapLook(this, strGamePkg).split(",");
        String str = "phone default";
        String str2 = iInSpeed > 0 ? iInSpeed + " of 7" : "phone default";
        if (iInNatural >= 0) {
            str = iInNatural == 1 ? "on" : "off";
        }
        String str3 = "?";
        String str4 = strArrSplit.length > 3 ? strArrSplit[3] : "?";
        String str5 = strArrSplit.length > 2 ? strArrSplit[2] : "?";
        if (strArrSplit.length > 1) {
            str3 = strArrSplit[0] + "," + strArrSplit[1];
        }
        return "Game: " + strGamePkg + "\nPointer speed: " + str2 + "\nNatural scroll: " + str + "\nCamera sensitivity: " + str4 + "   area radius: " + str5 + " px, centre " + str3 + "\nKeys saved: " + GameBoost.mapCount(this, strGamePkg);
    }

    private void applyMouse(final String str) {
        final String strGamePkg = gamePkg();
        new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda86
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$applyMouse$101(strGamePkg, str);
            }
        }, "mouse-apply").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$applyMouse$101(String str, String str2) {
        String strApplyInput;
        String str3 = BuildConfig.FLAVOR;
        try {
            if (str.isEmpty()) {
                strApplyInput = BuildConfig.FLAVOR;
            } else {
                strApplyInput = GameBoost.applyInput(this, str);
                if (MappingBridge.running()) {
                    MappingBridge.push(this, str);
                }
            }
        } catch (Throwable th) {
            strApplyInput = "failed: " + th.getClass().getName() + " - " + th.getMessage();
        }
        String str4 = strApplyInput.isEmpty() ? BuildConfig.FLAVOR : ". Phone: " + strApplyInput;
        if (!MappingBridge.running()) {
            str3 = ". Bridge not running, so it applies when the bridge starts";
        }
        final String str5 = str2 + str4 + str3;
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda93
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$applyMouse$100(str5);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$applyMouse$100(String str) {
        setPanelStatus(str);
        if (this.mouseSummary != null) {
            this.mouseSummary.setText(mouseSummaryText());
        }
        refreshControls();
    }

    private LinearLayout stepRow(String str, final Runnable runnable, final Runnable runnable2) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        TextView textViewSmallText = smallText(str);
        textViewSmallText.setTextColor(-1);
        linearLayout.addView(textViewSmallText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button = new Button(this);
        button.setText("-");
        button.setAllCaps(false);
        styleButton(button, false);
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda137
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                runnable.run();
            }
        });
        Button button2 = new Button(this);
        button2.setText("+");
        button2.setAllCaps(false);
        styleButton(button2, false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda138
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                runnable2.run();
            }
        });
        linearLayout.addView(button, new LinearLayout.LayoutParams(dp(48), dp(40)));
        linearLayout.addView(button2, new LinearLayout.LayoutParams(dp(48), dp(40)));
        return linearLayout;
    }

    private void buildMouseSection() {
        String str;
        this.mouseToggle = new Button(this);
        this.mouseToggle.setAllCaps(false);
        this.mouseToggle.setTextSize(13.0f);
        styleButton(this.mouseToggle, false);
        this.mouseToggle.setText("Mouse and keyboard settings");
        this.content.addView(this.mouseToggle, new LinearLayout.LayoutParams(-1, -2));
        this.mouseBox = new LinearLayout(this);
        this.mouseBox.setOrientation(1);
        this.mouseBox.setVisibility(8);
        this.mouseSummary = statusText(mouseSummaryText());
        this.mouseBox.addView(this.mouseSummary);
        this.mouseBox.addView(stepRow("Pointer speed", new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildMouseSection$104();
            }
        }, new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildMouseSection$105();
            }
        }));
        this.mouseBox.addView(stepRow("Natural scroll (off / on / default)", new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildMouseSection$106();
            }
        }, new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildMouseSection$107();
            }
        }));
        this.mouseBox.addView(stepRow("Camera sensitivity", new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildMouseSection$108();
            }
        }, new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildMouseSection$109();
            }
        }));
        this.mouseBox.addView(stepRow("Camera area radius", new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda14
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildMouseSection$110();
            }
        }, new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$buildMouseSection$111();
            }
        }));
        final Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(12.0f);
        styleButton(button, false);
        button.setText("Movement smoothing: " + GameBoost.smooth(this) + "% (0 = raw, tap for the next step)");
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildMouseSection$112(button, view);
            }
        });
        this.mouseBox.addView(button, new LinearLayout.LayoutParams(-1, -2));
        final Button button2 = new Button(this);
        button2.setAllCaps(false);
        button2.setTextSize(12.0f);
        styleButton(button2, false);
        button2.setText("Aim sensitivity key: " + (GameBoost.aimHold(this) ? "drops while held, restores on release" : "switches on each press"));
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda17
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildMouseSection$113(button2, view);
            }
        });
        this.mouseBox.addView(button2, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout linearLayout = this.mouseBox;
        if (MappingBridge.running()) {
            str = "Smoothing and the aim key both run in the helper, which is connected now, so they are live.";
        } else {
            str = "Smoothing and the aim key both run in the helper, and the helper is not connected: these two do nothing until it is. Everything else on this page is the app's own.";
        }
        linearLayout.addView(smallText(str), new LinearLayout.LayoutParams(-1, -2));
        this.content.addView(this.mouseBox, new LinearLayout.LayoutParams(-1, -2));
        this.mouseToggle.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildMouseSection$114(view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMouseSection$104() {
        String strGamePkg = gamePkg();
        if (strGamePkg.isEmpty()) {
            setPanelStatus("Choose the game in GAMING first.");
            return;
        }
        int iInSpeed = GameBoost.inSpeed(this, strGamePkg) - 1;
        GameBoost.setInSpeed(this, strGamePkg, Math.max(0, iInSpeed));
        applyMouse("Pointer speed " + Math.max(0, iInSpeed) + (iInSpeed <= 0 ? " (0 = phone default)" : BuildConfig.FLAVOR));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMouseSection$105() {
        String strGamePkg = gamePkg();
        if (strGamePkg.isEmpty()) {
            setPanelStatus("Choose the game in GAMING first.");
            return;
        }
        int iInSpeed = GameBoost.inSpeed(this, strGamePkg) + 1;
        GameBoost.setInSpeed(this, strGamePkg, Math.min(7, iInSpeed));
        applyMouse("Pointer speed " + Math.min(7, iInSpeed));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMouseSection$106() {
        String str;
        String strGamePkg = gamePkg();
        if (strGamePkg.isEmpty()) {
            return;
        }
        int iInNatural = GameBoost.inNatural(this, strGamePkg);
        int i = iInNatural <= -1 ? 1 : iInNatural - 1;
        GameBoost.setInNatural(this, strGamePkg, i);
        if (i < 0) {
            str = "default";
        } else {
            str = i == 1 ? "on" : "off";
        }
        applyMouse("Natural scroll " + str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMouseSection$107() {
        String str;
        String strGamePkg = gamePkg();
        if (strGamePkg.isEmpty()) {
            return;
        }
        int iInNatural = GameBoost.inNatural(this, strGamePkg);
        int i = iInNatural >= 1 ? -1 : iInNatural + 1;
        GameBoost.setInNatural(this, strGamePkg, i);
        if (i < 0) {
            str = "default";
        } else {
            str = i == 1 ? "on" : "off";
        }
        applyMouse("Natural scroll " + str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMouseSection$108() {
        lookStep(0, -0.1f);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMouseSection$109() {
        lookStep(0, 0.1f);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMouseSection$110() {
        lookStep(-50, 0.0f);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMouseSection$111() {
        lookStep(50, 0.0f);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMouseSection$112(Button button, View view) {
        int iSmooth = GameBoost.smooth(this) + 10;
        if (iSmooth > 90) {
            iSmooth = 0;
        }
        GameBoost.setSmooth(this, iSmooth);
        button.setText("Movement smoothing: " + iSmooth + "% (0 = raw, tap for the next step)");
        MappingBridge.send("SMOOTH " + iSmooth);
        setPanelStatus(iSmooth == 0 ? "Movement smoothing off: the raw movement is sent." : "Movement smoothing " + iSmooth + "%: the helper damps the small fast moves before they become movement.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMouseSection$113(Button button, View view) {
        GameBoost.setAimHold(this, !GameBoost.aimHold(this));
        button.setText("Aim sensitivity key: " + (GameBoost.aimHold(this) ? "drops while held, restores on release" : "switches on each press"));
        MappingBridge.send("AIMHOLD " + (GameBoost.aimHold(this) ? 1 : 0));
        setPanelStatus("Aim sensitivity key: " + (GameBoost.aimHold(this) ? "hold" : "switch"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMouseSection$114(View view) {
        boolean z = this.mouseBox.getVisibility() != 0;
        this.mouseBox.setVisibility(z ? 0 : 8);
        if (z) {
            this.mouseSummary.setText(mouseSummaryText());
            if (this.ctrlBox != null && this.ctrlBox.getVisibility() != 0) {
                this.ctrlBox.setVisibility(0);
            }
            refreshControls();
        }
    }

    private void lookStep(int i, float f) {
        float f2;
        String strGamePkg = gamePkg();
        if (strGamePkg.isEmpty()) {
            setPanelStatus("Choose the game in GAMING first.");
            return;
        }
        String[] strArrSplit = GameBoost.mapLook(this, strGamePkg).split(",");
        int i2 = 540;
        int i3 = 1200;
        int i4 = 300;
        try {
            i2 = Integer.parseInt(strArrSplit[0].trim());
            i3 = Integer.parseInt(strArrSplit[1].trim());
            i4 = Integer.parseInt(strArrSplit[2].trim());
            f2 = Float.parseFloat(strArrSplit[3].trim());
        } catch (Throwable th) {
            Trace.swallow("lookStep", th);
            f2 = 1.2f;
        }
        int iMax = Math.max(100, Math.min(900, i4 + i));
        float fMax = Math.max(0.2f, Math.min(5.0f, Math.round((f2 + f) * 10.0f) / 10.0f));
        GameBoost.setMapLook(this, strGamePkg, i2, i3, iMax, fMax);
        applyMouse("Camera sensitivity " + fMax + ", radius " + iMax);
    }

    private List<String> myApps() {
        ArrayList arrayList = new ArrayList();
        for (String str : getSharedPreferences("drawer", 0).getString("apps", BuildConfig.FLAVOR).split("\n")) {
            if (!str.trim().isEmpty() && !arrayList.contains(str.trim())) {
                arrayList.add(str.trim());
            }
        }
        return arrayList;
    }

    private void saveApps(List<String> list) {
        getSharedPreferences("drawer", 0).edit().putString("apps", TextUtils.join("\n", list)).commit();
    }

    private String appLabel(String str) {
        try {
            return String.valueOf(getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(str, 0)));
        } catch (Throwable th) {
            return str;
        }
    }

    private void buildAppsSection() {
        this.appsToggle = new Button(this);
        this.appsToggle.setAllCaps(false);
        this.appsToggle.setTextSize(13.0f);
        styleButton(this.appsToggle, false);
        this.appsToggle.setText("My apps (add, remove, stop)");
        this.content.addView(this.appsToggle, new LinearLayout.LayoutParams(-1, -2));
        this.appsBox = new LinearLayout(this);
        this.appsBox.setOrientation(1);
        this.appsBox.setVisibility(8);
        Button button = new Button(this);
        button.setText("Add an app");
        button.setAllCaps(false);
        button.setTextSize(12.0f);
        styleButton(button, true);
        final Button button2 = new Button(this);
        button2.setAllCaps(false);
        button2.setTextSize(12.0f);
        styleButton(button2, false);
        button2.setText("List: apps with an icon");
        this.pickList = new LinearLayout(this);
        this.pickList.setOrientation(1);
        final ScrollView scrollView = new ScrollView(this);
        scrollView.addView(this.pickList);
        scrollView.setVisibility(8);
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildAppsSection$115(scrollView, view);
            }
        });
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildAppsSection$116(button2, scrollView, view);
            }
        });
        this.appsBox.addView(button, new LinearLayout.LayoutParams(-1, -2));
        this.appsBox.addView(button2, new LinearLayout.LayoutParams(-1, -2));
        this.appsBox.addView(scrollView, new LinearLayout.LayoutParams(-1, dp(170)));
        this.appsList = new LinearLayout(this);
        this.appsList.setOrientation(1);
        this.appsBox.addView(this.appsList);
        Button button3 = new Button(this);
        button3.setText("Stop the app in front");
        button3.setAllCaps(false);
        button3.setTextSize(12.0f);
        styleButton(button3, false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildAppsSection$117(view);
            }
        });
        this.appsBox.addView(button3, new LinearLayout.LayoutParams(-1, -2));
        this.content.addView(this.appsBox, new LinearLayout.LayoutParams(-1, -2));
        this.appsToggle.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$buildAppsSection$118(view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAppsSection$115(ScrollView scrollView, View view) {
        boolean z = scrollView.getVisibility() != 0;
        scrollView.setVisibility(z ? 0 : 8);
        if (z) {
            fillPicker();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAppsSection$116(Button button, ScrollView scrollView, View view) {
        this.pickSystem = !this.pickSystem;
        button.setText(this.pickSystem ? "List: ALL packages, system too" : "List: apps with an icon");
        if (scrollView.getVisibility() == 0) {
            fillPicker();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAppsSection$117(View view) {
        stopApp(this.frontPkg == null ? BuildConfig.FLAVOR : this.frontPkg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAppsSection$118(View view) {
        boolean z = this.appsBox.getVisibility() != 0;
        this.appsBox.setVisibility(z ? 0 : 8);
        if (z) {
            refreshApps();
        }
    }

    private void fillPicker() {
        this.pickList.removeAllViews();
        this.pickList.addView(smallText("Loading ..."));
        new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda130
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$fillPicker$122();
            }
        }, "app-picker").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fillPicker$122() {
        final ArrayList arrayList = new ArrayList();
        try {
            PackageManager packageManager = getPackageManager();
            HashSet hashSet = new HashSet();
            if (this.pickSystem) {
                for (ApplicationInfo applicationInfo : packageManager.getInstalledApplications(0)) {
                    if (hashSet.add(applicationInfo.packageName)) {
                        arrayList.add(new String[]{String.valueOf(packageManager.getApplicationLabel(applicationInfo)), applicationInfo.packageName});
                    }
                }
            } else {
                for (ResolveInfo resolveInfo : packageManager.queryIntentActivities(new Intent("android.intent.action.MAIN").addCategory("android.intent.category.LAUNCHER"), 0)) {
                    if (hashSet.add(resolveInfo.activityInfo.packageName)) {
                        arrayList.add(new String[]{String.valueOf(resolveInfo.loadLabel(packageManager)), resolveInfo.activityInfo.packageName});
                    }
                }
            }
            Collections.sort(arrayList, new Comparator() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda84
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return ((String[]) obj)[0].compareToIgnoreCase(((String[]) obj2)[0]);
                }
            });
        } catch (Throwable th) {
            arrayList.clear();
            arrayList.add(new String[]{"Could not list apps: " + th.getClass().getSimpleName(), BuildConfig.FLAVOR});
        }
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda85
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$fillPicker$121(arrayList);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fillPicker$121(ArrayList arrayList) {
        String str;
        this.pickList.removeAllViews();
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            final String[] strArr = (String[]) it.next();
            TextView textView = new TextView(this);
            String str2 = strArr[0];
            if (this.pickSystem) {
                str = "\n" + strArr[1];
            } else {
                str = BuildConfig.FLAVOR;
            }
            textView.setText(str2 + str);
            textView.setTextColor(-1);
            textView.setTextSize(12.0f);
            textView.setPadding(dp(4), dp(8), dp(4), dp(8));
            if (!strArr[1].isEmpty()) {
                textView.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda50
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        FpsOverlayService.this.lambda$fillPicker$120(strArr, view);
                    }
                });
            }
            this.pickList.addView(textView);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fillPicker$120(String[] strArr, View view) {
        List<String> listMyApps = myApps();
        if (listMyApps.contains(strArr[1])) {
            setPanelStatus(strArr[0] + " is already in the list.");
            return;
        }
        listMyApps.add(strArr[1]);
        saveApps(listMyApps);
        setPanelStatus("Added " + strArr[0] + " (" + strArr[1] + "). List now has " + myApps().size() + ".");
        refreshApps();
    }

    private void refreshApps() {
        if (this.appsList == null) {
            return;
        }
        this.appsList.removeAllViews();
        List<String> listMyApps = myApps();
        if (listMyApps.isEmpty()) {
            this.appsList.addView(smallText("Your list is empty. Press Add an app."));
            return;
        }
        for (final String str : listMyApps) {
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(0);
            linearLayout.setGravity(16);
            TextView textView = new TextView(this);
            textView.setText(appLabel(str));
            textView.setTextColor(-1);
            textView.setTextSize(12.0f);
            linearLayout.addView(textView, new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button button = new Button(this);
            button.setText("Stop");
            button.setAllCaps(false);
            button.setTextSize(11.0f);
            styleButton(button, false);
            button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda110
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshApps$123(str, view);
                }
            });
            TextView textView2 = new TextView(this);
            textView2.setText("✕");
            textView2.setTextColor(-30070);
            textView2.setTextSize(18.0f);
            textView2.setGravity(17);
            textView2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda111
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$refreshApps$124(str, view);
                }
            });
            linearLayout.addView(button, new LinearLayout.LayoutParams(dp(64), dp(40)));
            linearLayout.addView(textView2, new LinearLayout.LayoutParams(dp(36), dp(36)));
            this.appsList.addView(linearLayout);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshApps$123(String str, View view) {
        stopApp(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshApps$124(String str, View view) {
        List<String> listMyApps = myApps();
        listMyApps.remove(str);
        saveApps(listMyApps);
        setPanelStatus("Removed " + appLabel(str) + " from the list (the app itself is untouched).");
        refreshApps();
    }

    private void stopApp(final String str) {
        if (str == null || str.isEmpty()) {
            setPanelStatus("No app to stop (nothing is in front, or this is the launcher).");
        } else {
            setPanelStatus("Stopping " + str + " ...");
            new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda96
                @Override // java.lang.Runnable
                public final void run() {
                    FpsOverlayService.this.lambda$stopApp$125(str);
                }
            }, "stop-app").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$stopApp$125(String str) {
        String str2;
        String str3 = BuildConfig.FLAVOR;
        try {
            AdbManager adbManager = Adb.get(this);
            if (Shell.ready(adbManager)) {
                String strRun = Shell.run(adbManager, "am force-stop " + str + "; echo \"[exit=$?]\"", 15000L);
                sleep(500L);
                String strRun2 = Shell.run(adbManager, "pidof " + str + "; echo \"[exit=$?]\"", 8000L);
                String strTrim = strRun2 == null ? BuildConfig.FLAVOR : strRun2.replaceAll("\\[exit=\\d+\\]", BuildConfig.FLAVOR).trim();
                str2 = "force-stop " + str + ": " + (strRun == null ? "no answer" : strRun.trim().replace('\n', ' ')) + "\nRead back: " + (strTrim.isEmpty() ? "no process is running now" : "STILL RUNNING, pid " + strTrim + " (Android restarted it or refused)");
            } else {
                str2 = "No shell: " + (Adb.lastError == null ? "no adb and no Shizuku" : Adb.lastError);
            }
        } catch (Throwable th) {
            String name = th.getClass().getName();
            if (th.getMessage() != null) {
                str3 = " - " + th.getMessage();
            }
            str2 = "force-stop failed: " + name + str3;
        }
        try {
            Activator.log("Drawer: " + str2.replace('\n', ' '));
        } catch (Throwable th2) {
            Trace.swallow("stopApp.log", th2);
        }
        setPanelStatus(str2);
    }

    private void addPanelButton(String str, final String str2) {
        Button button = new Button(this);
        button.setText(str);
        button.setAllCaps(false);
        button.setTextSize(13.0f);
        styleButton(button, false);
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda48
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$addPanelButton$126(str2, view);
            }
        });
        this.content.addView(button, new LinearLayout.LayoutParams(-1, -2));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addPanelButton$126(String str, View view) {
        runAction(str);
    }

    private void styleButton(Button button, boolean z) {
        button.setTextColor(-1);
        button.setBackground(glass(12, z ? 1429782008 : 872415231, z ? 859356664 : 587202559, z ? -2009547272 : 872415231));
        button.setStateListAnimator(null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showScrim(float f) {
        try {
            if (this.scrim == null) {
                this.scrim = new View(this);
                this.scrim.setBackgroundColor(-16777216);
                this.scrimLp = new WindowManager.LayoutParams(-1, -1, 2038, 808 | (this.pullHolding ? 16 : 0), -3);
                this.scrim.setOnTouchListener(new View.OnTouchListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda95
                    @Override // android.view.View.OnTouchListener
                    public final boolean onTouch(View view, MotionEvent motionEvent) {
                        return FpsOverlayService.this.lambda$showScrim$127(view, motionEvent);
                    }
                });
            }
            if (this.scrim.getParent() == null) {
                this.wm.addView(this.scrim, this.scrimLp);
            }
            this.scrim.setAlpha(Math.max(0.0f, Math.min(1.0f, f)) * 0.45f);
        } catch (Throwable th) {
            Trace.swallow("scrim.show", th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$showScrim$127(View view, MotionEvent motionEvent) {
        if (motionEvent.getActionMasked() != 0) {
            return true;
        }
        hidePanel();
        return true;
    }

    private void hideScrim() {
        try {
            if (this.scrim == null || this.scrim.getParent() == null) {
                return;
            }
            this.wm.removeView(this.scrim);
        } catch (Throwable th) {
            Trace.swallow("scrim.hide", th);
        }
    }

    private void scrimTouchable(boolean z) {
        try {
            if (this.scrim != null && this.scrimLp != null && this.scrim.getParent() != null) {
                if (z) {
                    this.scrimLp.flags &= -17;
                } else {
                    this.scrimLp.flags |= 16;
                }
                this.wm.updateViewLayout(this.scrim, this.scrimLp);
            }
        } catch (Throwable th) {
            Trace.swallow("scrim.touch", th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showPanelNoAnim() {
        showScrim(0.0f);
        try {
            if (this.ctrlBox != null && this.ctrlBox.getVisibility() == 0) {
                refreshControls();
            }
        } catch (Throwable th) {
            Trace.swallow("FpsOverlayService.keys", th);
        }
        try {
            if (this.panel.getParent() == null) {
                this.wm.addView(this.panel, this.panelLp);
            }
        } catch (Throwable th2) {
            Activator.log("Drawer could not open: " + th2.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showPanel() {
        if (this.panel == null) {
            return;
        }
        this.panel.setTranslationX(drawerOffX());
        showPanelNoAnim();
        slideIn();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void slideIn() {
        if (this.panel == null) {
            return;
        }
        this.panelOpen = true;
        this.panelOpenedAt = System.currentTimeMillis();
        this.panel.animate().cancel();
        this.panel.animate().translationX(0.0f).setDuration(260L).setInterpolator(new DecelerateInterpolator(1.6f)).start();
        try {
            showScrim(1.0f);
            if (this.scrim != null) {
                this.scrim.setAlpha(0.0f);
                this.scrim.animate().alpha(0.45f).setDuration(200L).start();
            }
        } catch (Throwable th) {
            Trace.swallow("scrim.in", th);
        }
        if (this.tab != null) {
            this.tab.setText(BuildConfig.FLAVOR);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void slideOut() {
        if (this.panel == null || this.panel.getParent() == null) {
            this.panelOpen = false;
            return;
        }
        this.panelOpen = false;
        if (this.tab != null) {
            this.tab.setText(BuildConfig.FLAVOR);
        }
        this.panel.animate().cancel();
        this.panel.animate().translationX(drawerOffX()).setDuration(200L).setInterpolator(new DecelerateInterpolator()).withEndAction(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda94
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$slideOut$128();
            }
        }).start();
        try {
            if (this.scrim != null) {
                this.scrim.animate().alpha(0.0f).setDuration(180L).start();
            }
        } catch (Throwable th) {
            Trace.swallow("scrim.out", th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$slideOut$128() {
        try {
            if (!this.panelOpen && this.panel.getParent() != null) {
                this.wm.removeView(this.panel);
            }
        } catch (Throwable th) {
            Trace.swallow("FpsOverlayService:369", th);
        }
        hideScrim();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void hidePanel() {
        slideOut();
    }

    private void hidePanelNow() {
        this.panelOpen = false;
        if (this.pullHolding) {
            this.pullHolding = false;
            if (this.holdPullIdx >= 0 && MappingBridge.running()) {
                MappingBridge.recoil(index2(this.holdPullIdx), false);
            }
            this.holdPullIdx = -1;
            stopPull();
        }
        hideScrim();
        try {
            if (this.panel != null) {
                this.panel.animate().cancel();
                if (this.panel.getParent() != null) {
                    this.wm.removeView(this.panel);
                }
            }
        } catch (Throwable th) {
            Trace.swallow("FpsOverlayService:376", th);
        }
    }

    private void stepRecQuality(int i) {
        String str;
        HudService.setRecStep(this, HudService.recStep(this) + i);
        if (this.recQualityTv != null) {
            this.recQualityTv.setText("Quality: " + shortQuality());
        }
        updateRecUi();
        if (HudService.RECORDING) {
            str = "Quality for the next recording: " + HudService.REC_NAMES[HudService.recStep(this)] + ". This one keeps its own.";
        } else {
            str = "Recording quality: " + HudService.REC_NAMES[HudService.recStep(this)] + ".";
        }
        setPanelStatus(str);
    }

    private void updateRecUi() {
        if (this.recBtn != null) {
            this.recBtn.setText(HudService.recBtnText());
        }
        if (this.recNote != null) {
            this.recNote.setText(HudService.recStatus() + "\n" + HudService.recLine(this));
        }
    }

    private void toggleCounterMode() {
        boolean zFloatingToo = floatingToo(this);
        getSharedPreferences(CHANNEL, 0).edit().putBoolean("floating", !zFloatingToo).commit();
        try {
            if (zFloatingToo) {
                if (this.view != null && this.view.getParent() != null) {
                    this.wm.removeView(this.view);
                }
            } else if (this.view != null && this.view.getParent() == null) {
                this.wm.addView(this.view, this.lp);
            }
            this.modeBtn.setText(!zFloatingToo ? "Counter: in the panel and outside" : "Counter: in the panel only");
            setPanelStatus(!zFloatingToo ? "The counter shows in the panel and floats on screen." : "The counter shows only inside this panel.");
        } catch (Throwable th) {
            setPanelStatus("Could not change the counter: " + th.getClass().getSimpleName());
        }
    }

    private void autoAimCheck() {
        try {
            if (MappingBridge.running() && !MappingBridge.aimTestActive()) {
                MappingBridge.aimTestBegin();
                MappingBridge.touchTest();
                startAimPoll();
                Activator.log("Fire circle armed: the touchscreen read is being checked on its own for 20 s. The answer stays on the AIM HOLD card.");
            }
        } catch (Throwable th) {
            Trace.swallow("aim.auto", th);
        }
    }

    private void stopAimPoll() {
        if (this.aimPoll != null) {
            try {
                this.ui.removeCallbacks(this.aimPoll);
            } catch (Throwable th) {
                Trace.swallow("aimtest.stop", th);
            }
            this.aimPoll = null;
        }
    }

    private void startAimPoll() {
        stopAimPoll();
        final long jCurrentTimeMillis = System.currentTimeMillis() + 20000;
        this.aimPoll = new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService.7
            @Override // java.lang.Runnable
            public void run() {
                try {
                    if (FpsOverlayService.this.aimTestTv == null) {
                        FpsOverlayService.this.aimPoll = null;
                        return;
                    }
                    int i = -13047648;
                    if (System.currentTimeMillis() >= jCurrentTimeMillis) {
                        String strAimVerdict = MappingBridge.aimVerdict();
                        if (!"yes".equals(MappingBridge.aimRange)) {
                            strAimVerdict = strAimVerdict + "\nUse PULL above: it needs no touchscreen read.";
                        }
                        FpsOverlayService.this.aimLastVerdict = strAimVerdict;
                        FpsOverlayService.this.aimTestTv.setText(strAimVerdict);
                        TextView textView = FpsOverlayService.this.aimTestTv;
                        if (!strAimVerdict.startsWith("Verdict: everything")) {
                            i = -14249;
                        }
                        textView.setTextColor(i);
                        MappingBridge.aimTestEnd();
                        FpsOverlayService.this.setPanelStatus(strAimVerdict);
                        FpsOverlayService.this.aimPoll = null;
                        return;
                    }
                    FpsOverlayService.this.aimTestTv.setText(MappingBridge.aimSentence());
                    TextView textView2 = FpsOverlayService.this.aimTestTv;
                    if (!"sent".equals(MappingBridge.aimPull)) {
                        if ("no".equals(MappingBridge.aimRange) || "refused".equals(MappingBridge.aimPull) || "failed".equals(MappingBridge.aimPull)) {
                            i = -38037;
                        } else {
                            i = -1;
                        }
                    }
                    textView2.setTextColor(i);
                    FpsOverlayService.this.ui.postDelayed(this, 250L);
                } catch (Throwable th) {
                    Trace.swallow("aimtest.poll", th);
                    FpsOverlayService.this.aimPoll = null;
                }
            }
        };
        this.ui.post(this.aimPoll);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setPanelStatus(final String str) {
        if (this.panelStatus == null) {
            return;
        }
        this.panelStatus.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda34
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$setPanelStatus$129(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setPanelStatus$129(String str) {
        try {
            this.panelStatus.setText(str);
        } catch (Throwable th) {
            Trace.swallow("FpsOverlayService:392", th);
        }
    }

    private void runAction(final String str) {
        if ("stop".equals(str)) {
            stopSelf();
            return;
        }
        final boolean z = "cache".equals(str) || "ram".equals(str) || "close".equals(str) || "opt".equals(str);
        if (z) {
            hidePanel();
            Rocket.show(this, cleaningLabel(str));
        }
        setPanelStatus("Working ...");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda132
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$runAction$131(str, z);
            }
        }, "drawer-" + str).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAction$131(String str, boolean z) {
        String strTrim;
        String str2 = BuildConfig.FLAVOR;
        try {
            AdbManager adbManager = Adb.get(this);
            if (!Shell.ready(adbManager)) {
                strTrim = "No adb connection: " + (Adb.lastError == null ? "unknown reason" : Adb.lastError);
            } else if ("cache".equals(str)) {
                long jAvailMb = availMb();
                String strRun = Adb.run(this, GameBoost.clearCacheCmd());
                strTrim = "App caches trimmed (no app lost its data)." + ((strRun == null || strRun.trim().isEmpty()) ? BuildConfig.FLAVOR : "\nThe phone said: " + strRun) + "\nFree RAM: " + jAvailMb + " MB, then " + availMb() + " MB";
            } else if ("ram".equals(str)) {
                long jAvailMb2 = availMb();
                String strRun2 = Adb.run(this, GameBoost.closeBackgroundCmd());
                sleep(1200L);
                strTrim = "Android closed the background apps it could close safely." + ((strRun2 == null || strRun2.trim().isEmpty()) ? BuildConfig.FLAVOR : "\nIt said: " + strRun2) + "\nFree RAM: " + jAvailMb2 + " MB, then " + availMb() + " MB";
            } else if (!"close".equals(str)) {
                if ("proof".equals(str)) {
                    String strFpsProof = GameBoost.fpsProof(adbManager, GameBoost.game(this));
                    try {
                        for (String str3 : strFpsProof.split("\n")) {
                            Activator.log(str3);
                        }
                        final String strFpsProofF = strFpsProof;
                        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda88
                            @Override // java.lang.Runnable
                            public final void run() {
                                FpsOverlayService.this.lambda$runAction$130(strFpsProofF);
                            }
                        });
                    } catch (Throwable th) {
                        Trace.swallow("proof", th);
                    }
                    int iIndexOf = strFpsProof.indexOf("=== RESULT ===");
                    if (iIndexOf >= 0) {
                        strFpsProof = strFpsProof.substring(iIndexOf);
                    }
                    strTrim = "Copied the full report.\n" + strFpsProof;
                } else if ("cpu".equals(str)) {
                    strTrim = Cpu.sample(this, adbManager);
                } else if ("opt".equals(str)) {
                    strTrim = Cpu.optimize(this, adbManager);
                } else if ("display".equals(str)) {
                    String strRestoreAll = DisplayTweaks.restoreAll(adbManager, this);
                    if (!DisplayTweaks.modified(this)) {
                        GameBoost.setDres(this, 100);
                    }
                    strTrim = (strRestoreAll == null || strRestoreAll.trim().isEmpty()) ? "The screen is back to normal." : strRestoreAll.trim();
                } else {
                    strTrim = "Unknown action.";
                }
            } else {
                List<String> listStopCmds = GameBoost.stopCmds(this);
                if (listStopCmds.isEmpty()) {
                    strTrim = "No apps chosen. Pick them in GAMING > Background apps first, or use Free RAM.";
                } else {
                    StringBuilder sb = new StringBuilder();
                    for (String str4 : listStopCmds) {
                        String strRun3 = Adb.run(this, str4);
                        sb.append(str4.startsWith("am kill-all") ? "Android's own safe close" : str4.replace("am force-stop ", "Closed ")).append(": ").append(strRun3 == null ? "no connection" : strRun3.trim().isEmpty() ? "done" : strRun3.trim()).append('\n');
                    }
                    strTrim = sb.toString().trim();
                }
            }
        } catch (Throwable th2) {
            String simpleName = th2.getClass().getSimpleName();
            if (th2.getMessage() != null) {
                str2 = ": " + th2.getMessage();
            }
            strTrim = "Failed: " + simpleName + str2;
        }
        if (z) {
            Activator.log("Cleaning (" + str + ") from the drawer: " + strTrim.replace('\n', ' '));
            Rocket.finish(shortLine(strTrim));
        }
        setPanelStatus(strTrim);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAction$130(String str) {
        try {
            ((ClipboardManager) getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText("frame counter test", str));
        } catch (Throwable th) {
            Activator.log("Clipboard refused: " + th.getClass().getSimpleName());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: launchGame, reason: merged with bridge method [inline-methods] */
    public void lambda$onStartCommand0$0(final String str) {
        if (str == null || str.isEmpty()) {
            Activator.log("Launch: no game was named.");
            return;
        }
        long jAvailMb = availMb();
        StringBuilder sb = new StringBuilder();
        AdbManager adbManager = Adb.get(this);
        this.launchedAt = System.currentTimeMillis();
        this.seenFront = false;
        this.leaveChecks = 0;
        Activator.log("Opening " + str + " ...");
        if (!Shell.ready(adbManager)) {
            sb.append("Launch steps not run: ").append(Adb.lastError);
        } else {
            Activator.log(GameBoost.launchSummary(this, str));
            String strEnsure = MappingBridge.ensure(this, 25000L);
            sb.append(strEnsure.isEmpty() ? "Helper: up.\n" : "Helper: " + strEnsure + "\n");
            if (!strEnsure.isEmpty()) {
                setPanelStatus(strEnsure);
            }
            if (GameBoost.cleanLaunch(this)) {
                sb.append("Clean launch: nothing was changed.\n");
            } else {
                sb.append("Screen: ").append(DisplayTweaks.applyProfile(adbManager, this, GameBoost.launchDres(this, str), GameBoost.launchDden(this, str))).append('\n');
                sb.append(GameBoost.gameMode(this) ? GameBoost.closeEverythingElse(adbManager, this, str) : "Game mode: off.").append('\n');
                String strRunLaunch = GameBoost.runLaunch(this, adbManager, str);
                if (strRunLaunch.isEmpty()) {
                    strRunLaunch = "Game launch actions: none switched on.";
                }
                sb.append(strRunLaunch).append('\n');
                sb.append(GameBoost.hzBoost(this, adbManager)).append('\n');
            }
            sb.append("Free RAM ").append(jAvailMb).append(" -> ").append(availMb()).append(" MB");
        }
        if (GameBoost.dndAuto(this) && !GameBoost.cleanLaunch(this)) {
            sb.append("\nDo Not Disturb: ").append(GameBoost.dndBegin(this));
        } else {
            sb.append("\nDo Not Disturb: off for launch (switch is off).");
        }
        GameBoost.setSession(this, str);
        GameBoost.setLaunchDone(this, str);
        this.restoredFor = null;
        Activator.log("Before " + str + ": " + sb.toString().replace('\n', ' '));
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda87
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$launchGame$132(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$launchGame$132(String str) {
        String str2;
        try {
            Intent launchIntentForPackage = getPackageManager().getLaunchIntentForPackage(str);
            if (launchIntentForPackage == null) {
                Activator.log("Could not open " + str + ": it has no screen that can be opened.");
                return;
            }
            launchIntentForPackage.addFlags(268435456);
            startActivity(launchIntentForPackage);
            Activator.log("Opened " + str + ".");
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str2 = BuildConfig.FLAVOR;
            } else {
                str2 = " - " + th.getMessage();
            }
            Activator.log("Could not open " + str + ": " + simpleName + str2);
        }
    }

    private long availMb() {
        try {
            ActivityManager activityManager = (ActivityManager) getSystemService("activity");
            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
            activityManager.getMemoryInfo(memoryInfo);
            return memoryInfo.availMem / 1048576;
        } catch (Throwable th) {
            return -1L;
        }
    }

    private void updateStrip() {
        String str;
        String str2;
        if (this.editStrip == null) {
            return;
        }
        String strGame = GameBoost.game(this);
        if (this.selIdx >= 0 && this.selIdx < this.ctrlData.size()) {
            str = Controls.SHORT[this.ctrlData.get(this.selIdx).type] + " " + Controls.keysText(this.ctrlData.get(this.selIdx));
        } else {
            str = "none";
        }
        TextView textView = this.editStrip;
        String strLabel = (strGame == null || strGame.isEmpty()) ? "no app" : Profiles.label(this, strGame);
        int iActivePage = Controls.activePage(this, strGame) + 1;
        int iPageCount = Controls.pageCount(this, strGame);
        int size = this.ctrlData.size();
        String str3 = this.ctrlData.size() == 1 ? " control" : " controls";
        String str4 = MappingBridge.running() ? "on" : "off";
        if (strGame == null || strGame.isEmpty()) {
            str2 = BuildConfig.FLAVOR;
        } else {
            str2 = "  |  look " + GameBoost.mapLook(this, strGame).replace(",", "/");
        }
        textView.setText(strLabel + "  |  config " + iActivePage + "/" + iPageCount + "  |  " + size + str3 + "  |  sel: " + str + "  |  bridge " + str4 + str2);
    }

    private void startControlsEditor(int i, int i2) {
        int i3;
        int i4 = i;
        if (this.editView != null) {
            try {
                if (this.editView.getParent() != null) {
                    this.wm.removeView(this.editView);
                }
            } catch (Throwable th) {
                Trace.swallow("editor.stale", th);
            }
            this.editView = null;
            this.editCanvas = null;
            this.editHint = null;
            Activator.log("The control editor was already open; it was closed and opened again.");
        }
        if (!Settings.canDrawOverlays(this)) {
            setPanelStatus("The editor needs the display over other apps permission.");
            say("The editor was not opened: display over other apps is not allowed.");
            return;
        }
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            setPanelStatus("Choose the game in GAMING first.");
            say("The editor was not opened: no game is chosen in GAMING.");
            return;
        }
        this.ctrlData = Controls.load(this, strGame);
        if (i4 < 0 || i4 >= this.ctrlData.size()) {
            i4 = -1;
        }
        this.selIdx = i4;
        this.dragIdx = -1;
        this.binding = false;
        this.bindSlot = 0;
        if (i2 >= 0) {
            this.newType = i2;
        }
        installKeySink();
        this.editView = new FrameLayout(this);
        this.editView.setBackgroundColor(1711276032);
        this.editCanvas = new View(this) { // from class: com.tb.factoryreset.FpsOverlayService.8
            @Override // android.view.View
            protected void onDraw(Canvas canvas) {
                FpsOverlayService.this.drawControls(canvas);
            }
        };
        this.editCanvas.setOnTouchListener(new View.OnTouchListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda22
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return FpsOverlayService.this.lambda$startControlsEditor$133(view, motionEvent);
            }
        });
        this.editView.addView(this.editCanvas, new FrameLayout.LayoutParams(-1, -1));
        this.editHint = new TextView(this);
        this.editHint.setTextColor(-1);
        this.editHint.setTextSize(13.0f);
        this.editHint.setBackgroundColor(-872415232);
        this.editHint.setPadding(dp(12), dp(8), dp(12), dp(8));
        if (this.selIdx >= 0 && this.selIdx < this.ctrlData.size() && i2 >= 0) {
            Controls.C c = this.ctrlData.get(this.selIdx);
            this.editHint.setText(Controls.SHORT[c.type] + " placed at (" + c.cx + "," + c.cy + "). Drag it where you want it, Size - / + for its size, then Bind a key.");
        } else {
            this.editHint.setText(Controls.WHAT[this.newType] + "  Pick a type, Add, drag it where you want it, then Bind a key.");
        }
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2);
        layoutParams.gravity = 8388659;
        layoutParams.topMargin = dp(20);
        layoutParams.leftMargin = dp(12);
        this.editView.addView(this.editHint, layoutParams);
        this.editStrip = new TextView(this);
        this.editStrip.setTextColor(-6311740);
        this.editStrip.setTextSize(10.0f);
        this.editStrip.setBackgroundColor(-872415232);
        this.editStrip.setPadding(dp(8), dp(4), dp(8), dp(4));
        FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(-2, -2);
        layoutParams2.gravity = 8388661;
        layoutParams2.topMargin = dp(20);
        layoutParams2.rightMargin = dp(12);
        this.editView.addView(this.editStrip, layoutParams2);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setBackgroundColor(-872415232);
        linearLayout.setPadding(dp(6), dp(6), dp(6), dp(6));
        this.ctrlTypeBtn = new Button(this);
        this.ctrlTypeBtn.setAllCaps(false);
        this.ctrlTypeBtn.setTextSize(11.0f);
        this.ctrlTypeBtn.setText("New: " + Controls.NAMES[this.newType]);
        this.ctrlTypeBtn.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda25
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$startControlsEditor$134(view);
            }
        });
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(11.0f);
        button.setText("Add");
        button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda26
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$startControlsEditor$135(view);
            }
        });
        Button button2 = new Button(this);
        button2.setAllCaps(false);
        button2.setTextSize(11.0f);
        button2.setText("Bind a key");
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda27
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$startControlsEditor$136(view);
            }
        });
        Button button3 = new Button(this);
        button3.setAllCaps(false);
        button3.setTextSize(11.0f);
        button3.setText("Size -");
        button3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda28
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$startControlsEditor$137(view);
            }
        });
        Button button4 = new Button(this);
        button4.setAllCaps(false);
        button4.setTextSize(11.0f);
        button4.setText("Size +");
        button4.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda29
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$startControlsEditor$138(view);
            }
        });
        Button button5 = new Button(this);
        button5.setAllCaps(false);
        button5.setTextSize(11.0f);
        button5.setText("Delete");
        button5.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda30
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$startControlsEditor$139(view);
            }
        });
        Button button6 = new Button(this);
        button6.setAllCaps(false);
        button6.setTextSize(11.0f);
        button6.setText("Look area");
        button6.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda31
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$startControlsEditor$140(view);
            }
        });
        Button button7 = new Button(this);
        button7.setAllCaps(false);
        button7.setTextSize(11.0f);
        button7.setText("Done");
        button7.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda32
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$startControlsEditor$141(view);
            }
        });
        final LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setBackgroundColor(-435285223);
        linearLayout2.setPadding(dp(8), dp(8), dp(8), dp(8));
        linearLayout2.setVisibility(8);
        int i5 = 0;
        while (i5 < 2) {
            LinearLayout linearLayout3 = new LinearLayout(this);
            linearLayout3.setOrientation(0);
            int i6 = 0;
            while (i6 < 3 && (i3 = (i5 * 3) + i6) < Controls.NAMES.length) {
                Button button8 = new Button(this);
                button8.setAllCaps(false);
                button8.setTextSize(11.0f);
                String str = strGame;
                button8.setText(Controls.SHORT[i3] + "\n" + Controls.NAMES[i3].split(" ")[0]);
                button8.setBackgroundColor(-14866637);
                button8.setTextColor(-1);
                final int i3F = i3;
                button8.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda33
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        FpsOverlayService.this.lambda$startControlsEditor$142(i3F, linearLayout2, view);
                    }
                });
                LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, dp(56), 1.0f);
                layoutParams3.setMargins(dp(3), dp(3), dp(3), dp(3));
                linearLayout3.addView(button8, layoutParams3);
                i6++;
                button7 = button7;
                i5 = i5;
                strGame = str;
            }
            linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(-1, -2));
            i5++;
            button7 = button7;
            strGame = strGame;
        }
        String str2 = strGame;
        Button button9 = button7;
        final LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(1);
        linearLayout4.setBackgroundColor(-435285223);
        linearLayout4.setPadding(dp(8), dp(8), dp(8), dp(8));
        linearLayout4.setVisibility(8);
        LinearLayout linearLayout5 = new LinearLayout(this);
        linearLayout5.setOrientation(1);
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(linearLayout5);
        linearLayout4.addView(scrollView, new LinearLayout.LayoutParams(-1, dp(210)));
        this.drawSheet = new AnonymousClass9(linearLayout5);
        Button button10 = new Button(this);
        button10.setAllCaps(false);
        button10.setTextSize(11.0f);
        button10.setText("Grid");
        button10.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda23
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$startControlsEditor$143(linearLayout2, linearLayout4, view);
            }
        });
        Button button11 = new Button(this);
        button11.setAllCaps(false);
        button11.setTextSize(11.0f);
        button11.setText("Keys");
        button11.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda24
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.this.lambda$startControlsEditor$144(linearLayout4, linearLayout2, view);
            }
        });
        linearLayout.addView(this.ctrlTypeBtn);
        linearLayout.addView(button);
        linearLayout.addView(button10);
        linearLayout.addView(button11);
        linearLayout.addView(button2);
        linearLayout.addView(button3);
        linearLayout.addView(button4);
        linearLayout.addView(button5);
        linearLayout.addView(button6);
        linearLayout.addView(button9);
        for (int i7 = 0; i7 < linearLayout.getChildCount(); i7++) {
            View childAt = linearLayout.getChildAt(i7);
            childAt.setMinimumWidth(dp(44));
            childAt.setMinimumHeight(dp(44));
            if (childAt instanceof Button) {
                ((Button) childAt).setTextSize(12.0f);
            }
            ViewGroup.LayoutParams layoutParams4 = childAt.getLayoutParams();
            if (layoutParams4 instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams layoutParams5 = (LinearLayout.LayoutParams) layoutParams4;
                layoutParams5.leftMargin = dp(4);
                layoutParams5.rightMargin = dp(4);
                childAt.setLayoutParams(layoutParams5);
            }
        }
        HorizontalScrollView horizontalScrollView = new HorizontalScrollView(this);
        horizontalScrollView.setHorizontalScrollBarEnabled(false);
        horizontalScrollView.addView(linearLayout);
        FrameLayout.LayoutParams layoutParams6 = new FrameLayout.LayoutParams(-2, -2);
        layoutParams6.gravity = 81;
        layoutParams6.bottomMargin = dp(18);
        this.editView.addView(horizontalScrollView, layoutParams6);
        LinearLayout linearLayout6 = new LinearLayout(this);
        linearLayout6.setOrientation(0);
        linearLayout6.setBackgroundColor(-872415232);
        linearLayout6.setPadding(dp(6), dp(4), dp(6), dp(4));
        HorizontalScrollView horizontalScrollView2 = new HorizontalScrollView(this);
        horizontalScrollView2.setHorizontalScrollBarEnabled(false);
        horizontalScrollView2.addView(linearLayout6);
        FrameLayout.LayoutParams layoutParams7 = new FrameLayout.LayoutParams(-2, -2);
        layoutParams7.gravity = 8388691;
        layoutParams7.bottomMargin = dp(66);
        layoutParams7.leftMargin = dp(8);
        this.editView.addView(horizontalScrollView2, layoutParams7);
        FrameLayout.LayoutParams layoutParams8 = new FrameLayout.LayoutParams(-2, -2);
        layoutParams8.gravity = 8388691;
        layoutParams8.bottomMargin = dp(112);
        layoutParams8.leftMargin = dp(8);
        this.editView.addView(linearLayout2, layoutParams8);
        FrameLayout.LayoutParams layoutParams9 = new FrameLayout.LayoutParams(dp(300), -2);
        layoutParams9.gravity = 8388691;
        layoutParams9.bottomMargin = dp(112);
        layoutParams9.leftMargin = dp(8);
        this.editView.addView(linearLayout4, layoutParams9);
        this.drawChips = new AnonymousClass10(linearLayout6);
        this.drawChips.run();
        try {
            this.wm.addView(this.editView, new WindowManager.LayoutParams(-1, -1, 2038, 296, -3));
            Activator.log("The control editor opened over " + str2 + " with " + this.ctrlData.size() + " control(s), " + Controls.SHORT[this.newType] + " as the type for the next one.");
            try {
                Toast.makeText(this, "Editor open: " + this.ctrlData.size() + " control(s) for " + Profiles.label(this, str2), 0).show();
            } catch (Throwable th2) {
                Trace.swallow("editor.toast", th2);
            }
            updateStrip();
            this.editCanvas.invalidate();
        } catch (Throwable th3) {
            say("The editor could not open: " + th3.getClass().getSimpleName() + (th3.getMessage() == null ? BuildConfig.FLAVOR : " - " + th3.getMessage()));
            this.editView = null;
            this.editCanvas = null;
            this.editHint = null;
            setPanelStatus("The editor could not open over the game: " + th3.getClass().getSimpleName());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$startControlsEditor$133(View view, MotionEvent motionEvent) {
        float rawX = motionEvent.getRawX();
        float rawY = motionEvent.getRawY();
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 0) {
            int iHitBadge = hitBadge(rawX, rawY);
            if (iHitBadge >= 0) {
                this.selIdx = iHitBadge;
                deleteSelected();
                view.invalidate();
                return true;
            }
            int iHitControl = hitControl(rawX, rawY);
            if (iHitControl >= 0) {
                this.selIdx = iHitControl;
                this.dragIdx = iHitControl;
                this.dragOffX = rawX - this.ctrlData.get(iHitControl).cx;
                this.dragOffY = rawY - this.ctrlData.get(iHitControl).cy;
                hint(Controls.line(this.ctrlData.get(iHitControl)) + ". Drag to move, Size - / + to resize, Bind a key.");
            } else if (this.editLook) {
                setLookAt((int) rawX, (int) rawY);
                this.editLook = false;
            } else {
                this.selIdx = -1;
                hint("Nothing selected. Tap a control to change it, or Add to place a new one.");
            }
            view.invalidate();
            return true;
        }
        if (actionMasked == 2 && this.dragIdx >= 0 && this.dragIdx < this.ctrlData.size()) {
            Controls.C c = this.ctrlData.get(this.dragIdx);
            c.cx = Math.max(0, Math.round(rawX - this.dragOffX));
            c.cy = Math.max(0, Math.round(rawY - this.dragOffY));
            view.invalidate();
            return true;
        }
        if (actionMasked != 1 && actionMasked != 3) {
            return false;
        }
        if (this.dragIdx >= 0 && this.dragIdx < this.ctrlData.size()) {
            Controls.C c2 = this.ctrlData.get(this.dragIdx);
            saveControls(Controls.SHORT[c2.type] + " is at (" + c2.cx + "," + c2.cy + ").", false);
        }
        this.dragIdx = -1;
        view.invalidate();
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startControlsEditor$134(View view) {
        this.newType = (this.newType + 1) % Controls.NAMES.length;
        this.ctrlTypeBtn.setText("New: " + Controls.NAMES[this.newType]);
        hint(Controls.WHAT[this.newType]);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startControlsEditor$135(View view) {
        addControl();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startControlsEditor$136(View view) {
        if (this.selIdx < 0 || this.selIdx >= this.ctrlData.size()) {
            hint("Tap the control you want first, then press Bind a key.");
        } else {
            if (!MappingBridge.running()) {
                hint("The bridge is not running, so a key cannot be read. Close this, press REPAIR THE BRIDGE, then try again.");
                return;
            }
            this.binding = true;
            this.bindSlot = 0;
            hint(bindHint());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startControlsEditor$137(View view) {
        resize(-1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startControlsEditor$138(View view) {
        resize(1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startControlsEditor$139(View view) {
        deleteSelected();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startControlsEditor$140(View view) {
        this.editLook = true;
        hint("Tap where the middle of the mouse look area should be.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startControlsEditor$141(View view) {
        finishControlsEditor();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startControlsEditor$142(int i, LinearLayout linearLayout, View view) {
        this.newType = i;
        if (this.ctrlTypeBtn != null) {
            this.ctrlTypeBtn.setText("New: " + Controls.NAMES[i]);
        }
        addControl();
        linearLayout.setVisibility(8);
    }

    /* JADX INFO: renamed from: com.tb.factoryreset.FpsOverlayService$9, reason: invalid class name */
    class AnonymousClass9 implements Runnable {
        final /* synthetic */ LinearLayout val$sheetList;

        AnonymousClass9(LinearLayout linearLayout) {
            this.val$sheetList = linearLayout;
        }

        @Override // java.lang.Runnable
        public void run() {
            this.val$sheetList.removeAllViews();
            if (FpsOverlayService.this.ctrlData.isEmpty()) {
                TextView textView = new TextView(FpsOverlayService.this);
                textView.setText("This config has nothing in it yet. Use Grid to add a component.");
                textView.setTextColor(-4339496);
                textView.setTextSize(11.0f);
                this.val$sheetList.addView(textView);
                return;
            }
            for (int i = 0; i < FpsOverlayService.this.ctrlData.size(); i++) {
                final Controls.C c = (Controls.C) FpsOverlayService.this.ctrlData.get(i);
                LinearLayout linearLayout = new LinearLayout(FpsOverlayService.this);
                linearLayout.setOrientation(0);
                linearLayout.setGravity(16);
                TextView textView2 = new TextView(FpsOverlayService.this);
                textView2.setText(Controls.SHORT[c.type] + "  " + Controls.keysText(c));
                textView2.setTextColor(-1);
                textView2.setTextSize(11.0f);
                linearLayout.addView(textView2, new LinearLayout.LayoutParams(0, -2, 1.0f));
                Button button = new Button(FpsOverlayService.this);
                button.setAllCaps(false);
                button.setTextSize(10.0f);
                button.setText("HotKey");
                button.setBackgroundColor(-14011326);
                button.setTextColor(-1);
                final int iF = i;
                button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$9$$ExternalSyntheticLambda0
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        AnonymousClass9.this.lambda$run$0(iF, c, view);
                    }
                });
                linearLayout.addView(button, new LinearLayout.LayoutParams(FpsOverlayService.this.dp(72), FpsOverlayService.this.dp(34)));
                if (c.type == 10) {
                    Button button2 = new Button(FpsOverlayService.this);
                    button2.setAllCaps(false);
                    button2.setTextSize(10.0f);
                    button2.setText(c.p[0] > 0 ? "2nd " + c.p[0] : "2nd");
                    button2.setBackgroundColor(-14011326);
                    button2.setTextColor(-1);
                    button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$9$$ExternalSyntheticLambda1
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            AnonymousClass9.this.lambda$run$1(iF, view);
                        }
                    });
                    linearLayout.addView(button2, new LinearLayout.LayoutParams(FpsOverlayService.this.dp(64), FpsOverlayService.this.dp(34)));
                }
                Button button3 = new Button(FpsOverlayService.this);
                button3.setAllCaps(false);
                button3.setTextSize(10.0f);
                button3.setText("X");
                button3.setBackgroundColor(-12967386);
                button3.setTextColor(-30070);
                button3.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$9$$ExternalSyntheticLambda2
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        AnonymousClass9.this.lambda$run$2(iF, view);
                    }
                });
                linearLayout.addView(button3, new LinearLayout.LayoutParams(FpsOverlayService.this.dp(40), FpsOverlayService.this.dp(34)));
                this.val$sheetList.addView(linearLayout);
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$run$0(int i, Controls.C c, View view) {
            if (!MappingBridge.running()) {
                FpsOverlayService.this.hint("The bridge is not running, so a key cannot be read. Close this, press REPAIR THE BRIDGE, then try again.");
                return;
            }
            FpsOverlayService.this.selIdx = i;
            FpsOverlayService.this.bindSlot = 0;
            FpsOverlayService.this.binding = true;
            FpsOverlayService.this.hint("Press the key or mouse button for this " + Controls.SHORT[c.type] + " now.");
            FpsOverlayService.this.drawSheet.run();
            if (FpsOverlayService.this.editCanvas != null) {
                FpsOverlayService.this.editCanvas.invalidate();
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$run$1(int i, View view) {
            if (!MappingBridge.running()) {
                FpsOverlayService.this.hint("The bridge is not running, so a key cannot be read. Close this, press REPAIR THE BRIDGE, then try again.");
                return;
            }
            FpsOverlayService.this.selIdx = i;
            FpsOverlayService.this.bindingSecond = i;
            FpsOverlayService.this.binding = false;
            FpsOverlayService.this.bindingSnap = null;
            FpsOverlayService.this.bindingSens = -1;
            FpsOverlayService.this.hint("Press the key of the control this one presses with it: the aim, or the fire.");
            FpsOverlayService.this.drawSheet.run();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$run$2(int i, View view) {
            FpsOverlayService.this.selIdx = i;
            FpsOverlayService.this.deleteSelected();
            FpsOverlayService.this.drawSheet.run();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startControlsEditor$143(LinearLayout linearLayout, LinearLayout linearLayout2, View view) {
        boolean z = linearLayout.getVisibility() != 0;
        linearLayout2.setVisibility(8);
        linearLayout.setVisibility(z ? 0 : 8);
        hint(z ? "Pick a component: it lands in the middle, then drag it where you want it." : "Grid closed.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startControlsEditor$144(LinearLayout linearLayout, LinearLayout linearLayout2, View view) {
        boolean z = linearLayout.getVisibility() != 0;
        linearLayout2.setVisibility(8);
        linearLayout.setVisibility(z ? 0 : 8);
        if (!z) {
            hint("Keys closed.");
        } else {
            this.drawSheet.run();
            hint("Every control in this config. HotKey captures the next key for it; X removes it.");
        }
    }

    /* JADX INFO: renamed from: com.tb.factoryreset.FpsOverlayService$10, reason: invalid class name */
    class AnonymousClass10 implements Runnable {
        final /* synthetic */ LinearLayout val$chips;

        AnonymousClass10(LinearLayout linearLayout) {
            this.val$chips = linearLayout;
        }

        @Override // java.lang.Runnable
        public void run() {
            this.val$chips.removeAllViews();
            String strGame = GameBoost.game(FpsOverlayService.this);
            int iPageCount = Controls.pageCount(FpsOverlayService.this, strGame);
            int iActivePage = Controls.activePage(FpsOverlayService.this, strGame);
            int i = 0;
            while (true) {
                int i2 = -14011326;
                if (i < iPageCount) {
                    Button button = new Button(FpsOverlayService.this);
                    button.setAllCaps(false);
                    button.setTextSize(11.0f);
                    int i3 = i + 1;
                    button.setText("Config " + i3);
                    button.setTextColor(i == iActivePage ? -15723496 : -1);
                    if (i == iActivePage) {
                        i2 = -340971;
                    }
                    button.setBackgroundColor(i2);
                    final int iF = i;
                    button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$10$$ExternalSyntheticLambda0
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            AnonymousClass10.this.lambda$run$0(iF, view);
                        }
                    });
                    this.val$chips.addView(button, new LinearLayout.LayoutParams(-2, FpsOverlayService.this.dp(38)));
                    i = i3;
                } else {
                    Button button2 = new Button(FpsOverlayService.this);
                    button2.setAllCaps(false);
                    button2.setTextSize(12.0f);
                    button2.setText("+");
                    button2.setBackgroundColor(-14011326);
                    button2.setTextColor(-1);
                    button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$10$$ExternalSyntheticLambda1
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            AnonymousClass10.this.lambda$run$1(view);
                        }
                    });
                    this.val$chips.addView(button2, new LinearLayout.LayoutParams(FpsOverlayService.this.dp(44), FpsOverlayService.this.dp(38)));
                    return;
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$run$0(int i, View view) {
            String strGame = GameBoost.game(FpsOverlayService.this);
            if (strGame == null || strGame.isEmpty()) {
                FpsOverlayService.this.hint("Choose the app first.");
                return;
            }
            Controls.save(FpsOverlayService.this, strGame, i, FpsOverlayService.this.ctrlData);
            Controls.setActivePage(FpsOverlayService.this, strGame, i);
            FpsOverlayService.this.ctrlData = Controls.load(FpsOverlayService.this, strGame, i);
            FpsOverlayService.this.selIdx = -1;
            if (MappingBridge.running()) {
                MappingBridge.push(FpsOverlayService.this, strGame);
            }
            FpsOverlayService.this.hint("Config " + (i + 1) + ": " + FpsOverlayService.this.ctrlData.size() + " control(s). This is the page the game gets.");
            FpsOverlayService.this.drawChips.run();
            if (FpsOverlayService.this.editCanvas != null) {
                FpsOverlayService.this.editCanvas.invalidate();
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$run$1(View view) {
            String strGame = GameBoost.game(FpsOverlayService.this);
            if (strGame == null || strGame.isEmpty()) {
                FpsOverlayService.this.hint("Choose the app first.");
                return;
            }
            int iPageCount = Controls.pageCount(FpsOverlayService.this, strGame);
            if (iPageCount >= 6) {
                FpsOverlayService.this.hint("Six configs is the most one game can hold. Delete one first.");
                return;
            }
            Controls.save(FpsOverlayService.this, strGame, Controls.activePage(FpsOverlayService.this, strGame), FpsOverlayService.this.ctrlData);
            Controls.setActivePage(FpsOverlayService.this, strGame, iPageCount);
            FpsOverlayService.this.ctrlData = new ArrayList();
            Controls.save(FpsOverlayService.this, strGame, iPageCount, FpsOverlayService.this.ctrlData);
            FpsOverlayService.this.selIdx = -1;
            FpsOverlayService.this.hint("Config " + (iPageCount + 1) + " is empty. Place what this config should send.");
            FpsOverlayService.this.drawChips.run();
            if (FpsOverlayService.this.editCanvas != null) {
                FpsOverlayService.this.editCanvas.invalidate();
            }
        }
    }

    private void say(String str) {
        Activator.log(str);
        try {
            Toast.makeText(this, str, 1).show();
        } catch (Throwable th) {
            Trace.swallow("service.toast", th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void hint(String str) {
        if (this.editHint != null) {
            this.editHint.setText(str);
        }
        updateStrip();
        setPanelStatus(str);
    }

    private int hitControl(float f, float f2) {
        int i = -1;
        double d = Double.MAX_VALUE;
        for (int i2 = 0; i2 < this.ctrlData.size(); i2++) {
            Controls.C c = this.ctrlData.get(i2);
            double dHypot = Math.hypot(f - c.cx, f2 - c.cy);
            if (dHypot <= Math.max(c.r, dp(34)) && dHypot < d) {
                i = i2;
                d = dHypot;
            }
        }
        return i;
    }

    private void drawKeycap(Canvas canvas, Paint paint, Paint paint2, Paint paint3, Controls.C c, boolean z) {
        String strLabel;
        int iMax = Math.max(dp(26), c.r);
        float fDp = dp(12);
        RectF rectF = new RectF(c.cx - iMax, c.cy - iMax, c.cx + iMax, c.cy + iMax);
        paint.setStyle(Paint.Style.FILL);
        RectF rectF2 = new RectF(rectF);
        rectF2.offset(0.0f, dp(4));
        paint.setColor(-16447476);
        canvas.drawRoundRect(rectF2, fDp, fDp, paint);
        paint.setColor(z ? -13417957 : -14866637);
        canvas.drawRoundRect(rectF, fDp, fDp, paint);
        paint2.setStyle(Paint.Style.STROKE);
        paint2.setStrokeWidth(dp(z ? 3 : 2));
        paint2.setColor(z ? -340971 : -12985974);
        canvas.drawRoundRect(rectF, fDp, fDp, paint2);
        if (c.isPad()) {
            strLabel = Controls.keysText(c);
        } else {
            strLabel = c.keys[0] == 0 ? "no key" : Keys.label(c.keys[0]);
        }
        paint3.setColor(-1);
        paint3.setTextSize(Math.max(dp(11), Math.min(dp(17), iMax / 2.1f)));
        canvas.drawText(strLabel, c.cx - (paint3.measureText(strLabel) / 2.0f), c.cy + (paint3.getTextSize() / 3.0f), paint3);
        paint3.setColor(-6311740);
        paint3.setTextSize(dp(9));
        String str = Controls.SHORT[c.type];
        canvas.drawText(str, c.cx - (paint3.measureText(str) / 2.0f), (c.cy + iMax) - dp(7), paint3);
        float fDp2 = (c.cx + iMax) - dp(4);
        float fDp3 = (c.cy - iMax) + dp(4);
        paint.setColor(-421181363);
        canvas.drawCircle(fDp2, fDp3, dp(12), paint);
        paint2.setColor(-1);
        paint2.setStrokeWidth(dp(2));
        canvas.drawLine(fDp2 - dp(4), fDp3 - dp(4), dp(4) + fDp2, dp(4) + fDp3, paint2);
        canvas.drawLine(dp(4) + fDp2, fDp3 - dp(4), fDp2 - dp(4), fDp3 + dp(4), paint2);
    }

    private int hitBadge(float f, float f2) {
        for (int i = 0; i < this.ctrlData.size(); i++) {
            Controls.C c = this.ctrlData.get(i);
            int iMax = Math.max(dp(26), c.r);
            if (Math.hypot(f - ((c.cx + iMax) - dp(4)), f2 - ((c.cy - iMax) + dp(4))) <= dp(16)) {
                return i;
            }
        }
        return -1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void drawControls(Canvas canvas) {
        FpsOverlayService fpsOverlayService = this;
        Canvas canvas2 = canvas;
        Paint paint = new Paint(1);
        Paint paint2 = new Paint(1);
        paint2.setColor(-1);
        paint2.setTextSize(fpsOverlayService.dp(13));
        paint2.setTypeface(Typeface.DEFAULT_BOLD);
        paint2.setShadowLayer(4.0f, 0.0f, 1.0f, -16777216);
        String strGame = GameBoost.game(fpsOverlayService);
        if (strGame != null && !strGame.isEmpty()) {
            String[] strArrSplit = GameBoost.mapLook(fpsOverlayService, strGame).split(",");
            try {
                int i = Integer.parseInt(strArrSplit[0].trim());
                int i2 = Integer.parseInt(strArrSplit[1].trim());
                int i3 = Integer.parseInt(strArrSplit[2].trim());
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(fpsOverlayService.dp(2));
                paint.setColor(1429782008);
                canvas2.drawCircle(i, i2, i3, paint);
                paint2.setColor(-1439121928);
                canvas2.drawText("look area", i - fpsOverlayService.dp(32), (i2 - i3) - fpsOverlayService.dp(6), paint2);
                paint2.setColor(-1);
            } catch (Throwable th) {
                Trace.swallow("editor.look", th);
            }
        }
        if (fpsOverlayService.ctrlData.isEmpty()) {
            paint2.setColor(-1);
            canvas2.drawText("No control yet. Press Add at the bottom to place one.", fpsOverlayService.dp(24), fpsOverlayService.dp(80), paint2);
        }
        for (int i4 = 0; i4 < fpsOverlayService.ctrlData.size(); i4++) {
            Controls.C c = fpsOverlayService.ctrlData.get(i4);
            if (c.type == 3 || c.type == 4) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(fpsOverlayService.dp(2));
                paint.setColor(-13058568);
                canvas2.drawLine(c.cx, c.cy, c.p[0], c.p[1], paint);
                canvas2.drawCircle(c.p[0], c.p[1], fpsOverlayService.dp(7), paint);
            }
            if (c.isRecoil()) {
                int iMin = Math.min(c.r, Math.max(10, c.p[0]));
                int iMax = Math.max(0, Math.min(2, c.p[3]));
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(fpsOverlayService.dp(2));
                paint.setColor(-38037);
                if (iMax != 1) {
                    canvas2.drawLine(c.cx, c.cy, c.cx, c.cy + iMin, paint);
                    canvas2.drawCircle(c.cx, c.cy + iMin, fpsOverlayService.dp(7), paint);
                }
                if (iMax != 0) {
                    canvas2.drawLine(c.cx, c.cy, c.cx, c.cy - iMin, paint);
                    canvas2.drawCircle(c.cx, c.cy - iMin, fpsOverlayService.dp(7), paint);
                }
            }
        }
        Paint paint3 = new Paint(1);
        Paint paint4 = new Paint(1);
        int i5 = 0;
        while (i5 < fpsOverlayService.ctrlData.size()) {
            fpsOverlayService.drawKeycap(canvas2, paint3, paint4, paint2, fpsOverlayService.ctrlData.get(i5), i5 == fpsOverlayService.selIdx);
            i5++;
            fpsOverlayService = this;
            canvas2 = canvas;
        }
    }

    private void addControl() {
        Controls.C cFresh = Controls.fresh(this.newType, getResources().getDisplayMetrics().widthPixels, getResources().getDisplayMetrics().heightPixels);
        if (cFresh.isRecoil()) {
            cFresh.p[0] = Math.min(cFresh.r, GameBoost.recoilDist(this));
            cFresh.p[1] = GameBoost.recoilStrength(this);
            cFresh.p[2] = GameBoost.recoilRepeat(this) ? 1 : 0;
        }
        this.ctrlData.add(cFresh);
        this.selIdx = this.ctrlData.size() - 1;
        saveControls(Controls.NAMES[this.newType] + " placed in the middle. Drag it where you want it, then press Bind a key.", true);
    }

    private void resize(int i) {
        if (this.selIdx < 0 || this.selIdx >= this.ctrlData.size()) {
            hint("Tap a control first, then Size - or Size +.");
            return;
        }
        Controls.C c = this.ctrlData.get(this.selIdx);
        c.r = Math.max(dp(24), Math.min(dp(300), c.r + (i * dp(10))));
        if (c.isRecoil()) {
            c.p[0] = Math.min(c.r, Math.max(10, c.p[0]));
        }
        saveControls(Controls.SHORT[c.type] + " is " + c.r + " px across.", true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void deleteSelected() {
        if (this.selIdx < 0 || this.selIdx >= this.ctrlData.size()) {
            hint("Tap the control you want to delete first.");
            return;
        }
        String str = Controls.SHORT[this.ctrlData.get(this.selIdx).type];
        this.ctrlData.remove(this.selIdx);
        this.selIdx = -1;
        saveControls("Deleted the " + str + ". " + this.ctrlData.size() + " left for this game.", true);
    }

    private String bindHint() {
        Controls.C c = this.ctrlData.get(this.selIdx);
        if (c.isPad()) {
            return "Press the key for " + new String[]{"up", "down", "left", "right"}[Math.min(3, this.bindSlot)] + " (the pad takes four keys).";
        }
        return "Press the key or mouse button for this " + Controls.SHORT[c.type] + ".";
    }

    private void onEditKey(int i) {
        String str;
        if (this.bindingSecond >= 0 && this.bindingSecond < this.ctrlData.size()) {
            this.ctrlData.get(this.bindingSecond).p[0] = i;
            this.bindingSecond = -1;
            saveControls("Aim and fire: this spot now presses key " + i + " with it.", true);
            if (this.drawSheet != null) {
                this.drawSheet.run();
                return;
            }
            return;
        }
        if (this.bindingSens >= 0) {
            String strGame = GameBoost.game(this);
            List<Sens.P> listLoad = Sens.load(this, strGame);
            if (this.bindingSens < listLoad.size()) {
                listLoad.get(this.bindingSens).key = i;
            }
            Sens.save(this, strGame, listLoad);
            this.bindingSens = -1;
            refreshSens();
            sensSay("That profile now answers to key " + i + ".");
            return;
        }
        String strGame2 = GameBoost.game(this);
        if (strGame2 == null || strGame2.isEmpty()) {
            return;
        }
        if (this.binding && this.selIdx >= 0 && this.selIdx < this.ctrlData.size()) {
            Controls.C c = this.ctrlData.get(this.selIdx);
            c.keys[Math.min(3, this.bindSlot)] = i;
            this.bindSlot++;
            boolean z = this.bindSlot >= c.keyCount();
            if (z) {
                this.binding = false;
            }
            String strLine = Controls.line(c);
            if (z) {
                str = BuildConfig.FLAVOR;
            } else {
                str = ". " + bindHint();
            }
            saveControls("Saved and applied: " + strLine + str, true);
            if (!z || this.drawSheet == null) {
                return;
            }
            this.drawSheet.run();
            return;
        }
        if (this.selIdx >= 0 && this.selIdx < this.ctrlData.size()) {
            this.binding = true;
            this.bindSlot = 0;
            hint("Press the key or mouse button for this " + Controls.SHORT[this.ctrlData.get(this.selIdx).type] + ".");
        }
    }

    private void setLookAt(int i, int i2) {
        float f;
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            return;
        }
        String[] strArrSplit = GameBoost.mapLook(this, strGame).split(",");
        int i3 = 300;
        try {
            i3 = Integer.parseInt(strArrSplit[2].trim());
            f = Float.parseFloat(strArrSplit[3].trim());
        } catch (Throwable th) {
            Trace.swallow("editor.setLook", th);
            f = 1.2f;
        }
        GameBoost.setMapLook(this, strGame, i, i2, i3, f);
        if (MappingBridge.running()) {
            MappingBridge.send("LOOK " + GameBoost.mapLook(this, strGame));
        }
        hint("Look area set at " + i + "," + i2 + ".");
        if (this.editCanvas != null) {
            this.editCanvas.invalidate();
        }
    }

    private void saveControls(String str, boolean z) {
        String strGame = GameBoost.game(this);
        if (strGame == null || strGame.isEmpty()) {
            return;
        }
        Controls.save(this, strGame, this.ctrlData);
        if (MappingBridge.running()) {
            MappingBridge.send("CTRL " + Controls.serialize(this.ctrlData));
        }
        hint(str);
        if (z && this.editCanvas != null) {
            this.editCanvas.invalidate();
        }
        refreshControls();
    }

    private void finishControlsEditor() {
        installKeySink();
        try {
            if (this.editView != null) {
                this.wm.removeView(this.editView);
            }
        } catch (Throwable th) {
            Trace.swallow("editor.finish", th);
        }
        this.editView = null;
        this.editCanvas = null;
        this.editHint = null;
        this.dragIdx = -1;
        this.binding = false;
        String strGame = GameBoost.game(this);
        if (strGame != null && !strGame.isEmpty()) {
            MappingBridge.push(this, strGame);
            MappingBridge.mode(false);
            Activator.log("Controls for " + strGame + " saved: " + Controls.load(this, strGame).size() + " control(s).");
        }
        refreshControls();
        if (RUNNING) {
            setText("FPS  --");
        } else {
            stopSelf();
        }
    }

    private void setText(String str) {
        String strReplace;
        if (this.view == null && this.fpsVal == null) {
            return;
        }
        int iIndexOf = str.indexOf(10);
        String str2 = BuildConfig.FLAVOR;
        if (iIndexOf >= 0) {
            String strSubstring = str.substring(0, iIndexOf);
            strReplace = str.substring(iIndexOf + 1).replace('\n', ' ');
            str = strSubstring;
        } else {
            strReplace = BuildConfig.FLAVOR;
        }
        boolean zMatches = str.replace("FPS", BuildConfig.FLAVOR).trim().matches("[0-9]+");
        final String strTrim = zMatches ? str.replace("FPS", BuildConfig.FLAVOR).trim() : "--";
        if (!zMatches && !strReplace.isEmpty()) {
            if (strReplace.length() > 34) {
                str2 = strReplace.substring(0, 31) + "...";
            } else {
                str2 = strReplace;
            }
        }
        if (!zMatches && !strReplace.isEmpty() && !strReplace.equals(this.lastLoggedNote)) {
            this.lastLoggedNote = strReplace;
            try {
                Activator.log("FPS: no reading - " + strReplace);
            } catch (Throwable th) {
                Trace.swallow("fps.log", th);
            }
        }
        final int iFpsColor = zMatches ? fpsColor(Integer.parseInt(strTrim)) : -7695194;
        this.lastFpsColor = iFpsColor;
        final String str2F = str2;
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                FpsOverlayService.this.lambda$setText$145(strTrim, str2F, iFpsColor);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setText$145(String str, String str2, int i) {
        try {
            if (this.view != null) {
                String str3 = str + "  FPS";
                String str4 = str2.isEmpty() ? str3 : str3 + "\n" + str2;
                SpannableString spannableString = new SpannableString(str4);
                spannableString.setSpan(new AbsoluteSizeSpan(26, true), 0, str.length(), 33);
                spannableString.setSpan(new StyleSpan(1), 0, str.length(), 33);
                spannableString.setSpan(new ForegroundColorSpan(i), 0, str.length(), 33);
                spannableString.setSpan(new ForegroundColorSpan(-7363649), str.length(), str3.length(), 33);
                if (!str2.isEmpty()) {
                    spannableString.setSpan(new ForegroundColorSpan(-4339496), str3.length(), str4.length(), 33);
                }
                this.view.setText(spannableString);
            }
            if (this.fpsVal != null) {
                this.fpsVal.setText(str);
                this.fpsVal.setTextColor(i);
            }
        } catch (Throwable th) {
            Trace.swallow("FpsOverlayService:690", th);
        }
    }

    private boolean ignorableFront(String str) {
        if (str.equals(getPackageName()) || str.equals("com.android.systemui")) {
            return true;
        }
        try {
            if (this.launcherPkg == null) {
                ResolveInfo resolveInfoResolveActivity = getPackageManager().resolveActivity(new Intent("android.intent.action.MAIN").addCategory("android.intent.category.HOME"), 0);
                this.launcherPkg = (resolveInfoResolveActivity == null || resolveInfoResolveActivity.activityInfo == null) ? BuildConfig.FLAVOR : resolveInfoResolveActivity.activityInfo.packageName;
            }
        } catch (Throwable th) {
            this.launcherPkg = BuildConfig.FLAVOR;
        }
        return str.equals(this.launcherPkg);
    }

    private void selfCost() {
        long jElapsedRealtime = SystemClock.elapsedRealtime();
        if (this.costAt == 0) {
            this.costAt = jElapsedRealtime;
            this.costCpu = Process.getElapsedCpuTime();
            return;
        }
        if (jElapsedRealtime - this.costAt < 60000) {
            return;
        }
        long elapsedCpuTime = Process.getElapsedCpuTime();
        double dMax = ((elapsedCpuTime - this.costCpu) * 100.0d) / Math.max(1L, jElapsedRealtime - this.costAt);
        long pss = Debug.getPss() / 1024;
        Runtime runtime = Runtime.getRuntime();
        Activator.log("APP COST last " + ((jElapsedRealtime - this.costAt) / 1000) + " s: this app's own process used " + String.format(Locale.US, "%.1f", Double.valueOf(dMax)) + "% of one core, memory (PSS) " + pss + " MB, java heap " + ((runtime.totalMemory() - runtime.freeMemory()) / 1048576) + " MB, threads " + Thread.activeCount() + ". The shell commands it runs (dumpsys) cost extra in the system's own processes and are not in this number.");
        this.costAt = jElapsedRealtime;
        this.costCpu = elapsedCpuTime;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loop() {
        Thread thread;
        String str;
        try {
            loopBody();
            this.worker = null;
            if (this.running) {
                thread = new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda79
                    @Override // java.lang.Runnable
                    public final void run() {
                        FpsOverlayService.this.lambda$loop$146();
                    }
                }, "fps-restart");
                thread.start();
            }
        } catch (Throwable th) {
            try {
                String simpleName = th.getClass().getSimpleName();
                if (th.getMessage() == null) {
                    str = BuildConfig.FLAVOR;
                } else {
                    str = ": " + th.getMessage();
                }
                Activator.log("The FPS loop stopped: " + simpleName + str);
            } catch (Throwable th2) {
                try {
                    Trace.swallow("fps.loop.log", th2);
                } catch (Throwable th3) {
                    this.worker = null;
                    if (this.running) {
                        new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda79
                            @Override // java.lang.Runnable
                            public final void run() {
                                FpsOverlayService.this.lambda$loop$146();
                            }
                        }, "fps-restart").start();
                    }
                    throw th3;
                }
            }
            this.worker = null;
            if (this.running) {
                thread = new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda79
                    @Override // java.lang.Runnable
                    public final void run() {
                        FpsOverlayService.this.lambda$loop$146();
                    }
                }, "fps-restart");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loop$146() {
        try {
            Thread.sleep(2000L);
            if (!this.running || this.worker != null) {
                return;
            }
            this.worker = new Thread(new FpsOverlayService$$ExternalSyntheticLambda44(this), "fps-overlay");
            this.worker.setDaemon(true);
            this.worker.start();
        } catch (InterruptedException e) {
        }
    }

    /* JADX WARN: Code duplicated, block: B:103:0x01f6  */
    /* JADX WARN: Code duplicated, block: B:109:0x0204  */
    /* JADX WARN: Code duplicated, block: B:116:0x0228 A[Catch: all -> 0x020b, TRY_ENTER, TryCatch #16 {all -> 0x020b, blocks: (B:106:0x01ff, B:116:0x0228, B:118:0x022e, B:120:0x0234, B:122:0x0239, B:125:0x0241, B:70:0x010f, B:72:0x0121, B:74:0x0127, B:81:0x0151, B:83:0x0157, B:85:0x015d, B:87:0x0163, B:89:0x016f, B:93:0x017c, B:92:0x017a, B:94:0x0193, B:95:0x01b2, B:97:0x01b8, B:98:0x01d7, B:75:0x012a, B:77:0x0132, B:78:0x013d, B:80:0x0146), top: B:445:0x01ff }] */
    /* JADX WARN: Code duplicated, block: B:122:0x0239 A[Catch: all -> 0x020b, TryCatch #16 {all -> 0x020b, blocks: (B:106:0x01ff, B:116:0x0228, B:118:0x022e, B:120:0x0234, B:122:0x0239, B:125:0x0241, B:70:0x010f, B:72:0x0121, B:74:0x0127, B:81:0x0151, B:83:0x0157, B:85:0x015d, B:87:0x0163, B:89:0x016f, B:93:0x017c, B:92:0x017a, B:94:0x0193, B:95:0x01b2, B:97:0x01b8, B:98:0x01d7, B:75:0x012a, B:77:0x0132, B:78:0x013d, B:80:0x0146), top: B:445:0x01ff }] */
    /* JADX WARN: Code duplicated, block: B:128:0x0249  */
    /* JADX WARN: Code duplicated, block: B:129:0x024b  */
    /* JADX WARN: Code duplicated, block: B:131:0x024e A[Catch: all -> 0x06d3, TRY_ENTER, TRY_LEAVE, TryCatch #19 {all -> 0x06d3, blocks: (B:114:0x0214, B:131:0x024e, B:104:0x01fa), top: B:451:0x0214 }] */
    /* JADX WARN: Code duplicated, block: B:19:0x0042  */
    /* JADX WARN: Code duplicated, block: B:240:0x044c A[Catch: all -> 0x0268, TRY_LEAVE, TryCatch #4 {all -> 0x0268, blocks: (B:138:0x0261, B:143:0x026f, B:145:0x0279, B:164:0x0306, B:168:0x0313, B:170:0x031b, B:172:0x0323, B:218:0x0405, B:220:0x040b, B:222:0x0411, B:224:0x0417, B:226:0x041d, B:228:0x0423, B:230:0x0427, B:232:0x0432, B:240:0x044c, B:259:0x0485, B:173:0x032b, B:176:0x0333, B:187:0x0394, B:205:0x03c8, B:207:0x03ce, B:209:0x03d6, B:210:0x03de, B:204:0x03c3, B:200:0x03b5, B:186:0x038e, B:216:0x0401, B:149:0x029c, B:152:0x02a4, B:154:0x02ac, B:158:0x02d9, B:160:0x02e1, B:201:0x03ba, B:178:0x0350, B:180:0x0356, B:183:0x0362), top: B:421:0x0261, inners: #14, #17 }] */
    /* JADX WARN: Code duplicated, block: B:242:0x0455  */
    /* JADX WARN: Code duplicated, block: B:247:0x0465 A[Catch: all -> 0x0617, TryCatch #21 {all -> 0x0617, blocks: (B:245:0x0460, B:247:0x0465, B:249:0x046d, B:253:0x0475, B:255:0x047b, B:257:0x0481, B:264:0x048d, B:266:0x0491, B:268:0x0499), top: B:455:0x0460 }] */
    /* JADX WARN: Code duplicated, block: B:273:0x04a7  */
    /* JADX WARN: Code duplicated, block: B:28:0x0064 A[Catch: all -> 0x06e5, TRY_ENTER, TRY_LEAVE, TryCatch #3 {all -> 0x06e5, blocks: (B:21:0x004f, B:28:0x0064, B:32:0x008c, B:41:0x00a8), top: B:419:0x004f }] */
    /* JADX WARN: Code duplicated, block: B:338:0x061c  */
    /* JADX WARN: Code duplicated, block: B:342:0x0625  */
    /* JADX WARN: Code duplicated, block: B:34:0x0094 A[Catch: all -> 0x005b, TRY_ENTER, TryCatch #23 {all -> 0x005b, blocks: (B:23:0x0055, B:30:0x006a, B:34:0x0094, B:36:0x009c, B:38:0x00a4, B:43:0x00ac, B:45:0x00b4), top: B:459:0x0055 }] */
    /* JADX WARN: Code duplicated, block: B:350:0x0632  */
    /* JADX WARN: Code duplicated, block: B:353:0x0639 A[Catch: all -> 0x06a2, TryCatch #1 {all -> 0x06a2, blocks: (B:351:0x0633, B:353:0x0639, B:355:0x063f), top: B:415:0x0633 }] */
    /* JADX WARN: Code duplicated, block: B:355:0x063f A[Catch: all -> 0x06a2, TRY_LEAVE, TryCatch #1 {all -> 0x06a2, blocks: (B:351:0x0633, B:353:0x0639, B:355:0x063f), top: B:415:0x0633 }] */
    /* JADX WARN: Code duplicated, block: B:358:0x0647 A[Catch: all -> 0x069d, TryCatch #25 {all -> 0x069d, blocks: (B:357:0x0643, B:359:0x064d, B:361:0x0653, B:363:0x065d, B:358:0x0647), top: B:463:0x0643 }] */
    /* JADX WARN: Code duplicated, block: B:361:0x0653 A[Catch: all -> 0x069d, TryCatch #25 {all -> 0x069d, blocks: (B:357:0x0643, B:359:0x064d, B:361:0x0653, B:363:0x065d, B:358:0x0647), top: B:463:0x0643 }] */
    /* JADX WARN: Code duplicated, block: B:367:0x069f  */
    /* JADX WARN: Code duplicated, block: B:380:0x06b3  */
    /* JADX WARN: Code duplicated, block: B:401:0x06fa  */
    /* JADX WARN: Code duplicated, block: B:402:0x06fc  */
    /* JADX WARN: Code duplicated, block: B:405:0x072d  */
    /* JADX WARN: Code duplicated, block: B:406:0x0730  */
    /* JADX WARN: Code duplicated, block: B:408:0x0735  */
    /* JADX WARN: Code duplicated, block: B:409:0x0738  */
    /* JADX WARN: Code duplicated, block: B:40:0x00a7  */
    /* JADX WARN: Code duplicated, block: B:429:0x061f A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:431:0x00df A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:439:0x0030 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:43:0x00ac A[Catch: all -> 0x005b, TRY_ENTER, TryCatch #23 {all -> 0x005b, blocks: (B:23:0x0055, B:30:0x006a, B:34:0x0094, B:36:0x009c, B:38:0x00a4, B:43:0x00ac, B:45:0x00b4), top: B:459:0x0055 }] */
    /* JADX WARN: Code duplicated, block: B:445:0x01ff A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:451:0x0214 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:455:0x0460 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:457:0x00cf A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:459:0x0055 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:466:0x008c A[SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:467:0x006a A[SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:48:0x00be  */
    /* JADX WARN: Code duplicated, block: B:56:0x00dd A[DONT_INVERT] */
    /* JADX WARN: Code duplicated, block: B:59:0x00e5  */
    /* JADX WARN: Code duplicated, block: B:60:0x00eb A[Catch: all -> 0x01ec, TRY_LEAVE, TryCatch #9 {all -> 0x01ec, blocks: (B:57:0x00df, B:60:0x00eb, B:66:0x00ff, B:68:0x0105, B:65:0x00f9), top: B:431:0x00df }] */
    /* JADX WARN: Code duplicated, block: B:62:0x00f5  */
    /* JADX WARN: Code duplicated, block: B:65:0x00f9 A[Catch: all -> 0x01ec, TRY_ENTER, TryCatch #9 {all -> 0x01ec, blocks: (B:57:0x00df, B:60:0x00eb, B:66:0x00ff, B:68:0x0105, B:65:0x00f9), top: B:431:0x00df }] */
    /* JADX WARN: Code duplicated, block: B:68:0x0105 A[Catch: all -> 0x01ec, TRY_LEAVE, TryCatch #9 {all -> 0x01ec, blocks: (B:57:0x00df, B:60:0x00eb, B:66:0x00ff, B:68:0x0105, B:65:0x00f9), top: B:431:0x00df }] */
    /* JADX WARN: Code duplicated, block: B:72:0x0121 A[Catch: all -> 0x020b, TryCatch #16 {all -> 0x020b, blocks: (B:106:0x01ff, B:116:0x0228, B:118:0x022e, B:120:0x0234, B:122:0x0239, B:125:0x0241, B:70:0x010f, B:72:0x0121, B:74:0x0127, B:81:0x0151, B:83:0x0157, B:85:0x015d, B:87:0x0163, B:89:0x016f, B:93:0x017c, B:92:0x017a, B:94:0x0193, B:95:0x01b2, B:97:0x01b8, B:98:0x01d7, B:75:0x012a, B:77:0x0132, B:78:0x013d, B:80:0x0146), top: B:445:0x01ff }] */
    /* JADX WARN: Code duplicated, block: B:74:0x0127 A[Catch: all -> 0x020b, TryCatch #16 {all -> 0x020b, blocks: (B:106:0x01ff, B:116:0x0228, B:118:0x022e, B:120:0x0234, B:122:0x0239, B:125:0x0241, B:70:0x010f, B:72:0x0121, B:74:0x0127, B:81:0x0151, B:83:0x0157, B:85:0x015d, B:87:0x0163, B:89:0x016f, B:93:0x017c, B:92:0x017a, B:94:0x0193, B:95:0x01b2, B:97:0x01b8, B:98:0x01d7, B:75:0x012a, B:77:0x0132, B:78:0x013d, B:80:0x0146), top: B:445:0x01ff }] */
    /* JADX WARN: Code duplicated, block: B:75:0x012a A[Catch: all -> 0x020b, TryCatch #16 {all -> 0x020b, blocks: (B:106:0x01ff, B:116:0x0228, B:118:0x022e, B:120:0x0234, B:122:0x0239, B:125:0x0241, B:70:0x010f, B:72:0x0121, B:74:0x0127, B:81:0x0151, B:83:0x0157, B:85:0x015d, B:87:0x0163, B:89:0x016f, B:93:0x017c, B:92:0x017a, B:94:0x0193, B:95:0x01b2, B:97:0x01b8, B:98:0x01d7, B:75:0x012a, B:77:0x0132, B:78:0x013d, B:80:0x0146), top: B:445:0x01ff }] */
    /* JADX WARN: Code duplicated, block: B:77:0x0132 A[Catch: all -> 0x020b, TryCatch #16 {all -> 0x020b, blocks: (B:106:0x01ff, B:116:0x0228, B:118:0x022e, B:120:0x0234, B:122:0x0239, B:125:0x0241, B:70:0x010f, B:72:0x0121, B:74:0x0127, B:81:0x0151, B:83:0x0157, B:85:0x015d, B:87:0x0163, B:89:0x016f, B:93:0x017c, B:92:0x017a, B:94:0x0193, B:95:0x01b2, B:97:0x01b8, B:98:0x01d7, B:75:0x012a, B:77:0x0132, B:78:0x013d, B:80:0x0146), top: B:445:0x01ff }] */
    /* JADX WARN: Code duplicated, block: B:78:0x013d A[Catch: all -> 0x020b, TryCatch #16 {all -> 0x020b, blocks: (B:106:0x01ff, B:116:0x0228, B:118:0x022e, B:120:0x0234, B:122:0x0239, B:125:0x0241, B:70:0x010f, B:72:0x0121, B:74:0x0127, B:81:0x0151, B:83:0x0157, B:85:0x015d, B:87:0x0163, B:89:0x016f, B:93:0x017c, B:92:0x017a, B:94:0x0193, B:95:0x01b2, B:97:0x01b8, B:98:0x01d7, B:75:0x012a, B:77:0x0132, B:78:0x013d, B:80:0x0146), top: B:445:0x01ff }] */
    /* JADX WARN: Code duplicated, block: B:80:0x0146 A[Catch: all -> 0x020b, TryCatch #16 {all -> 0x020b, blocks: (B:106:0x01ff, B:116:0x0228, B:118:0x022e, B:120:0x0234, B:122:0x0239, B:125:0x0241, B:70:0x010f, B:72:0x0121, B:74:0x0127, B:81:0x0151, B:83:0x0157, B:85:0x015d, B:87:0x0163, B:89:0x016f, B:93:0x017c, B:92:0x017a, B:94:0x0193, B:95:0x01b2, B:97:0x01b8, B:98:0x01d7, B:75:0x012a, B:77:0x0132, B:78:0x013d, B:80:0x0146), top: B:445:0x01ff }] */
    /* JADX WARN: Code duplicated, block: B:83:0x0157 A[Catch: all -> 0x020b, TryCatch #16 {all -> 0x020b, blocks: (B:106:0x01ff, B:116:0x0228, B:118:0x022e, B:120:0x0234, B:122:0x0239, B:125:0x0241, B:70:0x010f, B:72:0x0121, B:74:0x0127, B:81:0x0151, B:83:0x0157, B:85:0x015d, B:87:0x0163, B:89:0x016f, B:93:0x017c, B:92:0x017a, B:94:0x0193, B:95:0x01b2, B:97:0x01b8, B:98:0x01d7, B:75:0x012a, B:77:0x0132, B:78:0x013d, B:80:0x0146), top: B:445:0x01ff }] */
    /* JADX WARN: Code duplicated, block: B:84:0x015c  */
    /* JADX WARN: Code duplicated, block: B:87:0x0163 A[Catch: all -> 0x020b, TryCatch #16 {all -> 0x020b, blocks: (B:106:0x01ff, B:116:0x0228, B:118:0x022e, B:120:0x0234, B:122:0x0239, B:125:0x0241, B:70:0x010f, B:72:0x0121, B:74:0x0127, B:81:0x0151, B:83:0x0157, B:85:0x015d, B:87:0x0163, B:89:0x016f, B:93:0x017c, B:92:0x017a, B:94:0x0193, B:95:0x01b2, B:97:0x01b8, B:98:0x01d7, B:75:0x012a, B:77:0x0132, B:78:0x013d, B:80:0x0146), top: B:445:0x01ff }] */
    /* JADX WARN: Code duplicated, block: B:89:0x016f A[Catch: all -> 0x020b, TryCatch #16 {all -> 0x020b, blocks: (B:106:0x01ff, B:116:0x0228, B:118:0x022e, B:120:0x0234, B:122:0x0239, B:125:0x0241, B:70:0x010f, B:72:0x0121, B:74:0x0127, B:81:0x0151, B:83:0x0157, B:85:0x015d, B:87:0x0163, B:89:0x016f, B:93:0x017c, B:92:0x017a, B:94:0x0193, B:95:0x01b2, B:97:0x01b8, B:98:0x01d7, B:75:0x012a, B:77:0x0132, B:78:0x013d, B:80:0x0146), top: B:445:0x01ff }] */
    /* JADX WARN: Code duplicated, block: B:91:0x0177  */
    /* JADX WARN: Code duplicated, block: B:92:0x017a A[Catch: all -> 0x020b, TryCatch #16 {all -> 0x020b, blocks: (B:106:0x01ff, B:116:0x0228, B:118:0x022e, B:120:0x0234, B:122:0x0239, B:125:0x0241, B:70:0x010f, B:72:0x0121, B:74:0x0127, B:81:0x0151, B:83:0x0157, B:85:0x015d, B:87:0x0163, B:89:0x016f, B:93:0x017c, B:92:0x017a, B:94:0x0193, B:95:0x01b2, B:97:0x01b8, B:98:0x01d7, B:75:0x012a, B:77:0x0132, B:78:0x013d, B:80:0x0146), top: B:445:0x01ff }] */
    /* JADX WARN: Code duplicated, block: B:95:0x01b2 A[Catch: all -> 0x020b, TryCatch #16 {all -> 0x020b, blocks: (B:106:0x01ff, B:116:0x0228, B:118:0x022e, B:120:0x0234, B:122:0x0239, B:125:0x0241, B:70:0x010f, B:72:0x0121, B:74:0x0127, B:81:0x0151, B:83:0x0157, B:85:0x015d, B:87:0x0163, B:89:0x016f, B:93:0x017c, B:92:0x017a, B:94:0x0193, B:95:0x01b2, B:97:0x01b8, B:98:0x01d7, B:75:0x012a, B:77:0x0132, B:78:0x013d, B:80:0x0146), top: B:445:0x01ff }] */
    /* JADX WARN: Code duplicated, block: B:97:0x01b8 A[Catch: all -> 0x020b, TryCatch #16 {all -> 0x020b, blocks: (B:106:0x01ff, B:116:0x0228, B:118:0x022e, B:120:0x0234, B:122:0x0239, B:125:0x0241, B:70:0x010f, B:72:0x0121, B:74:0x0127, B:81:0x0151, B:83:0x0157, B:85:0x015d, B:87:0x0163, B:89:0x016f, B:93:0x017c, B:92:0x017a, B:94:0x0193, B:95:0x01b2, B:97:0x01b8, B:98:0x01d7, B:75:0x012a, B:77:0x0132, B:78:0x013d, B:80:0x0146), top: B:445:0x01ff }] */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r0v152, types: [java.lang.StringBuilder] */
    /* JADX WARN: Type inference failed for: r0v168, types: [java.lang.StringBuilder] */
    /* JADX WARN: Type inference failed for: r0v221 */
    /* JADX WARN: Type inference failed for: r0v25 */
    /* JADX WARN: Type inference failed for: r0v26, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r0v56, types: [java.lang.StringBuilder] */
    /* JADX WARN: Type inference failed for: r0v83, types: [java.lang.StringBuilder] */
    /* JADX WARN: Type inference failed for: r0v88, types: [java.lang.StringBuilder] */
    /* JADX WARN: Type inference failed for: r10v39, types: [java.lang.StringBuilder] */
    /* JADX WARN: Type inference failed for: r11v16, types: [java.lang.StringBuilder] */
    /* JADX WARN: Type inference failed for: r11v3, types: [java.lang.StringBuilder] */
    /* JADX WARN: Type inference failed for: r11v8, types: [java.lang.StringBuilder] */
    /* JADX WARN: Type inference failed for: r15v1, types: [java.lang.Object, java.lang.String] */
    /* JADX WARN: Type inference failed for: r19v0 */
    /* JADX WARN: Type inference failed for: r29v0, types: [android.content.Context, com.tb.factoryreset.FpsOverlayService] */
    /* JADX WARN: Type inference failed for: r6v17, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r7v3 */
    /* JADX WARN: Type inference failed for: r7v4, types: [java.lang.Object, java.lang.String] */
    /* JADX WARN: Type inference failed for: r7v5 */
    /* JADX WARN: Type inference failed for: r8v0 */
    /* JADX WARN: Type inference failed for: r8v1 */
    /* JADX WARN: Type inference failed for: r8v10 */
    /* JADX WARN: Type inference failed for: r8v11 */
    /* JADX WARN: Type inference failed for: r8v12, types: [java.lang.Object] */
    /* JADX WARN: Type inference failed for: r8v13 */
    /* JADX WARN: Type inference failed for: r8v14 */
    /* JADX WARN: Type inference failed for: r8v18, types: [java.lang.StringBuilder] */
    /* JADX WARN: Type inference failed for: r8v2 */
    /* JADX WARN: Type inference failed for: r8v23 */
    /* JADX WARN: Type inference failed for: r8v3 */
    /* JADX WARN: Type inference failed for: r8v33, types: [java.lang.StringBuilder] */
    /* JADX WARN: Type inference failed for: r8v38 */
    /* JADX WARN: Type inference failed for: r8v39 */
    /* JADX WARN: Type inference failed for: r8v4 */
    /* JADX WARN: Type inference failed for: r8v5 */
    /* JADX WARN: Type inference failed for: r8v53, types: [java.lang.StringBuilder] */
    /* JADX WARN: Type inference failed for: r8v58 */
    /* JADX WARN: Type inference failed for: r8v59 */
    /* JADX WARN: Type inference failed for: r8v6 */
    /* JADX WARN: Type inference failed for: r8v60 */
    /* JADX WARN: Type inference failed for: r8v61 */
    /* JADX WARN: Type inference failed for: r8v62 */
    /* JADX WARN: Type inference failed for: r8v67 */
    /* JADX WARN: Type inference failed for: r8v68 */
    /* JADX WARN: Type inference failed for: r8v69 */
    /* JADX WARN: Type inference failed for: r8v7 */
    /* JADX WARN: Type inference failed for: r8v70 */
    /* JADX WARN: Type inference failed for: r8v71 */
    /* JADX WARN: Type inference failed for: r8v72 */
    /* JADX WARN: Type inference failed for: r8v73 */
    /* JADX WARN: Type inference failed for: r8v74 */
    /* JADX WARN: Type inference failed for: r8v75 */
    /* JADX WARN: Type inference failed for: r8v76 */
    /* JADX WARN: Type inference failed for: r8v77 */
    /* JADX WARN: Type inference failed for: r8v78 */
    /* JADX WARN: Type inference failed for: r8v79 */
    /* JADX WARN: Type inference failed for: r8v8 */
    /* JADX WARN: Type inference failed for: r8v80 */
    /* JADX WARN: Type inference failed for: r8v81 */
    /* JADX WARN: Type inference failed for: r8v9 */
    private void loopBody() {
        Throwable th = null;
        int i;
        int i2;
        String str;
        boolean z;
        Object r8;
        String str2;
        int i3;
        int i4;
        long j;
        Object r9;
        AdbManager adbManager;
        String Game;
        String r0;
        Object r10;
        Object r19;
        Object r11;
        String ResumedPackage;
        String r7;
        Object r12 = null;
        String strAuto = null;
        Object r13;
        String str3;
        long j2;
        boolean z2 = false;
        boolean z3;
        GameBoost.Fps fpsFpsNow;
        String strAimShort;
        String str4;
        long jCurrentTimeMillis;
        GameBoost.game(this);
        PowerManager powerManager = (PowerManager) getSystemService("power");
        Object r14 = null;
        int i5 = 0;
        while (this.running) {
            if (powerManager != null) {
                try {
                    if (powerManager.isInteractive()) {
                        try {
                            selfCost();
                        } catch (Throwable thc) {
                            Trace.swallow("selfcost", thc);
                        }
                        i = MappingBridge.generation;
                        i2 = this.seenGen;
                        str = BuildConfig.FLAVOR;
                        r14 = r14;
                        if (i != i2) {
                            this.seenGen = MappingBridge.generation;
                            this.fireSig = BuildConfig.FLAVOR;
                            Activator.log("The helper (re)connected, so mode, controls and the fire area are sent again.");
                            r14 = null;
                        }
                        try {
                            if (Adb.connected()) {
                                adbManager = Adb.get(this);
                                if (adbManager == null) {
                                    setText("FPS  --\nno adb: " + shortReason(Adb.lastError));
                                    sleep(5000L);
                                } else {
                                    Game = GameBoost.game(this);
                                    if (this.frontPkg != null) {
                                        r0 = Game;
                                    } else {
                                        r0 = Game;
                                    }
                                    if (this.frontPkg == null) {
                                        z = false;
                                    } else {
                                        z = false;
                                    }
                                    FRONT = this.frontPkg;
                                    r19 = r14;
                                    if (z) {
                                        setText("FPS  --\nopen a game (nothing is in front)");
                                        i5 = i5;
                                        z = z;
                                    } else {
                                        if (r0 != null) {
                                            if (r0.isEmpty()) {
                                                fpsFpsNow = GameBoost.fpsNow(adbManager, r0);
                                                if (fpsFpsNow.ok()) {
                                                    this.fpsFails = 0;
                                                } else {
                                                    this.fpsFails++;
                                                }
                                                if (fpsFpsNow.ok()) {
                                                    jCurrentTimeMillis = System.currentTimeMillis();
                                                    if (Math.abs(fpsFpsNow.fps - this.lastFpsVal) < 0.5d) {
                                                        this.lastFpsVal = fpsFpsNow.fps;
                                                        this.lastFpsSameSince = 0L;
                                                    } else if (this.lastFpsSameSince == 0) {
                                                        this.lastFpsSameSince = jCurrentTimeMillis;
                                                    } else if (jCurrentTimeMillis - this.lastFpsSameSince > 20000) {
                                                        GameBoost.forgetLayer();
                                                        Activator.log("FPS: the number has not moved for 20 s, so the layer is looked up again from scratch.");
                                                        this.lastFpsSameSince = jCurrentTimeMillis;
                                                    }
                                                } else {
                                                    GameBoost.forgetLayer();
                                                    this.lastFpsSameSince = 0L;
                                                }
                                                if (MappingBridge.aimTestActive()) {
                                                    strAimShort = MappingBridge.aimShort();
                                                } else {
                                                    strAimShort = BuildConfig.FLAVOR;
                                                }
                                                if (fpsFpsNow.ok()) {
                                                    long jRound = Math.round(fpsFpsNow.fps);
                                                    if (strAimShort.isEmpty()) {
                                                        String strShortName = shortName(r0);
                                                        if (fpsFpsNow.source == null) {
                                                            str4 = "SurfaceFlinger";
                                                        } else {
                                                            str4 = fpsFpsNow.source;
                                                        }
                                                        strAimShort = strShortName + " - " + str4;
                                                    }
                                                    setText("FPS  " + jRound + "\n" + strAimShort);
                                                } else {
                                                    if (strAimShort.isEmpty()) {
                                                        strAimShort = shortName(r0) + ": " + shortReason(fpsFpsNow.note);
                                                    }
                                                    setText("FPS  --\n" + strAimShort);
                                                }
                                            }
                                        }
                                        setText("FPS  --\nopen a game (nothing is in front)");
                                    }
                                    if (z) {
                                        ResumedPackage = GameBoost.resumedPackage(Shell.run(adbManager, "dumpsys activity activities | grep -E \"mResumedActivity|topResumedActivity\"", 8000L).trim());
                                        this.frontPkg = ResumedPackage;
                                        if (ResumedPackage != null) {
                                            GameBoost.setLastFront(this, ResumedPackage);
                                        }
                                        if (Game != null) {
                                        }
                                        if (ResumedPackage == null) {
                                            r7 = Game;
                                        } else {
                                            r7 = ResumedPackage;
                                        }
                                        if (r7 != null) {
                                            r12 = r19;
                                            r11 = r12;
                                            this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda47
                                                @Override // java.lang.Runnable
                                                public final void run() {
                                                    FpsOverlayService.this.lambda$loopBody$147();
                                                }
                                            });
                                            syncSnaps();
                                            i3 = i5 + 1;
                                            z = z;
                                            r14 = r11;
                                            if (z) {
                                                j = 10000;
                                            } else {
                                                if (this.fpsFails >= 3) {
                                                    i4 = 6000;
                                                } else {
                                                    i4 = 3000;
                                                }
                                                j = i4;
                                            }
                                            sleep(j);
                                            i5 = i3;
                                        } else {
                                            r12 = r19;
                                            r11 = r12;
                                            this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda47
                                                @Override // java.lang.Runnable
                                                public final void run() {
                                                    FpsOverlayService.this.lambda$loopBody$147();
                                                }
                                            });
                                            syncSnaps();
                                            i3 = i5 + 1;
                                            z = z;
                                            r14 = r11;
                                            if (z) {
                                                j = 10000;
                                            } else {
                                                if (this.fpsFails >= 3) {
                                                    i4 = 6000;
                                                } else {
                                                    i4 = 3000;
                                                }
                                                j = i4;
                                            }
                                            sleep(j);
                                            i5 = i3;
                                        }
                                    } else {
                                        if (i5 % 3 == 0) {
                                            ResumedPackage = GameBoost.resumedPackage(Shell.run(adbManager, "dumpsys activity activities | grep -E \"mResumedActivity|topResumedActivity\"", 8000L).trim());
                                            this.frontPkg = ResumedPackage;
                                            if (ResumedPackage != null) {
                                                GameBoost.setLastFront(this, ResumedPackage);
                                            }
                                            if (Game != null) {
                                            }
                                            if (ResumedPackage == null) {
                                                r7 = Game;
                                            } else {
                                                r7 = ResumedPackage;
                                            }
                                            if (r7 != null) {
                                                r12 = r19;
                                                r11 = r12;
                                            } else {
                                                r12 = r19;
                                                r11 = r12;
                                            }
                                        } else {
                                            str = BuildConfig.FLAVOR;
                                            r11 = r19;
                                        }
                                        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda47
                                            @Override // java.lang.Runnable
                                            public final void run() {
                                                FpsOverlayService.this.lambda$loopBody$147();
                                            }
                                        });
                                        syncSnaps();
                                        i3 = i5 + 1;
                                        z = z;
                                        r14 = r11;
                                        if (z) {
                                            j = 10000;
                                        } else {
                                            if (this.fpsFails >= 3) {
                                                i4 = 6000;
                                            } else {
                                                i4 = 3000;
                                            }
                                            j = i4;
                                        }
                                        sleep(j);
                                        i5 = i3;
                                    }
                                }
                            } else {
                                try {
                                    setText("FPS  --\nconnecting adb ...");
                                    adbManager = Adb.get(this);
                                    if (adbManager == null) {
                                        setText("FPS  --\nno adb: " + shortReason(Adb.lastError));
                                        sleep(5000L);
                                    } else {
                                        Game = GameBoost.game(this);
                                        if (this.frontPkg != null || this.frontPkg.isEmpty() || ignorableFront(this.frontPkg)) {
                                            r0 = Game;
                                        } else {
                                            r0 = this.frontPkg;
                                        }
                                        if (this.frontPkg == null && !this.frontPkg.isEmpty() && ignorableFront(this.frontPkg)) {
                                            z = true;
                                        } else {
                                            z = false;
                                        }
                                        try {
                                            FRONT = this.frontPkg;
                                            r19 = r14;
                                            if (z) {
                                                try {
                                                    setText("FPS  --\nopen a game (nothing is in front)");
                                                    i5 = i5;
                                                    z = z;
                                                } catch (Throwable th2) {
                                                    th = th2;
                                                    str = BuildConfig.FLAVOR;
                                                    r10 = r19;
                                                    r9 = r10;
                                                    r8 = r9;
                                                    String simpleName = th.getClass().getSimpleName();
                                                    if (th.getMessage() == null) {
                                                        str2 = str;
                                                    } else {
                                                        str2 = ": " + th.getMessage();
                                                    }
                                                    setText("FPS  --\n" + simpleName + str2);
                                                    i3 = i5;
                                                    r14 = r8;
                                                    if (z) {
                                                        j = 10000;
                                                    } else {
                                                        if (this.fpsFails >= 3) {
                                                            i4 = 6000;
                                                        } else {
                                                            i4 = 3000;
                                                        }
                                                        j = i4;
                                                    }
                                                    sleep(j);
                                                    i5 = i3;
                                                }
                                            } else {
                                                if (r0 != null) {
                                                    try {
                                                        if (r0.isEmpty()) {
                                                            fpsFpsNow = GameBoost.fpsNow(adbManager, r0);
                                                            if (fpsFpsNow.ok()) {
                                                                this.fpsFails = 0;
                                                            } else {
                                                                this.fpsFails++;
                                                            }
                                                            if (fpsFpsNow.ok()) {
                                                                jCurrentTimeMillis = System.currentTimeMillis();
                                                                if (Math.abs(fpsFpsNow.fps - this.lastFpsVal) < 0.5d) {
                                                                    this.lastFpsVal = fpsFpsNow.fps;
                                                                    this.lastFpsSameSince = 0L;
                                                                } else if (this.lastFpsSameSince == 0) {
                                                                    this.lastFpsSameSince = jCurrentTimeMillis;
                                                                } else if (jCurrentTimeMillis - this.lastFpsSameSince > 20000) {
                                                                    GameBoost.forgetLayer();
                                                                    Activator.log("FPS: the number has not moved for 20 s, so the layer is looked up again from scratch.");
                                                                    this.lastFpsSameSince = jCurrentTimeMillis;
                                                                }
                                                            } else {
                                                                GameBoost.forgetLayer();
                                                                this.lastFpsSameSince = 0L;
                                                            }
                                                            if (MappingBridge.aimTestActive()) {
                                                                strAimShort = MappingBridge.aimShort();
                                                            } else {
                                                                strAimShort = BuildConfig.FLAVOR;
                                                            }
                                                            if (fpsFpsNow.ok()) {
                                                                long jRound2 = Math.round(fpsFpsNow.fps);
                                                                if (strAimShort.isEmpty()) {
                                                                    String strShortName2 = shortName(r0);
                                                                    if (fpsFpsNow.source == null) {
                                                                        str4 = "SurfaceFlinger";
                                                                    } else {
                                                                        str4 = fpsFpsNow.source;
                                                                    }
                                                                    strAimShort = strShortName2 + " - " + str4;
                                                                }
                                                                setText("FPS  " + jRound2 + "\n" + strAimShort);
                                                            } else {
                                                                if (strAimShort.isEmpty()) {
                                                                    strAimShort = shortName(r0) + ": " + shortReason(fpsFpsNow.note);
                                                                }
                                                                setText("FPS  --\n" + strAimShort);
                                                            }
                                                        }
                                                    } catch (Throwable th3) {
                                                        th = th3;
                                                        str = BuildConfig.FLAVOR;
                                                        r10 = r19;
                                                        r9 = r10;
                                                        r8 = r9;
                                                        String simpleName2 = th.getClass().getSimpleName();
                                                        if (th.getMessage() == null) {
                                                            str2 = str;
                                                        } else {
                                                            str2 = ": " + th.getMessage();
                                                        }
                                                        setText("FPS  --\n" + simpleName2 + str2);
                                                        i3 = i5;
                                                        r14 = r8;
                                                        if (z) {
                                                            j = 10000;
                                                        } else {
                                                            if (this.fpsFails >= 3) {
                                                                i4 = 6000;
                                                            } else {
                                                                i4 = 3000;
                                                            }
                                                            j = i4;
                                                        }
                                                        sleep(j);
                                                        i5 = i3;
                                                    }
                                                }
                                                setText("FPS  --\nopen a game (nothing is in front)");
                                            }
                                            if (z) {
                                                try {
                                                    if (i5 % 3 == 0) {
                                                        try {
                                                            ResumedPackage = GameBoost.resumedPackage(Shell.run(adbManager, "dumpsys activity activities | grep -E \"mResumedActivity|topResumedActivity\"", 8000L).trim());
                                                            this.frontPkg = ResumedPackage;
                                                            if (ResumedPackage != null && !ResumedPackage.isEmpty() && !ignorableFront(ResumedPackage)) {
                                                                GameBoost.setLastFront(this, ResumedPackage);
                                                            }
                                                            if (Game != null || Game.isEmpty() || ResumedPackage == null || !ResumedPackage.equals(Game)) {
                                                            }
                                                            if (ResumedPackage == null) {
                                                                r7 = Game;
                                                            } else {
                                                                r7 = ResumedPackage;
                                                            }
                                                            if (r7 != null || r7.isEmpty()) {
                                                                r12 = r19;
                                                            } else {
                                                                Object r15 = r19;
                                                                try {
                                                                    if (r7.equals(r15)) {
                                                                        r12 = r15;
                                                                    } else {
                                                                        try {
                                                                            if (this.editView == null) {
                                                                                try {
                                                                                    strAuto = Profiles.auto(this, r7, this.lastSwitched);
                                                                                } catch (Throwable th4) {
                                                                                    th = th4;
                                                                                    r13 = r7;
                                                                                    str = BuildConfig.FLAVOR;
                                                                                    z = z;
                                                                                    r10 = r13;
                                                                                    r9 = r10;
                                                                                    r8 = r9;
                                                                                    String simpleName3 = th.getClass().getSimpleName();
                                                                                    if (th.getMessage() == null) {
                                                                                        str2 = str;
                                                                                    } else {
                                                                                        str2 = ": " + th.getMessage();
                                                                                    }
                                                                                    setText("FPS  --\n" + simpleName3 + str2);
                                                                                    i3 = i5;
                                                                                    r14 = r8;
                                                                                    if (z) {
                                                                                        j = 10000;
                                                                                    } else {
                                                                                        if (this.fpsFails >= 3) {
                                                                                            i4 = 6000;
                                                                                        } else {
                                                                                            i4 = 3000;
                                                                                        }
                                                                                        j = i4;
                                                                                    }
                                                                                    sleep(j);
                                                                                    i5 = i3;
                                                                                }
                                                                            } else {
                                                                                strAuto = null;
                                                                            }
                                                                            if (strAuto != null) {
                                                                                this.lastSwitched = r7;
                                                                                String[] strArrSplit = strAuto.split("\n");
                                                                                int length = strArrSplit.length;
                                                                                int i6 = 0;
                                                                                while (i6 < length) {
                                                                                    String[] strArr = strArrSplit;
                                                                                    Activator.log("Switch by itself: " + strArrSplit[i6]);
                                                                                    i6++;
                                                                                    strArrSplit = strArr;
                                                                                }
                                                                            } else {
                                                                                String strAuto2 = this.editView == null ? Advisor.auto(this, r7) : null;
                                                                                if (strAuto2 != null) {
                                                                                    String[] strArrSplit2 = strAuto2.split("\n");
                                                                                    int length2 = strArrSplit2.length;
                                                                                    int i7 = 0;
                                                                                    while (i7 < length2) {
                                                                                        String[] strArr2 = strArrSplit2;
                                                                                        Activator.log("Rules set up " + r7 + ": " + strArrSplit2[i7]);
                                                                                        i7++;
                                                                                        strArrSplit2 = strArr2;
                                                                                    }
                                                                                }
                                                                                String strApplyInput = GameBoost.applyInput(this, r7);
                                                                                if (strApplyInput != null && !strApplyInput.startsWith("no mouse settings")) {
                                                                                    Activator.log("Mouse settings for " + r7 + ": " + strApplyInput);
                                                                                }
                                                                            }
                                                                            if (r7.equals(Game)) {
                                                                                GameBoost.addPlaytime(this, Game, 6);
                                                                            }
                                                                            if (!r7.equals(Game) || r7.equals(this.lastLaunched)) {
                                                                                str3 = "\n";
                                                                                if (!r7.equals(Game)) {
                                                                                    this.lastLaunched = null;
                                                                                }
                                                                            } else {
                                                                                this.lastLaunched = r7;
                                                                                if (GameBoost.cleanLaunch(this)) {
                                                                                    Activator.log("Game opened outside the drawer: clean launch is ON, nothing changed.");
                                                                                    str3 = "\n";
                                                                                } else if (GameBoost.launchDoneRecently(this, r7)) {
                                                                                    Activator.log("Game launch actions: already run on the way into " + r7 + ".");
                                                                                    str3 = "\n";
                                                                                } else {
                                                                                    try {
                                                                                        if (!DisplayTweaks.modified(this)) {
                                                                                            int iLaunchDres = GameBoost.launchDres(this, r7);
                                                                                            int iLaunchDden = GameBoost.launchDden(this, r7);
                                                                                            if (iLaunchDres < 100 || iLaunchDden > 0) {
                                                                                                Activator.log("Screen for " + r7 + " (opened outside the drawer, so after it started): " + DisplayTweaks.applyProfile(adbManager, this, iLaunchDres, iLaunchDden).replace('\n', ' '));
                                                                                            }
                                                                                        }
                                                                                    } catch (Throwable th5) {
                                                                                        Trace.swallow("launch.screen", th5);
                                                                                    }
                                                                                    String strRunLaunch = GameBoost.runLaunch(this, adbManager, r7);
                                                                                    try {
                                                                                        if (MappingBridge.running()) {
                                                                                            str3 = "\n";
                                                                                        } else {
                                                                                            str3 = "\n";
                                                                                            try {
                                                                                                String strEnsure = MappingBridge.ensure(this, 20000L);
                                                                                                if (!strEnsure.isEmpty()) {
                                                                                                    setPanelStatus(strEnsure);
                                                                                                }
                                                                                            } catch (Throwable th6) {
                                                                                                th = th6;
                                                                                                Trace.swallow("bridge.late", th);
                                                                                            }
                                                                                        }
                                                                                    } catch (Throwable th7) {
                                                                                        th = th7;
                                                                                        str3 = "\n";
                                                                                    }
                                                                                    try {
                                                                                        Activator.log(GameBoost.hzBoost(this, adbManager));
                                                                                    } catch (Throwable th8) {
                                                                                        Trace.swallow("hz.boost", th8);
                                                                                    }
                                                                                    if (strRunLaunch.isEmpty()) {
                                                                                        Activator.log("Game launch actions: none switched on for " + r7 + ".");
                                                                                    } else {
                                                                                        for (String str5 : strRunLaunch.split(str3)) {
                                                                                            Activator.log(str5);
                                                                                        }
                                                                                    }
                                                                                }
                                                                            }
                                                                            if (Game != null && !Game.isEmpty() && Game.equals(r7)) {
                                                                                this.seenFront = true;
                                                                            }
                                                                            try {
                                                                                if (Game == null || Game.isEmpty() || Game.equals(r7)) {
                                                                                    j2 = 90000;
                                                                                } else {
                                                                                    if (this.seenFront) {
                                                                                        j2 = 90000;
                                                                                    } else {
                                                                                        j2 = 90000;
                                                                                        if (this.launchedAt <= 0 || System.currentTimeMillis() - this.launchedAt <= 90000) {
                                                                                        }
                                                                                        if (z2) {
                                                                                            this.leaveChecks++;
                                                                                        } else {
                                                                                            try {
                                                                                                this.leaveChecks = 0;
                                                                                                this.screenDone = false;
                                                                                                this.dndDone = false;
                                                                                                this.dndTries = 0;
                                                                                            } catch (Throwable th9) {
                                                                                                th = th9;
                                                                                                str = BuildConfig.FLAVOR;
                                                                                                r11 = r7;
                                                                                                z = z;
                                                                                                r8 = r11;
                                                                                                String simpleName4 = th.getClass().getSimpleName();
                                                                                                if (th.getMessage() == null) {
                                                                                                    str2 = str;
                                                                                                } else {
                                                                                                    str2 = ": " + th.getMessage();
                                                                                                }
                                                                                                setText("FPS  --\n" + simpleName4 + str2);
                                                                                                i3 = i5;
                                                                                                r14 = r8;
                                                                                                if (z) {
                                                                                                    j = 10000;
                                                                                                } else {
                                                                                                    if (this.fpsFails >= 3) {
                                                                                                        i4 = 6000;
                                                                                                    } else {
                                                                                                        i4 = 3000;
                                                                                                    }
                                                                                                    j = i4;
                                                                                                }
                                                                                                sleep(j);
                                                                                                i5 = i3;
                                                                                            }
                                                                                        }
                                                                                        if (z2) {
                                                                                            try {
                                                                                                if (this.leaveChecks >= 2 || Game.equals(this.restoredFor)) {
                                                                                                    str = BuildConfig.FLAVOR;
                                                                                                } else {
                                                                                                    String str6 = " (will try again)";
                                                                                                    if (this.screenDone) {
                                                                                                        str = BuildConfig.FLAVOR;
                                                                                                    } else {
                                                                                                        if (ResumedPackage == null || ResumedPackage.isEmpty() || ResumedPackage.equals(Game)) {
                                                                                                            str = BuildConfig.FLAVOR;
                                                                                                            z3 = false;
                                                                                                        } else {
                                                                                                            if (!this.seenFront || this.leaveChecks < 3) {
                                                                                                                if (this.seenFront || this.launchedAt <= 0) {
                                                                                                                    str = BuildConfig.FLAVOR;
                                                                                                                } else {
                                                                                                                    long jCurrentTimeMillis2 = System.currentTimeMillis();
                                                                                                                    str = BuildConfig.FLAVOR;
                                                                                                                    if (jCurrentTimeMillis2 - this.launchedAt > j2) {
                                                                                                                    }
                                                                                                                }
                                                                                                                z3 = false;
                                                                                                            } else {
                                                                                                                str = BuildConfig.FLAVOR;
                                                                                                            }
                                                                                                            z3 = true;
                                                                                                        }
                                                                                                        try {
                                                                                                            if (!DisplayTweaks.modified(this) || z3) {
                                                                                                                if (DisplayTweaks.modified(this)) {
                                                                                                                    String strRestoreResolution = DisplayTweaks.restoreResolution(adbManager, this);
                                                                                                                    boolean zModified = DisplayTweaks.modified(this);
                                                                                                                    if (!zModified) {
                                                                                                                        GameBoost.setDres(this, 100);
                                                                                                                        this.screenDone = true;
                                                                                                                    }
                                                                                                                    Activator.log("Screen after leaving " + Game + ": " + strRestoreResolution.replace('\n', ' ') + (!zModified ? str : " (will try again)"));
                                                                                                                } else {
                                                                                                                    this.screenDone = true;
                                                                                                                }
                                                                                                            }
                                                                                                        } catch (Throwable th10) {
                                                                                                            th = th10;
                                                                                                            r13 = r7;
                                                                                                            z = z;
                                                                                                            r10 = r13;
                                                                                                            r9 = r10;
                                                                                                            r8 = r9;
                                                                                                            String simpleName5 = th.getClass().getSimpleName();
                                                                                                            if (th.getMessage() == null) {
                                                                                                                str2 = str;
                                                                                                            } else {
                                                                                                                str2 = ": " + th.getMessage();
                                                                                                            }
                                                                                                            setText("FPS  --\n" + simpleName5 + str2);
                                                                                                            i3 = i5;
                                                                                                            r14 = r8;
                                                                                                            if (z) {
                                                                                                                j = 10000;
                                                                                                            } else {
                                                                                                                if (this.fpsFails >= 3) {
                                                                                                                    i4 = 6000;
                                                                                                                } else {
                                                                                                                    i4 = 3000;
                                                                                                                }
                                                                                                                j = i4;
                                                                                                            }
                                                                                                            sleep(j);
                                                                                                            i5 = i3;
                                                                                                        }
                                                                                                    }
                                                                                                    if (!this.dndDone) {
                                                                                                        if (GameBoost.dndByApp(this)) {
                                                                                                            String strDndRestore = GameBoost.dndRestore(this);
                                                                                                            this.dndTries++;
                                                                                                            boolean z4 = strDndRestore.contains("kept") || strDndRestore.contains("needs access") || strDndRestore.startsWith("failed");
                                                                                                            if (!z4 || this.dndTries >= 3) {
                                                                                                                str6 = str;
                                                                                                            }
                                                                                                            Activator.log("Do Not Disturb after leaving " + Game + ": " + strDndRestore + str6);
                                                                                                            if (!z4 || this.dndTries >= 3) {
                                                                                                                GameBoost.setDndByApp(this, false);
                                                                                                                this.dndDone = true;
                                                                                                            }
                                                                                                        } else {
                                                                                                            this.dndDone = true;
                                                                                                        }
                                                                                                    }
                                                                                                    if (this.screenDone && this.dndDone) {
                                                                                                        this.restoredFor = Game;
                                                                                                        try {
                                                                                                            String strHzRestore = GameBoost.hzRestore(this, adbManager);
                                                                                                            if (!strHzRestore.isEmpty()) {
                                                                                                                Activator.log("Left " + Game + ": " + strHzRestore);
                                                                                                            }
                                                                                                        } catch (Throwable th11) {
                                                                                                            Trace.swallow("hz.restore", th11);
                                                                                                        }
                                                                                                        String[] strArrSplit3 = GameBoost.undoLaunch(this, adbManager).split(str3);
                                                                                                        for (String str7 : strArrSplit3) {
                                                                                                            Activator.log("Left " + Game + ": " + str7);
                                                                                                        }
                                                                                                        Activator.log("Left " + Game + ": apps that Game mode force-stopped, apps closed by the launch action, and trimmed caches are NOT brought back. Nothing can undo those; Android starts apps again when they are needed.");
                                                                                                        Activator.log("Left " + Game + ": the drawer is closing. Pointer settings go back as it stops.");
                                                                                                        Background.setOverlayWanted(this, false);
                                                                                                        this.seenFront = false;
                                                                                                        this.launchedAt = 0L;
                                                                                                        stopSelf();
                                                                                                        return;
                                                                                                    }
                                                                                                }
                                                                                            } catch (Throwable th12) {
                                                                                                th = th12;
                                                                                                str = BuildConfig.FLAVOR;
                                                                                            }
                                                                                        } else {
                                                                                            str = BuildConfig.FLAVOR;
                                                                                        }
                                                                                        if (Game != null) {
                                                                                            try {
                                                                                                if (Game.equals(r7)) {
                                                                                                    try {
                                                                                                        this.restoredFor = null;
                                                                                                    } catch (Throwable th13) {
                                                                                                        th = th13;
                                                                                                        r9 = r7;
                                                                                                        z = z;
                                                                                                        r8 = r9;
                                                                                                        String simpleName6 = th.getClass().getSimpleName();
                                                                                                        if (th.getMessage() == null) {
                                                                                                            str2 = str;
                                                                                                        } else {
                                                                                                            str2 = ": " + th.getMessage();
                                                                                                        }
                                                                                                        setText("FPS  --\n" + simpleName6 + str2);
                                                                                                        i3 = i5;
                                                                                                        r14 = r8;
                                                                                                    }
                                                                                                }
                                                                                            } catch (Throwable th14) {
                                                                                                th = th14;
                                                                                            }
                                                                                        }
                                                                                        if (MappingBridge.running()) {
                                                                                            if (r7.equals(Game)) {
                                                                                                MappingBridge.push(this, Game);
                                                                                                try {
                                                                                                    MappingBridge.mode(false);
                                                                                                } catch (Throwable th15) {
                                                                                                    th = th15;
                                                                                                    r11 = r7;
                                                                                                    z = z;
                                                                                                    r8 = r11;
                                                                                                    String simpleName7 = th.getClass().getSimpleName();
                                                                                                    if (th.getMessage() == null) {
                                                                                                        str2 = str;
                                                                                                    } else {
                                                                                                        str2 = ": " + th.getMessage();
                                                                                                    }
                                                                                                    setText("FPS  --\n" + simpleName7 + str2);
                                                                                                    i3 = i5;
                                                                                                    r14 = r8;
                                                                                                    if (z) {
                                                                                                        j = 10000;
                                                                                                    } else {
                                                                                                        if (this.fpsFails >= 3) {
                                                                                                            i4 = 6000;
                                                                                                        } else {
                                                                                                            i4 = 3000;
                                                                                                        }
                                                                                                        j = i4;
                                                                                                    }
                                                                                                    sleep(j);
                                                                                                    i5 = i3;
                                                                                                }
                                                                                            } else {
                                                                                                MappingBridge.mode(true);
                                                                                            }
                                                                                            if (!r7.equals(Game) && !Controls.load(this, r7).isEmpty()) {
                                                                                                MappingBridge.push(this, r7);
                                                                                                Activator.log("Controls for " + r7 + " (" + Profiles.label(this, r7) + ") sent again: " + Controls.load(this, r7).size() + " control(s), because that app is in front.");
                                                                                            }
                                                                                        }
                                                                                        r11 = r7;
                                                                                    }
                                                                                    z2 = true;
                                                                                    if (z2) {
                                                                                        this.leaveChecks++;
                                                                                    } else {
                                                                                        this.leaveChecks = 0;
                                                                                        this.screenDone = false;
                                                                                        this.dndDone = false;
                                                                                        this.dndTries = 0;
                                                                                    }
                                                                                    if (z2) {
                                                                                        str = BuildConfig.FLAVOR;
                                                                                    } else if (this.leaveChecks >= 2) {
                                                                                        str = BuildConfig.FLAVOR;
                                                                                    } else {
                                                                                        str = BuildConfig.FLAVOR;
                                                                                    }
                                                                                    if (Game != null) {
                                                                                        if (Game.equals(r7)) {
                                                                                            this.restoredFor = null;
                                                                                        }
                                                                                    }
                                                                                    if (MappingBridge.running()) {
                                                                                        if (r7.equals(Game)) {
                                                                                            MappingBridge.push(this, Game);
                                                                                            MappingBridge.mode(false);
                                                                                        } else {
                                                                                            MappingBridge.mode(true);
                                                                                        }
                                                                                        if (!r7.equals(Game)) {
                                                                                            MappingBridge.push(this, r7);
                                                                                            Activator.log("Controls for " + r7 + " (" + Profiles.label(this, r7) + ") sent again: " + Controls.load(this, r7).size() + " control(s), because that app is in front.");
                                                                                        }
                                                                                    }
                                                                                    r11 = r7;
                                                                                }
                                                                                if (MappingBridge.running()) {
                                                                                    if (r7.equals(Game)) {
                                                                                        MappingBridge.push(this, Game);
                                                                                        MappingBridge.mode(false);
                                                                                    } else {
                                                                                        MappingBridge.mode(true);
                                                                                    }
                                                                                    if (!r7.equals(Game)) {
                                                                                        MappingBridge.push(this, r7);
                                                                                        Activator.log("Controls for " + r7 + " (" + Profiles.label(this, r7) + ") sent again: " + Controls.load(this, r7).size() + " control(s), because that app is in front.");
                                                                                    }
                                                                                }
                                                                                r11 = r7;
                                                                            } catch (Throwable th16) {
                                                                                th = th16;
                                                                                r11 = r7;
                                                                                z = z;
                                                                                r8 = r11;
                                                                                String simpleName8 = th.getClass().getSimpleName();
                                                                                if (th.getMessage() == null) {
                                                                                    str2 = str;
                                                                                } else {
                                                                                    str2 = ": " + th.getMessage();
                                                                                }
                                                                                setText("FPS  --\n" + simpleName8 + str2);
                                                                                i3 = i5;
                                                                                r14 = r8;
                                                                                if (z) {
                                                                                    j = 10000;
                                                                                } else {
                                                                                    if (this.fpsFails >= 3) {
                                                                                        i4 = 6000;
                                                                                    } else {
                                                                                        i4 = 3000;
                                                                                    }
                                                                                    j = i4;
                                                                                }
                                                                                sleep(j);
                                                                                i5 = i3;
                                                                            }
                                                                            z2 = false;
                                                                            if (z2) {
                                                                                this.leaveChecks++;
                                                                            } else {
                                                                                this.leaveChecks = 0;
                                                                                this.screenDone = false;
                                                                                this.dndDone = false;
                                                                                this.dndTries = 0;
                                                                            }
                                                                            if (z2) {
                                                                                str = BuildConfig.FLAVOR;
                                                                            } else if (this.leaveChecks >= 2) {
                                                                                str = BuildConfig.FLAVOR;
                                                                            } else {
                                                                                str = BuildConfig.FLAVOR;
                                                                            }
                                                                            if (Game != null) {
                                                                                if (Game.equals(r7)) {
                                                                                    this.restoredFor = null;
                                                                                }
                                                                            }
                                                                        } catch (Throwable th17) {
                                                                            th = th17;
                                                                            str = BuildConfig.FLAVOR;
                                                                        }
                                                                    }
                                                                } catch (Throwable th18) {
                                                                    th = th18;
                                                                    r11 = r15;
                                                                    z = z;
                                                                    r8 = r11;
                                                                    String simpleName9 = th.getClass().getSimpleName();
                                                                    if (th.getMessage() == null) {
                                                                        str2 = str;
                                                                    } else {
                                                                        str2 = ": " + th.getMessage();
                                                                    }
                                                                    setText("FPS  --\n" + simpleName9 + str2);
                                                                    i3 = i5;
                                                                    r14 = r8;
                                                                    if (z) {
                                                                        j = 10000;
                                                                    } else {
                                                                        if (this.fpsFails >= 3) {
                                                                            i4 = 6000;
                                                                        } else {
                                                                            i4 = 3000;
                                                                        }
                                                                        j = i4;
                                                                    }
                                                                    sleep(j);
                                                                    i5 = i3;
                                                                }
                                                            }
                                                            r11 = r12;
                                                        } catch (Throwable th19) {
                                                            th = th19;
                                                            r11 = r19;
                                                        }
                                                    } else {
                                                        str = BuildConfig.FLAVOR;
                                                        r11 = r19;
                                                    }
                                                    try {
                                                        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda47
                                                            @Override // java.lang.Runnable
                                                            public final void run() {
                                                                FpsOverlayService.this.lambda$loopBody$147();
                                                            }
                                                        });
                                                        try {
                                                            syncSnaps();
                                                        } catch (Throwable th20) {
                                                            Trace.swallow("snaps.sync", th20);
                                                        }
                                                        i3 = i5 + 1;
                                                        z = z;
                                                        r14 = r11;
                                                    } catch (Throwable th21) {
                                                        th = th21;
                                                        z = z;
                                                        r8 = r11;
                                                        String simpleName10 = th.getClass().getSimpleName();
                                                        if (th.getMessage() == null) {
                                                            str2 = str;
                                                        } else {
                                                            str2 = ": " + th.getMessage();
                                                        }
                                                        setText("FPS  --\n" + simpleName10 + str2);
                                                        i3 = i5;
                                                        r14 = r8;
                                                    }
                                                } catch (Throwable th22) {
                                                    th = th22;
                                                    str = BuildConfig.FLAVOR;
                                                    r13 = r19;
                                                    z = z;
                                                    r10 = r13;
                                                    r9 = r10;
                                                    r8 = r9;
                                                    String simpleName11 = th.getClass().getSimpleName();
                                                    if (th.getMessage() == null) {
                                                        str2 = str;
                                                    } else {
                                                        str2 = ": " + th.getMessage();
                                                    }
                                                    setText("FPS  --\n" + simpleName11 + str2);
                                                    i3 = i5;
                                                    r14 = r8;
                                                    if (z) {
                                                        j = 10000;
                                                    } else {
                                                        if (this.fpsFails >= 3) {
                                                            i4 = 6000;
                                                        } else {
                                                            i4 = 3000;
                                                        }
                                                        j = i4;
                                                    }
                                                    sleep(j);
                                                    i5 = i3;
                                                }
                                                if (z) {
                                                    j = 10000;
                                                } else {
                                                    if (this.fpsFails >= 3) {
                                                        i4 = 6000;
                                                    } else {
                                                        i4 = 3000;
                                                    }
                                                    j = i4;
                                                }
                                                sleep(j);
                                                i5 = i3;
                                            } else {
                                                ResumedPackage = GameBoost.resumedPackage(Shell.run(adbManager, "dumpsys activity activities | grep -E \"mResumedActivity|topResumedActivity\"", 8000L).trim());
                                                this.frontPkg = ResumedPackage;
                                                if (ResumedPackage != null) {
                                                    GameBoost.setLastFront(this, ResumedPackage);
                                                }
                                                if (Game != null) {
                                                }
                                                if (ResumedPackage == null) {
                                                    r7 = Game;
                                                } else {
                                                    r7 = ResumedPackage;
                                                }
                                                if (r7 != null) {
                                                    r12 = r19;
                                                    r11 = r12;
                                                    this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda47
                                                        @Override // java.lang.Runnable
                                                        public final void run() {
                                                            FpsOverlayService.this.lambda$loopBody$147();
                                                        }
                                                    });
                                                    syncSnaps();
                                                    i3 = i5 + 1;
                                                    z = z;
                                                    r14 = r11;
                                                    if (z) {
                                                        j = 10000;
                                                    } else {
                                                        if (this.fpsFails >= 3) {
                                                            i4 = 6000;
                                                        } else {
                                                            i4 = 3000;
                                                        }
                                                        j = i4;
                                                    }
                                                    sleep(j);
                                                    i5 = i3;
                                                } else {
                                                    r12 = r19;
                                                    r11 = r12;
                                                    this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda47
                                                        @Override // java.lang.Runnable
                                                        public final void run() {
                                                            FpsOverlayService.this.lambda$loopBody$147();
                                                        }
                                                    });
                                                    syncSnaps();
                                                    i3 = i5 + 1;
                                                    z = z;
                                                    r14 = r11;
                                                    if (z) {
                                                        j = 10000;
                                                    } else {
                                                        if (this.fpsFails >= 3) {
                                                            i4 = 6000;
                                                        } else {
                                                            i4 = 3000;
                                                        }
                                                        j = i4;
                                                    }
                                                    sleep(j);
                                                    i5 = i3;
                                                }
                                            }
                                        } catch (Throwable th23) {
                                            th = th23;
                                            i5 = i5;
                                            str = BuildConfig.FLAVOR;
                                            r10 = r14;
                                        }
                                    }
                                } catch (Throwable th24) {
                                    th = th24;
                                    i5 = i5;
                                    str = BuildConfig.FLAVOR;
                                    z = false;
                                    r9 = r14;
                                    r8 = r9;
                                    String simpleName12 = th.getClass().getSimpleName();
                                    if (th.getMessage() == null) {
                                        str2 = str;
                                    } else {
                                        str2 = ": " + th.getMessage();
                                    }
                                    setText("FPS  --\n" + simpleName12 + str2);
                                    i3 = i5;
                                    r14 = r8;
                                    if (z) {
                                        j = 10000;
                                    } else {
                                        if (this.fpsFails >= 3) {
                                            i4 = 6000;
                                        } else {
                                            i4 = 3000;
                                        }
                                        j = i4;
                                    }
                                    sleep(j);
                                    i5 = i3;
                                }
                            }
                        } catch (Throwable th25) {
                            th = th25;
                            i5 = i5;
                            str = BuildConfig.FLAVOR;
                            z = false;
                            r8 = r14;
                        }
                    } else {
                        sleep(10000L);
                    }
                } catch (Throwable th26) {
                    Trace.swallow("fps.screen", th26);
                }
            } else {
                selfCost();
                i = MappingBridge.generation;
                i2 = this.seenGen;
                str = BuildConfig.FLAVOR;
                r14 = r14;
                if (i != i2) {
                    this.seenGen = MappingBridge.generation;
                    this.fireSig = BuildConfig.FLAVOR;
                    Activator.log("The helper (re)connected, so mode, controls and the fire area are sent again.");
                    r14 = null;
                }
                if (Adb.connected()) {
                    setText("FPS  --\nconnecting adb ...");
                    adbManager = Adb.get(this);
                    if (adbManager == null) {
                        setText("FPS  --\nno adb: " + shortReason(Adb.lastError));
                        sleep(5000L);
                    } else {
                        Game = GameBoost.game(this);
                        if (this.frontPkg != null) {
                            r0 = Game;
                        } else {
                            r0 = Game;
                        }
                        if (this.frontPkg == null) {
                            z = false;
                        } else {
                            z = false;
                        }
                        FRONT = this.frontPkg;
                        r19 = r14;
                        if (z) {
                            setText("FPS  --\nopen a game (nothing is in front)");
                            i5 = i5;
                            z = z;
                        } else {
                            if (r0 != null) {
                                if (r0.isEmpty()) {
                                    fpsFpsNow = GameBoost.fpsNow(adbManager, r0);
                                    if (fpsFpsNow.ok()) {
                                        this.fpsFails = 0;
                                    } else {
                                        this.fpsFails++;
                                    }
                                    if (fpsFpsNow.ok()) {
                                        jCurrentTimeMillis = System.currentTimeMillis();
                                        if (Math.abs(fpsFpsNow.fps - this.lastFpsVal) < 0.5d) {
                                            this.lastFpsVal = fpsFpsNow.fps;
                                            this.lastFpsSameSince = 0L;
                                        } else if (this.lastFpsSameSince == 0) {
                                            this.lastFpsSameSince = jCurrentTimeMillis;
                                        } else if (jCurrentTimeMillis - this.lastFpsSameSince > 20000) {
                                            GameBoost.forgetLayer();
                                            Activator.log("FPS: the number has not moved for 20 s, so the layer is looked up again from scratch.");
                                            this.lastFpsSameSince = jCurrentTimeMillis;
                                        }
                                    } else {
                                        GameBoost.forgetLayer();
                                        this.lastFpsSameSince = 0L;
                                    }
                                    if (MappingBridge.aimTestActive()) {
                                        strAimShort = MappingBridge.aimShort();
                                    } else {
                                        strAimShort = BuildConfig.FLAVOR;
                                    }
                                    if (fpsFpsNow.ok()) {
                                        long jRound3 = Math.round(fpsFpsNow.fps);
                                        if (strAimShort.isEmpty()) {
                                            String strShortName3 = shortName(r0);
                                            if (fpsFpsNow.source == null) {
                                                str4 = "SurfaceFlinger";
                                            } else {
                                                str4 = fpsFpsNow.source;
                                            }
                                            strAimShort = strShortName3 + " - " + str4;
                                        }
                                        setText("FPS  " + jRound3 + "\n" + strAimShort);
                                    } else {
                                        if (strAimShort.isEmpty()) {
                                            strAimShort = shortName(r0) + ": " + shortReason(fpsFpsNow.note);
                                        }
                                        setText("FPS  --\n" + strAimShort);
                                    }
                                }
                            }
                            setText("FPS  --\nopen a game (nothing is in front)");
                        }
                        if (z) {
                            if (i5 % 3 == 0) {
                                ResumedPackage = GameBoost.resumedPackage(Shell.run(adbManager, "dumpsys activity activities | grep -E \"mResumedActivity|topResumedActivity\"", 8000L).trim());
                                this.frontPkg = ResumedPackage;
                                if (ResumedPackage != null) {
                                    GameBoost.setLastFront(this, ResumedPackage);
                                }
                                if (Game != null) {
                                }
                                if (ResumedPackage == null) {
                                    r7 = Game;
                                } else {
                                    r7 = ResumedPackage;
                                }
                                if (r7 != null) {
                                    r12 = r19;
                                    r11 = r12;
                                } else {
                                    r12 = r19;
                                    r11 = r12;
                                }
                            } else {
                                str = BuildConfig.FLAVOR;
                                r11 = r19;
                            }
                            this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda47
                                @Override // java.lang.Runnable
                                public final void run() {
                                    FpsOverlayService.this.lambda$loopBody$147();
                                }
                            });
                            syncSnaps();
                            i3 = i5 + 1;
                            z = z;
                            r14 = r11;
                            if (z) {
                                j = 10000;
                            } else {
                                if (this.fpsFails >= 3) {
                                    i4 = 6000;
                                } else {
                                    i4 = 3000;
                                }
                                j = i4;
                            }
                            sleep(j);
                            i5 = i3;
                        } else {
                            ResumedPackage = GameBoost.resumedPackage(Shell.run(adbManager, "dumpsys activity activities | grep -E \"mResumedActivity|topResumedActivity\"", 8000L).trim());
                            this.frontPkg = ResumedPackage;
                            if (ResumedPackage != null) {
                                GameBoost.setLastFront(this, ResumedPackage);
                            }
                            if (Game != null) {
                            }
                            if (ResumedPackage == null) {
                                r7 = Game;
                            } else {
                                r7 = ResumedPackage;
                            }
                            if (r7 != null) {
                                r12 = r19;
                                r11 = r12;
                                this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda47
                                    @Override // java.lang.Runnable
                                    public final void run() {
                                        FpsOverlayService.this.lambda$loopBody$147();
                                    }
                                });
                                syncSnaps();
                                i3 = i5 + 1;
                                z = z;
                                r14 = r11;
                                if (z) {
                                    j = 10000;
                                } else {
                                    if (this.fpsFails >= 3) {
                                        i4 = 6000;
                                    } else {
                                        i4 = 3000;
                                    }
                                    j = i4;
                                }
                                sleep(j);
                                i5 = i3;
                            } else {
                                r12 = r19;
                                r11 = r12;
                                this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda47
                                    @Override // java.lang.Runnable
                                    public final void run() {
                                        FpsOverlayService.this.lambda$loopBody$147();
                                    }
                                });
                                syncSnaps();
                                i3 = i5 + 1;
                                z = z;
                                r14 = r11;
                                if (z) {
                                    j = 10000;
                                } else {
                                    if (this.fpsFails >= 3) {
                                        i4 = 6000;
                                    } else {
                                        i4 = 3000;
                                    }
                                    j = i4;
                                }
                                sleep(j);
                                i5 = i3;
                            }
                        }
                    }
                } else {
                    adbManager = Adb.get(this);
                    if (adbManager == null) {
                        setText("FPS  --\nno adb: " + shortReason(Adb.lastError));
                        sleep(5000L);
                    } else {
                        Game = GameBoost.game(this);
                        if (this.frontPkg != null) {
                            r0 = Game;
                        } else {
                            r0 = Game;
                        }
                        if (this.frontPkg == null) {
                            z = false;
                        } else {
                            z = false;
                        }
                        FRONT = this.frontPkg;
                        r19 = r14;
                        if (z) {
                            setText("FPS  --\nopen a game (nothing is in front)");
                            i5 = i5;
                            z = z;
                        } else {
                            if (r0 != null) {
                                if (r0.isEmpty()) {
                                    fpsFpsNow = GameBoost.fpsNow(adbManager, r0);
                                    if (fpsFpsNow.ok()) {
                                        this.fpsFails = 0;
                                    } else {
                                        this.fpsFails++;
                                    }
                                    if (fpsFpsNow.ok()) {
                                        jCurrentTimeMillis = System.currentTimeMillis();
                                        if (Math.abs(fpsFpsNow.fps - this.lastFpsVal) < 0.5d) {
                                            this.lastFpsVal = fpsFpsNow.fps;
                                            this.lastFpsSameSince = 0L;
                                        } else if (this.lastFpsSameSince == 0) {
                                            this.lastFpsSameSince = jCurrentTimeMillis;
                                        } else if (jCurrentTimeMillis - this.lastFpsSameSince > 20000) {
                                            GameBoost.forgetLayer();
                                            Activator.log("FPS: the number has not moved for 20 s, so the layer is looked up again from scratch.");
                                            this.lastFpsSameSince = jCurrentTimeMillis;
                                        }
                                    } else {
                                        GameBoost.forgetLayer();
                                        this.lastFpsSameSince = 0L;
                                    }
                                    if (MappingBridge.aimTestActive()) {
                                        strAimShort = MappingBridge.aimShort();
                                    } else {
                                        strAimShort = BuildConfig.FLAVOR;
                                    }
                                    if (fpsFpsNow.ok()) {
                                        long jRound4 = Math.round(fpsFpsNow.fps);
                                        if (strAimShort.isEmpty()) {
                                            String strShortName4 = shortName(r0);
                                            if (fpsFpsNow.source == null) {
                                                str4 = "SurfaceFlinger";
                                            } else {
                                                str4 = fpsFpsNow.source;
                                            }
                                            strAimShort = strShortName4 + " - " + str4;
                                        }
                                        setText("FPS  " + jRound4 + "\n" + strAimShort);
                                    } else {
                                        if (strAimShort.isEmpty()) {
                                            strAimShort = shortName(r0) + ": " + shortReason(fpsFpsNow.note);
                                        }
                                        setText("FPS  --\n" + strAimShort);
                                    }
                                }
                            }
                            setText("FPS  --\nopen a game (nothing is in front)");
                        }
                        if (z) {
                            if (i5 % 3 == 0) {
                                ResumedPackage = GameBoost.resumedPackage(Shell.run(adbManager, "dumpsys activity activities | grep -E \"mResumedActivity|topResumedActivity\"", 8000L).trim());
                                this.frontPkg = ResumedPackage;
                                if (ResumedPackage != null) {
                                    GameBoost.setLastFront(this, ResumedPackage);
                                }
                                if (Game != null) {
                                }
                                if (ResumedPackage == null) {
                                    r7 = Game;
                                } else {
                                    r7 = ResumedPackage;
                                }
                                if (r7 != null) {
                                    r12 = r19;
                                    r11 = r12;
                                } else {
                                    r12 = r19;
                                    r11 = r12;
                                }
                            } else {
                                str = BuildConfig.FLAVOR;
                                r11 = r19;
                            }
                            this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda47
                                @Override // java.lang.Runnable
                                public final void run() {
                                    FpsOverlayService.this.lambda$loopBody$147();
                                }
                            });
                            syncSnaps();
                            i3 = i5 + 1;
                            z = z;
                            r14 = r11;
                            if (z) {
                                j = 10000;
                            } else {
                                if (this.fpsFails >= 3) {
                                    i4 = 6000;
                                } else {
                                    i4 = 3000;
                                }
                                j = i4;
                            }
                            sleep(j);
                            i5 = i3;
                        } else {
                            ResumedPackage = GameBoost.resumedPackage(Shell.run(adbManager, "dumpsys activity activities | grep -E \"mResumedActivity|topResumedActivity\"", 8000L).trim());
                            this.frontPkg = ResumedPackage;
                            if (ResumedPackage != null) {
                                GameBoost.setLastFront(this, ResumedPackage);
                            }
                            if (Game != null) {
                            }
                            if (ResumedPackage == null) {
                                r7 = Game;
                            } else {
                                r7 = ResumedPackage;
                            }
                            if (r7 != null) {
                                r12 = r19;
                                r11 = r12;
                                this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda47
                                    @Override // java.lang.Runnable
                                    public final void run() {
                                        FpsOverlayService.this.lambda$loopBody$147();
                                    }
                                });
                                syncSnaps();
                                i3 = i5 + 1;
                                z = z;
                                r14 = r11;
                                if (z) {
                                    j = 10000;
                                } else {
                                    if (this.fpsFails >= 3) {
                                        i4 = 6000;
                                    } else {
                                        i4 = 3000;
                                    }
                                    j = i4;
                                }
                                sleep(j);
                                i5 = i3;
                            } else {
                                r12 = r19;
                                r11 = r12;
                                this.ui.post(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda47
                                    @Override // java.lang.Runnable
                                    public final void run() {
                                        FpsOverlayService.this.lambda$loopBody$147();
                                    }
                                });
                                syncSnaps();
                                i3 = i5 + 1;
                                z = z;
                                r14 = r11;
                                if (z) {
                                    j = 10000;
                                } else {
                                    if (this.fpsFails >= 3) {
                                        i4 = 6000;
                                    } else {
                                        i4 = 3000;
                                    }
                                    j = i4;
                                }
                                sleep(j);
                                i5 = i3;
                            }
                        }
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loopBody$147() {
        try {
            syncRecoilTouch();
        } catch (Throwable th) {
            Trace.swallow("recoilTouch.sync", th);
        }
        try {
            syncFireTouch();
        } catch (Throwable th2) {
            Trace.swallow("fire.sync", th2);
        }
        try {
            syncDot();
        } catch (Throwable th3) {
            Trace.swallow("dot.sync", th3);
        }
    }

    static String shortReason(String str) {
        if (str == null || str.trim().isEmpty()) {
            return "no frame timing data";
        }
        String strReplace = str.trim().replace('\n', ' ');
        if (strReplace.length() <= 70) {
            return strReplace;
        }
        return strReplace.substring(0, 67) + "...";
    }

    private String shortName(String str) {
        try {
            return getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(str, 0)).toString();
        } catch (Throwable th) {
            return str;
        }
    }

    private void sleep(long j) {
        try {
            Thread.sleep(j);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            this.running = false;
        }
    }

    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:41:0x00a9 -> B:62:0x00ae). Please report as a decompilation issue!!! */
    @Override // android.app.Service
    public void onDestroy() {
        this.running = false;
        RUNNING = false;
        hidePanelNow();
        finishControlsEditor();
        try {
            if (this.wm != null && this.view != null && this.view.getParent() != null) {
                this.wm.removeView(this.view);
            }
        } catch (Throwable th) {
            Trace.swallow("FpsOverlayService:796", th);
        }
        try {
            if (this.wm != null && this.tab != null) {
                this.wm.removeView(this.tab);
            }
        } catch (Throwable th2) {
            Trace.swallow("FpsOverlayService:797", th2);
        }
        this.view = null;
        this.tab = null;
        if (GameBoost.p(this).getBoolean("hz_by_app", false)) {
            final Context applicationContext = getApplicationContext();
            new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda150
                @Override // java.lang.Runnable
                public final void run() {
                    FpsOverlayService.lambda$onDestroy$148(applicationContext);
                }
            }, "hz-restore").start();
        }
        HudService.recUiHookA = null;
        try {
            String str = this.frontPkg;
            String strGame = GameBoost.game(this);
            if (DisplayTweaks.modified(this) && str != null && !str.isEmpty() && strGame != null && !strGame.isEmpty() && !str.equals(strGame)) {
                final Context applicationContext2 = getApplicationContext();
                new Thread(new Runnable() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda151
                    @Override // java.lang.Runnable
                    public final void run() {
                        FpsOverlayService.lambda$onDestroy$149(applicationContext2);
                    }
                }, "screen-restore").start();
            } else if (DisplayTweaks.modified(this)) {
                Activator.log("Drawer closed with the game in front or unknown: the screen was left as it is.");
            }
        } catch (Throwable th3) {
            Trace.swallow("screen.destroy2", th3);
        }
        try {
            removeFireWin();
            removeDot();
            removeFireMarker();
        } catch (Throwable th4) {
            Trace.swallow("destroy.wins", th4);
        }
        try {
            GameBoost.restoreInput(this);
        } catch (Throwable th5) {
            Trace.swallow("FpsOverlayService:802", th5);
        }
        try {
            String strDndRestoreOpen = GameBoost.dndRestoreOpen(this);
            if (!strDndRestoreOpen.isEmpty()) {
                Activator.log("Do Not Disturb when the drawer stopped: " + strDndRestoreOpen);
            }
        } catch (Throwable th6) {
            Trace.swallow("dnd.destroy", th6);
        }
        super.onDestroy();
    }

    static /* synthetic */ void lambda$onDestroy$148(Context context) {
        try {
            String strHzRestore = GameBoost.hzRestore(context, Adb.get(context));
            if (strHzRestore.isEmpty()) {
                return;
            }
            Activator.log("When the drawer stopped: " + strHzRestore);
        } catch (Throwable th) {
            Trace.swallow("hz.destroy", th);
        }
    }

    static /* synthetic */ void lambda$onDestroy$149(Context context) {
        try {
            String strRestoreResolution = DisplayTweaks.restoreResolution(Adb.get(context), context);
            if (!DisplayTweaks.modified(context)) {
                GameBoost.setDres(context, 100);
            }
            Activator.log("Screen when the drawer closed (game not in front): " + strRestoreResolution.replace('\n', ' '));
        } catch (Throwable th) {
            Trace.swallow("screen.destroy", th);
        }
    }

    private static void addTileDef(List<String> list, List<Integer> list2, List<Integer> list3, List<List<View>> list4, String str, int i, int i2, List<View> list5) {
        list.add(str);
        list2.add(Integer.valueOf(i));
        list3.add(Integer.valueOf(i2));
        list4.add(list5);
    }

    private View tile(String str, int i, int i2, final Runnable runnable) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(1);
        int iDp = dp(86);
        View glyph = new Glyph(this, i, -1);
        int i3 = i2 & 16777215;
        GradientDrawable gradientDrawable = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{(-436207616) | i3, (-1728053248) | i3});
        gradientDrawable.setCornerRadius(dp(20));
        gradientDrawable.setStroke(dp(1), i3 | 1711276032);
        glyph.setBackground(gradientDrawable);
        glyph.setPadding(dp(22), dp(22), dp(22), dp(22));
        linearLayout.addView(glyph, new LinearLayout.LayoutParams(iDp, iDp));
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextColor(-1642760);
        textView.setTextSize(10.0f);
        textView.setGravity(17);
        textView.setMaxLines(1);
        textView.setEllipsize(TextUtils.TruncateAt.END);
        textView.setPadding(0, dp(5), 0, 0);
        linearLayout.addView(textView, new LinearLayout.LayoutParams(iDp, -2));
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FpsOverlayService.lambda$tile$150(runnable, view);
            }
        });
        return linearLayout;
    }

    static /* synthetic */ void lambda$tile$150(Runnable runnable, View view) {
        try {
            runnable.run();
        } catch (Throwable th) {
            Trace.swallow("tile.open", th);
        }
    }

    private void showGrid() {
        try {
            if (this.pageHost != null) {
                this.pageHost.removeAllViews();
                this.pageHost.setVisibility(8);
            }
            if (this.gridBox != null) {
                this.gridBox.setVisibility(0);
            }
            if (this.panelScroll != null) {
                this.panelScroll.scrollTo(0, 0);
            }
        } catch (Throwable th) {
            Trace.swallow("drawer.grid", th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: showPage, reason: merged with bridge method [inline-methods] */
    public void lambda$buildPanel$19(String str, List<View> list) {
        try {
            if (this.gridBox != null) {
                this.gridBox.setVisibility(8);
            }
            if (this.pageHost == null) {
                return;
            }
            this.pageHost.removeAllViews();
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(1);
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(0);
            linearLayout2.setGravity(16);
            Button button = new Button(this);
            button.setAllCaps(false);
            button.setTextSize(12.0f);
            button.setText("‹ All");
            styleButton(button, false);
            button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.FpsOverlayService$$ExternalSyntheticLambda75
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FpsOverlayService.this.lambda$showPage$151(view);
                }
            });
            linearLayout2.addView(button, new LinearLayout.LayoutParams(dp(76), dp(40)));
            TextView textView = new TextView(this);
            textView.setText(str);
            textView.setTextColor(-1);
            textView.setTextSize(13.0f);
            textView.setTypeface(Typeface.DEFAULT_BOLD);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams.leftMargin = dp(10);
            linearLayout2.addView(textView, layoutParams);
            linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
            for (View view : list) {
                try {
                    if (view.getParent() instanceof ViewGroup) {
                        ((ViewGroup) view.getParent()).removeView(view);
                    }
                } catch (Throwable th) {
                    Trace.swallow("page.move", th);
                }
                linearLayout.addView(view, new LinearLayout.LayoutParams(-1, -2));
            }
            this.pageHost.addView(linearLayout, new LinearLayout.LayoutParams(-1, -2));
            this.pageHost.setVisibility(0);
            if (this.panelScroll != null) {
                this.panelScroll.scrollTo(0, 0);
            }
        } catch (Throwable th2) {
            Trace.swallow("drawer.page", th2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showPage$151(View view) {
        showGrid();
    }

    private static final class Glyph extends View {
        private final int colour;
        private final int kind;
        private final Paint p;

        Glyph(Context context, int i, int i2) {
            super(context);
            this.p = new Paint(1);
            this.kind = i;
            this.colour = i2;
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            float width = getWidth();
            float height = getHeight();
            float f = width / 2.0f;
            float f2 = height / 2.0f;
            float fMin = Math.min(width, height) * 0.5f;
            this.p.setColor(this.colour);
            this.p.setStyle(Paint.Style.STROKE);
            this.p.setStrokeWidth(Math.max(2.0f, 0.16f * fMin));
            this.p.setStrokeCap(Paint.Cap.ROUND);
            switch (this.kind) {
                case 0:
                    canvas.drawCircle(f, f2, 0.86f * fMin, this.p);
                    canvas.drawCircle(f, f2, fMin * 0.2f, this.p);
                    break;
                case 1:
                    this.p.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(f, f2, 0.46f * fMin, this.p);
                    this.p.setStyle(Paint.Style.STROKE);
                    canvas.drawCircle(f, f2, 0.84f * fMin, this.p);
                    break;
                case 2:
                    float f3 = fMin * 0.55f;
                    float f4 = f - f3;
                    float f5 = fMin * 0.7f;
                    float f6 = f2 + f5;
                    canvas.drawLine(f4, f6, f4, f2 - (fMin * 0.1f), this.p);
                    canvas.drawLine(f, f6, f, f2 - f5, this.p);
                    float f7 = f + f3;
                    canvas.drawLine(f7, f6, f7, f2 + (fMin * 0.2f), this.p);
                    break;
                case 3:
                    float f8 = fMin * 0.8f;
                    float f9 = f - f8;
                    float f10 = fMin * 0.45f;
                    float f11 = f2 - f10;
                    float f12 = f8 + f;
                    canvas.drawLine(f9, f11, f12, f11, this.p);
                    float f13 = f2 + f10;
                    canvas.drawLine(f9, f13, f12, f13, this.p);
                    this.p.setStyle(Paint.Style.FILL);
                    float f14 = f - (fMin * 0.25f);
                    float f15 = fMin * 0.2f;
                    canvas.drawCircle(f14, f11, f15, this.p);
                    canvas.drawCircle(f + (0.3f * fMin), f13, f15, this.p);
                    break;
                case 4:
                    Path path = new Path();
                    float f16 = f - (fMin * 0.45f);
                    float f17 = fMin * 0.8f;
                    path.moveTo(f16, f2 - f17);
                    path.lineTo(f16, (fMin * 0.55f) + f2);
                    path.lineTo(f - (0.05f * fMin), (0.15f * fMin) + f2);
                    path.lineTo((fMin * 0.35f) + f, f17 + f2);
                    path.lineTo((0.62f * fMin) + f, (fMin * 0.6f) + f2);
                    float f18 = f2 - (0.02f * fMin);
                    path.lineTo((0.22f * fMin) + f, f18);
                    path.lineTo(f + (fMin * 0.7f), f18);
                    path.close();
                    this.p.setStyle(Paint.Style.FILL);
                    canvas.drawPath(path, this.p);
                    break;
                case 5:
                    this.p.setStyle(Paint.Style.FILL);
                    float f19 = fMin * 0.78f;
                    float f20 = f - f19;
                    float f21 = f2 - f19;
                    float f22 = fMin * 0.14f;
                    float f23 = f - f22;
                    float f24 = f2 - f22;
                    canvas.drawRect(f20, f21, f23, f24, this.p);
                    float f25 = f + f22;
                    float f26 = f + f19;
                    canvas.drawRect(f25, f21, f26, f24, this.p);
                    float f27 = f2 + f22;
                    float f28 = f2 + f19;
                    canvas.drawRect(f20, f27, f23, f28, this.p);
                    canvas.drawRect(f25, f27, f26, f28, this.p);
                    break;
                case 6:
                    float f29 = fMin * 0.8f;
                    canvas.drawLine(f, f2 - f29, f, f2 + f29, this.p);
                    canvas.drawLine(f - f29, f2, f + f29, f2, this.p);
                    break;
                case 7:
                    Path path2 = new Path();
                    float f30 = 0.85f * fMin;
                    path2.moveTo(f - f30, f2);
                    path2.cubicTo(f - (0.45f * fMin), f2 - f30, f - (fMin * 0.1f), f2 + f30, f + (0.25f * fMin), f2);
                    path2.cubicTo((fMin * 0.5f) + f, f2 - (fMin * 0.6f), f + (fMin * 0.65f), f2 + (0.4f * fMin), f + f30, f2);
                    canvas.drawPath(path2, this.p);
                    break;
                case 8:
                    Path path3 = new Path();
                    float f31 = fMin * 0.85f;
                    path3.moveTo(f, f2 - f31);
                    path3.lineTo(f + f31, f2);
                    path3.lineTo(f, f2 + f31);
                    path3.lineTo(f - f31, f2);
                    path3.close();
                    canvas.drawPath(path3, this.p);
                    break;
                case 9:
                    canvas.drawCircle(f, f2 - (0.35f * fMin), 0.42f * fMin, this.p);
                    float f32 = 0.7f * fMin;
                    float f33 = f2 + (fMin * 0.65f);
                    canvas.drawLine(f - f32, f33, f + f32, f33, this.p);
                    break;
                case 10:
                    float f34 = 0.8f * fMin;
                    canvas.drawArc(f - f34, f2 - f34, f + f34, f2 + f34, -60.0f, 300.0f, false, this.p);
                    canvas.drawLine(f, f2 - (0.95f * fMin), f, f2 - (fMin * 0.1f), this.p);
                    break;
                default:
                    canvas.drawCircle(f, f2, fMin * 0.45f, this.p);
                    for (int i = 0; i < 6; i++) {
                        double d = (((double) i) * 3.141592653589793d) / 3.0d;
                        double d2 = fMin;
                        canvas.drawLine(((float) (Math.cos(d) * d2 * 0.550000011920929d)) + f, f2 + ((float) (Math.sin(d) * d2 * 0.550000011920929d)), ((float) (Math.cos(d) * d2 * 0.8999999761581421d)) + f, f2 + ((float) (Math.sin(d) * d2 * 0.8999999761581421d)), this.p);
                    }
                    break;
            }
        }
    }
}
