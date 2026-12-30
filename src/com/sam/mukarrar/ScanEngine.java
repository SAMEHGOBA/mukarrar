package com.sam.mukarrar;

import com.sam.mukarrar.Models;
import java.io.File;
import java.io.FileInputStream;
import java.io.RandomAccessFile;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/* loaded from: classes.dex */
public class ScanEngine {
    public volatile boolean cancelled = false;
    public static final String[] IMG = {"jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "dng"};
    public static final String[] VID = {"mp4", "mkv", "avi", "mov", "webm", "3gp", "flv", "wmv", "ts", "m4v", "mpg", "mpeg"};
    public static final String[] AUD = {"mp3", "m4a", "aac", "flac", "ogg", "opus", "wav", "amr", "wma"};
    public static final String[] DOC = {"pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "epub", "csv"};

    /* loaded from: classes.dex */
    public interface Listener {
        void onDone(List<Models.DupGroup> list, long j, long j2);

        void onError(String str);

        void onProgress(String str, String str2, long j, long j2, int i);
    }

    public static Set<String> extSet(String[] strArr) {
        return new HashSet(Arrays.asList(strArr));
    }

    public static List<File> storageRoots() {
        ArrayList arrayList = new ArrayList();
        File[] listFiles = new File("/storage").listFiles();
        if (listFiles != null) {
            for (File file : listFiles) {
                String name = file.getName();
                if (!name.equals("self") && !name.equals("emulated") && file.isDirectory() && file.canRead()) {
                    arrayList.add(file);
                }
            }
        }
        File file2 = new File("/storage/emulated/0");
        if (file2.isDirectory()) {
            arrayList.add(file2);
        }
        if (arrayList.isEmpty()) {
            arrayList.add(new File("/sdcard"));
        }
        return arrayList;
    }

    public void scan(Set<String> set, long j, Listener listener) {
        String absolutePath;
        ArrayDeque arrayDeque;
        HashSet hashSet;
        long[] jArr;
        HashMap hashMap;
        long[] jArr2;
        File[] fileArr;
        int i;
        int i2;
        String str;
        ArrayDeque arrayDeque2;
        HashSet hashSet2;
        long[] jArr3;
        HashMap hashMap2;
        long[] jArr4;
        String name;
        int lastIndexOf;
        int i3 = 0;
        long j2 = 0;
        long[] jArr5 = {0};
        long[] jArr6 = {0};
        long[] jArr7 = {0};
        try {
            HashMap hashMap3 = new HashMap();
            ArrayDeque arrayDeque3 = new ArrayDeque();
            Iterator<File> it = storageRoots().iterator();
            while (it.hasNext()) {
                arrayDeque3.push(it.next());
            }
            HashSet hashSet3 = new HashSet();
            while (true) {
                String str2 = "اتلغى";
                if (!arrayDeque3.isEmpty()) {
                    if (this.cancelled) {
                        listener.onError("اتلغى");
                        return;
                    }
                    File file = (File) arrayDeque3.pop();
                    try {
                        absolutePath = file.getCanonicalPath();
                    } catch (Exception e) {
                        absolutePath = file.getAbsolutePath();
                    }
                    if (!hashSet3.add(absolutePath)) {
                        arrayDeque = arrayDeque3;
                        hashSet = hashSet3;
                        jArr = jArr7;
                        hashMap = hashMap3;
                        jArr2 = jArr6;
                    } else {
                        try {
                            fileArr = file.listFiles();
                        } catch (Exception e2) {
                            fileArr = null;
                        }
                        if (fileArr == null) {
                            continue;
                        } else {
                            int length = fileArr.length;
                            int i4 = i3;
                            while (i4 < length) {
                                File file2 = fileArr[i4];
                                if (this.cancelled) {
                                    listener.onError(str2);
                                    return;
                                }
                                if (file2.isDirectory()) {
                                    arrayDeque3.push(file2);
                                    i = i4;
                                    i2 = length;
                                    str = str2;
                                    arrayDeque2 = arrayDeque3;
                                    hashSet2 = hashSet3;
                                    jArr3 = jArr7;
                                    hashMap2 = hashMap3;
                                    jArr4 = jArr6;
                                } else if (file2.isFile()) {
                                    long length2 = file2.length();
                                    if (length2 < j) {
                                        i = i4;
                                        i2 = length;
                                        str = str2;
                                        arrayDeque2 = arrayDeque3;
                                        hashSet2 = hashSet3;
                                        jArr3 = jArr7;
                                        hashMap2 = hashMap3;
                                        jArr4 = jArr6;
                                    } else if (length2 == j2) {
                                        i = i4;
                                        i2 = length;
                                        str = str2;
                                        arrayDeque2 = arrayDeque3;
                                        hashSet2 = hashSet3;
                                        jArr3 = jArr7;
                                        hashMap2 = hashMap3;
                                        jArr4 = jArr6;
                                    } else {
                                        if (set != null && (lastIndexOf = (name = file2.getName()).lastIndexOf(46)) >= 0) {
                                            set.contains(name.substring(lastIndexOf + 1).toLowerCase());
                                        }
                                        ((List) hashMap3.computeIfAbsent(Long.valueOf(length2), new Function() { // from class: com.sam.mukarrar.ScanEngine.1
                                            @Override // java.util.function.Function
                                            public final Object apply(Object obj) {
                                                return ScanEngine.lambda$scan$0((Long) obj);
                                            }
                                        })).add(file2.getAbsolutePath());
                                        jArr5[0] = jArr5[0] + 1;
                                        jArr6[0] = jArr6[0] + length2;
                                        long currentTimeMillis = System.currentTimeMillis();
                                        if (currentTimeMillis - jArr7[0] > 300) {
                                            jArr7[0] = currentTimeMillis;
                                            i = i4;
                                            i2 = length;
                                            str = str2;
                                            arrayDeque2 = arrayDeque3;
                                            hashSet2 = hashSet3;
                                            jArr3 = jArr7;
                                            hashMap2 = hashMap3;
                                            jArr4 = jArr6;
                                            listener.onProgress("بيجمع الملفات…", file2.getAbsolutePath(), jArr5[0], jArr6[0], 0);
                                        } else {
                                            i = i4;
                                            i2 = length;
                                            str = str2;
                                            arrayDeque2 = arrayDeque3;
                                            hashSet2 = hashSet3;
                                            jArr3 = jArr7;
                                            hashMap2 = hashMap3;
                                            jArr4 = jArr6;
                                        }
                                    }
                                } else {
                                    i = i4;
                                    i2 = length;
                                    str = str2;
                                    arrayDeque2 = arrayDeque3;
                                    hashSet2 = hashSet3;
                                    jArr3 = jArr7;
                                    hashMap2 = hashMap3;
                                    jArr4 = jArr6;
                                }
                                i4 = i + 1;
                                arrayDeque3 = arrayDeque2;
                                str2 = str;
                                jArr7 = jArr3;
                                hashMap3 = hashMap2;
                                jArr6 = jArr4;
                                length = i2;
                                hashSet3 = hashSet2;
                                j2 = 0;
                            }
                            arrayDeque = arrayDeque3;
                            hashSet = hashSet3;
                            jArr = jArr7;
                            hashMap = hashMap3;
                            jArr2 = jArr6;
                        }
                    }
                    arrayDeque3 = arrayDeque;
                    jArr7 = jArr;
                    hashMap3 = hashMap;
                    jArr6 = jArr2;
                    hashSet3 = hashSet;
                    i3 = 0;
                    j2 = 0;
                } else {
                    long[] jArr8 = jArr6;
                    ArrayList arrayList = new ArrayList();
                    for (Object o3 : new ArrayList(hashMap3.values())) {
                        List list = (List) o3;
                        if (list.size() > 1) {
                            arrayList.add(list);
                        }
                    }
                    HashMap hashMap4 = new HashMap();
                    Iterator it2 = arrayList.iterator();
                    int i5 = 0;
                    while (it2.hasNext()) {
                        for (String str3 : (List<String>) it2.next()) {
                            if (this.cancelled) {
                                listener.onError("اتلغى");
                                return;
                            }
                            String partialHash = partialHash(str3);
                            i5++;
                            if (partialHash != null) {
                                ((List) hashMap4.computeIfAbsent(new File(str3).length() + ":" + partialHash, new Function() { // from class: com.sam.mukarrar.ScanEngine.2
                                    @Override // java.util.function.Function
                                    public final Object apply(Object obj) {
                                        return ScanEngine.lambda$scan$1((String) obj);
                                    }
                                })).add(str3);
                                if (i5 % 20 == 0) {
                                    listener.onProgress("بيقارن الملفات المتشابهة…", str3, jArr5[0], jArr8[0], i5);
                                }
                            }
                        }
                    }
                    HashMap hashMap5 = new HashMap();
                    for (Object o4 : new ArrayList(hashMap4.values())) {
                        List<String> list2 = (List<String>) o4;
                        if (list2.size() >= 2) {
                            for (String str4 : list2) {
                                if (this.cancelled) {
                                    listener.onError("اتلغى");
                                    return;
                                }
                                String fullHash = fullHash(str4);
                                if (fullHash != null) {
                                    ((List) hashMap5.computeIfAbsent(fullHash, new Function() { // from class: com.sam.mukarrar.ScanEngine.3
                                        @Override // java.util.function.Function
                                        public final Object apply(Object obj) {
                                            return ScanEngine.lambda$scan$2((String) obj);
                                        }
                                    })).add(str4);
                                    listener.onProgress("بيتأكد من التطابق الكامل…", str4, jArr5[0], jArr8[0], i5);
                                }
                            }
                        }
                    }
                    ArrayList arrayList2 = new ArrayList();
                    for (Object o5 : new ArrayList(hashMap5.entrySet())) {
                        Map.Entry entry = (Map.Entry) o5;
                        if (((List) entry.getValue()).size() >= 2) {
                            Models.DupGroup dupGroup = new Models.DupGroup();
                            dupGroup.hash = (String) entry.getKey();
                            for (String str5 : (List<String>) entry.getValue()) {
                                dupGroup.files.add(new Models.FileItem(str5, new File(str5).length()));
                            }
                            dupGroup.size = dupGroup.files.get(0).size;
                            dupGroup.files.sort(Comparator.comparing(new Function() { // from class: com.sam.mukarrar.ScanEngine.4
                                @Override // java.util.function.Function
                                public final Object apply(Object obj) {
                                    return ((Models.FileItem) obj).path;
                                }
                            }));
                            arrayList2.add(dupGroup);
                        }
                    }
                    arrayList2.sort(new Comparator() { // from class: com.sam.mukarrar.ScanEngine.5
                        @Override // java.util.Comparator
                        public final int compare(Object obj, Object obj2) {
                            return Long.compare(((Models.DupGroup) obj2).wasted(), ((Models.DupGroup) obj).wasted());
                        }
                    });
                    listener.onDone(arrayList2, jArr5[0], jArr8[0]);
                    return;
                }
            }
        } catch (Throwable th) {
            listener.onError(th.getMessage() != null ? th.getMessage() : th.toString());
        }
    }

    public static List lambda$scan$0(Long l) {
        return new ArrayList();
    }

    public static List lambda$scan$1(String str) {
        return new ArrayList();
    }

    public static List lambda$scan$2(String str) {
        return new ArrayList();
    }

    private static String hex(byte[] bArr) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bArr) {
            sb.append(String.format("%02x", Byte.valueOf(b)));
        }
        return sb.toString();
    }

    private static String partialHash(String str) {
        try {
            File file = new File(str);
            long length = file.length();
            MessageDigest messageDigest = MessageDigest.getInstance("MD5");
            byte[] bArr = new byte[65536];
            RandomAccessFile randomAccessFile = new RandomAccessFile(file, "r");
            int read = randomAccessFile.read(bArr);
            if (read > 0) {
                messageDigest.update(bArr, 0, read);
            }
            if (length > 65536) {
                randomAccessFile.seek(length - 65536);
                int read2 = randomAccessFile.read(bArr);
                if (read2 > 0) {
                    messageDigest.update(bArr, 0, read2);
                }
            }
            randomAccessFile.close();
            return hex(messageDigest.digest());
        } catch (Exception e) {
            return null;
        }
    }

    private static String fullHash(String str) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            FileInputStream fileInputStream = new FileInputStream(str);
            byte[] bArr = new byte[1048576];
            while (true) {
                int read = fileInputStream.read(bArr);
                if (read <= 0) {
                    fileInputStream.close();
                    return hex(messageDigest.digest());
                }
                messageDigest.update(bArr, 0, read);
            }
        } catch (Exception e) {
            return null;
        }
    }
}
