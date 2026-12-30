package com.sam.mukarrar;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The in-app updater. It asks GitHub for the latest release of مكرّر, shows a card on
 * the main screen, downloads the APK, checks it against the SHA-256 printed in the
 * release notes and only then hands it to the installer.
 *
 * Nothing is installed unless the release notes carry a fingerprint and the file
 * matches it. A release without a SHA-256 line is refused, and so is a file whose
 * hash does not match: the download is deleted and the card says why.
 *
 * The card is built in code, like the rest of the app: no layout XML. It is added to
 * the activity's content view and removed when it is dismissed; the dismissed
 * version code is remembered so the same release does not come back.
 *
 * Everything here runs off the UI thread except the card itself, which is posted to
 * it. A failure to reach GitHub is silent: the app just carries on without a card.
 */
public final class Updater {

    private static final String API = "https://api.github.com/repos/SAMEHGOBA/mukarrar/releases/latest";
    private static final String APK_NAME = "update.apk";
    private static final String PREF = "updater";
    private static final String KEY_DISMISSED = "dismissed_vc";

    private static final int C_CARD = 0xff1b1f23;
    private static final int C_STROKE = 0xff2e3339;
    private static final int C_TITLE = 0xff4fd6c8;
    private static final int C_BODY = 0xffe9ebee;
    private static final int C_DIM = 0xff9aa0a6;
    private static final int C_BTN = 0xff4fd6c8;
    private static final int C_BTN2 = 0xff2e3339;
    private static final int C_BTN_TEXT = 0xff0e1013;

    private static boolean started;

    private Updater() {
    }

    public static void check(final Activity a) {
        if (a == null || started) return;
        started = true;
        final View root = a.findViewById(android.R.id.content);
        if (root == null) return;
        root.post(new Runnable() {
            @Override public void run() {
                Thread t = new Thread(new Runnable() {
                    @Override public void run() {
                        try {
                            fetch(a, (ViewGroup) root);
                        } catch (Throwable e) {
                        }
                    }
                }, PREF);
                t.setPriority(1);
                t.start();
            }
        });
    }

