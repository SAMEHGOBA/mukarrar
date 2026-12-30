package com.sam.mukarrar;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Saved result of the last scan of a picked location. Kept apart from the internal scan file. */
public final class TreeResults {

    public static final String FILE_NAME = "tree_scan.json";

    public static class Snapshot {
        public String rootUri = "";
        public String label = "";
        public long savedAt = 0L;
        public List<TreeGroup> groups = new ArrayList<>();
    }

    private TreeResults() {
    }

    public static File file(Context context) {
        return new File(context.getFilesDir(), FILE_NAME);
    }

    public static void save(Context context, String rootUri, String label, List<TreeGroup> groups) throws Exception {
        JSONObject root = new JSONObject();
        root.put("root", rootUri == null ? "" : rootUri);
        root.put("label", label == null ? "" : label);
        root.put("saved", System.currentTimeMillis());
        JSONArray array = new JSONArray();
        for (TreeGroup group : groups) {
            JSONObject g = new JSONObject();
            g.put("hash", group.hash);
            g.put("size", group.size);
            JSONArray files = new JSONArray();
            for (TreeFile f : group.files) {
                JSONObject o = new JSONObject();
                o.put("u", f.uri);
                o.put("n", f.name);
                o.put("f", f.folder == null ? "" : f.folder);
                o.put("s", f.size);
                files.put(o);
            }
            g.put("files", files);
            array.put(g);
        }
        root.put("groups", array);
        FileOutputStream out = new FileOutputStream(file(context));
        try {
            out.write(root.toString().getBytes(StandardCharsets.UTF_8));
        } finally {
            out.close();
        }
    }

    public static Snapshot load(Context context) {
        Snapshot snapshot = new Snapshot();
        File file = file(context);
        if (!file.exists()) {
            return snapshot;
        }
        try {
            int length = (int) file.length();
            byte[] bytes = new byte[length];
            FileInputStream in = new FileInputStream(file);
            int read = 0;
            try {
                while (read < length) {
                    int n = in.read(bytes, read, length - read);
                    if (n <= 0) {
                        break;
                    }
                    read += n;
                }
            } finally {
                in.close();
            }
            JSONObject root = new JSONObject(new String(bytes, 0, read, StandardCharsets.UTF_8));
            snapshot.rootUri = root.optString("root", "");
            snapshot.label = root.optString("label", "");
            snapshot.savedAt = root.optLong("saved", 0L);
            JSONArray array = root.optJSONArray("groups");
            if (array != null) {
                for (int i = 0; i < array.length(); i++) {
                    JSONObject g = array.getJSONObject(i);
                    TreeGroup group = new TreeGroup();
                    group.hash = g.optString("hash", "");
                    group.size = g.optLong("size", 0L);
                    JSONArray files = g.optJSONArray("files");
                    if (files != null) {
                        for (int j = 0; j < files.length(); j++) {
                            JSONObject o = files.getJSONObject(j);
                            TreeFile f = new TreeFile();
                            f.uri = o.optString("u", "");
                            f.name = o.optString("n", "");
                            f.folder = o.optString("f", "");
                            f.size = o.optLong("s", 0L);
                            if (f.uri.length() > 0) {
                                group.files.add(f);
                            }
                        }
                    }
                    if (group.files.size() > 1) {
                        snapshot.groups.add(group);
                    }
                }
            }
        } catch (Throwable t) {
            return new Snapshot();
        }
        return snapshot;
    }

    public static boolean exists(Context context) {
        return file(context).exists();
    }
}
