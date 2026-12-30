package com.sam.mukarrar;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.media.MediaScannerConnection;
import android.media.ThumbnailUtils;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import com.sam.mukarrar.Models;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/* loaded from: classes.dex */
public class ResultsActivity extends Activity {
    public static List<Models.DupGroup> cached;
    private Adapter adapter;
    private ListView list;
    private TextView summary;
    private List<Models.DupGroup> groups = new ArrayList();
    private final List<Row> rows = new ArrayList();

    /* loaded from: classes.dex */
    public static class Row {
        int fi;
        int gi;
        boolean header;

        Row(boolean z, int i, int i2) {
            this.header = z;
            this.gi = i;
            this.fi = i2;
        }
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().setStatusBarColor(Ui.HEADER);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(Ui.BG);
        TextView textView = new TextView(this);
        textView.setText("النسخ المكررة");
        textView.setTextSize(22.0f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setTextColor(Ui.ACCENT);
        textView.setBackgroundColor(Ui.HEADER);
        textView.setGravity(17);
        textView.setPadding(0, dp(12), 0, dp(12));
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        this.summary = textView2;
        textView2.setTextSize(13.0f);
        this.summary.setTextColor(Ui.SUB);
        this.summary.setPadding(dp(14), dp(8), dp(14), dp(4));
        linearLayout.addView(this.summary);
        ListView listView = new ListView(this);
        this.list = listView;
        listView.setBackgroundColor(Ui.BG);
        this.list.setDivider(null);
        this.list.setDividerHeight(dp(2));
        this.list.setPadding(dp(10), dp(4), dp(10), dp(4));
        linearLayout.addView(this.list, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(dp(8), dp(6), dp(8), dp(8));
        Button button = new Button(this);
        button.setText("نقل المحدد للسلة");
        button.setTextSize(13.0f);
        button.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.ResultsActivity.1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResultsActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayout2.addView(button, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button2 = new Button(this);
        button2.setText("السلة");
        button2.setTextSize(13.0f);
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.ResultsActivity.2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResultsActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayout2.addView(button2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2);
        setContentView(linearLayout);
        Adapter adapter = new Adapter();
        this.adapter = adapter;
        this.list.setAdapter((ListAdapter) adapter);
    }

    public void lambda$onCreate$0(View view) {
        confirmDelete();
    }

    public void lambda$onCreate$1(View view) {
        startActivity(new Intent(this, (Class<?>) BinActivity.class));
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        try {
            this.groups = Models.load(new File(getFilesDir(), "last_scan.json"));
        } catch (Exception e) {
            this.groups = new ArrayList();
        }
        ArrayList<Models.DupGroup> arrayList = new ArrayList();
        for (Models.DupGroup dupGroup : this.groups) {
            dupGroup.files.removeIf(new Predicate() { // from class: com.sam.mukarrar.ResultsActivity.3
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return ResultsActivity.lambda$load$2((Models.FileItem) obj);
                }
            });
            if (dupGroup.files.size() > 1) {
                arrayList.add(dupGroup);
            }
        }
        this.groups = arrayList;
        for (Models.DupGroup dupGroup2 : arrayList) {
            if (dupGroup2.checked == null || dupGroup2.checked.length != dupGroup2.files.size()) {
                dupGroup2.checked = new boolean[dupGroup2.files.size()];
            }
        }
        cached = this.groups;
        rebuildRows();
    }

    public static boolean lambda$load$2(Models.FileItem fileItem) {
        return !new File(fileItem.path).exists();
    }

    private void rebuildRows() {
        this.rows.clear();
        for (int i = 0; i < this.groups.size(); i++) {
            this.rows.add(new Row(true, i, -1));
            for (int i2 = 0; i2 < this.groups.get(i).files.size(); i2++) {
                this.rows.add(new Row(false, i, i2));
            }
        }
        this.adapter.notifyDataSetChanged();
        refreshSummary();
    }

    private int selectedCount() {
        int i = 0;
        for (Models.DupGroup dupGroup : this.groups) {
            if (dupGroup.checked != null) {
                for (boolean z : dupGroup.checked) {
                    if (z) {
                        i++;
                    }
                }
            }
        }
        return i;
    }

    private long selectedSize() {
        long j = 0;
        for (Models.DupGroup dupGroup : this.groups) {
            if (dupGroup.checked != null) {
                for (int i = 0; i < dupGroup.checked.length; i++) {
                    if (dupGroup.checked[i]) {
                        j += dupGroup.files.get(i).size;
                    }
                }
            }
        }
        return j;
    }

    public void refreshSummary() {
        String str;
        long j = 0;
        int i = 0;
        for (Models.DupGroup dupGroup : this.groups) {
            j += dupGroup.wasted();
            i += dupGroup.files.size();
        }
        if (this.groups.isEmpty()) {
            str = "مفيش نسخ مكررة حاليًا (أو اتحذفت).";
        } else {
            str = this.groups.size() + " مجموعة — " + i + " ملف — توفير محتمل " + Models.fmtSize(j);
        }
        int selectedCount = selectedCount();
        if (selectedCount > 0) {
            str = str + "\nمحدد: " + selectedCount + " ملف — " + Models.fmtSize(selectedSize());
        }
        this.summary.setText(str);
    }

    public boolean tryCheck(Models.DupGroup dupGroup, int i, boolean z) {
        if (!z) {
            dupGroup.checked[i] = false;
            return true;
        }
        int i2 = 0;
        for (int i3 = 0; i3 < dupGroup.files.size(); i3++) {
            if (i3 != i && !dupGroup.checked[i3]) {
                i2++;
            }
        }
        if (i2 == 0) {
            Toast.makeText(this, "لازم تفضل نسخة واحدة على الأقل غير محددة من \"" + new File(dupGroup.files.get(0).path).getName() + "\"", 1).show();
            return false;
        }
        dupGroup.checked[i] = true;
        return true;
    }

    public void selectAllButOne(Models.DupGroup dupGroup) {
        for (int i = 1; i < dupGroup.files.size(); i++) {
            dupGroup.checked[i] = true;
        }
        dupGroup.checked[0] = false;
        this.adapter.notifyDataSetChanged();
        refreshSummary();
    }

    private void confirmDelete() {
        int selectedCount = selectedCount();
        if (selectedCount == 0) {
            Toast.makeText(this, "مفيش ملفات متحددة", 0).show();
            return;
        }
        for (Models.DupGroup dupGroup : this.groups) {
            int i = 0;
            for (int i2 = 0; i2 < dupGroup.files.size(); i2++) {
                if (dupGroup.checked[i2]) {
                    i++;
                }
            }
            if (i >= dupGroup.files.size()) {
                Toast.makeText(this, "لازم تفضل نسخة من \"" + new File(dupGroup.files.get(0).path).getName() + "\"", 1).show();
                return;
            }
        }
        new AlertDialog.Builder(this).setTitle("تأكيد النقل للسلة").setMessage("هيتنقل " + selectedCount + " ملف لسلة المهملات وتوفر " + Models.fmtSize(selectedSize()) + ". تقدر ترجعهم من السلة أو تمسحهم نهائيًا منها. متأكد؟").setPositiveButton("انقل للسلة", new DialogInterface.OnClickListener() { // from class: com.sam.mukarrar.ResultsActivity.4
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i3) {
                ResultsActivity.this.lambda$confirmDelete$3(dialogInterface, i3);
            }
        }).setNegativeButton("لغي", (DialogInterface.OnClickListener) null).show();
    }