    private static void fetch(final Activity a, final ViewGroup root) {
        String empty = "";
        try {
            String body = text(API);
            JSONObject json = new JSONObject(body);
            final String tag = json.optString("tag_name", empty);
            String notes = json.optString("body", empty);
            JSONArray assets = json.optJSONArray("assets");
            String found = null;
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.getJSONObject(i);
                    if (asset.optString("name", empty).endsWith(".apk")) {
                        found = asset.optString("browser_download_url", empty);
                        break;
                    }
                }
            }
            final String url = found;
            final int remoteVc = versionCodeOf(notes);
            int localVc = versionCode(a);
            if (remoteVc <= 0 || remoteVc <= localVc) return;
            if (url == null || url.length() == 0) return;
            if (prefs(a).getInt(KEY_DISMISSED, 0) >= remoteVc) return;
            final String sha = shaOf(notes);
            a.runOnUiThread(new Runnable() {
                @Override public void run() {
                    try {
                        showCard(a, root, tag, remoteVc, sha, url);
                    } catch (Throwable e) {
                    }
                }
            });
        } catch (Throwable e) {
        }
    }

    private static void showCard(final Activity a, final ViewGroup root, String tag, final int remoteVc, String sha, String url) {
        int pad = dp(a, 14f);

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(C_CARD);
        bg.setCornerRadius(dp(a, 16f));
        bg.setStroke(dp(a, 1f), C_STROKE);
        card.setBackground(bg);
        card.setElevation(dp(a, 6f));

        TextView title = new TextView(a);
        title.setText("فيه تحديث جديد — " + (tag.length() > 0 ? tag : String.valueOf(remoteVc)));
        title.setTextSize(16f);
        title.setTextColor(C_TITLE);
        card.addView(title);

        TextView body = new TextView(a);
        body.setText("نسخة أحدث من مكرّر نزلت على جيت هاب. ننزّلها ونتأكد من بصمتها قبل التثبيت.");
        body.setTextSize(13f);
        body.setTextColor(C_BODY);
        body.setPadding(0, dp(a, 6f), 0, 0);
        card.addView(body);

        final TextView status = new TextView(a);
        status.setTextSize(12f);
        status.setTextColor(C_DIM);
        status.setPadding(0, dp(a, 6f), 0, 0);
        status.setVisibility(View.GONE);
        card.addView(status);

        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setPadding(0, dp(a, 10f), 0, 0);

        final TextView go = new TextView(a);
        go.setText("تحديث");
        go.setTextSize(13f);
        go.setTextColor(C_BTN_TEXT);
        go.setGravity(17);
        GradientDrawable goBg = new GradientDrawable();
        goBg.setColor(C_BTN);
        goBg.setCornerRadius(dp(a, 20f));
        go.setBackground(goBg);
        go.setPadding(dp(a, 20f), dp(a, 8f), dp(a, 20f), dp(a, 8f));
        row.addView(go);

        TextView later = new TextView(a);
        later.setText("لاحقًا");
        later.setTextSize(13f);
        later.setTextColor(C_BODY);
        later.setGravity(17);
        GradientDrawable laterBg = new GradientDrawable();
        laterBg.setColor(C_BTN2);
        laterBg.setCornerRadius(dp(a, 20f));
        later.setBackground(laterBg);
        later.setPadding(dp(a, 20f), dp(a, 8f), dp(a, 20f), dp(a, 8f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(dp(a, 10f), 0, 0, 0);
        row.addView(later, lp);
        card.addView(row);

        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(-1, -2);
        flp.gravity = 48;
        flp.setMargins(dp(a, 12f), dp(a, 12f), dp(a, 12f), 0);
        root.addView(card, flp);

        final Runnable dismiss = new Runnable() {
            @Override public void run() {
                prefs(a).edit().putInt(KEY_DISMISSED, remoteVc).apply();
                try {
                    root.removeView(card);
                } catch (Throwable e) {
                }
            }
        };
        later.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                dismiss.run();
            }
        });
        go.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                go.setEnabled(false);
                go.setAlpha(0.6f);
                status.setVisibility(View.VISIBLE);
                status.setText("بننزّل التحديث…");
                new Thread(new Runnable() {
                    @Override public void run() {
                        download(a, url, sha, status, go);
                    }
                }, "updater-dl").start();
            }
        });
    }

    private static void download(Activity a, String url, String sha, TextView status, TextView go) {
        final File file = new File(a.getCacheDir(), APK_NAME);
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "goba-updater");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) throw new IOException("HTTP " + code);
            long total = conn.getContentLength();
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            InputStream in = conn.getInputStream();
            FileOutputStream out = new FileOutputStream(file);
            byte[] buf = new byte[16384];
            int lastPct = -1;
            long done = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                md.update(buf, 0, n);
                done += n;
                if (total > 0) {
                    int pct = (int) (100 * done / total);
                    if (pct / 5 != lastPct / 5) {
                        setStatus(status, "بننزّل التحديث… " + pct + "٪");
                        lastPct = pct;
                    }
                }
            }
            out.close();
            in.close();
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b));
            String hash = sb.toString();
            if (sha == null || sha.length() == 0) {
                file.delete();
                setStatus(status, "الإصدار مش مكتوب فيه بصمة SHA-256، فمش هثبّت أي حاجة.");
                reset(go);
                return;
            }
            if (!hash.equalsIgnoreCase(sha)) {
                file.delete();
                setStatus(status, "الملف اللي نزل مش مطابق للبصمة. اترفض ومش هيتثبّت.");
                reset(go);
                return;
            }
            setStatus(status, "البصمة مطابقة. بنفتح التثبيت…");
            install(a, status, go);
        } catch (Throwable t) {
            try {
                file.delete();
            } catch (Throwable ignored) {
            }
            setStatus(status, "معرفتش أنزّل التحديث. جرّب تاني بعد شوية.");
            reset(go);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static void install(Activity a, TextView status, TextView go) {
        try {
            if (!a.getPackageManager().canRequestPackageInstalls()) {
                setStatus(status, "لازم تسمح لـمكرّر إنه يثبّت تطبيقات، وبعدها دوس تحديث تاني.");
                Intent i = new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES", Uri.parse("package:" + a.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                reset(go);
                return;
            }
            Uri apk = Uri.parse("content://com.sam.mukarrar.apk/update.apk");
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(apk, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(i);
            setStatus(status, "افتح التثبيت من الشاشة اللي ظهرت.");
        } catch (Throwable t) {
            setStatus(status, "معرفتش أفتح المثبّت. نزّل النسخة من صفحة الإصدارات على جيت هاب.");
        }
        reset(go);
    }

    private static void reset(final TextView go) {
        go.post(new Runnable() {
            @Override public void run() {
                go.setEnabled(true);
                go.setAlpha(1f);
            }
        });
    }

    private static void setStatus(final TextView status, final String text) {
        status.post(new Runnable() {
            @Override public void run() {
                status.setVisibility(View.VISIBLE);
                status.setText(text);
            }
        });
    }

    static int versionCodeOf(String body) {
        if (body == null) return -1;
        Matcher m = Pattern.compile("(?im)^\\s*versionCode\\s*:\\s*(\\d+)\\s*$").matcher(body);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (Throwable t) {
                return -1;
            }
        }
        return -1;
    }

    static String shaOf(String body) {
        if (body == null) return null;
        Matcher m = Pattern.compile("(?i)SHA-256\\s*:\\s*([0-9a-f]{64})").matcher(body);
        return m.find() ? m.group(1).toLowerCase() : null;
    }

    private static int versionCode(Activity a) {
        try {
            return a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionCode;
        } catch (Throwable t) {
            return -1;
        }
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREF, 0);
    }

    private static int dp(Context c, float value) {
        return Math.round(value * c.getResources().getDisplayMetrics().density);
    }

    private static String text(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        try {
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(20000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "goba-updater");
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) throw new IOException("HTTP " + code);
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int total = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > 2000000) break;
                out.write(buf, 0, n);
            }
            in.close();
            return new String(out.toByteArray(), "UTF-8");
        } finally {
            conn.disconnect();
        }
    }
}
