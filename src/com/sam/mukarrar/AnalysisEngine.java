package com.sam.mukarrar;

import android.os.StatFs;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class AnalysisEngine {
    public volatile boolean cancelled = false;
    public static final String[] CATS = {"صور", "فيديو", "صوت", "مستندات", "APK", "أرشيفات", "أخرى"};
    public static final int[] CAT_COLORS = {-12409355, -1092784, -5552196, -10044566, -22746, -7508381, -7297874};
    private static final String[] APK_EXT = {"apk", "xapk", "apks", "aab"};
    private static final String[] ARC_EXT = {"zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso"};

    /* loaded from: classes.dex */
    public static class FileInfo {
        public long mtime;
        public String path;
        public long size;
    }

    /* loaded from: classes.dex */
    public static class FolderInfo {
        public long count;
        public String path;
        public long size;
    }

    /* loaded from: classes.dex */
    public interface Listener {
        void onDone(Result result);

        void onError(String str);

        void onProgress(String str, long j, long j2);
    }

    /* loaded from: classes.dex */
    public static class Result {
        public long oldCount;
        public long oldTotal;
        public long scannedAt;
        public long totalFiles;
        public long totalSize;
        public List<RootInfo> roots = new ArrayList();
        public long[] catSize = new long[AnalysisEngine.CATS.length];
        public long[] catCount = new long[AnalysisEngine.CATS.length];
        public List<FileInfo> topFiles = new ArrayList();
        public List<FolderInfo> topFolders = new ArrayList();
        public List<FileInfo> oldFiles = new ArrayList();
    }

    /* loaded from: classes.dex */
    public static class RootInfo {
        public long free;
        public String label;
        public String path;
        public long total;
    }

    private static int catIndex(String str) {
        for (String str2 : ScanEngine.IMG) {
            if (str2.equals(str)) {
                return 0;
            }
        }
        for (String str3 : ScanEngine.VID) {
            if (str3.equals(str)) {
                return 1;
            }
        }
        for (String str4 : ScanEngine.AUD) {
            if (str4.equals(str)) {
                return 2;
            }
        }
        for (String str5 : ScanEngine.DOC) {
            if (str5.equals(str)) {
                return 3;
            }
        }
        for (String str6 : APK_EXT) {
            if (str6.equals(str)) {
                return 4;
            }
        }
        for (String str7 : ARC_EXT) {
            if (str7.equals(str)) {
                return 5;
            }
        }
        return 6;
    }

    public void scan(Listener listener) {
        Throwable pending = null;
        Listener listener2 = listener;
        Result result = new Result();
        HashMap hashMap = new HashMap();
        ArrayList arrayList = new ArrayList();
        ArrayList arrayList2 = new ArrayList();
        long currentTimeMillis = 0L;
        ArrayDeque arrayDeque = new ArrayDeque();
        HashSet hashSet = new HashSet();
        AnalysisEngine analysisEngine = this;
        long j = 0L;
        long j2 = 0L;
        String absolutePath = null;
        File[] fileArr = null;
        HashSet hashSet2 = new HashSet();
        int i = 0;
        String str = null;
        int i2 = 0;
        int i3 = 0;
        Listener listener3 = listener;
        try {
            result = new Result();
            result.scannedAt = System.currentTimeMillis();
            List<File> storageRoots = ScanEngine.storageRoots();
            for (File file : storageRoots) {
                RootInfo rootInfo = new RootInfo();
                rootInfo.path = file.getAbsolutePath();
                rootInfo.label = file.getAbsolutePath().equals("/storage/emulated/0") ? "التخزين الداخلي" : "كارت SD (" + file.getName() + ")";
                try {
                    StatFs statFs = new StatFs(file.getAbsolutePath());
                    rootInfo.total = statFs.getTotalBytes();
                    rootInfo.free = statFs.getAvailableBytes();
                } catch (Exception e) {
                }
                result.roots.add(rootInfo);
            }
            hashMap = new HashMap();
            arrayList = new ArrayList();
            arrayList2 = new ArrayList();
            currentTimeMillis = System.currentTimeMillis() - 15811200000L;
            arrayDeque = new ArrayDeque();
            Iterator<File> it = storageRoots.iterator();
            while (it.hasNext()) {
                arrayDeque.push(it.next());
            }
            hashSet = new HashSet();
            analysisEngine = this;
            j = 0;
            j2 = 0;
        } catch (Throwable th) {
            pending = th;
            listener2 = listener3;
        }
        while (true) {
            int i4 = 0;
            if (arrayDeque.isEmpty()) {
                arrayList.sort(new Comparator() { // from class: com.sam.mukarrar.AnalysisEngine.3
                    @Override // java.util.Comparator
                    public final int compare(Object obj, Object obj2) {
                        return Long.compare(((FileInfo) obj2).size, ((FileInfo) obj).size);
                    }
                });
                result.topFiles = new ArrayList(arrayList.subList(0, Math.min(30, arrayList.size())));
                arrayList2.sort(new Comparator() { // from class: com.sam.mukarrar.AnalysisEngine.4
                    @Override // java.util.Comparator
                    public final int compare(Object obj, Object obj2) {
                        return Long.compare(((FileInfo) obj2).size, ((FileInfo) obj).size);
                    }
                });
                result.oldFiles = new ArrayList(arrayList2.subList(0, Math.min(50, arrayList2.size())));
                ArrayList arrayList3 = new ArrayList(hashMap.values());
                arrayList3.sort(new Comparator() { // from class: com.sam.mukarrar.AnalysisEngine.5
                    @Override // java.util.Comparator
                    public final int compare(Object obj, Object obj2) {
                        return Long.compare(((FolderInfo) obj2).size, ((FolderInfo) obj).size);
                    }
                });
                result.topFolders = new ArrayList(arrayList3.subList(0, Math.min(30, arrayList3.size())));
                listener2 = listener;
                try {
                    listener2.onDone(result);
                    return;
                } catch (Throwable th2) {
                    pending = th2;
                }
            } else {
                try {
                    String str2 = "اتلغى";
                    if (analysisEngine.cancelled) {
                        listener3.onError("اتلغى");
                        return;
                    }
                    File file2 = (File) arrayDeque.pop();
                    try {
                        absolutePath = file2.getCanonicalPath();
                    } catch (Exception e2) {
                        absolutePath = file2.getAbsolutePath();
                    }
                    if (!hashSet.add(absolutePath)) {
                        hashSet2 = hashSet;
                    } else {
                        try {
                            fileArr = file2.listFiles();
                        } catch (Exception e3) {
                            fileArr = null;
                        }
                        if (fileArr == null) {
                            hashSet2 = hashSet;
                        } else {
                            hashSet2 = hashSet;
                            int length = fileArr.length;
                            long j3 = 0;
                            while (i4 < length) {
                                int i5 = length;
                                File file3 = fileArr[i4];
                                if (analysisEngine.cancelled) {
                                    listener3.onError(str2);
                                    return;
                                }
                                if (file3.isDirectory()) {
                                    arrayDeque.push(file3);
                                    i = i4;
                                    str = str2;
                                } else if (file3.isFile()) {
                                    int i6 = i4;
                                    long length2 = file3.length();
                                    if (length2 == 0) {
                                        str = str2;
                                        i2 = i6;
                                    } else {
                                        long j4 = j + 1;
                                        j2 += length2;
                                        result.totalFiles++;
                                        result.totalSize += length2;
                                        String name = file3.getName();
                                        int lastIndexOf = name.lastIndexOf(46);
                                        int catIndex = catIndex(lastIndexOf >= 0 ? name.substring(lastIndexOf + 1).toLowerCase() : "");
                                        long[] jArr = result.catSize;
                                        jArr[catIndex] = jArr[catIndex] + length2;
                                        long[] jArr2 = result.catCount;
                                        jArr2[catIndex] = jArr2[catIndex] + 1;
                                        File parentFile = file3.getParentFile();
                                        String absolutePath2 = parentFile != null ? parentFile.getAbsolutePath() : "/";
                                        FolderInfo folderInfo = (FolderInfo) hashMap.get(absolutePath2);
                                        if (folderInfo == null) {
                                            folderInfo = new FolderInfo();
                                            folderInfo.path = absolutePath2;
                                            hashMap.put(absolutePath2, folderInfo);
                                        }
                                        String str3 = str2;
                                        folderInfo.size += length2;
                                        folderInfo.count++;
                                        FileInfo fileInfo = new FileInfo();
                                        fileInfo.path = file3.getAbsolutePath();
                                        fileInfo.size = length2;
                                        fileInfo.mtime = file3.lastModified();
                                        arrayList.add(fileInfo);
                                        if (arrayList.size() > 400) {
                                            arrayList.sort(new Comparator() { // from class: com.sam.mukarrar.AnalysisEngine.1
                                                @Override // java.util.Comparator
                                                public final int compare(Object obj, Object obj2) {
                                                    return Long.compare(((FileInfo) obj2).size, ((FileInfo) obj).size);
                                                }
                                            });
                                            while (arrayList.size() > 100) {
                                                arrayList.remove(arrayList.size() - 1);
                                            }
                                        }
                                        if (fileInfo.mtime > 0 && fileInfo.mtime < currentTimeMillis) {
                                            result.oldCount++;
                                            result.oldTotal += length2;
                                            arrayList2.add(fileInfo);
                                            if (arrayList2.size() > 600) {
                                                arrayList2.sort(new Comparator() { // from class: com.sam.mukarrar.AnalysisEngine.2
                                                    @Override // java.util.Comparator
                                                    public final int compare(Object obj, Object obj2) {
                                                        return Long.compare(((FileInfo) obj2).size, ((FileInfo) obj).size);
                                                    }
                                                });
                                                while (arrayList2.size() > 150) {
                                                    arrayList2.remove(arrayList2.size() - 1);
                                                }
                                            }
                                        }
                                        long currentTimeMillis2 = System.currentTimeMillis();
                                        if (currentTimeMillis2 - j3 > 300) {
                                            i3 = i6;
                                            str = str3;
                                            listener.onProgress(fileInfo.path, j4, j2);
                                            j3 = currentTimeMillis2;
                                        } else {
                                            i3 = i6;
                                            str = str3;
                                        }
                                        i2 = i3 + 1;
                                        j = j4;
                                    }
                                    i4 = i2 + 1;
                                    listener3 = listener;
                                    analysisEngine = this;
                                    length = i5;
                                    str2 = str;
                                } else {
                                    i = i4;
                                    str = str2;
                                }
                                i2 = i;
                                i4 = i2 + 1;
                                listener3 = listener;
                                analysisEngine = this;
                                length = i5;
                                str2 = str;
                            }
                            analysisEngine = this;
                        }
                    }
                    listener3 = listener;
                    hashSet = hashSet2;
                } catch (Throwable th3) {
                    pending = th3;
                    listener2 = listener;
                }
            }
            listener2 = listener;
            if (pending != null) {
                listener2.onError(pending.getMessage() != null ? pending.getMessage() : pending.toString());
            }
            return;
        }
    }

    public static void save(File file, Result result) throws Exception {
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("scannedAt", result.scannedAt);
        jSONObject.put("totalSize", result.totalSize);
        jSONObject.put("totalFiles", result.totalFiles);
        jSONObject.put("oldTotal", result.oldTotal);
        jSONObject.put("oldCount", result.oldCount);
        JSONArray jSONArray = new JSONArray();
        for (RootInfo rootInfo : result.roots) {
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put("path", rootInfo.path);
            jSONObject2.put("label", rootInfo.label);
            jSONObject2.put("total", rootInfo.total);
            jSONObject2.put("free", rootInfo.free);
            jSONArray.put(jSONObject2);
        }
        jSONObject.put("roots", jSONArray);
        JSONArray jSONArray2 = new JSONArray();
        for (int i = 0; i < CATS.length; i++) {
            JSONObject jSONObject3 = new JSONObject();
            jSONObject3.put("size", result.catSize[i]);
            jSONObject3.put("count", result.catCount[i]);
            jSONArray2.put(jSONObject3);
        }
        jSONObject.put("cats", jSONArray2);
        jSONObject.put("topFiles", filesToJson(result.topFiles));
        jSONObject.put("oldFiles", filesToJson(result.oldFiles));
        JSONArray jSONArray3 = new JSONArray();
        for (FolderInfo folderInfo : result.topFolders) {
            JSONObject jSONObject4 = new JSONObject();
            jSONObject4.put("path", folderInfo.path);
            jSONObject4.put("size", folderInfo.size);
            jSONObject4.put("count", folderInfo.count);
            jSONArray3.put(jSONObject4);
        }
        jSONObject.put("topFolders", jSONArray3);
        FileOutputStream fileOutputStream = new FileOutputStream(file);
        fileOutputStream.write(jSONObject.toString().getBytes(StandardCharsets.UTF_8));
        fileOutputStream.close();
    }

    private static JSONArray filesToJson(List<FileInfo> list) throws Exception {
        JSONArray jSONArray = new JSONArray();
        for (FileInfo fileInfo : list) {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("p", fileInfo.path);
            jSONObject.put("s", fileInfo.size);
            jSONObject.put("m", fileInfo.mtime);
            jSONArray.put(jSONObject);
        }
        return jSONArray;
    }

    public static Result load(File file) throws Exception {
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
        JSONObject jSONObject = new JSONObject(new String(bArr, 0, i, StandardCharsets.UTF_8));
        Result result = new Result();
        result.scannedAt = jSONObject.getLong("scannedAt");
        result.totalSize = jSONObject.getLong("totalSize");
        result.totalFiles = jSONObject.getLong("totalFiles");
        result.oldTotal = jSONObject.getLong("oldTotal");
        result.oldCount = jSONObject.getLong("oldCount");
        JSONArray jSONArray = jSONObject.getJSONArray("roots");
        for (int i2 = 0; i2 < jSONArray.length(); i2++) {
            JSONObject jSONObject2 = jSONArray.getJSONObject(i2);
            RootInfo rootInfo = new RootInfo();
            rootInfo.path = jSONObject2.getString("path");
            rootInfo.label = jSONObject2.getString("label");
            rootInfo.total = jSONObject2.getLong("total");
            rootInfo.free = jSONObject2.getLong("free");
            result.roots.add(rootInfo);
        }
        JSONArray jSONArray2 = jSONObject.getJSONArray("cats");
        for (int i3 = 0; i3 < jSONArray2.length() && i3 < CATS.length; i3++) {
            JSONObject jSONObject3 = jSONArray2.getJSONObject(i3);
            result.catSize[i3] = jSONObject3.getLong("size");
            result.catCount[i3] = jSONObject3.getLong("count");
        }
        result.topFiles = filesFromJson(jSONObject.getJSONArray("topFiles"));
        result.oldFiles = filesFromJson(jSONObject.getJSONArray("oldFiles"));
        JSONArray jSONArray3 = jSONObject.getJSONArray("topFolders");
        for (int i4 = 0; i4 < jSONArray3.length(); i4++) {
            JSONObject jSONObject4 = jSONArray3.getJSONObject(i4);
            FolderInfo folderInfo = new FolderInfo();
            folderInfo.path = jSONObject4.getString("path");
            folderInfo.size = jSONObject4.getLong("size");
            folderInfo.count = jSONObject4.getLong("count");
            result.topFolders.add(folderInfo);
        }
        return result;
    }

    private static List<FileInfo> filesFromJson(JSONArray jSONArray) throws Exception {
        ArrayList arrayList = new ArrayList();
        for (int i = 0; i < jSONArray.length(); i++) {
            JSONObject jSONObject = jSONArray.getJSONObject(i);
            FileInfo fileInfo = new FileInfo();
            fileInfo.path = jSONObject.getString("p");
            fileInfo.size = jSONObject.getLong("s");
            fileInfo.mtime = jSONObject.getLong("m");
            arrayList.add(fileInfo);
        }
        return arrayList;
    }
}