    public void lambda$confirmDelete$3(DialogInterface dialogInterface, int i) {
        doDelete();
    }

    private void doDelete() {
        ArrayList arrayList = new ArrayList();
        int i = 0;
        int i2 = 0;
        for (Models.DupGroup dupGroup : this.groups) {
            ArrayList arrayList2 = new ArrayList();
            for (int i3 = 0; i3 < dupGroup.files.size(); i3++) {
                Models.FileItem fileItem = dupGroup.files.get(i3);
                if (dupGroup.checked[i3]) {
                    if (BinStore.moveToBin(fileItem.path) != null) {
                        i2++;
                        arrayList.add(fileItem.path);
                    } else {
                        i++;
                        arrayList2.add(fileItem);
                    }
                } else {
                    arrayList2.add(fileItem);
                }
            }
            dupGroup.files = arrayList2;
            dupGroup.checked = new boolean[arrayList2.size()];
        }
        if (!arrayList.isEmpty()) {
            MediaScannerConnection.scanFile(this, (String[]) arrayList.toArray(new String[0]), null, null);
        }
        try {
            Models.save(new File(getFilesDir(), "last_scan.json"), this.groups);
        } catch (Exception e) {
        }
        String str = "اتنقل للسلة " + i2 + " ملف";
        if (i > 0) {
            str = str + " — " + i + " ما اتنقلش (غالبًا محمي أو على ذاكرة خارجية)";
        }
        Toast.makeText(this, str, 1).show();
        load();
    }

