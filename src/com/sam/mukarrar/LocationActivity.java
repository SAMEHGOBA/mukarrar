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
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Scan one picked location instead of internal storage: a USB flash drive, an SD card or
 * any folder the system picker can hand over. The pick is a persisted SAF tree grant,
 * because MANAGE_EXTERNAL_STORAGE does not reach a removable volume.
 */
public class LocationActivity extends Activity {

    private static final int REQ_PICK = 41;

    private TextView status;
    private TextView detail;
    private TextView placeName;
    private ProgressBar spinner;
    private RadioGroup typeGroup;
    private RadioGroup sizeGroup;
    private Button pickBtn;
    private Button scanBtn;
    private Button cancelBtn;
    private Button resultsBtn;
    private boolean receiverRegistered = false;
    private boolean pickAgainOffered = false;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (TreeScanService.ACTION_PROGRESS.equals(action)) {
                showScanning(intent.getStringExtra("phase"), intent.getStringExtra("detail"),
                        intent.getLongExtra("filesScanned", 0L), intent.getLongExtra("bytesScanned", 0L));
                return;
            }
            if (TreeScanService.ACTION_DONE.equals(action)) {
                int groups = intent.getIntExtra("groups", 0);
                long files = intent.getLongExtra("filesScanned", 0L);
                int unreadable = intent.getIntExtra("unreadable", 0);
                showIdle();
                if (groups == 0) {
                    status.setText("خلص الفحص: " + files + " ملف اتفحص في المكان ده، ومفيش نسخ مكررة 🎉"
                            + (unreadable > 0 ? "\n" + unreadable + " ملف مش مقروء واتخطى." : ""));
                    return;
                }
                status.setText("خلص الفحص: " + groups + " مجموعة مكررة في المكان ده"
                        + (unreadable > 0 ? " — " + unreadable + " ملف مش مقروء" : ""));
                startActivity(new Intent(LocationActivity.this, TreeResultsActivity.class));
                return;
            }
            if (TreeScanService.ACTION_ERROR.equals(action)) {
                showIdle();
                String message = intent.getStringExtra("msg");
                if (TreeScanner.MSG_CANCELLED.equals(message)) {
                    status.setText("الفحص اتلغى");
                } else {
                    status.setText(message);
                }
            }
        }
    };

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().setStatusBarColor(Ui.HEADER);
        buildUi();
        renderPlace();
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter();
        filter.addAction(TreeScanService.ACTION_PROGRESS);
        filter.addAction(TreeScanService.ACTION_DONE);
        filter.addAction(TreeScanService.ACTION_ERROR);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(receiver, filter);
        }
        receiverRegistered = true;
        if (TreeScanService.running) {
            status.setText("الفحص شغال على المكان المختار…");
            spinner.setVisibility(View.VISIBLE);
            scanBtn.setEnabled(false);
            cancelBtn.setVisibility(View.VISIBLE);
        } else {
            showIdle();
        }
        renderPlace();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (receiverRegistered) {
            unregisterReceiver(receiver);
            receiverRegistered = false;
        }
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);
        scroll.setBackgroundColor(Ui.BG);
        root.setBackgroundColor(Ui.BG);
        scroll.addView(root);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("فحص مكان معين");
        title.setTextSize(22.0f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Ui.ACCENT);
        title.setBackgroundColor(Ui.HEADER);
        title.setGravity(17);
        title.setPadding(0, dp(12), 0, dp(12));
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView hint = new TextView(this);
        hint.setText("اختار فلاشة أو كارت ميموري أو أي فولدر، ومكرّر هيفحص المكان ده لوحده.");
        hint.setTextSize(13.0f);
        hint.setTextColor(Ui.SUB);
        hint.setPadding(0, dp(10), 0, 0);
        root.addView(hint);

        LinearLayout placeCard = Ui.card(this);
        root.addView(placeCard);
        placeCard.addView(label("المكان المختار:"));
        placeName = new TextView(this);
        placeName.setTextSize(17.0f);
        placeName.setTypeface(Typeface.DEFAULT_BOLD);
        placeName.setTextColor(Ui.TEXT);
        placeName.setPadding(0, dp(2), 0, dp(2));
        placeCard.addView(placeName);
        pickBtn = new Button(this);
        pickBtn.setText("اختار مكان");
        pickBtn.setTextSize(14.0f);
        pickBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                pick();
            }
        });
        LinearLayout.LayoutParams pickLp = new LinearLayout.LayoutParams(-1, -2);
        pickLp.setMargins(0, dp(8), 0, 0);
        placeCard.addView(pickBtn, pickLp);

        status = new TextView(this);
        status.setTextSize(15.0f);
        status.setTextColor(Ui.TEXT);
        status.setPadding(0, dp(12), 0, dp(4));
        root.addView(status);

        detail = new TextView(this);
        detail.setTextSize(12.0f);
        detail.setTextColor(Ui.SUB);
        detail.setMaxLines(2);
        root.addView(detail);

        spinner = new ProgressBar(this);
        spinner.setIndeterminate(true);
        spinner.setVisibility(View.GONE);
        root.addView(spinner);

        LinearLayout typeCard = Ui.card(this);
        root.addView(typeCard);
        typeCard.addView(label("نوع الملفات:"));
        typeGroup = new RadioGroup(this);
        addRadio(typeGroup, "كل الملفات", 0, true);
        addRadio(typeGroup, "صور", 1, false);
        addRadio(typeGroup, "فيديو", 2, false);
        addRadio(typeGroup, "صوت", 3, false);
        addRadio(typeGroup, "مستندات", 4, false);
        typeCard.addView(typeGroup);

        LinearLayout sizeCard = Ui.card(this);
        root.addView(sizeCard);
        sizeCard.addView(label("الحد الأدنى لحجم الملف:"));
        sizeGroup = new RadioGroup(this);
        addRadio(sizeGroup, "أي حجم", 0, true);
        addRadio(sizeGroup, "أكبر من ١ ميجا", 1, false);
        addRadio(sizeGroup, "أكبر من ١٠ ميجا", 2, false);
        addRadio(sizeGroup, "أكبر من ١٠٠ ميجا", 3, false);
        sizeCard.addView(sizeGroup);

        scanBtn = new Button(this);
        scanBtn.setText("ابدأ فحص المكان");
        scanBtn.setTextSize(18.0f);
        scanBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startScan();
            }
        });
        root.addView(scanBtn, lp());

        cancelBtn = new Button(this);
        cancelBtn.setText("إلغاء الفحص");
        cancelBtn.setVisibility(View.GONE);
        cancelBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(LocationActivity.this, TreeScanService.class);
                intent.putExtra(TreeScanService.EXTRA_CANCEL, true);
                startService(intent);
                TreeScanService.cancel();
            }
        });
        root.addView(cancelBtn, lp());

        resultsBtn = new Button(this);
        resultsBtn.setText("عرض آخر نتيجة للمكان ده");
        resultsBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (TreeResults.exists(LocationActivity.this)) {
                    startActivity(new Intent(LocationActivity.this, TreeResultsActivity.class));
                } else {
                    Toast.makeText(LocationActivity.this, "مفيش نتيجة محفوظة للمكان ده", 0).show();
                }
            }
        });
        root.addView(resultsBtn, lp());

        TextView note = new TextView(this);
        note.setText("الملفات هنا بتتقري من المكان نفسه مش من مسار على الجهاز. لو الفلاشة أو الكارت اتفصل وأنا بفحص، الفحص هيقف ويقولك، مش هيعلّق.");
        note.setTextSize(12.0f);
        note.setTextColor(Ui.SUB);
        note.setPadding(0, dp(14), 0, 0);
        root.addView(note);
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(16.0f);
        view.setTextColor(Ui.TEXT);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setPadding(0, dp(4), 0, dp(2));
        return view;
    }

    private void addRadio(RadioGroup group, String text, int id, boolean checked) {
        RadioButton button = new RadioButton(this);
        button.setText(text);
        button.setId(id);
        button.setTextSize(15.0f);
        group.addView(button);
        if (checked) {
            group.check(id);
        }
    }

    private LinearLayout.LayoutParams lp() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(8), 0, 0);
        return params;
    }

    private int dp(int value) {
        return (int) ((value * getResources().getDisplayMetrics().density) + 0.5f);
    }

    private void renderPlace() {
        Uri tree = Locations.uri(this);
        boolean running = TreeScanService.running;
        scanBtn.setEnabled(!running);
        if (tree == null) {
            placeName.setText("لسه مختارتش مكان");
            placeName.setTextColor(Ui.TEXT);
            pickBtn.setText("اختار مكان");
            resultsBtn.setVisibility(TreeResults.exists(this) ? View.VISIBLE : View.GONE);
            if (!running) {
                status.setTextColor(Ui.TEXT);
                status.setText("اختار مكان الأول عشان تبدأ.");
            }
            return;
        }
        pickBtn.setText("غيّر المكان");
        resultsBtn.setVisibility(TreeResults.exists(this) ? View.VISIBLE : View.GONE);
        if (Locations.resolves(this, tree)) {
            placeName.setTextColor(Ui.TEXT);
            placeName.setText(Locations.describe(this, tree));
            if (!running) {
                status.setTextColor(Ui.TEXT);
                status.setText("جاهز. اختار الفلتر ودوس ابدأ فحص المكان.");
            }
        } else {
            placeName.setTextColor(Ui.DANGER);
            placeName.setText("المكان المحفوظ مش متاح دلوقتي");
            status.setTextColor(Ui.DANGER);
            status.setText("المكان اللي اختارته قبل كده مش راضي يفتح (يمكن الفلاشة أو الكارت مش موصّل). وصّله وجرب تاني، أو اختار مكان تاني.");
            scanBtn.setEnabled(false);
            if (!running && !pickAgainOffered) {
                pickAgainOffered = true;
                offerPickAgain();
            }
        }
    }

    private void offerPickAgain() {
        new AlertDialog.Builder(this)
                .setTitle("المكان مش متاح")
                .setMessage("مش قادر أوصل للمكان اللي اختارته قبل كده. تحب تختار مكان تاني؟")
                .setPositiveButton("اختار مكان", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        pick();
                    }
                })
                .setNegativeButton("لاحقًا", null)
                .show();
    }

    private void pick() {
        try {
            startActivityForResult(Locations.pickerIntent(Locations.uri(this)), REQ_PICK);
        } catch (Exception e) {
            status.setTextColor(Ui.DANGER);
            status.setText("مفيش تطبيق على الجهاز بيفتح اختيار المكان.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK) {
            return;
        }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri picked = data.getData();
        Uri previous = Locations.uri(this);
        boolean taken = Locations.take(this, data);
        if (!taken) {
            status.setTextColor(Ui.DANGER);
            status.setText("مش قادر أحفظ الصلاحية على المكان ده. جرّب تختار مكان تاني.");
            return;
        }
        if (previous != null && !previous.equals(picked)) {
            try {
                getContentResolver().releasePersistableUriPermission(previous,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception e) {
            }
        }
        if (!Locations.resolves(this, picked)) {
            status.setTextColor(Ui.DANGER);
            status.setText("اختارت المكان بس مش قادر أقراه دلوقتي. جرّب تختاره تاني.");
            renderPlace();
            return;
        }
        status.setTextColor(Ui.TEXT);
        status.setText("المكان اتحدد. دوس ابدأ فحص المكان.");
        renderPlace();
    }

    private void startScan() {
        Uri tree = Locations.uri(this);
        if (tree == null) {
            status.setTextColor(Ui.DANGER);
            status.setText("اختار مكان الأول.");
            pick();
            return;
        }
        if (!Locations.resolves(this, tree)) {
            status.setTextColor(Ui.DANGER);
            status.setText("المكان مش متاح دلوقتي. وصّل الفلاشة أو اختار مكان تاني.");
            renderPlace();
            return;
        }
        String[] exts;
        int type = typeGroup.getCheckedRadioButtonId();
        if (type == 1) {
            exts = ScanEngine.IMG;
        } else if (type == 2) {
            exts = ScanEngine.VID;
        } else if (type == 3) {
            exts = ScanEngine.AUD;
        } else if (type == 4) {
            exts = ScanEngine.DOC;
        } else {
            exts = null;
        }
        long minSize;
        int size = sizeGroup.getCheckedRadioButtonId();
        if (size == 1) {
            minSize = 1048576L;
        } else if (size == 2) {
            minSize = 10485760L;
        } else if (size == 3) {
            minSize = 104857600L;
        } else {
            minSize = 1L;
        }
        Intent intent = new Intent(this, TreeScanService.class);
        intent.putExtra(TreeScanService.EXTRA_TREE, tree.toString());
        intent.putExtra(TreeScanService.EXTRA_LABEL, Locations.describe(this, tree));
        intent.putExtra("minSize", minSize);
        if (exts != null) {
            intent.putExtra("exts", exts);
        }
        startForegroundService(intent);
        status.setTextColor(Ui.TEXT);
        status.setText("الفحص شغال على المكان المختار…");
        spinner.setVisibility(View.VISIBLE);
        scanBtn.setEnabled(false);
        cancelBtn.setVisibility(View.VISIBLE);
    }

    private void showScanning(String phase, String detailText, long files, long bytes) {
        status.setTextColor(Ui.TEXT);
        status.setText(phase + "\n" + files + " ملف — " + Models.fmtSize(bytes));
        detail.setText(detailText == null ? "" : detailText);
        spinner.setVisibility(View.VISIBLE);
        scanBtn.setEnabled(false);
        cancelBtn.setVisibility(View.VISIBLE);
    }

    private void showIdle() {
        spinner.setVisibility(View.GONE);
        cancelBtn.setVisibility(View.GONE);
        detail.setText("");
        scanBtn.setEnabled(Locations.uri(this) != null && Locations.resolves(this, Locations.uri(this)));
    }
}
