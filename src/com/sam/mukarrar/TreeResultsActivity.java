package com.sam.mukarrar;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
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
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Duplicates found inside the picked location, with delete through the tree grant. */
public class TreeResultsActivity extends Activity {

    private ListView list;
    private TextView summary;
    private Adapter adapter;
    private List<TreeGroup> groups = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private String rootUri = "";
    private String label = "";
    private boolean deleting = false;

    private static class Row {
        final boolean header;
        final int group;
        final int file;

        Row(boolean header, int group, int file) {
            this.header = header;
            this.group = group;
            this.file = file;
        }
    }

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().setStatusBarColor(Ui.HEADER);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);

        TextView title = new TextView(this);
        title.setText("المكرر في المكان المختار");
        title.setTextSize(20.0f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Ui.ACCENT);
        title.setBackgroundColor(Ui.HEADER);
        title.setGravity(17);
        title.setPadding(0, dp(12), 0, dp(12));
        root.addView(title);

        summary = new TextView(this);
        summary.setTextSize(13.0f);
        summary.setTextColor(Ui.SUB);
        summary.setPadding(dp(14), dp(8), dp(14), dp(4));
        root.addView(summary);

        list = new ListView(this);
        list.setBackgroundColor(Ui.BG);
        list.setDivider(null);
        list.setDividerHeight(dp(2));
        list.setPadding(dp(10), dp(4), dp(10), dp(4));
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1.0f));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setPadding(dp(8), dp(6), dp(8), dp(8));
        Button deleteBtn = new Button(this);
        deleteBtn.setText("امسح المحدد من المكان");
        deleteBtn.setTextSize(13.0f);
        deleteBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                confirmDelete();
            }
        });
        bottom.addView(deleteBtn, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button backBtn = new Button(this);
        backBtn.setText("رجوع");
        backBtn.setTextSize(13.0f);
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                finish();
            }
        });
        bottom.addView(backBtn, new LinearLayout.LayoutParams(0, -2, 1.0f));
        root.addView(bottom);

        setContentView(root);
        adapter = new Adapter();
        list.setAdapter((ListAdapter) adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        TreeResults.Snapshot snapshot = TreeResults.load(this);
        rootUri = snapshot.rootUri;
        label = snapshot.label;
        groups = snapshot.groups;
        for (TreeGroup group : groups) {
            if (group.checked == null || group.checked.length != group.files.size()) {
                group.checked = new boolean[group.files.size()];
            }
        }
        rebuildRows();
    }

    private void rebuildRows() {
        rows.clear();
        for (int i = 0; i < groups.size(); i++) {
            rows.add(new Row(true, i, -1));
            for (int j = 0; j < groups.get(i).files.size(); j++) {
                rows.add(new Row(false, i, j));
            }
        }
        adapter.notifyDataSetChanged();
        refreshSummary();
    }

    private void refreshSummary() {
        long wasted = 0;
        int files = 0;
        for (TreeGroup group : groups) {
            wasted += group.wasted();
            files += group.files.size();
        }
        String text;
        if (groups.isEmpty()) {
            text = "مفيش نسخ مكررة في المكان ده (أو اتمسحت).";
        } else {
            text = (label.length() > 0 ? label + " — " : "") + groups.size() + " مجموعة — " + files + " ملف — توفير محتمل " + Models.fmtSize(wasted);
        }
        int selected = selectedCount();
        if (selected > 0) {
            text = text + "\nمحدد: " + selected + " ملف — " + Models.fmtSize(selectedSize());
        }
        summary.setText(text);
    }

    private int selectedCount() {
        int count = 0;
        for (TreeGroup group : groups) {
            if (group.checked != null) {
                for (boolean b : group.checked) {
                    if (b) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private long selectedSize() {
        long size = 0;
        for (TreeGroup group : groups) {
            if (group.checked != null) {
                for (int i = 0; i < group.checked.length; i++) {
                    if (group.checked[i]) {
                        size += group.files.get(i).size;
                    }
                }
            }
        }
        return size;
    }

    private boolean tryCheck(TreeGroup group, int index, boolean checked) {
        if (!checked) {
            group.checked[index] = false;
            return true;
        }
        int unselected = 0;
        for (int i = 0; i < group.files.size(); i++) {
            if (i != index && !group.checked[i]) {
                unselected++;
            }
        }
        if (unselected == 0) {
            Toast.makeText(this, "لازم تفضل نسخة واحدة على الأقل غير محددة من \"" + group.files.get(0).name + "\"", Toast.LENGTH_LONG).show();
            return false;
        }
        group.checked[index] = true;
        return true;
    }

    private void selectAllButOne(TreeGroup group) {
        for (int i = 1; i < group.files.size(); i++) {
            group.checked[i] = true;
        }
        group.checked[0] = false;
        adapter.notifyDataSetChanged();
        refreshSummary();
    }

    private void confirmDelete() {
        if (deleting) {
            return;
        }
        int selected = selectedCount();
        if (selected == 0) {
            Toast.makeText(this, "مفيش ملفات متحددة", Toast.LENGTH_SHORT).show();
            return;
        }
        for (TreeGroup group : groups) {
            int ticked = 0;
            for (int i = 0; i < group.files.size(); i++) {
                if (group.checked[i]) {
                    ticked++;
                }
            }
            if (ticked >= group.files.size()) {
                Toast.makeText(this, "لازم تفضل نسخة من \"" + group.files.get(0).name + "\"", Toast.LENGTH_LONG).show();
                return;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("تأكيد المسح من المكان")
                .setMessage("هيتمسح " + selected + " ملف من المكان المختار وتوفر " + Models.fmtSize(selectedSize())
                        + ". المكان ده مش عليه سلة مهملات، فالمسح نهائي ومش هينفع ترجعهم. متأكد؟")
                .setPositiveButton("امسح", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        doDelete();
                    }
                })
                .setNegativeButton("لغي", null)
                .show();
    }

    private void doDelete() {
        final List<TreeFile> selected = new ArrayList<>();
        for (TreeGroup group : groups) {
            for (int i = 0; i < group.files.size(); i++) {
                if (group.checked[i]) {
                    selected.add(group.files.get(i));
                }
            }
        }
        if (selected.isEmpty()) {
            return;
        }
        Uri tree = Locations.uri(this);
        if (tree == null) {
            Toast.makeText(this, "المكان المحفوظ مش موجود. اختار المكان تاني.", Toast.LENGTH_LONG).show();
            return;
        }
        if (rootUri != null && rootUri.length() > 0 && !rootUri.equals(tree.toString())) {
            Toast.makeText(this, "النتيجة دي من مكان تاني. افتح المكان المخصص وافحص المكان الحالي من جديد.", Toast.LENGTH_LONG).show();
            return;
        }
        deleting = true;
        summary.setText("بيمسح " + selected.size() + " ملف من المكان…");
        final SafTreeSource source = new SafTreeSource(this, tree);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final TreeDeleter.Outcome outcome = TreeDeleter.delete(source, selected);
                final Set<String> failed = new HashSet<>();
                for (TreeDeleter.Failure failure : outcome.failures) {
                    failed.add(failure.uri);
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        deleting = false;
                        for (TreeGroup group : groups) {
                            List<TreeFile> kept = new ArrayList<>();
                            for (TreeFile file : group.files) {
                                boolean wasSelected = false;
                                for (TreeFile picked : selected) {
                                    if (picked.uri.equals(file.uri)) {
                                        wasSelected = true;
                                        break;
                                    }
                                }
                                if (!wasSelected || failed.contains(file.uri)) {
                                    kept.add(file);
                                }
                            }
                            group.files = kept;
                            group.checked = new boolean[kept.size()];
                        }
                        List<TreeGroup> kept = new ArrayList<>();
                        for (TreeGroup group : groups) {
                            if (group.files.size() > 1) {
                                kept.add(group);
                            }
                        }
                        groups = kept;
                        save();
                        rebuildRows();
                        String text = "اتمسح " + outcome.deleted + " ملف";
                        if (!outcome.failures.isEmpty()) {
                            text = text + " — " + outcome.failures.size() + " ملف مامسحش";
                        }
                        Toast.makeText(TreeResultsActivity.this, text, Toast.LENGTH_LONG).show();
                        if (!outcome.failures.isEmpty()) {
                            showFailures(outcome.failures);
                        }
                    }
                });
            }
        }, "tree-delete").start();
    }

    private void save() {
        try {
            TreeResults.save(this, rootUri, label, groups);
        } catch (Exception ignored) {
        }
    }

    private void showFailures(List<TreeDeleter.Failure> failures) {
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (TreeDeleter.Failure failure : failures) {
            if (shown >= 20) {
                sb.append("و").append(failures.size() - shown).append(" كمان…");
                break;
            }
            sb.append("• ").append(failure.name).append(": ").append(failure.reason).append('\n');
            shown++;
        }
        new AlertDialog.Builder(this)
                .setTitle("ملفات مامسحتش")
                .setMessage(sb.toString().trim())
                .setPositiveButton("تمام", null)
                .show();
    }

    public int dp(int value) {
        return (int) ((value * getResources().getDisplayMetrics().density) + 0.5f);
    }

    private class Adapter extends BaseAdapter {
        @Override
        public int getCount() {
            return rows.size();
        }

        @Override
        public Object getItem(int position) {
            return rows.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public int getViewTypeCount() {
            return 2;
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position).header ? 0 : 1;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            final Row row = rows.get(position);
            final TreeGroup group = groups.get(row.group);
            if (row.header) {
                TextView text = new TextView(TreeResultsActivity.this);
                text.setText("📁 " + group.files.get(0).name + " — " + group.files.size() + " نسخة — " + Models.fmtSize(group.size) + " للنسخة");
                text.setTextSize(13.5f);
                text.setTypeface(Typeface.DEFAULT_BOLD);
                text.setTextColor(Ui.ACCENT);
                text.setBackground(Ui.rounded(TreeResultsActivity.this, Ui.CARD2, 10.0f));
                text.setPadding(dp(12), dp(9), dp(12), dp(9));
                text.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        selectAllButOne(group);
                    }
                });
                return text;
            }
            final TreeFile file = group.files.get(row.file);
            final CheckBox check = new CheckBox(TreeResultsActivity.this);
            check.setChecked(group.checked[row.file]);
            check.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton button, boolean isChecked) {
                    if (!tryCheck(group, row.file, isChecked)) {
                        check.setChecked(group.checked[row.file]);
                    }
                    refreshSummary();
                }
            });
            String folder = file.folder == null || file.folder.length() == 0 ? "جذر المكان" : file.folder;
            LinearLayout fileRow = Ui.row(TreeResultsActivity.this, file.name, folder, Models.fmtSize(file.size), null, check);
            fileRow.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    check.toggle();
                }
            });
            return fileRow;
        }
    }
}
