package com.sam.mukarrar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.ThumbnailUtils;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/* loaded from: classes.dex */
public final class Ui {
    public static final int BG = Color.rgb(14, 16, 19);
    public static final int CARD = Color.rgb(27, 31, 35);
    public static final int CARD2 = Color.rgb(38, 43, 48);
    public static final int HEADER = Color.rgb(20, 23, 26);
    public static final int TEXT = Color.rgb(233, 235, 238);
    public static final int SUB = Color.rgb(154, 160, 166);
    public static final int ACCENT = Color.rgb(79, 214, 200);
    public static final int TRACK = Color.rgb(46, 51, 57);
    public static final int DANGER = Color.rgb(229, 124, 124);
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(48) { // from class: com.sam.mukarrar.Ui.1
        /* JADX INFO: Access modifiers changed from: protected */
        @Override // android.util.LruCache
        public int sizeOf(String str, Bitmap bitmap) {
            return 1;
        }
    };
    private static final ExecutorService POOL = Executors.newFixedThreadPool(2);

    private Ui() {
    }

    public static int dp(Context context, float f) {
        return (int) ((f * context.getResources().getDisplayMetrics().density) + 0.5f);
    }

    public static GradientDrawable rounded(Context context, int i, float f) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(context, f));
        return gradientDrawable;
    }

    public static LinearLayout card(Context context) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(rounded(context, CARD, 14.0f));
        int dp = dp(context, 12.0f);
        linearLayout.setPadding(dp, dp(context, 10.0f), dp, dp(context, 10.0f));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(0, dp(context, 10.0f), 0, 0);
        linearLayout.setLayoutParams(layoutParams);
        return linearLayout;
    }

    public static LinearLayout cardTitle(Context context, String str, String str2) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextSize(16.0f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setTextColor(TEXT);
        linearLayout.addView(textView, new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (str2 != null && str2.length() > 0) {
            TextView textView2 = new TextView(context);
            textView2.setText(str2);
            textView2.setTextSize(14.0f);
            textView2.setTypeface(Typeface.DEFAULT_BOLD);
            textView2.setTextColor(ACCENT);
            linearLayout.addView(textView2);
        }
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(0, 0, 0, dp(context, 6.0f));
        linearLayout.setLayoutParams(layoutParams);
        return linearLayout;
    }

    public static TextView textLine(Context context, String str, float f, int i) {
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextSize(f);
        textView.setTextColor(i);
        textView.setPadding(0, dp(context, 2.0f), 0, dp(context, 2.0f));
        return textView;
    }

    public static LinearLayout metricRow(Context context, String str, String str2, int i) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(0, dp(context, 4.0f), 0, dp(context, 4.0f));
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextSize(13.0f);
        textView.setTextColor(TEXT);
        textView.setMaxLines(1);
        textView.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(textView, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView textView2 = new TextView(context);
        textView2.setText(str2);
        textView2.setTextSize(13.0f);
        textView2.setTextColor(i);
        linearLayout.addView(textView2);
        return linearLayout;
    }

    public static LinearLayout catRow(Context context, int i, String str, String str2) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(0, dp(context, 4.0f), 0, dp(context, 4.0f));
        View view = new View(context);
        view.setBackground(rounded(context, i, 4.0f));
        int dp = dp(context, 10.0f);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp, dp);
        layoutParams.setMarginEnd(dp(context, 8.0f));
        linearLayout.addView(view, layoutParams);
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextSize(13.0f);
        textView.setTextColor(TEXT);
        linearLayout.addView(textView, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView textView2 = new TextView(context);
        textView2.setText(str2);
        textView2.setTextSize(13.0f);
        textView2.setTextColor(ACCENT);
        linearLayout.addView(textView2);
        return linearLayout;
    }

    public static LinearLayout bar(Context context, int i, float f) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setBackground(rounded(context, TRACK, 4.0f));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(context, 6.0f));
        layoutParams.setMargins(0, dp(context, 2.0f), 0, dp(context, 6.0f));
        linearLayout.setLayoutParams(layoutParams);
        if (f < 0.004f) {
            f = 0.004f;
        }
        if (f > 1.0f) {
            f = 1.0f;
        }
        View view = new View(context);
        view.setBackground(rounded(context, i, 4.0f));
        linearLayout.addView(view, new LinearLayout.LayoutParams(0, -1, f));
        linearLayout.addView(new View(context), new LinearLayout.LayoutParams(0, -1, 1.0f - f));
        return linearLayout;
    }

    public static View divider(Context context) {
        View view = new View(context);
        view.setBackgroundColor(Color.rgb(42, 47, 53));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, Math.max(1, dp(context, 0.6f)));
        layoutParams.setMargins(0, dp(context, 2.0f), 0, dp(context, 2.0f));
        view.setLayoutParams(layoutParams);
        return view;
    }

    public static LinearLayout fileRow(Context context, String str, long j, View view) {
        return fileRow(context, str, Models.fmtSize(j), null, view);
    }

    public static LinearLayout fileRow(Context context, String str, String str2, String str3, View view) {
        String str4;
        File file = new File(str);
        String name = file.getName();
        String str5 = (name == null || name.length() == 0) ? str : name;
        String parent = file.getParent();
        if (parent == null) {
            parent = str;
        }
        if (str3 != null && str3.length() > 0) {
            str4 = parent + str3;
        } else {
            str4 = parent;
        }
        return row(context, str5, str4, str, str2, view);
    }

    public static LinearLayout row(Context context, String str, String str2, String str3, String str4, View view) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setLayoutDirection(0);
        linearLayout.setPadding(0, dp(context, 7.0f), 0, dp(context, 7.0f));
        FrameLayout frameLayout = new FrameLayout(context);
        frameLayout.setBackground(rounded(context, CARD2, 9.0f));
        ImageView imageView = new ImageView(context);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        TextView textView = new TextView(context);
        textView.setTextSize(10.5f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setGravity(17);
        int dp = dp(context, 40.0f);
        frameLayout.addView(imageView, new FrameLayout.LayoutParams(dp, dp));
        frameLayout.addView(textView, new FrameLayout.LayoutParams(dp, dp));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp, dp);
        layoutParams.setMarginEnd(dp(context, 10.0f));
        linearLayout.addView(frameLayout, layoutParams);
        LinearLayout linearLayout2 = new LinearLayout(context);
        linearLayout2.setOrientation(1);
        linearLayout2.setLayoutDirection(0);
        TextView textView2 = new TextView(context);
        textView2.setText(str);
        textView2.setTextSize(14.0f);
        textView2.setTextColor(TEXT);
        textView2.setMaxLines(1);
        textView2.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(textView2);
        TextView textView3 = new TextView(context);
        textView3.setText(str2);
        textView3.setTextSize(11.0f);
        textView3.setTextColor(SUB);
        textView3.setMaxLines(1);
        textView3.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        linearLayout2.addView(textView3);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (str4 != null && str4.length() > 0) {
            TextView textView4 = new TextView(context);
            textView4.setText(str4);
            textView4.setTextSize(12.0f);
            textView4.setTextColor(ACCENT);
            textView4.setPadding(dp(context, 8.0f), 0, 0, 0);
            linearLayout.addView(textView4);
        }
        if (view != null) {
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, -2);
            layoutParams2.setMarginStart(dp(context, 4.0f));
            linearLayout.addView(view, layoutParams2);
        }
        if (str3 != null) {
            loadThumb(imageView, textView, str3);
        }
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isType(String str, String[] strArr) {
        String lowerCase = str.toLowerCase(Locale.ROOT);
        for (String str2 : strArr) {
            if (lowerCase.endsWith("." + str2)) {
                return true;
            }
        }
        return false;
    }

    private static String glyphFor(String str) {
        File file = new File(str);
        if (file.isDirectory()) {
            return "📁";
        }
        String name = file.getName();
        int lastIndexOf = name.lastIndexOf(46);
        if (lastIndexOf > 0 && lastIndexOf < name.length() - 1) {
            String upperCase = name.substring(lastIndexOf + 1).toUpperCase(Locale.ROOT);
            return upperCase.length() > 4 ? upperCase.substring(0, 4) : upperCase;
        }
        return "؟";
    }

    private static void loadThumb(final ImageView imageView, final TextView textView, final String str) {
        Bitmap bitmap = CACHE.get(str);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
            textView.setVisibility(8);
            return;
        }
        imageView.setImageDrawable(null);
        textView.setText(glyphFor(str));
        textView.setTextColor(ACCENT);
        textView.setVisibility(0);
        if (!isType(str, ScanEngine.IMG) && !isType(str, ScanEngine.VID)) {
            return;
        }
        POOL.execute(new Runnable() { // from class: com.sam.mukarrar.Ui.2
            @Override // java.lang.Runnable
            public void run() {
                Bitmap bitmap2;
                try {
                    int i = 1;
                    if (Ui.isType(str, ScanEngine.IMG)) {
                        BitmapFactory.Options options = new BitmapFactory.Options();
                        options.inJustDecodeBounds = true;
                        BitmapFactory.decodeFile(str, options);
                        while (options.outWidth > 0) {
                            int i2 = i * 2;
                            if (options.outWidth / i2 < 160 || options.outHeight / i2 < 160) {
                                break;
                            } else {
                                i = i2;
                            }
                        }
                        BitmapFactory.Options options2 = new BitmapFactory.Options();
                        options2.inSampleSize = i;
                        bitmap2 = BitmapFactory.decodeFile(str, options2);
                    } else {
                        bitmap2 = ThumbnailUtils.createVideoThumbnail(str, 1);
                    }
                } catch (Throwable th) {
                    bitmap2 = null;
                }
                if (bitmap2 == null) {
                    return;
                }
                Ui.CACHE.put(str, bitmap2);
                final Bitmap ready = bitmap2;
                imageView.post(new Runnable() { // from class: com.sam.mukarrar.Ui.2.1
                    @Override // java.lang.Runnable
                    public void run() {
                        imageView.setImageBitmap(ready);
                        textView.setVisibility(8);
                    }
                });
            }
        });
    }
}
