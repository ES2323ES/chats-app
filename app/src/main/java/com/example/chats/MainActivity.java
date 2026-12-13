package com.example.chats;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.app.KeyguardManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.PermissionRequest;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * צ׳אטים: אפליקציה נייטיב מלאה ב-Java עם לשוניות הניתנות לניהול, עיצוב זכוכית לבנה,
 * הגדרות, אודות, בדיקת עדכונים, יומן שינויים ויומן שגיאות.
 */
public class MainActivity extends Activity {

    private static final String APP_VERSION_FALLBACK = "0.3.0";
    private static final String GOOGLE_CHAT_PACKAGE = "com.google.android.apps.dynamite";
    private static final String GOOGLE_CHAT_URL = "https://chat.google.com/";
    private static final String MITMACHIM_URL = "https://mitmachim.top/user/%D7%90%D7%A9-%D7%94%D7%AA%D7%95%D7%A8%D7%94";
    private static final String OGENPLAY_URL = "https://ogenplay.com/users/724ec656-a4a7-4d31-8ece-fa9938851704";
    private static final String GITHUB_RELEASES_API = "https://api.github.com/repos/ES2323ES/chats-app/releases";
    private static final String GITHUB_NEW_ISSUE_URL = "https://github.com/ES2323ES/chats-app/issues/new";

    private static final int TYPE_WEB = 0;       // אתר רגיל בתוך האפליקציה
    private static final int TYPE_GCHAT = 1;     // מסך הפעלה של Google Chat
    private static final int TYPE_EXTERNAL = 2;  // נפתח בדפדפן (אתרי Google אחרים)

    private static final int MAX_TABS = 12;
    private static final int MAX_ERROR_LOGS = 30;
    private static final int FILE_REQ = 1001;
    private static final int AUTH_REQ = 1002;
    private static final int PERM_REQ = 1003;
    private static final int TEXT_ZOOM_MIN = 70;
    private static final int TEXT_ZOOM_MAX = 200;
    private static final long LOCK_DELAY_MS = 60000L;
    private static final long TAB_DRAG_HOLD_MS = 1500L;
    private static final int DRAWER_DP = 290;

    // פעולות בתפריט הצד (מספר חיובי = מעבר ללשונית)
    private static final int ACT_SETTINGS = -1;
    private static final int ACT_MANAGE = -2;
    private static final int ACT_DARK = -3;
    private static final int ACT_LOCK = -4;
    private static final int ACT_SECURE = -5;
    private static final int ACT_UPDATE_NOTIFY = -6;
    private static final int ACT_CLEAR = -7;
    private static final int ACT_ABOUT = -8;

    private static final Pattern SEMVER_PATTERN = Pattern.compile("(\\d+)\\.(\\d+)\\.(\\d+)");

    /** לשונית אחת: הגדרות (שם, כתובת, סוג) ומצב תצוגה. */
    private static class Tab {
        String name;
        String url;
        int type;
        FrameLayout holder;
        WebView web;
        View errorView;
        boolean hadError;
        Button button;

        Tab(String name, String url, int type) {
            this.name = name;
            this.url = url;
            this.type = type;
        }
    }

    /** מידע על עדכון זמין מ-GitHub Releases בחלוקה למה חדש ולתיקוני באגים. */
    private static class ReleaseInfo {
        String version;
        String htmlUrl;
        String downloadUrl;
        final List<String> whatsNew = new ArrayList<String>();
        final List<String> bugFixes = new ArrayList<String>();
    }

    private final ArrayList<Tab> tabs = new ArrayList<Tab>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private HorizontalScrollView tabsScroll;
    private LinearLayout tabsRow;
    private FrameLayout content;
    private ProgressBar progress;

    private View settingsView;
    private LinearLayout settingsContainer;
    private View aboutView;
    private LinearLayout aboutUpdateBox;
    private TextView aboutUpdateStatus;
    private LinearLayout aboutUpdateDetails;
    private TextView aboutLogText;
    private View manageView;
    private LinearLayout manageList;
    private View lockView;
    private FrameLayout pullIndicator;
    private ImageView pullIcon;
    private View drawerScrim;
    private ScrollView drawerPanel;
    private LinearLayout drawerList;
    private boolean drawerOpen;

    private SharedPreferences prefs;
    private boolean night;
    private boolean webDark;
    private boolean lockEnabled;
    private boolean secure;
    private boolean updateNotify;
    private boolean locked;
    private boolean authInProgress;
    private boolean authDeclined;
    private boolean updatePopupShownThisSession;
    private int current = -1;
    private int manageSelectedIndex = -1;
    private long lastBackTime = 0;
    private long backgroundTime = 0;
    private ValueCallback<Uri[]> filePathCallback;
    private PermissionRequest pendingPermission;
    private ReleaseInfo latestRelease;

    // ---------------------------------------------------------------- creation

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("chats", MODE_PRIVATE);
        installCrashHandler();

        night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        webDark = prefs.getBoolean("web_dark", true);
        lockEnabled = prefs.getBoolean("lock_enabled", false);
        secure = prefs.getBoolean("secure", false);
        updateNotify = prefs.getBoolean("update_notify", true);
        applySecure();
        configureSystemBars();
        loadSites();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(appBackdropDrawable());

        root.addView(createHeader(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackground(tabBarDrawable());
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), dp(6), dp(8), dp(6));

        tabsScroll = new HorizontalScrollView(this);
        tabsScroll.setHorizontalScrollBarEnabled(false);
        tabsRow = new LinearLayout(this);
        tabsRow.setOrientation(LinearLayout.HORIZONTAL);
        tabsRow.setGravity(Gravity.CENTER_VERTICAL);
        tabsScroll.addView(tabsRow);
        bar.addView(tabsScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setVisibility(View.INVISIBLE);

        content = new GestureLayout(this);
        settingsView = createSettingsView();
        aboutView = createAboutView();
        manageView = createManageView();
        content.addView(settingsView, matchFrame());
        content.addView(aboutView, matchFrame());
        content.addView(manageView, matchFrame());

        pullIndicator = createPullIndicator();
        content.addView(pullIndicator, new FrameLayout.LayoutParams(
                dp(46), dp(46), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));

        root.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(progress, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        FrameLayout outer = new FrameLayout(this);
        outer.addView(root, matchFrame());
        createDrawer(outer);
        lockView = createLockView();
        outer.addView(lockView, matchFrame());
        setContentView(outer);

        rebuildBar();
        setLocked(lockEnabled);

        int last = prefs.getInt("last_tab", 0);
        if (last < 0 || last >= tabs.size()) {
            last = 0;
        }
        select(last);

        if (updateNotify) {
            checkForUpdates(false);
        }
    }

    @SuppressWarnings("deprecation")
    private void configureSystemBars() {
        Window w = getWindow();
        if (w == null) {
            return;
        }
        w.setStatusBarColor(night ? Color.parseColor("#0D1524") : Color.parseColor("#EBF2FC"));
        if (Build.VERSION.SDK_INT >= 23 && !night) {
            View decor = w.getDecorView();
            int flags = decor.getSystemUiVisibility();
            decor.setSystemUiVisibility(flags | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
    }

    private FrameLayout.LayoutParams matchFrame() {
        return new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private int textPrimary() {
        return night ? Color.parseColor("#F1F5F9") : Color.parseColor("#0F172A");
    }

    private int textSecondary() {
        return night ? Color.parseColor("#94A3B8") : Color.parseColor("#475569");
    }

    private int accentColor() {
        return night ? Color.parseColor("#60A5FA") : Color.parseColor("#2563EB");
    }

    private int surfaceColor() {
        return night ? Color.parseColor("#0F172A") : Color.parseColor("#F4F8FF");
    }

    // ---------------------------------------------------------------- White Glass drawables

    private GradientDrawable appBackdropDrawable() {
        return new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                night
                        ? new int[]{Color.parseColor("#0B1120"), Color.parseColor("#111827")}
                        : new int[]{Color.parseColor("#E9F1FC"), Color.parseColor("#F8FAFF")});
    }

    private GradientDrawable glassHeaderDrawable() {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                night
                        ? new int[]{Color.parseColor("#E6162032"), Color.parseColor("#D9111827")}
                        : new int[]{Color.parseColor("#F5FFFFFF"), Color.parseColor("#E6F7FAFF")});
        d.setStroke(dp(1), Color.parseColor(night ? "#2AFFFFFF" : "#D6E4F5"));
        return d;
    }

    private GradientDrawable tabBarDrawable() {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.parseColor(night ? "#CC141E30" : "#D9F6FAFF"));
        d.setStroke(dp(1), Color.parseColor(night ? "#1FFFFFFF" : "#CCE2EEFA"));
        return d;
    }

    private GradientDrawable glassCardDrawable(int radiusDp, boolean highlighted) {
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(dp(radiusDp));
        if (night) {
            d.setColor(Color.parseColor(highlighted ? "#E61E3A5F" : "#CC182235"));
            d.setStroke(dp(1), Color.parseColor(highlighted ? "#9960A5FA" : "#33FFFFFF"));
        } else {
            d.setColor(Color.parseColor(highlighted ? "#F5EFF6FF" : "#EBFFFFFF"));
            d.setStroke(dp(1), Color.parseColor(highlighted ? "#993B82F6" : "#FFFFFFFF"));
        }
        return d;
    }

    private GradientDrawable glassInputDrawable() {
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(dp(12));
        d.setColor(Color.parseColor(night ? "#CC0F172A" : "#F5F8FC"));
        d.setStroke(dp(1), Color.parseColor(night ? "#40FFFFFF" : "#CBD5E1"));
        return d;
    }

    private GradientDrawable glassOverlayBg() {
        return new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                night
                        ? new int[]{Color.parseColor("#F20D1524"), Color.parseColor("#F5111827")}
                        : new int[]{Color.parseColor("#EBEDF4FD"), Color.parseColor("#F5F9FCFF")});
    }

    private GradientDrawable pillButtonDrawable(boolean primary) {
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(dp(14));
        if (primary) {
            d.setColor(accentColor());
        } else {
            d.setColor(Color.parseColor(night ? "#33FFFFFF" : "#E8FFFFFF"));
            d.setStroke(dp(1), Color.parseColor(night ? "#3DFFFFFF" : "#CBD5E1"));
        }
        return d;
    }

