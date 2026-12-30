package com.sam.mukarrar;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.sam.mukarrar.BinStore;
import java.io.File;
import java.util.Iterator;
import java.util.List;

/* loaded from: classes.dex */
public class MainActivity extends Activity {
    private Button analysisBtn;
    private Button binBtn;
    private Button cancelBtn;
    private TextView detail;
    private Button resultsBtn;
    private LinearLayout root;
    private Button scanBtn;
    private Button locationBtn;
    private TextView locStatus;
    private RadioGroup sizeGroup;
    private ProgressBar spinner;
    private TextView status;
    private RadioGroup typeGroup;
    private boolean receiverRegistered = false;
    private final BroadcastReceiver receiver = new BroadcastReceiver() { // from class: com.sam.mukarrar.MainActivity.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (ScanService.ACTION_PROGRESS.equals(action)) {
                MainActivity.this.showScanning(intent.getStringExtra("phase"), intent.getStringExtra("detail"), intent.getLongExtra("filesScanned", 0L), intent.getLongExtra("bytesScanned", 0L));
                return;
            }
            if (ScanService.ACTION_DONE.equals(action)) {
                int intExtra = intent.getIntExtra("groups", 0);
                long longExtra = intent.getLongExtra("filesScanned", 0L);
                MainActivity.this.showIdle();
                if (intExtra == 0) {
                    MainActivity.this.status.setText("خلص الفحص: " + longExtra + " ملف اتفحص، ومفيش نسخ مكررة 🎉");
                    return;
                } else {
                    MainActivity.this.status.setText("خلص الفحص: " + intExtra + " مجموعة مكررة");
                    MainActivity.this.openResults();
                    return;
                }
            }
            if (ScanService.ACTION_ERROR.equals(action)) {
                MainActivity.this.showIdle();
                String stringExtra = intent.getStringExtra("msg");
                if (!"اتلغى".equals(stringExtra)) {
                    MainActivity.this.status.setText("حصل خطأ: " + stringExtra);
                } else {
                    MainActivity.this.status.setText("الفحص اتلغى");
                }
            }
        }
    };

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().setStatusBarColor(Ui.HEADER);
        buildUi();
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 9);
        }
        if (Build.VERSION.SDK_INT < 30 && checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") != 0) {
            requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE"}, 8);
        }
        Updater.check(this);
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(ScanService.ACTION_PROGRESS);
        intentFilter.addAction(ScanService.ACTION_DONE);
        intentFilter.addAction(ScanService.ACTION_ERROR);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(this.receiver, intentFilter, 4);
        } else {
            registerReceiver(this.receiver, intentFilter);
        }
        this.receiverRegistered = true;
        if (ScanService.running) {
            this.status.setText("الفحص شغال…");
            this.spinner.setVisibility(0);
            this.scanBtn.setEnabled(false);
            this.cancelBtn.setVisibility(0);
        } else if (hasAccess()) {
            showIdle();
            this.status.setText("جاهز. اختار الفلتر ودوس ابدأ.");
        }
        refreshGate();
        refreshResultsButton();
        refreshLocationCard();
    }

    @Override // android.app.Activity
    protected void onPause() {
        super.onPause();
        if (this.receiverRegistered) {
            unregisterReceiver(this.receiver);
            this.receiverRegistered = false;
        }
    }

    private boolean hasAccess() {
        return Build.VERSION.SDK_INT >= 30 ? Environment.isExternalStorageManager() : checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") == 0;
    }

    private void buildUi() {
        ScrollView scrollView = new ScrollView(this);
        LinearLayout linearLayout = new LinearLayout(this);
        this.root = linearLayout;
        linearLayout.setOrientation(1);
        int dp = dp(18);
        this.root.setPadding(dp, dp, dp, dp);
        scrollView.setBackgroundColor(Ui.BG);
        this.root.setBackgroundColor(Ui.BG);
        scrollView.addView(this.root);
        setContentView(scrollView);
        TextView textView = new TextView(this);
        textView.setText("مكرّر");
        textView.setTextSize(30.0f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setTextColor(Ui.ACCENT);
        textView.setGravity(17);
        this.root.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("بيلاقي النسخ المكررة من أي ملف في الجهاز كله، المجلدات المخفية كمان");
        textView2.setTextSize(14.0f);
        textView2.setTextColor(Ui.SUB);
        textView2.setGravity(17);
        textView2.setPadding(0, dp(4), 0, dp(14));
        this.root.addView(textView2);
        TextView textView3 = new TextView(this);
        this.status = textView3;
        textView3.setTextSize(15.0f);
        this.status.setTextColor(Ui.TEXT);
        this.status.setPadding(0, dp(8), 0, dp(8));
        this.root.addView(this.status);
        TextView textView4 = new TextView(this);
        this.detail = textView4;
        textView4.setTextSize(12.0f);
        this.detail.setTextColor(Ui.SUB);
        this.detail.setMaxLines(2);
        this.root.addView(this.detail);
        ProgressBar progressBar = new ProgressBar(this);
        this.spinner = progressBar;
        progressBar.setIndeterminate(true);
        this.spinner.setVisibility(8);
        this.root.addView(this.spinner);
        LinearLayout card = Ui.card(this);
        this.root.addView(card);
        card.addView(label("نوع الملفات:"));
        RadioGroup radioGroup = new RadioGroup(this);
        this.typeGroup = radioGroup;
        addRadio(radioGroup, "كل الملفات", 0, true);
        addRadio(this.typeGroup, "صور", 1, false);
        addRadio(this.typeGroup, "فيديو", 2, false);
        addRadio(this.typeGroup, "صوت", 3, false);
        addRadio(this.typeGroup, "مستندات", 4, false);
        card.addView(this.typeGroup);
        LinearLayout card2 = Ui.card(this);
        this.root.addView(card2);
        card2.addView(label("الحد الأدنى لحجم الملف:"));
        RadioGroup radioGroup2 = new RadioGroup(this);
        this.sizeGroup = radioGroup2;
        addRadio(radioGroup2, "أي حجم", 0, true);
        addRadio(this.sizeGroup, "أكبر من ١ ميجا", 1, false);
        addRadio(this.sizeGroup, "أكبر من ١٠ ميجا", 2, false);
        addRadio(this.sizeGroup, "أكبر من ١٠٠ ميجا", 3, false);
        card2.addView(this.sizeGroup);
        Button button = new Button(this);
        this.scanBtn = button;
        button.setText("ابدأ الفحص");
        this.scanBtn.setTextSize(18.0f);
        this.scanBtn.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.MainActivity.2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildUi$0(view);
            }
        });
        this.root.addView(this.scanBtn, lp());
        Button button2 = new Button(this);
        this.cancelBtn = button2;
        button2.setText("إلغاء الفحص");
        this.cancelBtn.setVisibility(8);
        this.cancelBtn.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.MainActivity.3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildUi$1(view);
            }
        });
        this.root.addView(this.cancelBtn, lp());
        Button button3 = new Button(this);
        this.resultsBtn = button3;
        button3.setText("عرض آخر نتيجة");
        this.resultsBtn.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.MainActivity.4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildUi$2(view);
            }
        });
        this.root.addView(this.resultsBtn, lp());
        Button button4 = new Button(this);
        this.analysisBtn = button4;
        button4.setText("تحليل الجهاز 📊");
        this.analysisBtn.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.MainActivity.5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildUi$3(view);
            }
        });
        this.root.addView(this.analysisBtn, lp());
        Button button5 = new Button(this);
        this.binBtn = button5;
        button5.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.MainActivity.6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildUi$4(view);
            }
        });
        this.root.addView(this.binBtn, lp());
        LinearLayout card4 = Ui.card(this);
        this.root.addView(card4);
        card4.addView(label("مكان مخصص:"));
        TextView textView6 = new TextView(this);
        this.locStatus = textView6;
        textView6.setTextSize(12.0f);
        textView6.setTextColor(Ui.SUB);
        textView6.setPadding(0, 0, 0, dp(6));
        card4.addView(this.locStatus);
        Button button6 = new Button(this);
        this.locationBtn = button6;
        button6.setText("افحص فلاشة أو كارت أو فولدر");
        button6.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.MainActivity.8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildUi$6(view);
            }
        });
        card4.addView(this.locationBtn, lp());
        TextView textView5 = new TextView(this);
        textView5.setText("ملحوظة: المقارنة بتتم بالمحتوى نفسه (بصمة SHA-256)، مش بالاسم. الفحص الكامل ممكن ياخد وقت طويل حسب عدد الملفات وحجمها.");
        textView5.setTextSize(12.0f);
        textView5.setTextColor(Ui.SUB);
        textView5.setPadding(0, dp(14), 0, 0);
        this.root.addView(textView5);
        TextView textView7 = new TextView(this);
        textView7.setText("تطوير Sameh Goba");
        textView7.setTextSize(13.0f);
        textView7.setTextColor(Ui.SUB);
        textView7.setGravity(17);
        textView7.setPadding(0, dp(18), 0, dp(6));
        textView7.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.MainActivity.9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildUi$7(view);
            }
        });
        this.root.addView(textView7);
    }

    public void lambda$buildUi$6(View view) {
        startActivity(new Intent(this, (Class<?>) LocationActivity.class));
    }

    public void lambda$buildUi$7(View view) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://facebook.com/samehgoba")));
        } catch (Exception e) {
        }
    }

    private void refreshLocationCard() {
        if (this.locStatus == null) {
            return;
        }
        Uri tree = Locations.uri(this);
        if (tree == null) {
            this.locStatus.setTextColor(Ui.SUB);
            this.locStatus.setText("لسه مختارتش مكان. الفحص من هنا على ذاكرة الجهاز.");
            return;
        }
        if (Locations.resolves(this, tree)) {
            this.locStatus.setTextColor(Ui.SUB);
            this.locStatus.setText("المكان المحفوظ: " + Locations.describe(this, tree));
            return;
        }
        this.locStatus.setTextColor(Ui.DANGER);
        this.locStatus.setText("المكان المحفوظ مش متاح دلوقتي (يمكن الفلاشة مش موصّلة). افتح المكان المخصص واختار مكان تاني.");
    }

    public void lambda$buildUi$0(View view) {
        onScanClicked();
    }

    public void lambda$buildUi$1(View view) {
        Intent intent = new Intent(this, (Class<?>) ScanService.class);
        intent.putExtra(ScanService.EXTRA_CANCEL, true);
        startService(intent);
        ScanService.cancel();
    }

    public void lambda$buildUi$2(View view) {
        openResults();
    }

    public void lambda$buildUi$3(View view) {
        startActivity(new Intent(this, (Class<?>) AnalysisActivity.class));
    }

    public void lambda$buildUi$4(View view) {
        startActivity(new Intent(this, (Class<?>) BinActivity.class));
    }

    private TextView label(String str) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextSize(16.0f);
        textView.setTextColor(Ui.TEXT);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setPadding(0, dp(12), 0, dp(2));
        return textView;
    }

    private void addRadio(RadioGroup radioGroup, String str, int i, boolean z) {
        RadioButton radioButton = new RadioButton(this);
        radioButton.setText(str);
        radioButton.setId(i);
        radioButton.setTextSize(15.0f);
        radioGroup.addView(radioButton);
        if (z) {
            radioGroup.check(i);
        }
    }

    private LinearLayout.LayoutParams lp() {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(0, dp(8), 0, 0);
        return layoutParams;
    }

    private int dp(int i) {
        return (int) ((i * getResources().getDisplayMetrics().density) + 0.5f);
    }

    private void refreshGate() {
        if (!hasAccess()) {
            this.scanBtn.setEnabled(false);
            this.status.setText("التطبيق محتاج صلاحية الوصول لكل الملفات عشان يفحص الجهاز كله.");
            new AlertDialog.Builder(this).setTitle("صلاحية الملفات").setMessage("عشان مكرّر يفحص الجهاز كله (المجلدات المخفية كمان)، لازم تديله صلاحية \"الوصول لكل الملفات\". هيفتحلك الإعدادات، فعّلها وارجع.").setPositiveButton("افتح الإعدادات", new DialogInterface.OnClickListener() { // from class: com.sam.mukarrar.MainActivity.7
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    MainActivity.this.lambda$refreshGate$5(dialogInterface, i);
                }
            }).setNegativeButton("لاحقًا", (DialogInterface.OnClickListener) null).show();
            return;
        }
        this.scanBtn.setEnabled(!ScanService.running);
    }

    public void lambda$refreshGate$5(DialogInterface dialogInterface, int i) {
        if (Build.VERSION.SDK_INT >= 30) {
            Intent intent = new Intent("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION");
            intent.setData(Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        }
    }

    private void refreshResultsButton() {
        this.resultsBtn.setVisibility(new File(getFilesDir(), "last_scan.json").exists() ? 0 : 8);
        List<BinStore.BinEntry> list = BinStore.list();
        Iterator<BinStore.BinEntry> it = list.iterator();
        long j = 0;
        while (it.hasNext()) {
            j += it.next().size;
        }
        this.binBtn.setText("سلة المهملات (" + list.size() + " ملف — " + Models.fmtSize(j) + ")");
    }

    private void onScanClicked() {
        String[] strArr;
        long j;
        if (!hasAccess()) {
            refreshGate();
            return;
        }
        int checkedRadioButtonId = this.typeGroup.getCheckedRadioButtonId();
        if (checkedRadioButtonId == 1) {
            strArr = ScanEngine.IMG;
        } else if (checkedRadioButtonId == 2) {
            strArr = ScanEngine.VID;
        } else if (checkedRadioButtonId == 3) {
            strArr = ScanEngine.AUD;
        } else if (checkedRadioButtonId != 4) {
            strArr = null;
        } else {
            strArr = ScanEngine.DOC;
        }
        int checkedRadioButtonId2 = this.sizeGroup.getCheckedRadioButtonId();
        if (checkedRadioButtonId2 == 1) {
            j = 1048576;
        } else if (checkedRadioButtonId2 == 2) {
            j = 10485760;
        } else if (checkedRadioButtonId2 != 3) {
            j = 1;
        } else {
            j = 104857600;
        }
        Intent intent = new Intent(this, (Class<?>) ScanService.class);
        intent.putExtra("minSize", j);
        if (strArr != null) {
            intent.putExtra("exts", strArr);
        }
        startForegroundService(intent);
        this.status.setText("الفحص شغال…");
        this.spinner.setVisibility(0);
        this.scanBtn.setEnabled(false);
        this.cancelBtn.setVisibility(0);
    }

    public void showScanning(String str, String str2, long j, long j2) {
        this.status.setText(str + "\n" + j + " ملف — " + Models.fmtSize(j2));
        TextView textView = this.detail;
        if (str2 == null) {
            str2 = "";
        }
        textView.setText(str2);
        this.spinner.setVisibility(0);
        this.scanBtn.setEnabled(false);
        this.cancelBtn.setVisibility(0);
    }

    public void showIdle() {
        this.spinner.setVisibility(8);
        this.scanBtn.setEnabled(hasAccess());
        this.cancelBtn.setVisibility(8);
        this.detail.setText("");
        refreshResultsButton();
        refreshLocationCard();
    }

    public void openResults() {
        if (!new File(getFilesDir(), "last_scan.json").exists()) {
            Toast.makeText(this, "مفيش نتيجة محفوظة", 0).show();
        } else {
            startActivity(new Intent(this, (Class<?>) ResultsActivity.class));
        }
    }
}
