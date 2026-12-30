package com.sam.mukarrar;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class BinStore {

    /* loaded from: classes.dex */
    public static class BinEntry {
        public String binPath;
        public String id;
        public String origPath;
        public long size;
        public long time;
    }

    private static File binDirFor(String str) {
        File file = null;
        for (File file2 : ScanEngine.storageRoots()) {
            try {
                String canonicalPath = file2.getCanonicalPath();
                String canonicalPath2 = new File(str).getCanonicalPath();
                if (canonicalPath2.startsWith(canonicalPath + File.separator) || canonicalPath2.equals(canonicalPath)) {
                    if (file == null || canonicalPath.length() > file.getAbsolutePath().length()) {
                        file = file2;
                    }
                }
            } catch (Exception e) {
            }
        }
        if (file == null) {
            file = new File("/storage/emulated/0");
        }
        File file3 = new File(file, ".mukarrar_bin");
        if (!file3.exists()) {
            file3.mkdirs();
        }
        File file4 = new File(file3, ".nomedia");
        if (!file4.exists()) {
            try {
                file4.createNewFile();
            } catch (Exception e2) {
            }
        }
        return file3;
    }

    private static File indexFile(File file) {
        return new File(file, "index.json");
    }

    public static List<BinEntry> list() {
        ArrayList arrayList = new ArrayList();
        Iterator<File> it = ScanEngine.storageRoots().iterator();
        while (it.hasNext()) {
            File file = new File(it.next(), ".mukarrar_bin");
            if (file.isDirectory()) {
                try {
                    File indexFile = indexFile(file);
                    if (indexFile.exists()) {
                        FileInputStream fileInputStream = new FileInputStream(indexFile);
                        int length = (int) indexFile.length();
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
                        for (int i2 = 0; i2 < jSONArray.length(); i2++) {
                            JSONObject jSONObject = jSONArray.getJSONObject(i2);
                            BinEntry binEntry = new BinEntry();
                            binEntry.id = jSONObject.getString("id");
                            binEntry.origPath = jSONObject.getString("orig");
                            binEntry.binPath = jSONObject.getString("bin");
                            binEntry.size = jSONObject.getLong("size");
                            binEntry.time = jSONObject.getLong("time");
                            if (new File(binEntry.binPath).exists()) {
                                arrayList.add(binEntry);
                            }
                        }
                    }
                } catch (Exception e) {
                }
            }
        }
        arrayList.sort(new Comparator() { // from class: com.sam.mukarrar.BinStore.1
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Long.compare(((BinEntry) obj2).time, ((BinEntry) obj).time);
            }
        });
        return arrayList;
    }

    private static List<BinEntry> listIn(File file) {
        List<BinEntry> list = list();
        ArrayList arrayList = new ArrayList();
        String absolutePath = file.getAbsolutePath();
        for (BinEntry binEntry : list) {
            if (binEntry.binPath.startsWith(absolutePath)) {
                arrayList.add(binEntry);
            }
        }
        return arrayList;
    }

    private static void saveIndex(File file, List<BinEntry> list) {
        try {
            JSONArray jSONArray = new JSONArray();
            for (BinEntry binEntry : list) {
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("id", binEntry.id);
                jSONObject.put("orig", binEntry.origPath);
                jSONObject.put("bin", binEntry.binPath);
                jSONObject.put("size", binEntry.size);
                jSONObject.put("time", binEntry.time);
                jSONArray.put(jSONObject);
            }
            FileOutputStream fileOutputStream = new FileOutputStream(indexFile(file));
            fileOutputStream.write(jSONArray.toString().getBytes(StandardCharsets.UTF_8));
            fileOutputStream.close();
        } catch (Exception e) {
        }
    }

    public static synchronized BinEntry moveToBin(String str) {
        synchronized (BinStore.class) {
            synchronized (BinStore.class) {
                File file = new File(str);
                if (!file.exists()) {
                    return null;
                }
                File binDirFor = binDirFor(str);
                if (!binDirFor.isDirectory()) {
                    return null;
                }
                String str2 = System.currentTimeMillis() + "_" + ((int) (Math.random() * 1000000.0d));
                File file2 = new File(binDirFor, str2);
                boolean renameTo = file.renameTo(file2);
                if (!renameTo) {
                    try {
                        FileInputStream fileInputStream = new FileInputStream(file);
                        FileOutputStream fileOutputStream = new FileOutputStream(file2);
                        byte[] bArr = new byte[1048576];
                        while (true) {
                            int read = fileInputStream.read(bArr);
                            if (read <= 0) {
                                break;
                            }
                            fileOutputStream.write(bArr, 0, read);
                        }
                        fileInputStream.close();
                        fileOutputStream.close();
                        renameTo = file.delete();
                        if (!renameTo) {
                            file2.delete();
                        }
                    } catch (Exception e) {
                        file2.delete();
                        return null;
                    }
                }
                if (!renameTo) {
                    return null;
                }
                BinEntry binEntry = new BinEntry();
                binEntry.id = str2;
                binEntry.origPath = str;
                binEntry.binPath = file2.getAbsolutePath();
                binEntry.size = file2.length();
                binEntry.time = System.currentTimeMillis();
                List<BinEntry> listIn = listIn(binDirFor);
                listIn.add(binEntry);
                saveIndex(binDirFor, listIn);
                return binEntry;
            }
        }
    }

    public static synchronized String restore(BinEntry binEntry) {
        synchronized (BinStore.class) {
            synchronized (BinStore.class) {
                File file = new File(binEntry.binPath);
                if (!file.exists()) {
                    removeEntry(binEntry);
                    return null;
                }
                File file2 = new File(binEntry.origPath);
                if (file2.exists()) {
                    file2 = altName(file2);
                }
                File parentFile = file2.getParentFile();
                if (parentFile != null && !parentFile.exists()) {
                    parentFile.mkdirs();
                }
                boolean renameTo = file.renameTo(file2);
                if (!renameTo) {
                    try {
                        FileInputStream fileInputStream = new FileInputStream(file);
                        FileOutputStream fileOutputStream = new FileOutputStream(file2);
                        byte[] bArr = new byte[1048576];
                        while (true) {
                            int read = fileInputStream.read(bArr);
                            if (read <= 0) {
                                break;
                            }
                            fileOutputStream.write(bArr, 0, read);
                        }
                        fileInputStream.close();
                        fileOutputStream.close();
                        renameTo = file.delete();
                    } catch (Exception e) {
                        return null;
                    }
                }
                if (!renameTo) {
                    return null;
                }
                removeEntry(binEntry);
                return file2.getAbsolutePath();
            }
        }
    }

    private static File altName(File file) {
        String str;
        String name = file.getName();
        int lastIndexOf = name.lastIndexOf(46);
        if (lastIndexOf <= 0) {
            str = "";
        } else {
            String substring = name.substring(0, lastIndexOf);
            str = name.substring(lastIndexOf);
            name = substring;
        }
        File parentFile = file.getParentFile();
        for (int i = 1; i < 1000; i++) {
            File file2 = new File(parentFile, name + " (" + i + ")" + str);
            if (!file2.exists()) {
                return file2;
            }
        }
        return file;
    }

    /* JADX WARN: Removed duplicated region for block: B:11:0x001c A[Catch: all -> 0x0021, TRY_LEAVE, TryCatch #0 {, blocks: (B:4:0x0003, B:6:0x0010, B:11:0x001c), top: B:3:0x0003 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static synchronized boolean deletePermanent(com.sam.mukarrar.BinStore.BinEntry r3) {
        /*
            java.lang.Class<com.sam.mukarrar.BinStore> r0 = com.sam.mukarrar.BinStore.class
            monitor-enter(r0)
            java.io.File r1 = new java.io.File     // Catch: java.lang.Throwable -> L21
            java.lang.String r2 = r3.binPath     // Catch: java.lang.Throwable -> L21
            r1.<init>(r2)     // Catch: java.lang.Throwable -> L21
            boolean r2 = r1.exists()     // Catch: java.lang.Throwable -> L21
            if (r2 == 0) goto L19
            boolean r1 = r1.delete()     // Catch: java.lang.Throwable -> L21
            if (r1 == 0) goto L17
            goto L19
        L17:
            r1 = 0
            goto L1a
        L19:
            r1 = 1
        L1a:
            if (r1 == 0) goto L1f
            removeEntry(r3)     // Catch: java.lang.Throwable -> L21
        L1f:
            monitor-exit(r0)
            return r1
        L21:
            r3 = move-exception
            monitor-exit(r0)
            throw r3
        */
        throw new UnsupportedOperationException("Method not decompiled: com.sam.mukarrar.BinStore.deletePermanent(com.sam.mukarrar.BinStore$BinEntry):boolean");
    }

    private static void removeEntry(BinEntry binEntry) {
        File parentFile = new File(binEntry.binPath).getParentFile();
        if (parentFile == null) {
            return;
        }
        List<BinEntry> listIn = listIn(parentFile);
        for (int size = listIn.size() - 1; size >= 0; size--) {
            BinEntry binEntry2 = listIn.get(size);
            if (binEntry2.id != null && binEntry2.id.equals(binEntry.id)) {
                listIn.remove(size);
            }
        }
        saveIndex(parentFile, listIn);
    }
}