    private LinearLayout createGlassCard(int padDp) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(glassCardDrawable(18, false));
        card.setElevation(dp(4));
        int p = dp(padDp);
        card.setPadding(p, p, p, p);
        return card;
    }

    private FrameLayout createIconBadge(int iconType, int color, int boxDp, int iconDp) {
        FrameLayout box = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        bg.setColor(Color.argb(night ? 46 : 24, Color.red(color), Color.green(color), Color.blue(color)));
        bg.setStroke(dp(1), Color.argb(night ? 64 : 40, Color.red(color), Color.green(color), Color.blue(color)));
        box.setBackground(bg);

        ImageView iv = new ImageView(this);
        iv.setImageDrawable(VectorIcons.create(iconType, color, dp(iconDp)));
        box.addView(iv, new FrameLayout.LayoutParams(
                dp(iconDp), dp(iconDp), Gravity.CENTER));
        box.setLayoutParams(new LinearLayout.LayoutParams(dp(boxDp), dp(boxDp)));
        return box;
    }

    private Button newGlassButton(String text, boolean primary) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(primary ? Color.WHITE : textPrimary());
        b.setBackground(pillButtonDrawable(primary));
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(16), dp(10), dp(16), dp(10));
        return b;
    }

    private FrameLayout newHeaderIconButton(int iconType, String contentDesc, View.OnClickListener listener) {
        FrameLayout btn = new FrameLayout(this);
        btn.setContentDescription(contentDesc);
        btn.setClickable(true);
        btn.setFocusable(true);
        btn.setBackground(glassCardDrawable(14, false));
        btn.setElevation(dp(3));

        ImageView iv = new ImageView(this);
        iv.setImageDrawable(VectorIcons.create(iconType, textPrimary(), dp(22)));
        btn.addView(iv, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        btn.setOnClickListener(listener);
        return btn;
    }

    private FrameLayout newIconOnlyAction(int iconType, int tint, String desc, View.OnClickListener listener) {
        FrameLayout btn = new FrameLayout(this);
        btn.setContentDescription(desc);
        btn.setClickable(true);
        btn.setFocusable(true);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        bg.setColor(Color.argb(night ? 40 : 22, Color.red(tint), Color.green(tint), Color.blue(tint)));
        bg.setStroke(dp(1), Color.argb(night ? 55 : 35, Color.red(tint), Color.green(tint), Color.blue(tint)));
        btn.setBackground(bg);

        ImageView iv = new ImageView(this);
        iv.setImageDrawable(VectorIcons.create(iconType, tint, dp(18)));
        btn.addView(iv, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        btn.setOnClickListener(listener);
        return btn;
    }

    // ---------------------------------------------------------------- sites storage

    private void loadSites() {
        tabs.clear();
        String json = prefs.getString("sites", null);
        if (json != null) {
            try {
                JSONArray arr = new JSONArray(json);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    tabs.add(new Tab(o.getString("name"), o.getString("url"),
                            o.optInt("type", TYPE_WEB)));
                }
            } catch (JSONException e) {
                tabs.clear();
            }
        }
        if (tabs.isEmpty()) {
            tabs.add(new Tab("החתול השחור", "https://black-cat.thechats.click/", TYPE_WEB));
            tabs.add(new Tab("הפרגוד", "https://www.hapargod.co.il/post", TYPE_WEB));
            tabs.add(new Tab("גוגל צ'אט", GOOGLE_CHAT_URL, TYPE_GCHAT));
        }
    }

    private void saveSites() {
        JSONArray arr = new JSONArray();
        try {
            for (Tab t : tabs) {
                JSONObject o = new JSONObject();
                o.put("name", t.name);
                o.put("url", t.url);
                o.put("type", t.type);
                arr.put(o);
            }
            prefs.edit().putString("sites", arr.toString()).apply();
        } catch (JSONException e) {
            recordError("saveSites", e);
            Toast.makeText(this, "שמירת רשימת האתרים נכשלה", Toast.LENGTH_SHORT).show();
        }
    }

    private String normalizeUrl(String input) {
        String u = (input == null) ? "" : input.trim();
        if (u.length() == 0) {
            return null;
        }
        if (u.startsWith("http://")) {
            u = "https://" + u.substring(7);
        } else if (!u.startsWith("https://")) {
            u = "https://" + u;
        }
        String host = Uri.parse(u).getHost();
        if (host == null || host.length() == 0 || !host.contains(".")) {
            return null;
        }
        return u;
    }

    private int typeForUrl(String url) {
        String host = Uri.parse(url).getHost();
        if (host == null) {
            return TYPE_WEB;
        }
        host = host.toLowerCase(Locale.US);
        if (host.equals("chat.google.com")) {
            return TYPE_GCHAT;
        }
        if (host.equals("google.com") || host.endsWith(".google.com")) {
            return TYPE_EXTERNAL;
        }
        return TYPE_WEB;
    }

    // ---------------------------------------------------------------- tabs & long-press drag

    private Tab currentTab() {
        return (current >= 0 && current < tabs.size()) ? tabs.get(current) : null;
    }

    private WebView currentWeb() {
        Tab t = currentTab();
        return (t == null) ? null : t.web;
    }

    private Button newBarButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(14), dp(7), dp(14), dp(7));
        b.setSingleLine(true);
        b.setTextSize(13);
        return b;
    }

    private void rebuildBar() {
        tabsRow.removeAllViews();
        for (int i = 0; i < tabs.size(); i++) {
            final Tab t = tabs.get(i);
            Button b = newBarButton(t.name);
            attachTabDragListener(b, t);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(4), 0, dp(4), 0);
            tabsRow.addView(b, lp);
            t.button = b;
        }
        updateTabColors();
    }

    private void updateTabColors() {
        for (int i = 0; i < tabs.size(); i++) {
            Button b = tabs.get(i).button;
            if (b != null) {
                boolean selected = (i == current);
                b.setBackground(glassCardDrawable(12, selected));
                b.setElevation(selected ? dp(3) : dp(0));
                b.setTextColor(selected ? accentColor() : textPrimary());
                b.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
            }
        }
    }

    /**
     * לחיצה רגילה בוחרת לשונית. לחיצה של שניה וחצי (1500ms) על שם הצ׳אט
     * מאפשרת להזיזו מימין לשמאל (ולהפך) בסרגל הלשוניות.
     */
    private void attachTabDragListener(final Button b, final Tab tab) {
        final int touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        b.setOnTouchListener(new View.OnTouchListener() {
            private float downRawX;
            private float downRawY;
            private float dragOriginRawX;
            private long lastSwapTime;
            private boolean dragging;
            private boolean cancelledBeforeHold;

            private final Runnable holdRunnable = new Runnable() {
                @Override
                public void run() {
                    if (cancelledBeforeHold) {
                        return;
                    }
                    dragging = true;
                    dragOriginRawX = downRawX;
                    if (tabsScroll != null) {
                        tabsScroll.requestDisallowInterceptTouchEvent(true);
                    }
                    b.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    b.animate().scaleX(1.07f).scaleY(1.07f).setDuration(120).start();
                    b.setElevation(dp(10));
                    b.setBackground(glassCardDrawable(12, true));
                    Toast.makeText(MainActivity.this, "גרור ימינה או שמאלה לשינוי סדר",
                            Toast.LENGTH_SHORT).show();
                }
            };

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                int action = e.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    downRawX = e.getRawX();
                    downRawY = e.getRawY();
                    dragging = false;
                    cancelledBeforeHold = false;
                    mainHandler.removeCallbacks(holdRunnable);
                    mainHandler.postDelayed(holdRunnable, TAB_DRAG_HOLD_MS);
                    return true;
                }
                if (action == MotionEvent.ACTION_MOVE) {
                    if (!dragging) {
                        if (Math.hypot(e.getRawX() - downRawX, e.getRawY() - downRawY) > touchSlop) {
                            cancelledBeforeHold = true;
                            mainHandler.removeCallbacks(holdRunnable);
                            return false;
                        }
                        return true;
                    }
                    float dx = e.getRawX() - dragOriginRawX;
                    b.setTranslationX(dx);
                    trySwapWhileDragging(b, tab, dx);
                    return true;
                }
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    mainHandler.removeCallbacks(holdRunnable);
                    if (dragging) {
                        dragging = false;
                        if (tabsScroll != null) {
                            tabsScroll.requestDisallowInterceptTouchEvent(false);
                        }
                        b.animate().translationX(0f).scaleX(1f).scaleY(1f).setDuration(160).start();
                        saveSites();
                        prefs.edit().putInt("last_tab", current).apply();
                        updateTabColors();
                        if (manageView.getVisibility() == View.VISIBLE) {
                            refreshManageView();
                        }
                    } else if (action == MotionEvent.ACTION_UP && !cancelledBeforeHold) {
                        if (Math.hypot(e.getRawX() - downRawX, e.getRawY() - downRawY) <= touchSlop * 2) {
                            select(tabs.indexOf(tab));
                        }
                    }
                    return true;
                }
                return false;
            }

            private void trySwapWhileDragging(Button draggedBtn, Tab draggedTab, float currentDx) {
                long now = SystemClock.elapsedRealtime();
                if (now - lastSwapTime < 140) {
                    return;
                }
                int idx = tabs.indexOf(draggedTab);
                if (idx < 0 || tabsRow.getChildCount() != tabs.size()) {
                    return;
                }
                float myStaticCenter = draggedBtn.getLeft() + draggedBtn.getWidth() * 0.5f;
                float myVisualCenter = myStaticCenter + currentDx;

                int[] neighbors = new int[]{idx - 1, idx + 1};
                for (int otherIdx : neighbors) {
                    if (otherIdx < 0 || otherIdx >= tabs.size()) {
                        continue;
                    }
                    View otherView = tabsRow.getChildAt(otherIdx);
                    if (otherView == null) {
                        continue;
                    }
                    float otherCenter = otherView.getLeft() + otherView.getWidth() * 0.5f;
                    boolean shouldSwap = (otherCenter < myStaticCenter && myVisualCenter < otherCenter)
                            || (otherCenter > myStaticCenter && myVisualCenter > otherCenter);
                    if (shouldSwap) {
                        lastSwapTime = now;
                        float oldLeft = draggedBtn.getLeft();
                        Collections.swap(tabs, idx, otherIdx);
                        if (current == idx) {
                            current = otherIdx;
                        } else if (current == otherIdx) {
                            current = idx;
                        }
                        tabsRow.removeView(draggedBtn);
                        tabsRow.addView(draggedBtn, otherIdx);
                        float slotWidth = otherView.getWidth() + dp(8);
                        float shift = (otherView.getLeft() < oldLeft) ? -slotWidth : slotWidth;
                        dragOriginRawX += shift;
                        draggedBtn.setTranslationX(currentDx - shift);
                        draggedBtn.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                        break;
                    }
                }
            }
        });
    }

    private void select(int index) {
        if (index < 0 || index >= tabs.size()) {
            return;
        }
        Tab sel = tabs.get(index);
        if (sel.holder == null) {
            createTab(sel);
        }
        for (int i = 0; i < tabs.size(); i++) {
            Tab t = tabs.get(i);
            if (t.holder != null) {
                t.holder.setVisibility(i == index ? View.VISIBLE : View.GONE);
            }
        }
        current = index;
        updateTabColors();
        prefs.edit().putInt("last_tab", index).apply();
        updateProgress();
    }

    private void createTab(Tab t) {
        FrameLayout holder = new FrameLayout(this);
        if (t.type == TYPE_GCHAT) {
            holder.addView(createGoogleChatPanel(t), matchFrame());
        } else if (t.type == TYPE_EXTERNAL) {
            holder.addView(createExternalPanel(t), matchFrame());
        } else {
            WebView wv = createWebView(t);
            t.web = wv;
            holder.addView(wv, matchFrame());

            View err = createErrorView(t);
            err.setVisibility(View.GONE);
            t.errorView = err;
            holder.addView(err, matchFrame());

            wv.loadUrl(t.url);
        }
        t.holder = holder;
        content.addView(holder, matchFrame());
        pullIndicator.bringToFront();
        settingsView.bringToFront();
        aboutView.bringToFront();
        manageView.bringToFront();
    }

    private void destroyTab(Tab t) {
        if (t.web != null) {
            if (t.holder != null) {
                t.holder.removeView(t.web);
            }
            t.web.destroy();
            t.web = null;
        }
        if (t.holder != null) {
            content.removeView(t.holder);
            t.holder = null;
        }
        t.errorView = null;
    }

    private void updateProgress() {
        WebView w = currentWeb();
        if (w != null && w.getProgress() < 100) {
            progress.setProgress(w.getProgress());
            progress.setVisibility(View.VISIBLE);
        } else {
            progress.setVisibility(View.INVISIBLE);
        }
    }

    // ---------------------------------------------------------------- panels

    private View createGoogleChatPanel(Tab t) {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setBackground(appBackdropDrawable());
        int pad = dp(24);
        wrap.setPadding(pad, pad, pad, pad);

        LinearLayout card = createGlassCard(24);
        card.setGravity(Gravity.CENTER);

        TextView title = new TextView(this);
        title.setText(t.name);
        title.setTextSize(24);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(textPrimary());
        title.setGravity(Gravity.CENTER);

        TextView info = new TextView(this);
        info.setText("Google אינה מאפשרת התחברות בתוך אפליקציות צד שלישי מטעמי אבטחה. "
                + "הצ'אט נפתח באפליקציה הרשמית של Google Chat.");
        info.setTextSize(15);
        info.setTextColor(textSecondary());
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, dp(14), 0, dp(22));

        Button openApp = newGlassButton("פתח באפליקציית Google Chat", true);
        openApp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openGoogleChatApp();
            }
        });

        card.addView(title);
        card.addView(info);
        card.addView(openApp);
        wrap.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        return wrap;
    }

    private View createExternalPanel(final Tab t) {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setBackground(appBackdropDrawable());
        int pad = dp(24);
        wrap.setPadding(pad, pad, pad, pad);

        LinearLayout card = createGlassCard(24);
        card.setGravity(Gravity.CENTER);

        TextView title = new TextView(this);
        title.setText(t.name);
        title.setTextSize(24);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(textPrimary());
        title.setGravity(Gravity.CENTER);

        TextView info = new TextView(this);
        info.setText("אתר זה נפתח בדפדפן, כיוון ש-Google חוסמת התחברות בתוך WebView.");
        info.setTextSize(15);
        info.setTextColor(textSecondary());
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, dp(14), 0, dp(22));

        Button open = newGlassButton("פתח בדפדפן", true);
        open.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openUrl(t.url);
            }
        });

        card.addView(title);
        card.addView(info);
        card.addView(open);
        wrap.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        return wrap;
    }

    private View createErrorView(final Tab t) {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setBackground(appBackdropDrawable());
        wrap.setClickable(true);
        int pad = dp(24);
        wrap.setPadding(pad, pad, pad, pad);

        LinearLayout card = createGlassCard(24);
        card.setGravity(Gravity.CENTER);

        TextView msg = new TextView(this);
        msg.setText("אין חיבור לאינטרנט, או שהאתר לא זמין כרגע.");
        msg.setTextSize(17);
        msg.setTextColor(textPrimary());
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(0, 0, 0, dp(20));

        Button retry = newGlassButton("נסה שוב", true);
        retry.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (t.web != null) {
                    t.web.loadUrl(t.url);
                }
            }
        });

        card.addView(msg);
        card.addView(retry);
        wrap.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        return wrap;
    }

    private View createLockView() {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setBackground(glassOverlayBg());
        wrap.setClickable(true);
        wrap.setElevation(dp(32));
        int pad = dp(24);
        wrap.setPadding(pad, pad, pad, pad);

        LinearLayout card = createGlassCard(24);
        card.setGravity(Gravity.CENTER);

        FrameLayout badge = createIconBadge(VectorIcons.LOCK, accentColor(), 56, 28);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(56), dp(56));
        blp.bottomMargin = dp(16);

        TextView msg = new TextView(this);
        msg.setText("האפליקציה נעולה");
        msg.setTextSize(21);
        msg.setTypeface(null, Typeface.BOLD);
        msg.setTextColor(textPrimary());
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(0, 0, 0, dp(20));

        Button unlock = newGlassButton("פתח נעילה", true);
        unlock.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                authDeclined = false;
                startAuth();
            }
        });

        card.addView(badge, blp);
        card.addView(msg);
        card.addView(unlock);
        wrap.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        wrap.setVisibility(View.GONE);
        return wrap;
    }

    // ---------------------------------------------------------------- header, drawer, gestures

    private View createHeader() {
        FrameLayout header = new FrameLayout(this);
        header.setBackground(glassHeaderDrawable());
        header.setElevation(dp(4));

        // צד ימין למעלה: כפתור הגדרות עם אייקון נקי
        FrameLayout settingsBtn = newHeaderIconButton(VectorIcons.SETTINGS, "הגדרות",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showSettings();
                    }
                });
        FrameLayout.LayoutParams rightLp = new FrameLayout.LayoutParams(
                dp(40), dp(40), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        rightLp.rightMargin = dp(12);
        header.addView(settingsBtn, rightLp);

        // מרכז: אייקון וכותרת
        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.HORIZONTAL);
        titleBox.setGravity(Gravity.CENTER_VERTICAL);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_launcher);
        titleBox.addView(icon, new LinearLayout.LayoutParams(dp(28), dp(28)));

        TextView title = new TextView(this);
        title.setText("צ׳אטים");
        title.setTextSize(20);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(textPrimary());
        title.setPadding(dp(8), 0, dp(8), 0);
        titleBox.addView(title);

        header.addView(titleBox, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));

        // צד שמאל למעלה: כפתור אודות עם אייקון נקי
        FrameLayout aboutBtn = newHeaderIconButton(VectorIcons.INFO, "אודות",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showAbout();
                    }
                });
        FrameLayout.LayoutParams leftLp = new FrameLayout.LayoutParams(
                dp(40), dp(40), Gravity.LEFT | Gravity.CENTER_VERTICAL);
        leftLp.leftMargin = dp(12);
        header.addView(aboutBtn, leftLp);

        return header;
    }

    private FrameLayout createPullIndicator() {
        FrameLayout circleBox = new FrameLayout(this);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Color.parseColor(night ? "#E61E293B" : "#F5FFFFFF"));
        circle.setStroke(dp(1), Color.parseColor(night ? "#4DFFFFFF" : "#CBD5E1"));
        circleBox.setBackground(circle);
        circleBox.setElevation(dp(8));

        pullIcon = new ImageView(this);
        pullIcon.setImageDrawable(VectorIcons.create(VectorIcons.REFRESH, accentColor(), dp(22)));
        circleBox.addView(pullIcon, new FrameLayout.LayoutParams(
                dp(22), dp(22), Gravity.CENTER));

        circleBox.setAlpha(0f);
        circleBox.setTranslationY(dp(64));
        return circleBox;
    }

    @SuppressWarnings("deprecation")
    private String versionName() {
        try {
            String v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            return (v != null && v.trim().length() > 0) ? v.trim() : APP_VERSION_FALLBACK;
        } catch (PackageManager.NameNotFoundException e) {
            return APP_VERSION_FALLBACK;
        }
    }

    /** סוגר את תפריט הצד בהחלקה שמאלה, או בלחיצה על הרקע המוצל. */
    private class DrawerCloseListener implements View.OnTouchListener {
        private final boolean consume;
        private float downX;

        DrawerCloseListener(boolean consume) {
            this.consume = consume;
        }

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                downX = e.getX();
            } else if (action == MotionEvent.ACTION_UP) {
                float dx = e.getX() - downX;
                if (dx < -dp(40) || (consume && Math.abs(dx) < dp(10))) {
                    closeDrawer();
                }
            }
            return consume;
        }
    }

    private class DrawerClick implements View.OnClickListener {
        private final int action;

        DrawerClick(int action) {
            this.action = action;
        }

        @Override
        public void onClick(View v) {
            closeDrawer();
            switch (action) {
                case ACT_SETTINGS:
                    showSettings();
                    break;
                case ACT_MANAGE:
                    showManage();
                    break;
                case ACT_DARK:
                    toggleWebDark();
                    break;
                case ACT_LOCK:
                    toggleLock();
                    break;
                case ACT_SECURE:
                    toggleSecure();
                    break;
                case ACT_UPDATE_NOTIFY:
                    toggleUpdateNotify();
                    break;
                case ACT_CLEAR:
                    confirmClearData();
                    break;
                case ACT_ABOUT:
                    showAbout();
                    break;
                default:
                    if (action >= 0) {
                        select(action);
                    }
                    break;
            }
        }
    }

    private void createDrawer(FrameLayout outer) {
        drawerScrim = new View(this);
        drawerScrim.setBackgroundColor(Color.parseColor("#660F172A"));
        drawerScrim.setVisibility(View.GONE);
        drawerScrim.setOnTouchListener(new DrawerCloseListener(true));
        outer.addView(drawerScrim, matchFrame());

        drawerList = new LinearLayout(this);
        drawerList.setOrientation(LinearLayout.VERTICAL);

        drawerPanel = new ScrollView(this);
        drawerPanel.setBackground(glassHeaderDrawable());
        drawerPanel.setElevation(dp(16));
        drawerPanel.addView(drawerList);
        drawerPanel.setVisibility(View.GONE);
        drawerPanel.setOnTouchListener(new DrawerCloseListener(false));
        outer.addView(drawerPanel, new FrameLayout.LayoutParams(
                dp(DRAWER_DP), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.LEFT));
    }

    private TextView drawerLabel(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(12);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(accentColor());
        t.setPadding(dp(20), dp(16), dp(20), dp(6));
        return t;
    }

    private View drawerRow(int iconType, String text, boolean selected, View.OnClickListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        if (selected) {
            row.setBackground(glassCardDrawable(12, true));
        }

        if (iconType > 0) {
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(VectorIcons.create(iconType,
                    selected ? accentColor() : textSecondary(), dp(19)));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(19), dp(19));
            ilp.setMargins(dp(8), 0, dp(8), 0);
            row.addView(iv, ilp);
        }

        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(15);
        t.setTextColor(selected ? accentColor() : textPrimary());
        if (selected) {
            t.setTypeface(null, Typeface.BOLD);
        }
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.setClickable(true);
        row.setOnClickListener(listener);
        return row;
    }

    private void refreshDrawer() {
        drawerList.removeAllViews();

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setGravity(Gravity.CENTER);
        head.setPadding(dp(20), dp(24), dp(20), dp(18));
        head.setBackground(glassCardDrawable(0, false));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_launcher);
        head.addView(icon, new LinearLayout.LayoutParams(dp(46), dp(46)));

        TextView appTitle = new TextView(this);
        appTitle.setText("צ׳אטים");
        appTitle.setTextSize(19);
        appTitle.setTypeface(null, Typeface.BOLD);
        appTitle.setTextColor(textPrimary());
        appTitle.setPadding(0, dp(8), 0, dp(2));
        head.addView(appTitle);

        TextView ver = new TextView(this);
        ver.setText(versionName() + " • רשמית");
        ver.setTextSize(12);
        ver.setTextColor(textSecondary());
        head.addView(ver);

        drawerList.addView(head, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        drawerList.addView(drawerLabel("האתרים"));
        for (int i = 0; i < tabs.size(); i++) {
            drawerList.addView(drawerRow(VectorIcons.SITES, tabs.get(i).name,
                    i == current, new DrawerClick(i)));
        }

        drawerList.addView(drawerLabel("פעולות"));
        drawerList.addView(drawerRow(VectorIcons.SETTINGS, "הגדרות", false, new DrawerClick(ACT_SETTINGS)));
        drawerList.addView(drawerRow(VectorIcons.SITES, "נהל אתרים", false, new DrawerClick(ACT_MANAGE)));
        drawerList.addView(drawerRow(VectorIcons.MOON,
                "הכהיית אתרים: " + (webDark ? "מופעלת" : "כבויה"), false, new DrawerClick(ACT_DARK)));
        drawerList.addView(drawerRow(VectorIcons.LOCK,
                "נעילה: " + (lockEnabled ? "מופעלת" : "כבויה"), false, new DrawerClick(ACT_LOCK)));
        drawerList.addView(drawerRow(VectorIcons.SCREEN_SHIELD,
                "חסימת צילומי מסך: " + (secure ? "מופעלת" : "כבויה"), false, new DrawerClick(ACT_SECURE)));
        drawerList.addView(drawerRow(VectorIcons.BELL,
                "התראת גרסה חדשה: " + (updateNotify ? "מופעלת" : "כבויה"), false, new DrawerClick(ACT_UPDATE_NOTIFY)));
        drawerList.addView(drawerRow(VectorIcons.TRASH, "התנתק ונקה נתונים", false, new DrawerClick(ACT_CLEAR)));
        drawerList.addView(drawerRow(VectorIcons.INFO, "אודות ומדריך", false, new DrawerClick(ACT_ABOUT)));
    }

    private void openDrawer() {
        if (drawerOpen || locked) {
            return;
        }
        refreshDrawer();
        drawerOpen = true;
        drawerScrim.animate().cancel();
        drawerPanel.animate().cancel();
        drawerScrim.setAlpha(0f);
        drawerScrim.setVisibility(View.VISIBLE);
        drawerScrim.animate().alpha(1f).setDuration(180);
        drawerPanel.setTranslationX(-dp(DRAWER_DP));
        drawerPanel.setVisibility(View.VISIBLE);
        drawerPanel.animate().translationX(0f).setDuration(200);
    }

    private void closeDrawer() {
        if (!drawerOpen) {
            return;
        }
        drawerOpen = false;
        drawerScrim.animate().cancel();
        drawerPanel.animate().cancel();
        drawerScrim.animate().alpha(0f).setDuration(150).withEndAction(new Runnable() {
            @Override
            public void run() {
                if (!drawerOpen) {
                    drawerScrim.setVisibility(View.GONE);
                }
            }
        });
        drawerPanel.animate().translationX(-dp(DRAWER_DP)).setDuration(180)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        if (!drawerOpen) {
                            drawerPanel.setVisibility(View.GONE);
                        }
                    }
                });
    }

    /**
     * אזור התוכן: החלקה קצרה מלמטה למעלה מרעננת את הצ׳אט הנוכחי,
     * והחלקה משמאל לימין פותחת את תפריט הצד.
     */
    private class GestureLayout extends FrameLayout {
        private final int slop;
        private float downX;
        private float downY;
        private boolean pullingUp;
        private boolean swipingDrawer;

        GestureLayout(Context context) {
            super(context);
            slop = ViewConfiguration.get(context).getScaledTouchSlop();
        }

        private boolean gesturesAllowed() {
            return !locked && !drawerOpen
                    && settingsView.getVisibility() != View.VISIBLE
                    && aboutView.getVisibility() != View.VISIBLE
                    && manageView.getVisibility() != View.VISIBLE;
        }

        private boolean startGesture(float x, float y) {
            float dx = x - downX;
            float dy = y - downY;
            WebView w = currentWeb();
            int h = getHeight();
            if (w != null && dy < -slop && Math.abs(dy) > Math.abs(dx) * 1.2f
                    && downY > h - dp(160) && !w.canScrollVertically(1)) {
                pullingUp = true;
                return true;
            }
            if (dx > slop * 2 && Math.abs(dx) > Math.abs(dy) * 2
                    && downX < getWidth() * 0.55f
                    && (w == null || !w.canScrollHorizontally(-1))) {
                swipingDrawer = true;
                return true;
            }
            return false;
        }

        private void showBottomPull(float upwardDistance) {
            float d = Math.min(upwardDistance, dp(72));
            pullIndicator.setAlpha(Math.min(1f, d / dp(42)));
            pullIndicator.setTranslationY(dp(64) - d * 1.25f);
            if (pullIcon != null) {
                pullIcon.setRotation(d * 5f);
            }
        }

        private void finishGesture() {
            pullingUp = false;
            swipingDrawer = false;
            pullIndicator.animate().alpha(0f).translationY(dp(64)).setDuration(180);
            if (pullIcon != null) {
                pullIcon.animate().rotation(0f).setDuration(180);
            }
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent e) {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                downX = e.getX();
                downY = e.getY();
                pullingUp = false;
                swipingDrawer = false;
                return false;
            }
            if (action == MotionEvent.ACTION_MOVE && !pullingUp && !swipingDrawer && gesturesAllowed()) {
                return startGesture(e.getX(), e.getY());
            }
            return pullingUp || swipingDrawer;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float dx = e.getX() - downX;
            float dy = e.getY() - downY;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getX();
                    downY = e.getY();
                    pullingUp = false;
                    swipingDrawer = false;
                    return gesturesAllowed();
                case MotionEvent.ACTION_MOVE:
                    if (!pullingUp && !swipingDrawer && gesturesAllowed()) {
                        startGesture(e.getX(), e.getY());
                    }
                    if (pullingUp) {
                        showBottomPull(Math.max(0f, -dy * 0.65f));
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (pullingUp && (-dy * 0.65f) >= dp(42)) {
                        refreshCurrent();
                    }
                    if (swipingDrawer && dx > dp(70)) {
                        openDrawer();
                    }
                    finishGesture();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    finishGesture();
                    return true;
                default:
                    return super.onTouchEvent(e);
            }
        }
    }

    // ---------------------------------------------------------------- overlay header helper

    private LinearLayout createOverlayShell(String titleText, final View overlayToClose,
                                            LinearLayout bodyContainerOut) {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(glassOverlayBg());
        outer.setClickable(true);

        FrameLayout topBar = new FrameLayout(this);
        topBar.setBackground(glassHeaderDrawable());
        topBar.setPadding(dp(16), dp(12), dp(16), dp(12));

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextSize(19);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(textPrimary());
        topBar.addView(title, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.RIGHT | Gravity.CENTER_VERTICAL));

        FrameLayout closeBtn = newHeaderIconButton(VectorIcons.CLOSE, "סגור",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        overlayToClose.setVisibility(View.GONE);
                        if (overlayToClose == manageView) {
                            manageSelectedIndex = -1;
                        }
                    }
                });
        topBar.addView(closeBtn, new FrameLayout.LayoutParams(
                dp(38), dp(38), Gravity.LEFT | Gravity.CENTER_VERTICAL));

        outer.addView(topBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        bodyContainerOut.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        bodyContainerOut.setPadding(pad, pad, pad, dp(28));
        scroll.addView(bodyContainerOut);
        outer.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return outer;
    }

    // ---------------------------------------------------------------- Settings Screen (Top-Right)

    private View createSettingsView() {
        settingsContainer = new LinearLayout(this);
        FrameLayout wrapper = new FrameLayout(this);
        LinearLayout shell = createOverlayShell("הגדרות", wrapper, settingsContainer);
        wrapper.addView(shell, matchFrame());
        wrapper.setVisibility(View.GONE);
        return wrapper;
    }

    private void showSettings() {
        aboutView.setVisibility(View.GONE);
        manageView.setVisibility(View.GONE);
        refreshSettingsView();
        settingsView.setVisibility(View.VISIBLE);
        settingsView.bringToFront();
    }

    private TextView sectionHeading(String title) {
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextSize(13);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(accentColor());
        tv.setPadding(dp(4), dp(8), dp(4), dp(8));
        return tv;
    }

    private View createSettingsActionRow(int iconType, int iconTint, String title, String subtitle,
                                         boolean showSwitch, boolean switchState,
                                         View.OnClickListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), dp(10), dp(4), dp(10));
        row.setClickable(true);
        row.setOnClickListener(listener);

        FrameLayout badge = createIconBadge(iconType, iconTint, 40, 20);
        row.addView(badge);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setPadding(dp(12), 0, dp(12), 0);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(15);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(textPrimary());
        textCol.addView(t);

        if (subtitle != null && subtitle.length() > 0) {
            TextView sub = new TextView(this);
            sub.setText(subtitle);
            sub.setTextSize(12);
            sub.setTextColor(textSecondary());
            textCol.addView(sub);
        }
        row.addView(textCol, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (showSwitch) {
            row.addView(createGlassToggle(switchState));
        }
        return row;
    }

    private View createGlassToggle(boolean active) {
        FrameLayout track = new FrameLayout(this);
        GradientDrawable trackBg = new GradientDrawable();
        trackBg.setCornerRadius(dp(14));
        trackBg.setColor(active ? accentColor() : Color.parseColor(night ? "#334155" : "#CBD5E1"));
        track.setBackground(trackBg);

        View thumb = new View(this);
        GradientDrawable thumbBg = new GradientDrawable();
        thumbBg.setShape(GradientDrawable.OVAL);
        thumbBg.setColor(Color.WHITE);
        thumb.setBackground(thumbBg);
        thumb.setElevation(dp(2));

        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                dp(20), dp(20), (active ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL);
        tlp.setMargins(dp(3), 0, dp(3), 0);
        track.addView(thumb, tlp);
        track.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(26)));
        return track;
    }

    private View createDivider() {
        View v = new View(this);
        v.setBackgroundColor(Color.parseColor(night ? "#22FFFFFF" : "#140F172A"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        lp.setMargins(0, dp(2), 0, dp(2));
        v.setLayoutParams(lp);
        return v;
    }

    private void refreshSettingsView() {
        settingsContainer.removeAllViews();

        // 1. פעולות על הדף הנוכחי
        if (currentWeb() != null) {
            settingsContainer.addView(sectionHeading("הצ׳אט הנוכחי"));
            LinearLayout pageCard = createGlassCard(12);
            pageCard.addView(createSettingsActionRow(VectorIcons.REFRESH, accentColor(),
                    "רענן דף", "טען מחדש את הצ׳אט הפעיל", false, false,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            settingsView.setVisibility(View.GONE);
                            refreshCurrent();
                        }
                    }));
            pageCard.addView(createDivider());
            pageCard.addView(createSettingsActionRow(VectorIcons.SHARE, accentColor(),
                    "שתף קישור", "שליחת כתובת הדף לאפליקציה אחרת", false, false,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            shareCurrentUrl();
                        }
                    }));
            pageCard.addView(createDivider());
            pageCard.addView(createSettingsActionRow(VectorIcons.COPY, accentColor(),
                    "העתק קישור", "העתקת הכתובת הנוכחית ללוח", false, false,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            copyCurrentUrl();
                        }
                    }));
            pageCard.addView(createDivider());
            pageCard.addView(createSettingsActionRow(VectorIcons.EXTERNAL, accentColor(),
                    "פתח בדפדפן", "פתיחת האתר בדפדפן החיצוני", false, false,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            openUrl(currentUrl());
                        }
                    }));
            pageCard.addView(createDivider());

            // שורת גודל טקסט מודרנית
            LinearLayout zoomRow = new LinearLayout(this);
            zoomRow.setOrientation(LinearLayout.HORIZONTAL);
            zoomRow.setGravity(Gravity.CENTER_VERTICAL);
            zoomRow.setPadding(dp(4), dp(10), dp(4), dp(6));

            zoomRow.addView(createIconBadge(VectorIcons.TEXT_SIZE, accentColor(), 40, 20));
            LinearLayout zText = new LinearLayout(this);
            zText.setOrientation(LinearLayout.VERTICAL);
            zText.setPadding(dp(12), 0, dp(8), 0);
            TextView zTitle = new TextView(this);
            zTitle.setText("גודל טקסט");
            zTitle.setTextSize(15);
            zTitle.setTypeface(null, Typeface.BOLD);
            zTitle.setTextColor(textPrimary());
            TextView zVal = new TextView(this);
            zVal.setText("נוכחי באתר זה: " + currentZoom() + "%");
            zVal.setTextSize(12);
            zVal.setTextColor(textSecondary());
            zText.addView(zTitle);
            zText.addView(zVal);
            zoomRow.addView(zText, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Button minus = newGlassButton("-", false);
            minus.setPadding(dp(12), dp(6), dp(12), dp(6));
            minus.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setTextZoom(currentZoom() - 10);
                    refreshSettingsView();
                }
            });
            Button reset = newGlassButton("100%", false);
            reset.setPadding(dp(10), dp(6), dp(10), dp(6));
            reset.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setTextZoom(100);
                    refreshSettingsView();
                }
            });
            Button plus = newGlassButton("+", false);
            plus.setPadding(dp(12), dp(6), dp(12), dp(6));
            plus.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setTextZoom(currentZoom() + 10);
                    refreshSettingsView();
                }
            });

            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.setMargins(dp(3), 0, dp(3), 0);
            zoomRow.addView(minus, blp);
            zoomRow.addView(reset, blp);
            zoomRow.addView(plus, blp);
            pageCard.addView(zoomRow);

            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.bottomMargin = dp(12);
            settingsContainer.addView(pageCard, clp);
        }

        // 2. ניהול אתרים
        settingsContainer.addView(sectionHeading("אתרים ולשוניות"));
        LinearLayout sitesCard = createGlassCard(12);
        sitesCard.addView(createSettingsActionRow(VectorIcons.SITES, accentColor(),
                "נהל אתרים", "הוספה, עריכה, מחיקה וסידור לשוניות", false, false,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        settingsView.setVisibility(View.GONE);
                        showManage();
                    }
                }));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = dp(12);
        settingsContainer.addView(sitesCard, slp);

        // 3. תצוגה, אבטחה ועדכונים
        settingsContainer.addView(sectionHeading("תצוגה, אבטחה ועדכונים"));
        LinearLayout prefCard = createGlassCard(12);
        prefCard.addView(createSettingsActionRow(VectorIcons.MOON,
                Color.parseColor("#6366F1"),
                "הכהיית אתרים", "מתאים את צבעי האתרים למצב כהה", true, webDark,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        toggleWebDark();
                        refreshSettingsView();
                    }
                }));
        prefCard.addView(createDivider());
        prefCard.addView(createSettingsActionRow(VectorIcons.LOCK,
                Color.parseColor("#0EA5E9"),
                "נעילת אפליקציה", "דרוש אימות בפתיחה ואחרי דקה ברקע", true, lockEnabled,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        toggleLock();
                        refreshSettingsView();
                    }
                }));
        prefCard.addView(createDivider());
        prefCard.addView(createSettingsActionRow(VectorIcons.SCREEN_SHIELD,
                Color.parseColor("#10B981"),
                "חסימת צילומי מסך", "מניעת צילום והקלטת מסך בתוך האפליקציה", true, secure,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        toggleSecure();
                        refreshSettingsView();
                    }
                }));
        prefCard.addView(createDivider());
        prefCard.addView(createSettingsActionRow(VectorIcons.BELL,
                Color.parseColor("#F59E0B"),
                "התראה על גרסה חדשה", "קפיצת חלון עדכון כשיוצאת גרסה חדשה", true, updateNotify,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        toggleUpdateNotify();
                        refreshSettingsView();
                    }
                }));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.bottomMargin = dp(12);
        settingsContainer.addView(prefCard, plp);

        // 4. נתונים
        settingsContainer.addView(sectionHeading("נתונים ופרטיות"));
        LinearLayout dataCard = createGlassCard(12);
        dataCard.addView(createSettingsActionRow(VectorIcons.TRASH,
                Color.parseColor("#EF4444"),
                "התנתק ונקה נתונים", "מחיקת עוגיות, אחסון מקומי ומטמון", false, false,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmClearData();
                    }
                }));
        settingsContainer.addView(dataCard);
    }

    // ---------------------------------------------------------------- About Screen (Top-Left)

    private View createAboutView() {
        LinearLayout aboutBody = new LinearLayout(this);
        FrameLayout wrapper = new FrameLayout(this);
        LinearLayout shell = createOverlayShell("אודות", wrapper, aboutBody);
        wrapper.addView(shell, matchFrame());

        // כרטיס פתיחה: אייקון, שם, גרסה + רשמית, מפתח, קישורים
        LinearLayout hero = createGlassCard(22);
        hero.setGravity(Gravity.CENTER);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_launcher);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(76), dp(76));
        iconLp.bottomMargin = dp(12);
        hero.addView(icon, iconLp);

        TextView appName = new TextView(this);
        appName.setText("צ׳אטים");
        appName.setTextSize(24);
        appName.setTypeface(null, Typeface.BOLD);
        appName.setTextColor(textPrimary());
        appName.setGravity(Gravity.CENTER);
        hero.addView(appName);

        TextView verLine = new TextView(this);
        verLine.setText(versionName() + " • רשמית");
        verLine.setTextSize(14);
        verLine.setTypeface(null, Typeface.BOLD);
        verLine.setTextColor(accentColor());
        verLine.setGravity(Gravity.CENTER);
        verLine.setPadding(0, dp(4), 0, dp(10));
        hero.addView(verLine);

        TextView devLine = new TextView(this);
        devLine.setText("פיתוח והנדסה: @אש התורה");
        devLine.setTextSize(14);
        devLine.setTextColor(textPrimary());
        devLine.setGravity(Gravity.CENTER);
        devLine.setPadding(0, 0, 0, dp(8));
        hero.addView(devLine);

        LinearLayout linksRow = new LinearLayout(this);
        linksRow.setOrientation(LinearLayout.HORIZONTAL);
        linksRow.setGravity(Gravity.CENTER);

        TextView mitmachimLink = new TextView(this);
        mitmachimLink.setText("מתמחים טופ");
        mitmachimLink.setTextSize(14);
        mitmachimLink.setTypeface(null, Typeface.BOLD);
        mitmachimLink.setTextColor(accentColor());
        mitmachimLink.setPadding(dp(6), dp(4), dp(6), dp(4));
        mitmachimLink.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openUrl(MITMACHIM_URL);
            }
        });

        TextView dot = new TextView(this);
        dot.setText("•");
        dot.setTextSize(14);
        dot.setTextColor(textSecondary());
        dot.setPadding(dp(4), dp(4), dp(4), dp(4));

        TextView ogenLink = new TextView(this);
        ogenLink.setText("עוגן פליי");
        ogenLink.setTextSize(14);
        ogenLink.setTypeface(null, Typeface.BOLD);
        ogenLink.setTextColor(accentColor());
        ogenLink.setPadding(dp(6), dp(4), dp(6), dp(4));
        ogenLink.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openUrl(OGENPLAY_URL);
            }
        });

        linksRow.addView(mitmachimLink);
        linksRow.addView(dot);
        linksRow.addView(ogenLink);
        hero.addView(linksRow);

        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroLp.bottomMargin = dp(14);
        aboutBody.addView(hero, heroLp);

        // 1. בדיקת עדכונים
        aboutUpdateBox = createGlassCard(16);
        aboutUpdateBox.addView(createCardTitleRow(VectorIcons.UPDATE, accentColor(), "בדיקת עדכונים"));

        aboutUpdateStatus = new TextView(this);
        aboutUpdateStatus.setText("גרסה מותקנת: " + versionName() + " • לחץ לבדיקת עדכונים מ-GitHub");
        aboutUpdateStatus.setTextSize(13);
        aboutUpdateStatus.setTextColor(textSecondary());
        aboutUpdateStatus.setPadding(0, dp(8), 0, dp(10));
        aboutUpdateBox.addView(aboutUpdateStatus);

        aboutUpdateDetails = new LinearLayout(this);
        aboutUpdateDetails.setOrientation(LinearLayout.VERTICAL);
        aboutUpdateDetails.setVisibility(View.GONE);
        aboutUpdateBox.addView(aboutUpdateDetails);

        Button checkBtn = newGlassButton("בדוק עדכונים עכשיו", true);
        checkBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkForUpdates(true);
            }
        });
        aboutUpdateBox.addView(checkBtn);

        LinearLayout.LayoutParams cardLp1 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp1.bottomMargin = dp(14);
        aboutBody.addView(aboutUpdateBox, cardLp1);

        // 2. יומן שינויים (מגרסה זו ואילך, מחולק למה חדש ולתיקוני באגים)
        LinearLayout changelogCard = createGlassCard(16);
        changelogCard.addView(createCardTitleRow(VectorIcons.CHANGELOG,
                Color.parseColor("#6366F1"), "יומן שינויים"));

        TextView v030Header = new TextView(this);
        v030Header.setText("גרסה 0.3.0 • רשמית");
        v030Header.setTextSize(15);
        v030Header.setTypeface(null, Typeface.BOLD);
        v030Header.setTextColor(textPrimary());
        v030Header.setPadding(0, dp(10), 0, dp(6));
        changelogCard.addView(v030Header);

        List<String> v030New = new ArrayList<String>();
        v030New.add("עיצוב זכוכית לבנה חדשני בכל המסכים, הכרטיסיות והדיאלוגים.");
        v030New.add("כפתור הגדרות נקי בצד ימין למעלה וכפתור אודות בצד שמאל למעלה.");
        v030New.add("מסך אודות מורחב הכולל פרטי מפתח, בדיקת עדכונים, יומן שינויים, מדריך, רישיון פרטי ויומן שגיאות.");
        v030New.add("שינוי סידור צ׳אטים במסך הראשי בלחיצה של שניה וחצי והזזה ימינה/שמאלה, ובלחיצה במסך נהל אתרים.");
        v030New.add("רענון הצ׳אט בהחלקה קצרה מלמטה למעלה עם אייקון רענון מותאם.");
        v030New.add("התראה אוטומטית על גרסה חדשה עם פירוט מלא (ניתן לכיבוי בהגדרות).");

        List<String> v030Fixes = new ArrayList<String>();
        v030Fixes.add("שיפור דיוק זיהוי מחוות הגלילה כדי למנוע התנגשות עם גלילה בתוך הצ׳אטים.");
        v030Fixes.add("החלפת תווים גולמיים באייקונים וקטוריים נקיים המותאמים לכל רזולוציה.");
        v030Fixes.add("שמירת הלשונית הפעילה וסידור האתרים בעקביות לאחר העברה או מחיקה.");

        addCategorizedNotes(changelogCard, v030New, v030Fixes);

        LinearLayout.LayoutParams cardLp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp2.bottomMargin = dp(14);
        aboutBody.addView(changelogCard, cardLp2);

        // 3. מדריך למשתמש (ערוך בצורה נקייה)
        LinearLayout guideCard = createGlassCard(16);
        guideCard.addView(createCardTitleRow(VectorIcons.GUIDE,
                Color.parseColor("#0EA5E9"), "מדריך למשתמש"));

        String[][] guideItems = new String[][]{
                {"לשוניות ומעבר מהיר", "לחיצה על לשונית עוברת אל הצ׳אט ושומרת את מצבו. להחלפת סדר ישירות מהסרגל הראשי: לחץ לחיצה ארוכה של שניה וחצי על שם הצ׳אט וגרור ימינה או שמאלה."},
                {"רענון וניווט", "להרענת הדף החלק החלקה קצרה מלמטה למעלה בתחתית המסך, או בחר 'רענן דף' מתפריט ההגדרות (גלגל השיניים בצד ימין למעלה)."},
                {"ניהול אתרים", "מתוך הגדרות ← נהל אתרים ניתן להוסיף, לערוך או למחוק אתרים. לשינוי סדר הרשימה, לחץ על צ׳אט ואז לחץ על המיקום שאליו תרצה להעביר אותו."},
                {"הגדרות תצוגה ואבטחה", "בהגדרות ניתן לכוון גודל טקסט בנפרד לכל אתר, להפעיל הכהיית אתרים, להפעיל נעילה עם סיסמת המכשיר, לחסום צילומי מסך ולנהל התראות עדכון."},
                {"שירותי Google ויציאה", "Google Chat נפתח באפליקציה הרשמית מטעמי אבטחה של Google. ליציאה מהאפליקציה לחץ פעמיים על כפתור 'חזור'."}
        };
        for (String[] item : guideItems) {
            TextView h = new TextView(this);
            h.setText(item[0]);
            h.setTextSize(14);
            h.setTypeface(null, Typeface.BOLD);
            h.setTextColor(textPrimary());
            h.setPadding(0, dp(10), 0, dp(2));
            guideCard.addView(h);

            TextView p = new TextView(this);
            p.setText(item[1]);
            p.setTextSize(13);
            p.setTextColor(textSecondary());
            p.setLineSpacing(0f, 1.2f);
            guideCard.addView(p);
        }

        LinearLayout.LayoutParams cardLp3 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp3.bottomMargin = dp(14);
        aboutBody.addView(guideCard, cardLp3);

        // 4. רישיון שימוש ותנאים
        LinearLayout licenseCard = createGlassCard(16);
        licenseCard.addView(createCardTitleRow(VectorIcons.LICENSE,
                Color.parseColor("#10B981"), "רישיון שימוש ותנאים"));

        TextView licText = new TextView(this);
        licText.setText("אפליקציה זו הינה אפליקציה פרטית המיועדת לשימוש אישי ופרטי בלבד.\n\n"
                + "• האפליקציה אינה ציבורית ואינה מיועדת לשימוש מסחרי, הפצה מסחרית, השכרה או מכירה.\n"
                + "• כל הזכויות שמורות למפתח (@אש התורה).\n"
                + "• השימוש באפליקציה הינו באחריות המשתמש בלבד ובכפוף לתנאי השימוש של האתרים הפתוחים דרכה.");
        licText.setTextSize(13);
        licText.setTextColor(textSecondary());
        licText.setLineSpacing(0f, 1.25f);
        licText.setPadding(0, dp(10), 0, 0);
        licenseCard.addView(licText);

        LinearLayout.LayoutParams cardLp4 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp4.bottomMargin = dp(14);
        aboutBody.addView(licenseCard, cardLp4);

        // 5. שגיאות ודיווח לגיטהאב
        LinearLayout errorCard = createGlassCard(16);
        errorCard.addView(createCardTitleRow(VectorIcons.BUG,
                Color.parseColor("#EF4444"), "שגיאות ודיווח ל-GitHub"));

        aboutLogText = new TextView(this);
        aboutLogText.setTextSize(12);
        aboutLogText.setTextColor(textSecondary());
        aboutLogText.setTypeface(Typeface.MONOSPACE);
        aboutLogText.setPadding(dp(10), dp(10), dp(10), dp(10));
        aboutLogText.setBackground(glassInputDrawable());
        LinearLayout.LayoutParams logLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        logLp.setMargins(0, dp(10), 0, dp(12));
        errorCard.addView(aboutLogText, logLp);

        LinearLayout errBtns = new LinearLayout(this);
        errBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button reportBtn = newGlassButton("דווח על שגיאה ב-GitHub", true);
        reportBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                reportErrorsToGitHub();
            }
        });
        Button clearLogBtn = newGlassButton("מחק נתוני יומן", false);
        clearLogBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                clearErrorLogs();
            }
        });
        LinearLayout.LayoutParams rblp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rblp.setMargins(dp(4), 0, dp(4), 0);
        errBtns.addView(reportBtn, rblp);
        errBtns.addView(clearLogBtn, rblp);
        errorCard.addView(errBtns);

        aboutBody.addView(errorCard);

        wrapper.setVisibility(View.GONE);
        return wrapper;
    }

    private View createCardTitleRow(int iconType, int color, String title) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(createIconBadge(iconType, color, 34, 18));

        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextSize(16);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(textPrimary());
        tv.setPadding(dp(10), 0, dp(10), 0);
        row.addView(tv);
        return row;
    }

    private void addCategorizedNotes(LinearLayout parent, List<String> whatsNew, List<String> bugFixes) {
        if (!whatsNew.isEmpty()) {
            TextView newLabel = new TextView(this);
            newLabel.setText("מה חדש");
            newLabel.setTextSize(13);
            newLabel.setTypeface(null, Typeface.BOLD);
            newLabel.setTextColor(accentColor());
            newLabel.setPadding(0, dp(6), 0, dp(4));
            parent.addView(newLabel);

            for (String item : whatsNew) {
                TextView row = new TextView(this);
                row.setText("• " + item);
                row.setTextSize(13);
                row.setTextColor(textSecondary());
                row.setLineSpacing(0f, 1.18f);
                row.setPadding(0, dp(2), 0, dp(2));
                parent.addView(row);
            }
        }
        if (!bugFixes.isEmpty()) {
            TextView fixLabel = new TextView(this);
            fixLabel.setText("תיקוני באגים");
            fixLabel.setTextSize(13);
            fixLabel.setTypeface(null, Typeface.BOLD);
            fixLabel.setTextColor(Color.parseColor("#10B981"));
            fixLabel.setPadding(0, dp(8), 0, dp(4));
            parent.addView(fixLabel);

            for (String item : bugFixes) {
                TextView row = new TextView(this);
                row.setText("• " + item);
                row.setTextSize(13);
                row.setTextColor(textSecondary());
                row.setLineSpacing(0f, 1.18f);
                row.setPadding(0, dp(2), 0, dp(2));
                parent.addView(row);
            }
        }
    }

    private void showAbout() {
        settingsView.setVisibility(View.GONE);
        manageView.setVisibility(View.GONE);
        refreshAboutLogView();
        aboutView.setVisibility(View.VISIBLE);
        aboutView.bringToFront();
    }

    // ---------------------------------------------------------------- update checker

    private void checkForUpdates(final boolean manual) {
        if (manual && aboutUpdateStatus != null) {
            aboutUpdateStatus.setText("בודק עדכונים מול GitHub...");
            aboutUpdateDetails.setVisibility(View.GONE);
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(GITHUB_RELEASES_API);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(8000);
                    conn.setRequestProperty("Accept", "application/vnd.github+json");
                    conn.setRequestProperty("User-Agent", "ChatsApp-Android/" + versionName());

                    int code = conn.getResponseCode();
                    if (code < 200 || code >= 300) {
                        throw new RuntimeException("HTTP " + code);
                    }

                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                    reader.close();

                    final ReleaseInfo found = findNewerRelease(new JSONArray(sb.toString()), versionName());
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            latestRelease = found;
                            updateAboutCheckerUi(found, null);
                            if (found != null) {
                                if (manual || (updateNotify && !updatePopupShownThisSession)) {
                                    updatePopupShownThisSession = true;
                                    showUpdateDialog(found);
                                }
                            } else if (manual) {
                                Toast.makeText(MainActivity.this,
                                        "האפליקציה מעודכנת לגרסה האחרונה (" + versionName() + ")",
                                        Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                } catch (final Exception e) {
                    recordError("checkForUpdates", e);
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            updateAboutCheckerUi(null, e.getMessage());
                            if (manual) {
                                Toast.makeText(MainActivity.this,
                                        "בדיקת העדכונים נכשלה", Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
            }
        }).start();
    }

    private ReleaseInfo findNewerRelease(JSONArray releases, String installedVersion) throws JSONException {
        ReleaseInfo best = null;
        String bestVersion = installedVersion;
        for (int i = 0; i < releases.length(); i++) {
            JSONObject rel = releases.getJSONObject(i);
            if (rel.optBoolean("draft", false)) {
                continue;
            }
            String tag = rel.optString("tag_name", "");
            String title = rel.optString("name", "");
            String candidate = extractSemver(tag);
            if (candidate == null) {
                candidate = extractSemver(title);
            }
            if (candidate == null) {
                continue;
            }
            if (compareSemver(candidate, bestVersion) > 0) {
                bestVersion = candidate;
                ReleaseInfo info = new ReleaseInfo();
                info.version = candidate;
                info.htmlUrl = rel.optString("html_url", "https://github.com/ES2323ES/chats-app/releases");
                info.downloadUrl = info.htmlUrl;
                JSONArray assets = rel.optJSONArray("assets");
                if (assets != null) {
                    for (int a = 0; a < assets.length(); a++) {
                        JSONObject asset = assets.getJSONObject(a);
                        String aName = asset.optString("name", "").toLowerCase(Locale.US);
                        if (aName.endsWith(".apk")) {
                            info.downloadUrl = asset.optString("browser_download_url", info.htmlUrl);
                            break;
                        }
                    }
                }
                parseReleaseBody(rel.optString("body", ""), info);
                best = info;
            }
        }
        return best;
    }

    private String extractSemver(String raw) {
        if (raw == null) {
            return null;
        }
        Matcher m = SEMVER_PATTERN.matcher(raw);
        if (m.find()) {
            return m.group(1) + "." + m.group(2) + "." + m.group(3);
        }
        return null;
    }

    private int compareSemver(String a, String b) {
        int[] pa = parseSemverParts(a);
        int[] pb = parseSemverParts(b);
        for (int i = 0; i < 3; i++) {
            if (pa[i] != pb[i]) {
                return Integer.compare(pa[i], pb[i]);
            }
        }
        return 0;
    }

    private int[] parseSemverParts(String s) {
        int[] res = new int[]{0, 0, 0};
        if (s == null) {
            return res;
        }
        Matcher m = SEMVER_PATTERN.matcher(s);
        if (m.find()) {
            try {
                res[0] = Integer.parseInt(m.group(1));
                res[1] = Integer.parseInt(m.group(2));
                res[2] = Integer.parseInt(m.group(3));
            } catch (NumberFormatException ignored) {
            }
        }
        return res;
    }

    private void parseReleaseBody(String body, ReleaseInfo info) {
        if (body == null || body.trim().length() == 0) {
            info.whatsNew.add("שחרור גרסה חדשה (" + info.version + ").");
            return;
        }
        int section = 0; // 0 = default/new, 1 = whatsNew, 2 = bugFixes
        String[] lines = body.split("\n");
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.length() == 0) {
                continue;
            }
            String normalized = line.replace("#", "").replace("*", "").trim();
            if (normalized.startsWith("מה חדש") || normalized.equalsIgnoreCase("whats new")
                    || normalized.equalsIgnoreCase("new")) {
                section = 1;
                continue;
            }
            if (normalized.startsWith("תיקוני באגים") || normalized.startsWith("תיקונים")
                    || normalized.startsWith("באגים") || normalized.equalsIgnoreCase("bug fixes")
                    || normalized.equalsIgnoreCase("fixes")) {
                section = 2;
                continue;
            }
            if (line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ")) {
                line = line.substring(2).trim();
            }
            if (section == 2) {
                info.bugFixes.add(line);
            } else {
                info.whatsNew.add(line);
            }
        }
        if (info.whatsNew.isEmpty() && info.bugFixes.isEmpty()) {
            info.whatsNew.add(body.trim());
        }
    }

    private void updateAboutCheckerUi(final ReleaseInfo info, String err) {
        if (aboutUpdateStatus == null || aboutUpdateDetails == null) {
            return;
        }
        aboutUpdateDetails.removeAllViews();
        if (err != null) {
            aboutUpdateStatus.setText("שגיאה בבדיקת עדכונים: " + err);
            aboutUpdateDetails.setVisibility(View.GONE);
            return;
        }
        if (info == null) {
            aboutUpdateStatus.setText("האפליקציה מעודכנת! גרסה נוכחית: " + versionName() + " • רשמית");
            aboutUpdateDetails.setVisibility(View.GONE);
            return;
        }
        aboutUpdateStatus.setText("נמצאה גרסה חדשה: " + info.version + " (מותקנת: " + versionName() + ")");
        aboutUpdateDetails.setVisibility(View.VISIBLE);
        addCategorizedNotes(aboutUpdateDetails, info.whatsNew, info.bugFixes);

        Button dlBtn = newGlassButton("הורד גרסה " + info.version, false);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.setMargins(0, dp(10), 0, dp(10));
        dlBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openUrl(info.downloadUrl);
            }
        });
        aboutUpdateDetails.addView(dlBtn, dlp);
    }

    private void showUpdateDialog(final ReleaseInfo info) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(glassCardDrawable(20, false));
        int pad = dp(20);
        box.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("גרסה חדשה זמינה: " + info.version);
        title.setTextSize(19);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(textPrimary());
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText("מותקנת כעת: " + versionName() + " • רשמית");
        sub.setTextSize(12);
        sub.setTextColor(textSecondary());
        sub.setPadding(0, dp(2), 0, dp(10));
        box.addView(sub);

        ScrollView scroll = new ScrollView(this);
        LinearLayout notesBox = new LinearLayout(this);
        notesBox.setOrientation(LinearLayout.VERTICAL);
        addCategorizedNotes(notesBox, info.whatsNew, info.bugFixes);
        scroll.addView(notesBox);
        box.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(this)
                .setView(box)
                .setPositiveButton("הורד עדכון", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        openUrl(info.downloadUrl);
                    }
                })
                .setNeutralButton("כבה התראות עדכון", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        updateNotify = false;
                        prefs.edit().putBoolean("update_notify", false).apply();
                        Toast.makeText(MainActivity.this,
                                "התראות על גרסאות חדשות כובו (ניתן להפעיל מחדש בהגדרות)",
                                Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("מאוחר יותר", null)
                .show();
    }

    // ---------------------------------------------------------------- error logging & GitHub report

    private void installCrashHandler() {
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                recordErrorSync("CRASH[" + t.getName() + "]", e);
                if (prev != null) {
                    prev.uncaughtException(t, e);
                }
            }
        });
    }

    private void recordError(String tag, Throwable t) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        appendErrorLine(tag + ": " + sw.toString(), false);
    }

    private void recordErrorSync(String tag, Throwable t) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        appendErrorLine(tag + ": " + sw.toString(), true);
    }

    private void recordMessageError(String tag, String message) {
        appendErrorLine(tag + ": " + message, false);
    }

    private void appendErrorLine(String text, boolean commitSync) {
        String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
        String entry = "[" + time + "] v" + versionName() + " " + text;
        if (entry.length() > 600) {
            entry = entry.substring(0, 600) + "...";
        }
        try {
            String raw = prefs.getString("error_logs", "[]");
            JSONArray arr = new JSONArray(raw);
            arr.put(entry);
            while (arr.length() > MAX_ERROR_LOGS) {
                arr.remove(0);
            }
            SharedPreferences.Editor ed = prefs.edit().putString("error_logs", arr.toString());
            if (commitSync) {
                ed.commit();
            } else {
                ed.apply();
            }
        } catch (JSONException ignored) {
        }
    }

    private String readFormattedErrorLogs() {
        try {
            JSONArray arr = new JSONArray(prefs.getString("error_logs", "[]"));
            if (arr.length() == 0) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            for (int i = arr.length() - 1; i >= 0; i--) {
                sb.append(arr.getString(i)).append("\n\n");
            }
            return sb.toString().trim();
        } catch (JSONException e) {
            return "";
        }
    }

    private void refreshAboutLogView() {
        if (aboutLogText == null) {
            return;
        }
        String logs = readFormattedErrorLogs();
        aboutLogText.setText(logs.length() == 0 ? "אין שגיאות מתועדות ביומן." : logs);
    }

    private void clearErrorLogs() {
        prefs.edit().remove("error_logs").apply();
        refreshAboutLogView();
        Toast.makeText(this, "נתוני יומן השגיאות נמחקו", Toast.LENGTH_SHORT).show();
    }

    private void reportErrorsToGitHub() {
        String logs = readFormattedErrorLogs();
        if (logs.length() == 0) {
            logs = "(לא נרשמו שגיאות ביומן המקומי)";
        }
        if (logs.length() > 1500) {
            logs = logs.substring(0, 1500) + "\n...";
        }
        String body = "### פרטי מכשיר וגרסה\n"
                + "- גרסת אפליקציה: " + versionName() + " (רשמית)\n"
                + "- דגם: " + Build.MANUFACTURER + " " + Build.MODEL + "\n"
                + "- גרסת אנדרואיד: " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")\n\n"
                + "### תיאור התקלה\n(כתוב כאן מה קרה)\n\n"
                + "### יומן שגיאות\n```\n" + logs + "\n```";
        try {
            String url = GITHUB_NEW_ISSUE_URL
                    + "?title=" + URLEncoder.encode("דיווח שגיאה - גרסה " + versionName(), "UTF-8")
                    + "&body=" + URLEncoder.encode(body, "UTF-8");
            openUrl(url);
        } catch (Exception e) {
            openUrl(GITHUB_NEW_ISSUE_URL);
        }
    }

    // ---------------------------------------------------------------- manage sites

    private View createManageView() {
        manageList = new LinearLayout(this);
        FrameLayout wrapper = new FrameLayout(this);
        LinearLayout shell = createOverlayShell("ניהול אתרים", wrapper, manageList);
        wrapper.addView(shell, matchFrame());
        wrapper.setVisibility(View.GONE);
        return wrapper;
    }

    private void showManage() {
        settingsView.setVisibility(View.GONE);
        aboutView.setVisibility(View.GONE);
        manageSelectedIndex = -1;
        refreshManageView();
        manageView.setVisibility(View.VISIBLE);
        manageView.bringToFront();
    }

    private void refreshManageView() {
        manageList.removeAllViews();

        LinearLayout hintCard = createGlassCard(14);
        TextView hint = new TextView(this);
        hint.setText(manageSelectedIndex >= 0
                ? "נבחר: " + tabs.get(manageSelectedIndex).name + " — לחץ על המיקום החדש להעברה (או לחץ שוב לביטול)"
                : "לשינוי סדר הצ׳אטים: לחץ על שם הצ׳אט ואז לחץ על המיקום שאליו תרצה להעביר אותו.");
        hint.setTextSize(13);
        hint.setTextColor(manageSelectedIndex >= 0 ? accentColor() : textSecondary());
        if (manageSelectedIndex >= 0) {
            hint.setTypeface(null, Typeface.BOLD);
        }
        hintCard.addView(hint);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(12);
        manageList.addView(hintCard, hlp);

        for (int i = 0; i < tabs.size(); i++) {
            final int index = i;
            final Tab t = tabs.get(i);
            boolean isSelected = (manageSelectedIndex == i);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(glassCardDrawable(16, isSelected));
            row.setElevation(dp(isSelected ? 6 : 3));
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    handleManageRowTap(index);
                }
            });

            LinearLayout infoCol = new LinearLayout(this);
            infoCol.setOrientation(LinearLayout.VERTICAL);
            TextView name = new TextView(this);
            name.setText(t.name);
            name.setTextSize(16);
            name.setTypeface(null, Typeface.BOLD);
            name.setTextColor(isSelected ? accentColor() : textPrimary());
            infoCol.addView(name);

            TextView urlTv = new TextView(this);
            urlTv.setText(t.url);
            urlTv.setTextSize(12);
            urlTv.setSingleLine(true);
            urlTv.setEllipsize(TextUtils.TruncateAt.END);
            urlTv.setTextColor(textSecondary());
            infoCol.addView(urlTv);

            row.addView(infoCol, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            FrameLayout editBtn = newIconOnlyAction(VectorIcons.EDIT, accentColor(), "ערוך",
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            manageSelectedIndex = -1;
                            showSiteDialog(index);
                        }
                    });
            LinearLayout.LayoutParams ebp = new LinearLayout.LayoutParams(dp(36), dp(36));
            ebp.setMargins(dp(4), 0, dp(4), 0);
            row.addView(editBtn, ebp);

            FrameLayout delBtn = newIconOnlyAction(VectorIcons.DELETE, Color.parseColor("#EF4444"), "מחק",
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            manageSelectedIndex = -1;
                            confirmDeleteTab(index);
                        }
                    });
            row.addView(delBtn, ebp);

            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(10);
            manageList.addView(row, rlp);
        }

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setPadding(0, dp(6), 0, 0);

        Button add = newGlassButton("הוסף אתר", true);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                manageSelectedIndex = -1;
                showSiteDialog(-1);
            }
        });
        Button close = newGlassButton("סגור", false);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                manageSelectedIndex = -1;
                manageView.setVisibility(View.GONE);
            }
        });

        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        flp.setMargins(dp(4), 0, dp(4), 0);
        footer.addView(add, flp);
        footer.addView(close, flp);
        manageList.addView(footer);
    }

    private void handleManageRowTap(int index) {
        if (manageSelectedIndex == -1) {
            manageSelectedIndex = index;
            refreshManageView();
            return;
        }
        if (manageSelectedIndex == index) {
            manageSelectedIndex = -1;
            refreshManageView();
            return;
        }
        moveTabToPosition(manageSelectedIndex, index);
        manageSelectedIndex = -1;
        refreshManageView();
    }

    private void moveTabToPosition(int from, int to) {
        if (from < 0 || from >= tabs.size() || to < 0 || to >= tabs.size() || from == to) {
            return;
        }
        Tab currentRef = currentTab();
        Tab moved = tabs.remove(from);
        tabs.add(to, moved);
        if (currentRef != null) {
            current = tabs.indexOf(currentRef);
        }
        prefs.edit().putInt("last_tab", current).apply();
        saveSites();
        rebuildBar();
    }

    private void showSiteDialog(final int index) {
        final boolean edit = index >= 0;
        int pad = dp(20);

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(pad, pad, pad, dp(8));

        final EditText nameField = new EditText(this);
        nameField.setHint("שם הלשונית");
        nameField.setSingleLine(true);
        nameField.setTextColor(textPrimary());
        nameField.setHintTextColor(textSecondary());
        nameField.setBackground(glassInputDrawable());
        nameField.setPadding(dp(12), dp(10), dp(12), dp(10));

        final EditText urlField = new EditText(this);
        urlField.setHint("כתובת האתר, למשל example.com");
        urlField.setSingleLine(true);
        urlField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlField.setTextColor(textPrimary());
        urlField.setHintTextColor(textSecondary());
        urlField.setBackground(glassInputDrawable());
        urlField.setPadding(dp(12), dp(10), dp(12), dp(10));

        if (edit) {
            nameField.setText(tabs.get(index).name);
            urlField.setText(tabs.get(index).url);
        }

        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.bottomMargin = dp(10);
        form.addView(nameField, flp);
        form.addView(urlField, flp);

        new AlertDialog.Builder(this)
                .setTitle(edit ? "עריכת אתר" : "הוספת אתר")
                .setView(form)
                .setPositiveButton("שמור", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        saveSite(index, nameField.getText().toString(),
                                urlField.getText().toString());
                    }
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    private void saveSite(int index, String name, String rawUrl) {
        String url = normalizeUrl(rawUrl);
        if (url == null) {
            Toast.makeText(this, "כתובת האתר לא תקינה", Toast.LENGTH_LONG).show();
            return;
        }
        String n = (name == null) ? "" : name.trim();
        if (n.length() == 0) {
            n = Uri.parse(url).getHost();
        }
        int type = typeForUrl(url);

        if (index < 0) {
            if (tabs.size() >= MAX_TABS) {
                Toast.makeText(this, "אפשר להוסיף עד " + MAX_TABS + " לשוניות",
                        Toast.LENGTH_LONG).show();
                return;
            }
            tabs.add(new Tab(n, url, type));
            if (type == TYPE_EXTERNAL) {
                Toast.makeText(this, "אתרי Google נפתחים בדפדפן", Toast.LENGTH_LONG).show();
            }
            rebuildBar();
        } else {
            Tab old = tabs.get(index);
            if (old.url.equals(url) && old.type == type) {
                old.name = n;
                rebuildBar();
            } else {
                boolean wasCurrent = (current == index);
                destroyTab(old);
                tabs.set(index, new Tab(n, url, type));
                rebuildBar();
                if (wasCurrent) {
                    select(index);
                }
            }
        }
        saveSites();
        refreshManageView();
    }

    private void confirmDeleteTab(final int index) {
        new AlertDialog.Builder(this)
                .setTitle("מחיקת אתר")
                .setMessage("למחוק את " + tabs.get(index).name + "?")
                .setPositiveButton("מחק", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        deleteTab(index);
                    }
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    private void deleteTab(int index) {
        if (tabs.size() <= 1) {
            Toast.makeText(this, "חייבת להישאר לפחות לשונית אחת", Toast.LENGTH_SHORT).show();
            return;
        }
        Tab t = tabs.remove(index);
        destroyTab(t);
        int previous = current;
        if (previous == index) {
            current = -1;
        } else if (previous > index) {
            current = previous - 1;
        }
        saveSites();
        rebuildBar();
        if (previous == index) {
            select(Math.min(index, tabs.size() - 1));
        }
        refreshManageView();
    }

    // ---------------------------------------------------------------- actions & settings toggles

    private String currentUrl() {
        Tab t = currentTab();
        if (t == null) {
            return "";
        }
        if (t.web != null && t.web.getUrl() != null) {
            return t.web.getUrl();
        }
        return t.url;
    }

    private void refreshCurrent() {
        WebView w = currentWeb();
        if (w != null) {
            w.reload();
        } else {
            Toast.makeText(this, "אין מה לרענן בלשונית הזו", Toast.LENGTH_SHORT).show();
        }
    }

    private void shareCurrentUrl() {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, currentUrl());
        startActivity(Intent.createChooser(send, "שתף קישור"));
    }

    private void copyCurrentUrl() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("link", currentUrl()));
            Toast.makeText(this, "הקישור הועתק", Toast.LENGTH_SHORT).show();
        }
    }

    private String zoomKey(Tab t) {
        String host = Uri.parse(t.url).getHost();
        return "zoom_" + (host == null ? t.url : host);
    }

    private int currentZoom() {
        WebView w = currentWeb();
        return (w != null) ? w.getSettings().getTextZoom() : 100;
    }

    /** גודל הטקסט נשמר לכל אתר בנפרד ומשפיע רק על הלשונית הנוכחית. */
    private void setTextZoom(int value) {
        Tab t = currentTab();
        if (t == null || t.web == null) {
            return;
        }
        if (value < TEXT_ZOOM_MIN) {
            value = TEXT_ZOOM_MIN;
        }
        if (value > TEXT_ZOOM_MAX) {
            value = TEXT_ZOOM_MAX;
        }
        prefs.edit().putInt(zoomKey(t), value).apply();
        t.web.getSettings().setTextZoom(value);
        Toast.makeText(this, "גודל טקסט באתר הזה: " + value + "%", Toast.LENGTH_SHORT).show();
    }

    private void toggleWebDark() {
        webDark = !webDark;
        prefs.edit().putBoolean("web_dark", webDark).apply();
        for (Tab t : tabs) {
            if (t.web != null) {
                applyDark(t.web);
            }
        }
        WebView w = currentWeb();
        if (w != null) {
            w.reload();
        }
        Toast.makeText(this, webDark ? "הכהיית אתרים הופעלה" : "הכהיית אתרים כובתה",
                Toast.LENGTH_SHORT).show();
    }

    private void toggleUpdateNotify() {
        updateNotify = !updateNotify;
        prefs.edit().putBoolean("update_notify", updateNotify).apply();
        Toast.makeText(this,
                updateNotify ? "התראות על גרסה חדשה הופעלו" : "התראות על גרסה חדשה כובו",
                Toast.LENGTH_SHORT).show();
    }

    @SuppressWarnings("deprecation")
    private void applyDark(WebView wv) {
        WebSettings s = wv.getSettings();
        if (Build.VERSION.SDK_INT >= 33) {
            s.setAlgorithmicDarkeningAllowed(webDark);
        } else if (Build.VERSION.SDK_INT >= 29) {
            s.setForceDark(webDark ? WebSettings.FORCE_DARK_AUTO : WebSettings.FORCE_DARK_OFF);
        }
    }

    private void confirmClearData() {
        new AlertDialog.Builder(this)
                .setTitle("ניקוי נתונים")
                .setMessage("הפעולה תנתק אותך מכל האתרים ותמחק עוגיות ומטמון. להמשיך?")
                .setPositiveButton("נקה", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        clearAllData();
                    }
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    private void clearAllData() {
        CookieManager cm = CookieManager.getInstance();
        cm.removeAllCookies(null);
        cm.flush();
        WebStorage.getInstance().deleteAllData();
        for (Tab t : tabs) {
            if (t.web != null) {
                t.web.clearCache(true);
                t.web.clearHistory();
            }
        }
        Tab cur = currentTab();
        if (cur != null && cur.web != null) {
            cur.web.loadUrl(cur.url);
        }
        Toast.makeText(this, "הנתונים נמחקו", Toast.LENGTH_SHORT).show();
    }

    // ---------------------------------------------------------------- lock & privacy

    private void applySecure() {
        if (secure) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }

    private void toggleSecure() {
        secure = !secure;
        prefs.edit().putBoolean("secure", secure).apply();
        applySecure();
        Toast.makeText(this, secure ? "צילומי מסך נחסמו" : "צילומי מסך מותרים",
                Toast.LENGTH_SHORT).show();
    }

    private boolean deviceHasSecureLock() {
        KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        return km != null && km.isDeviceSecure();
    }

    private void toggleLock() {
        if (!lockEnabled) {
            if (!deviceHasSecureLock()) {
                Toast.makeText(this, "כדי להפעיל נעילה, צריך להגדיר נעילת מסך בטלפון",
                        Toast.LENGTH_LONG).show();
                return;
            }
            lockEnabled = true;
            prefs.edit().putBoolean("lock_enabled", true).apply();
            Toast.makeText(this, "הנעילה הופעלה", Toast.LENGTH_SHORT).show();
        } else {
            lockEnabled = false;
            prefs.edit().putBoolean("lock_enabled", false).apply();
            setLocked(false);
            Toast.makeText(this, "הנעילה כובתה", Toast.LENGTH_SHORT).show();
        }
    }

    private void setLocked(boolean value) {
        locked = value;
        if (lockView != null) {
            lockView.setVisibility(value ? View.VISIBLE : View.GONE);
        }
        if (value) {
            authDeclined = false;
            closeDrawer();
        }
    }

    private void disableLockUnavailable() {
        lockEnabled = false;
        prefs.edit().putBoolean("lock_enabled", false).apply();
        setLocked(false);
        Toast.makeText(this, "לא מוגדרת נעילת מסך בטלפון, ולכן הנעילה כובתה",
                Toast.LENGTH_LONG).show();
    }

    @SuppressWarnings("deprecation")
    private void startAuth() {
        if (authInProgress) {
            return;
        }
        KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        if (km == null || !km.isDeviceSecure()) {
            disableLockUnavailable();
            return;
        }
        Intent i = km.createConfirmDeviceCredentialIntent(
                "צ׳אטים", "אמת את זהותך כדי לפתוח את האפליקציה");
        if (i == null) {
            disableLockUnavailable();
            return;
        }
        try {
            authInProgress = true;
            startActivityForResult(i, AUTH_REQ);
        } catch (ActivityNotFoundException e) {
            authInProgress = false;
            disableLockUnavailable();
        }
    }

    // ---------------------------------------------------------------- web

    private WebView createWebView(final Tab t) {
        WebView wv = new WebView(this);
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setTextZoom(prefs.getInt(zoomKey(t), 100));
        applyDark(wv);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(wv, true);

        wv.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition,
                                        String mimetype, long contentLength) {
                startDownload(url, userAgent, contentDisposition, mimetype);
            }
        });

        wv.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();
                if ("http".equals(scheme) || "https".equals(scheme)) {
                    return false;
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(MainActivity.this, "אין אפליקציה שיכולה לפתוח את הקישור",
                            Toast.LENGTH_SHORT).show();
                }
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                t.hadError = false;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (!t.hadError && t.errorView != null) {
                    t.errorView.setVisibility(View.GONE);
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request,
                                        WebResourceError error) {
                if (request.isForMainFrame()) {
                    t.hadError = true;
                    CharSequence desc = error.getDescription();
                    recordMessageError("WebView[" + t.name + "]",
                            error.getErrorCode() + " " + (desc != null ? desc.toString() : ""));
                    if (t.errorView != null) {
                        t.errorView.setVisibility(View.VISIBLE);
                    }
                }
            }
        });

        wv.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (view == currentWeb()) {
                    progress.setProgress(newProgress);
                    progress.setVisibility(newProgress < 100 ? View.VISIBLE : View.INVISIBLE);
                }
            }

            @Override
            public void onPermissionRequest(PermissionRequest request) {
                handlePermissionRequest(request);
            }

            @Override
            public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                }
                filePathCallback = callback;
                try {
                    startActivityForResult(params.createIntent(), FILE_REQ);
                } catch (ActivityNotFoundException e) {
                    filePathCallback = null;
                    return false;
                }
                return true;
            }
        });
        return wv;
    }

    private String permissionFor(String resource) {
        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) {
            return Manifest.permission.CAMERA;
        }
        if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource)) {
            return Manifest.permission.RECORD_AUDIO;
        }
        return null;
    }

    private String[] grantableResources(String[] resources) {
        List<String> ok = new ArrayList<String>();
        for (String r : resources) {
            String perm = permissionFor(r);
            if (perm != null
                    && checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED) {
                ok.add(r);
            }
        }
        return ok.toArray(new String[0]);
    }

    private void handlePermissionRequest(PermissionRequest request) {
        String[] resources = request.getResources();
        List<String> missing = new ArrayList<String>();
        boolean supported = false;
        for (String r : resources) {
            String perm = permissionFor(r);
            if (perm == null) {
                continue;
            }
            supported = true;
            if (checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED
                    && !missing.contains(perm)) {
                missing.add(perm);
            }
        }
        if (!supported) {
            request.deny();
            return;
        }
        if (missing.isEmpty()) {
            request.grant(grantableResources(resources));
            return;
        }
        if (pendingPermission != null) {
            pendingPermission.deny();
        }
        pendingPermission = request;
        requestPermissions(missing.toArray(new String[0]), PERM_REQ);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERM_REQ && pendingPermission != null) {
            String[] ok = grantableResources(pendingPermission.getResources());
            if (ok.length > 0) {
                pendingPermission.grant(ok);
            } else {
                pendingPermission.deny();
            }
            pendingPermission = null;
        }
    }

    private void startDownload(String url, String userAgent, String contentDisposition,
                               String mimetype) {
        if (url.startsWith("blob:") || url.startsWith("data:")) {
            Toast.makeText(this, "סוג ההורדה הזה אינו נתמך", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            String name = URLUtil.guessFileName(url, contentDisposition, mimetype);
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            String cookies = CookieManager.getInstance().getCookie(url);
            if (cookies != null) {
                r.addRequestHeader("Cookie", cookies);
            }
            if (userAgent != null) {
                r.addRequestHeader("User-Agent", userAgent);
            }
            if (mimetype != null) {
                r.setMimeType(mimetype);
            }
            r.setTitle(name);
            r.setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            dm.enqueue(r);
            Toast.makeText(this, "מוריד: " + name, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            recordError("startDownload", e);
            openUrl(url);
        }
    }

    // ---------------------------------------------------------------- external

    private void openGoogleChatApp() {
        Intent launch = getPackageManager().getLaunchIntentForPackage(GOOGLE_CHAT_PACKAGE);
        if (launch != null) {
            startActivity(launch);
            return;
        }
        Toast.makeText(this, "Google Chat לא מותקנת. פותח את החנות", Toast.LENGTH_SHORT).show();
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=" + GOOGLE_CHAT_PACKAGE)));
        } catch (ActivityNotFoundException e) {
            openUrl("https://play.google.com/store/apps/details?id=" + GOOGLE_CHAT_PACKAGE);
        }
    }

    private void openUrl(String url) {
        Uri uri = Uri.parse(url);
        try {
            Intent browser = Intent.makeMainSelectorActivity(
                    Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER);
            browser.setData(uri);
            startActivity(browser);
            return;
        } catch (ActivityNotFoundException e) {
            // ממשיכים לפתיחה רגילה
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "לא נמצא דפדפן", Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------------------------------------------------------- lifecycle

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == FILE_REQ) {
            if (filePathCallback != null) {
                filePathCallback.onReceiveValue(
                        WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                filePathCallback = null;
            }
            return;
        }
        if (requestCode == AUTH_REQ) {
            authInProgress = false;
            if (resultCode == RESULT_OK) {
                setLocked(false);
            } else {
                authDeclined = true;
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (locked) {
            super.onBackPressed();
            return;
        }
        if (drawerOpen) {
            closeDrawer();
            return;
        }
        if (manageView.getVisibility() == View.VISIBLE) {
            manageSelectedIndex = -1;
            manageView.setVisibility(View.GONE);
            return;
        }
        if (settingsView.getVisibility() == View.VISIBLE) {
            settingsView.setVisibility(View.GONE);
            return;
        }
        if (aboutView.getVisibility() == View.VISIBLE) {
            aboutView.setVisibility(View.GONE);
            return;
        }
        WebView w = currentWeb();
        if (w != null && w.canGoBack()) {
            w.goBack();
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (now - lastBackTime < 2000) {
            super.onBackPressed();
        } else {
            lastBackTime = now;
            Toast.makeText(this, "לחץ שוב כדי לצאת", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (lockEnabled && !locked && !authInProgress && backgroundTime > 0
                && SystemClock.elapsedRealtime() - backgroundTime > LOCK_DELAY_MS) {
            setLocked(true);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (lockEnabled && locked && !authInProgress && !authDeclined) {
            startAuth();
        }
    }

    @Override
    protected void onPause() {
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override
    protected void onStop() {
        backgroundTime = SystemClock.elapsedRealtime();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        for (Tab t : tabs) {
            destroyTab(t);
        }
        super.onDestroy();
    }
}
