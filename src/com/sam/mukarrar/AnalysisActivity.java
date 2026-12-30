package com.sam.mukarrar;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.media.MediaScannerConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.sam.mukarrar.AnalysisEngine;
import com.sam.mukarrar.Models;
import java.io.File;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.function.Predicate;

/* loaded from: classes.dex */
public class AnalysisActivity extends Activity {
    private static AnalysisEngine engine;
    private Button cancelBtn;
    private LinearLayout content;
    private Button scanBtn;
    private ProgressBar spinner;
    private TextView status;
    private Handler ui;
    private static volatile boolean running = false;
    private static String liveDetail = "";
    private static long liveFiles = 0;
    private static long liveBytes = 0;

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().setStatusBarColor(Ui.HEADER);
        this.ui = new Handler(Looper.getMainLooper());
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(Ui.BG);
        TextView textView = new TextView(this);
        textView.setText("تحليل الجهاز");
        textView.setTextSize(22.0f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setTextColor(Ui.ACCENT);
        textView.setBackgroundColor(Ui.HEADER);
        textView.setGravity(17);
        textView.setPadding(0, dp(12), 0, dp(12));
        linearLayout.addView(textView);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(dp(10), dp(8), dp(10), 0);
        Button button = new Button(this);
        this.scanBtn = button;
        button.setText("ابدأ التحليل");
        this.scanBtn.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.AnalysisActivity.1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AnalysisActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayout2.addView(this.scanBtn, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button2 = new Button(this);
        this.cancelBtn = button2;
        button2.setText("إلغاء");
        this.cancelBtn.setVisibility(8);
        this.cancelBtn.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.AnalysisActivity.2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AnalysisActivity.lambda$onCreate$1(view);
            }
        });
        linearLayout2.addView(this.cancelBtn, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2);
        TextView textView2 = new TextView(this);
        this.status = textView2;
        textView2.setTextSize(13.0f);
        this.status.setTextColor(Ui.TEXT);
        this.status.setPadding(dp(14), dp(6), dp(14), 0);
        linearLayout.addView(this.status);
        ProgressBar progressBar = new ProgressBar(this);
        this.spinner = progressBar;
        progressBar.setIndeterminate(true);
        this.spinner.setVisibility(8);
        linearLayout.addView(this.spinner);
        ScrollView scrollView = new ScrollView(this);
        LinearLayout linearLayout3 = new LinearLayout(this);
        this.content = linearLayout3;
        linearLayout3.setOrientation(1);
        this.content.setPadding(dp(12), dp(6), dp(12), dp(16));
        scrollView.addView(this.content);
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        setContentView(linearLayout);
    }

    public void lambda$onCreate$0(View view) {
        startScan();
    }

    public static void lambda$onCreate$1(View view) {
        AnalysisEngine analysisEngine = engine;
        if (analysisEngine != null) {
            analysisEngine.cancelled = true;
        }
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        if (running) {
            showRunning();
            return;
        }
        showIdle();
        File file = new File(getFilesDir(), "analysis.json");
        if (file.exists()) {
            try {
                render(AnalysisEngine.load(file));
                return;
            } catch (Exception e) {
                this.status.setText("آخر تحليل محفوظ مش قابل للقراءة، اعمل تحليل جديد.");
                return;
            }
        }
        this.status.setText("لسه مفيش تحليل. دوس \"ابدأ التحليل\" (ممكن ياخد دقايق حسب عدد الملفات).");
    }

    public void showRunning() {
        this.spinner.setVisibility(0);
        this.scanBtn.setEnabled(false);
        this.cancelBtn.setVisibility(0);
        this.status.setText("بيحلل… " + liveFiles + " ملف — " + Models.fmtSize(liveBytes) + "\n" + liveDetail);
    }

    public void showIdle() {
        this.spinner.setVisibility(8);
        this.scanBtn.setEnabled(true);
        this.cancelBtn.setVisibility(8);
    }

    private void startScan() {
        running = true;
        liveDetail = "";
        liveFiles = 0L;
        liveBytes = 0L;
        showRunning();
        new Thread(new Runnable() { // from class: com.sam.mukarrar.AnalysisActivity.3
            @Override // java.lang.Runnable
            public final void run() {
                AnalysisActivity.this.lambda$startScan$2();
            }
        }, "analysis").start();
    }

    /* renamed from: com.sam.mukarrar.AnalysisActivity$AnonymousClass1, reason: case insensitive filesystem */
    /* loaded from: classes.dex */
    public class C0001AnonymousClass1 implements AnalysisEngine.Listener {
        C0001AnonymousClass1() {
        }

        @Override // com.sam.mukarrar.AnalysisEngine.Listener
        public void onProgress(String str, long j, long j2) {
            AnalysisActivity.liveDetail = str;
            AnalysisActivity.liveFiles = j;
            AnalysisActivity.liveBytes = j2;
            AnalysisActivity.this.ui.post(new Runnable() { // from class: com.sam.mukarrar.AnalysisActivity.AnonymousClass1.1
                @Override // java.lang.Runnable
                public final void run() {
                    C0001AnonymousClass1.this.lambda$onProgress$0();
                }
            });
        }

        public void lambda$onProgress$0() {
            if (AnalysisActivity.running) {
                AnalysisActivity.this.showRunning();
            }
        }

        @Override // com.sam.mukarrar.AnalysisEngine.Listener
        public void onDone(final AnalysisEngine.Result result) {
            AnalysisActivity.running = false;
            try {
                AnalysisEngine.save(new File(AnalysisActivity.this.getFilesDir(), "analysis.json"), result);
            } catch (Exception e) {
            }
            AnalysisActivity.this.ui.post(new Runnable() { // from class: com.sam.mukarrar.AnalysisActivity.AnonymousClass1.2
                @Override // java.lang.Runnable
                public final void run() {
                    C0001AnonymousClass1.this.lambda$onDone$1(result);
                }
            });
        }

        public void lambda$onDone$1(AnalysisEngine.Result result) {
            AnalysisActivity.this.showIdle();
            AnalysisActivity.this.status.setText("خلص التحليل: " + result.totalFiles + " ملف — " + Models.fmtSize(result.totalSize));
            AnalysisActivity.this.render(result);
        }

        @Override // com.sam.mukarrar.AnalysisEngine.Listener
        public void onError(final String str) {
            AnalysisActivity.running = false;
            AnalysisActivity.this.ui.post(new Runnable() { // from class: com.sam.mukarrar.AnalysisActivity.AnonymousClass1.3
                @Override // java.lang.Runnable
                public final void run() {
                    C0001AnonymousClass1.this.lambda$onError$2(str);
                }
            });
        }

        public void lambda$onError$2(String str) {
            AnalysisActivity.this.showIdle();
            AnalysisActivity.this.status.setText("اتلغى".equals(str) ? "التحليل اتلغى" : "حصل خطأ: " + str);
        }
    }

    public void lambda$startScan$2() {
        AnalysisEngine analysisEngine = new AnalysisEngine();
        engine = analysisEngine;
        analysisEngine.scan(new C0001AnonymousClass1());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void render(AnalysisEngine.Result result) {
        List<Models.DupGroup> list;
        this.content.removeAllViews();
        LinearLayout card = Ui.card(this);
        card.addView(Ui.cardTitle(this, "مساحة التخزين", null));
        for (AnalysisEngine.RootInfo rootInfo : result.roots) {
            long max = Math.max(0L, rootInfo.total - rootInfo.free);
            card.addView(Ui.metricRow(this, rootInfo.label, Models.fmtSize(max) + " / " + Models.fmtSize(rootInfo.total), Ui.TEXT));
            if (rootInfo.total > 0) {
                card.addView(Ui.bar(this, Ui.ACCENT, ((float) max) / ((float) rootInfo.total)));
            }
            card.addView(Ui.textLine(this, "فاضل " + Models.fmtSize(rootInfo.free), 11.0f, Ui.SUB));
        }
        this.content.addView(card);
        LinearLayout card2 = Ui.card(this);
        card2.addView(Ui.cardTitle(this, "المساحة حسب نوع الملف", Models.fmtSize(result.totalSize)));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        for (int i = 0; i < AnalysisEngine.CATS.length; i++) {
            if (result.catSize[i] > 0 && result.totalSize > 0) {
                View view = new View(this);
                view.setBackgroundColor(AnalysisEngine.CAT_COLORS[i]);
                linearLayout.addView(view, new LinearLayout.LayoutParams(0, -1, ((float) result.catSize[i]) / ((float) result.totalSize)));
            }
        }
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(12));
        layoutParams.setMargins(0, dp(4), 0, dp(8));
        card2.addView(linearLayout, layoutParams);
        for (int i2 = 0; i2 < AnalysisEngine.CATS.length; i2++) {
            if (result.catSize[i2] > 0) {
                card2.addView(Ui.catRow(this, AnalysisEngine.CAT_COLORS[i2], AnalysisEngine.CATS[i2] + " (" + result.catCount[i2] + " ملف)", Models.fmtSize(result.catSize[i2])));
                card2.addView(Ui.bar(this, AnalysisEngine.CAT_COLORS[i2], result.totalSize > 0 ? ((float) result.catSize[i2]) / ((float) result.totalSize) : 0.0f));
            }
        }
        this.content.addView(card2);
        LinearLayout card3 = Ui.card(this);
        try {
            list = Models.load(new File(getFilesDir(), "last_scan.json"));
        } catch (Exception e) {
            list = null;
        }
        if (list == null) {
            list = new ArrayList<>();
        }
        final List<Models.DupGroup> list2 = list;
        long j = 0;
        int i3 = 0;
        int i4 = 0;
        for (Models.DupGroup dupGroup : list2) {
            dupGroup.files.removeIf(new Predicate() { // from class: com.sam.mukarrar.AnalysisActivity.4
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return AnalysisActivity.lambda$render$3((Models.FileItem) obj);
                }
            });
            if (dupGroup.files.size() > 1) {
                i3++;
                i4 += dupGroup.files.size();
                j += dupGroup.wasted();
            }
        }
        card3.addView(Ui.cardTitle(this, "الملفات المكررة", i3 > 0 ? Models.fmtSize(j) : null));
        if (i3 == 0) {
            card3.addView(Ui.textLine(this, "مفيش نتيجة فحص مكررات حالية. اعمل فحص من الشاشة الرئيسية الأول.", 13.0f, Ui.SUB));
        } else {
            card3.addView(Ui.textLine(this, i3 + " مجموعة مكررة (" + i4 + " ملف) بتضيّع " + Models.fmtSize(j), 13.0f, Ui.SUB));
            Button button = new Button(this);
            button.setText("احذف المكرر (سيب نسخة من كل ملف)");
            button.setTextSize(13.0f);
            final int i5 = i4 - i3;
            final long wasted = j;
            button.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.AnalysisActivity.5
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    AnalysisActivity.this.lambda$render$5(i5, wasted, list2, view2);
                }
            });
            card3.addView(button);
        }
        this.content.addView(card3);
        LinearLayout card4 = Ui.card(this);
        card4.addView(Ui.cardTitle(this, "أكبر الملفات", null));
        addFileRows(card4, result.topFiles, false);
        this.content.addView(card4);
        LinearLayout card5 = Ui.card(this);
        card5.addView(Ui.cardTitle(this, "المجلدات الأكبر مساحة", null));
        long j2 = result.topFolders.isEmpty() ? 1L : result.topFolders.get(0).size;
        for (AnalysisEngine.FolderInfo folderInfo : result.topFolders) {
            card5.addView(Ui.fileRow(this, folderInfo.path, Models.fmtSize(folderInfo.size), " — " + folderInfo.count + " ملف", null));
            card5.addView(Ui.bar(this, Ui.ACCENT, ((float) folderInfo.size) / ((float) j2)));
        }
        this.content.addView(card5);
        LinearLayout card6 = Ui.card(this);
        card6.addView(Ui.cardTitle(this, "ملفات قديمة (ماتلمستش من ٦ شهور+)", result.oldCount > 0 ? Models.fmtSize(result.oldTotal) : null));
        card6.addView(Ui.textLine(this, result.oldCount + " ملف قديم — " + Models.fmtSize(result.oldTotal) + " إجمالي. أكبرهم:", 13.0f, Ui.SUB));
        addFileRows(card6, result.oldFiles, true);
        this.content.addView(card6);
    }

    public static boolean lambda$render$3(Models.FileItem fileItem) {
        return !new File(fileItem.path).exists();
    }

    public void lambda$render$5(int i, long j, final List list, View view) {
        new AlertDialog.Builder(this).setTitle("تنظيف المكررات").setMessage("هيتنقل " + i + " ملف مكرر لسلة المهملات وتوفر " + Models.fmtSize(j) + ". هتفضل نسخة واحدة من كل ملف. متأكد؟").setPositiveButton("نضّف", new DialogInterface.OnClickListener() { // from class: com.sam.mukarrar.AnalysisActivity.6
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                AnalysisActivity.this.lambda$render$4(list, dialogInterface, i2);
            }
        }).setNegativeButton("لغي", (DialogInterface.OnClickListener) null).show();
    }

    public void lambda$render$4(List list, DialogInterface dialogInterface, int i) {
        cleanDuplicates(list);
    }

    private void addFileRows(LinearLayout linearLayout, List<AnalysisEngine.FileInfo> list, boolean z) {
        for (final AnalysisEngine.FileInfo fileInfo : list) {
            Button button = new Button(this);
            button.setText("للسلة");
            button.setTextSize(11.0f);
            final LinearLayout fileRow = Ui.fileRow(this, fileInfo.path, Models.fmtSize(fileInfo.size), (!z || fileInfo.mtime <= 0) ? null : " — آخر تعديل " + DateFormat.getDateInstance(3).format(new Date(fileInfo.mtime)), button);
            button.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.AnalysisActivity.7
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    AnalysisActivity.this.lambda$addFileRows$7(fileInfo, fileRow, view);
                }
            });
            linearLayout.addView(fileRow);
            linearLayout.addView(Ui.divider(this));
        }
    }

    public void lambda$addFileRows$7(final AnalysisEngine.FileInfo fileInfo, final LinearLayout linearLayout, View view) {
        AlertDialog.Builder positiveButton = new AlertDialog.Builder(this).setTitle("نقل للسلة").setMessage("ينتقل \"" + new File(fileInfo.path).getName() + "\" (" + Models.fmtSize(fileInfo.size) + ") لسلة المهملات؟ تقدر ترجعه منها.").setPositiveButton("انقل", new DialogInterface.OnClickListener() { // from class: com.sam.mukarrar.AnalysisActivity.8
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                AnalysisActivity.this.lambda$addFileRows$6(fileInfo, linearLayout, dialogInterface, i);
            }
        });
        positiveButton.setNegativeButton("لغي", (DialogInterface.OnClickListener) null).show();
    }

    public void lambda$addFileRows$6(AnalysisEngine.FileInfo fileInfo, LinearLayout linearLayout, DialogInterface dialogInterface, int i) {
        if (BinStore.moveToBin(fileInfo.path) != null) {
            MediaScannerConnection.scanFile(this, new String[]{fileInfo.path}, null, null);
            linearLayout.setVisibility(8);
            Toast.makeText(this, "اتنقل للسلة", 0).show();
            return;
        }
        Toast.makeText(this, "ما اتنقلش (غالبًا محمي أو على ذاكرة خارجية)", 1).show();
    }

    private void cleanDuplicates(List<Models.DupGroup> list) {
        ArrayList arrayList = new ArrayList();
        ArrayList arrayList2 = new ArrayList();
        int i = 0;
        int i2 = 0;
        for (Models.DupGroup dupGroup : list) {
            if (dupGroup.files.size() >= 2) {
                ArrayList arrayList3 = new ArrayList();
                arrayList3.add(dupGroup.files.get(0));
                for (int i3 = 1; i3 < dupGroup.files.size(); i3++) {
                    if (BinStore.moveToBin(dupGroup.files.get(i3).path) != null) {
                        i++;
                        arrayList.add(dupGroup.files.get(i3).path);
                    } else {
                        i2++;
                        arrayList3.add(dupGroup.files.get(i3));
                    }
                }
                if (arrayList3.size() > 1) {
                    dupGroup.files = arrayList3;
                    arrayList2.add(dupGroup);
                }
            }
        }
        if (!arrayList.isEmpty()) {
            MediaScannerConnection.scanFile(this, (String[]) arrayList.toArray(new String[0]), null, null);
        }
        try {
            Models.save(new File(getFilesDir(), "last_scan.json"), arrayList2);
        } catch (Exception e) {
        }
        String str = "اتنقل للسلة " + i + " ملف مكرر";
        if (i2 > 0) {
            str = str + " — " + i2 + " ما اتنقلش";
        }
        Toast.makeText(this, str, 1).show();
        File file = new File(getFilesDir(), "analysis.json");
        if (file.exists()) {
            try {
                render(AnalysisEngine.load(file));
            } catch (Exception e2) {
            }
        }
    }

    private int dp(int i) {
        return (int) ((i * getResources().getDisplayMetrics().density) + 0.5f);
    }
}
