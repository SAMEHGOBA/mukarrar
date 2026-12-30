package com.sam.mukarrar;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class Models {

    /* loaded from: classes.dex */
    public static class FileItem {
        public String path;
        public long size;

        public FileItem(String str, long j) {
            this.path = str;
            this.size = j;
        }
    }

    /* loaded from: classes.dex */
    public static class DupGroup {
        public transient boolean[] checked;
        public List<FileItem> files = new ArrayList();
        public String hash;
        public long size;

        public long wasted() {
            return this.size * (this.files.size() - 1);
        }
    }

    public static String fmtSize(long j) {
        return j >= 1073741824 ? String.format("%.2f جيجا", Double.valueOf(j / 1.073741824E9d)) : j >= 1048576 ? String.format("%.1f ميجا", Double.valueOf(j / 1048576.0d)) : j >= 1024 ? String.format("%.0f كيلو", Double.valueOf(j / 1024.0d)) : j + " بايت";
    }

    public static void save(File file, List<DupGroup> list) throws Exception {
        JSONArray jSONArray = new JSONArray();
        for (DupGroup dupGroup : list) {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("hash", dupGroup.hash);
            jSONObject.put("size", dupGroup.size);
            JSONArray jSONArray2 = new JSONArray();
            for (FileItem fileItem : dupGroup.files) {
                JSONObject jSONObject2 = new JSONObject();
                jSONObject2.put("p", fileItem.path);
                jSONObject2.put("s", fileItem.size);
                jSONArray2.put(jSONObject2);
            }
            jSONObject.put("files", jSONArray2);
            jSONArray.put(jSONObject);
        }
        FileOutputStream fileOutputStream = new FileOutputStream(file);
        fileOutputStream.write(jSONArray.toString().getBytes(StandardCharsets.UTF_8));
        fileOutputStream.close();
    }

    public static List<DupGroup> load(File file) throws Exception {
        FileInputStream fileInputStream = new FileInputStream(file);
        int length = (int) file.length();
        byte[] bArr = new byte[length];
        int i = 0;
        while (i < length) {
            int read = fileInputStream.read(bArr, i, length - i);
            if (read <= 0) {
                break;
            }
            i += read;
        }
        fileInputStream.close();
        JSONArray jSONArray = new JSONArray(new String(bArr, 0, i, StandardCharsets.UTF_8));
        ArrayList arrayList = new ArrayList();
        for (int i2 = 0; i2 < jSONArray.length(); i2++) {
            JSONObject jSONObject = jSONArray.getJSONObject(i2);
            DupGroup dupGroup = new DupGroup();
            dupGroup.hash = jSONObject.getString("hash");
            dupGroup.size = jSONObject.getLong("size");
            JSONArray jSONArray2 = jSONObject.getJSONArray("files");
            for (int i3 = 0; i3 < jSONArray2.length(); i3++) {
                JSONObject jSONObject2 = jSONArray2.getJSONObject(i3);
                dupGroup.files.add(new FileItem(jSONObject2.getString("p"), jSONObject2.getLong("s")));
            }
            arrayList.add(dupGroup);
        }
        return arrayList;
    }
}
