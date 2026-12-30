package com.sam.mukarrar;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.media.MediaScannerConnection;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import com.sam.mukarrar.BinStore;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

/* loaded from: classes.dex */
public class BinActivity extends Activity {
    private Adapter adapter;
    private ListView list;
    private TextView summary;
    private List<BinStore.BinEntry> entries = new ArrayList();
    private boolean[] checked = new boolean[0];

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().setStatusBarColor(Ui.HEADER);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(Ui.BG);
        TextView textView = new TextView(this);
        textView.setText("سلة المهملات");
        textView.setTextSize(20.0f);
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
        button.setText("الكل");
        button.setTextSize(12.0f);
        button.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.BinActivity.1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BinActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayout2.addView(button, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button2 = new Button(this);
        button2.setText("استرجاع");
        button2.setTextSize(12.0f);
        button2.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.BinActivity.2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BinActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayout2.addView(button2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button3 = new Button(this);
        button3.setText("مسح نهائي");
        button3.setTextSize(12.0f);
        button3.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.BinActivity.3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BinActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayout2.addView(button3, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2);
        setContentView(linearLayout);
        Adapter adapter = new Adapter();
        this.adapter = adapter;
        this.list.setAdapter((ListAdapter) adapter);
    }

    public void lambda$onCreate$0(View view) {
        Arrays.fill(this.checked, true);
        this.adapter.notifyDataSetChanged();
        refreshSummary();
    }

    public void lambda$onCreate$1(View view) {
        doRestore();
    }

    public void lambda$onCreate$2(View view) {
        confirmWipe();
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        List<BinStore.BinEntry> list = BinStore.list();
        this.entries = list;
        this.checked = new boolean[list.size()];
        this.adapter.notifyDataSetChanged();
        refreshSummary();
    }

    private long selectedSize() {
        long j = 0;
        int i = 0;
        while (true) {
            boolean[] zArr = this.checked;
            if (i < zArr.length) {
                if (zArr[i]) {
                    j += this.entries.get(i).size;
                }
                i++;
            } else {
                return j;
            }
        }
    }

    public void refreshSummary() {
        Iterator<BinStore.BinEntry> it = this.entries.iterator();
        long j = 0;
        while (it.hasNext()) {
            j += it.next().size;
        }
        String str = this.entries.size() + " ملف في السلة — " + Models.fmtSize(j);
        int i = 0;
        for (boolean z : this.checked) {
            if (z) {
                i++;
            }
        }
        if (i > 0) {
            str = str + "\nمحدد: " + i + " — " + Models.fmtSize(selectedSize());
        }
        this.summary.setText(str);
    }

    private void doRestore() {
        int i = 0;
        for (boolean z : this.checked) {
            if (z) {
                i++;
            }
        }
        if (i == 0) {
            Toast.makeText(this, "مفيش ملفات متحددة", 0).show();
            return;
        }
        ArrayList arrayList = new ArrayList();
        ArrayList arrayList2 = new ArrayList();
        int i2 = 0;
        while (true) {
            boolean[] zArr = this.checked;
            if (i2 >= zArr.length) {
                break;
            }
            if (zArr[i2]) {
                arrayList2.add(this.entries.get(i2));
            }
            i2++;
        }
        Iterator it = arrayList2.iterator();
        int i3 = 0;
        while (it.hasNext()) {
            String restore = BinStore.restore((BinStore.BinEntry) it.next());
            if (restore != null) {
                arrayList.add(restore);
            } else {
                i3++;
            }
        }
        if (!arrayList.isEmpty()) {
            MediaScannerConnection.scanFile(this, (String[]) arrayList.toArray(new String[0]), null, null);
        }
        String str = "اترجع " + arrayList.size() + " ملف لمكانه الأصلي";
        if (i3 > 0) {
            str = str + " — " + i3 + " ما اترجعش";
        }
        Toast.makeText(this, str, 1).show();
        reload();
    }

    private void confirmWipe() {
        long selectedSize = selectedSize();
        int i = 0;
        for (boolean z : this.checked) {
            if (z) {
                i++;
            }
        }
        if (i == 0) {
            Toast.makeText(this, "مفيش ملفات متحددة", 0).show();
            return;
        }
        new AlertDialog.Builder(this).setTitle("مسح نهائي").setMessage("هتمسح " + i + " ملف من السلة نهائيًا (" + Models.fmtSize(selectedSize) + "). مفيش أي طريقة للتراجع. متأكد؟").setPositiveButton("امسح نهائيًا", new DialogInterface.OnClickListener() { // from class: com.sam.mukarrar.BinActivity.4
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                BinActivity.this.lambda$confirmWipe$3(dialogInterface, i2);
            }
        }).setNegativeButton("لغي", (DialogInterface.OnClickListener) null).show();
    }

    public void lambda$confirmWipe$3(DialogInterface dialogInterface, int i) {
        ArrayList arrayList = new ArrayList();
        int i2 = 0;
        int i3 = 0;
        while (true) {
            boolean[] zArr = this.checked;
            if (i3 >= zArr.length) {
                break;
            }
            if (zArr[i3]) {
                arrayList.add(this.entries.get(i3));
            }
            i3++;
        }
        Iterator it = arrayList.iterator();
        int i4 = 0;
        while (it.hasNext()) {
            if (BinStore.deletePermanent((BinStore.BinEntry) it.next())) {
                i2++;
            } else {
                i4++;
            }
        }
        String str = "اتمسح نهائيًا " + i2 + " ملف";
        if (i4 > 0) {
            str = str + " — " + i4 + " ما اتمسحش";
        }
        Toast.makeText(this, str, 1).show();
        reload();
    }

    /* loaded from: classes.dex */
    public class Adapter extends BaseAdapter {
        private Adapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return BinActivity.this.entries.size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return BinActivity.this.entries.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(final int i, View view, ViewGroup viewGroup) {
            final CheckBox checkBox = new CheckBox(BinActivity.this);
            checkBox.setChecked(BinActivity.this.checked[i]);
            checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: com.sam.mukarrar.BinActivity.Adapter.1
                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                    Adapter.this.lambda$getView$0(i, compoundButton, z);
                }
            });
            BinStore.BinEntry binEntry = (BinStore.BinEntry) BinActivity.this.entries.get(i);
            LinearLayout fileRow = Ui.fileRow(BinActivity.this, binEntry.origPath, Models.fmtSize(binEntry.size), " — للسلة " + DateFormat.getDateTimeInstance(3, 3).format(new Date(binEntry.time)), checkBox);
            fileRow.setOnClickListener(new View.OnClickListener() { // from class: com.sam.mukarrar.BinActivity.Adapter.2
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    checkBox.toggle();
                }
            });
            return fileRow;
        }

        public void lambda$getView$0(int i, CompoundButton compoundButton, boolean z) {
            BinActivity.this.checked[i] = z;
            BinActivity.this.refreshSummary();
        }
    }

    public int dp(int i) {
        return (int) ((i * getResources().getDisplayMetrics().density) + 0.5f);
    }
}