    public boolean isType(String str, String[] strArr) {
        String lowerCase = str.toLowerCase(Locale.ROOT);
        for (String str2 : strArr) {
            if (lowerCase.endsWith("." + str2)) {
                return true;
            }
        }
        return false;
    }

    /* loaded from: classes.dex */
    public class Adapter extends BaseAdapter {
        private Adapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return ResultsActivity.this.rows.size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return ResultsActivity.this.rows.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.BaseAdapter, android.widget.Adapter
        public int getViewTypeCount() {
            return 2;
        }

        @Override // android.widget.BaseAdapter, android.widget.Adapter
        public int getItemViewType(int i) {
            return !((Row) ResultsActivity.this.rows.get(i)).header ? 1 : 0;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            final Row row = (Row) ResultsActivity.this.rows.get(i);
            final Models.DupGroup dupGroup = (Models.DupGroup) ResultsActivity.this.groups.get(row.gi);
            if (row.header) {
                TextView textView = new TextView(ResultsActivity.this);
                textView.setText("📁 " + new File(dupGroup.files.get(0).path).getName() + " — " + dupGroup.files.size() + " نسخة — " + Models.fmtSize(dupGroup.size) + " للنسخة");
                textView.setTextSize(13.5f);
                textView.setTypeface(Typeface.DEFAULT_BOLD);
                textView.setTextColor(Ui.ACCENT);
                textView.setBackground(Ui.rounded(ResultsActivity.this, Ui.CARD2, 10.0f));
                textView.setPadding(ResultsActivity.this.dp(12), ResultsActivity.this.dp(9), ResultsActivity.this.dp(12), ResultsActivity.this.dp(9));
                textView.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.ResultsActivity.Adapter.1
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view2) {
                        Adapter.this.lambda$getView$0(dupGroup, view2);
                    }
                });
                return textView;
            }
            Models.FileItem fileItem = dupGroup.files.get(row.fi);
            final CheckBox checkBox = new CheckBox(ResultsActivity.this);
            checkBox.setChecked(dupGroup.checked[row.fi]);
            checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.sam.mukarrar.ResultsActivity.Adapter.2
                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                    Adapter.this.lambda$getView$1(dupGroup, row, checkBox, compoundButton, z);
                }
            });
            LinearLayout fileRow = Ui.fileRow(ResultsActivity.this, fileItem.path, fileItem.size, checkBox);
            fileRow.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.ResultsActivity.Adapter.3
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    checkBox.toggle();
                }
            });
            return fileRow;
        }

        public void lambda$getView$0(Models.DupGroup dupGroup, View view) {
            ResultsActivity.this.selectAllButOne(dupGroup);
        }

        public void lambda$getView$1(Models.DupGroup dupGroup, Row row, CheckBox checkBox, CompoundButton compoundButton, boolean z) {
            if (!ResultsActivity.this.tryCheck(dupGroup, row.fi, z)) {
                checkBox.setChecked(dupGroup.checked[row.fi]);
            }
            ResultsActivity.this.refreshSummary();
        }

        public void lambda$getView$3(String str, final ImageView imageView) {
            final Bitmap createVideoThumbnail;
            if (ResultsActivity.this.isType(str, ScanEngine.IMG)) {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inSampleSize = 8;
                createVideoThumbnail = BitmapFactory.decodeFile(str, options);
            } else {
                createVideoThumbnail = ThumbnailUtils.createVideoThumbnail(str, 3);
            }
            if (createVideoThumbnail != null) {
                imageView.post(new Runnable() { // from class: com.sam.mukarrar.ResultsActivity.Adapter.4
                    @Override // java.lang.Runnable
                    public final void run() {
                        imageView.setImageBitmap(createVideoThumbnail);
                    }
                });
            }
        }
    }

    public int dp(int i) {
        return (int) ((i * getResources().getDisplayMetrics().density) + 0.5f);
    }
}
