package com.sam.mukarrar;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Scans a picked document tree through a TreeSource.
 *
 * Everything here goes through document URIs: there is no java.io.File anywhere in this
 * path, because a tree on a USB drive or an SD card has no readable file path.
 *
 * Cost control: group by size first, then a partial hash of the first and last 64 KB of
 * each candidate, then a full SHA-256 only for the files that survived the partial hash.
 * A full hash of everything on a flash drive is slow enough to look like a hang.
 */
public class TreeScanner {

    public interface Listener {
        void onProgress(String phase, String detail, long files, long bytes, int hashed);

        void onDone(List<TreeGroup> groups, long files, long bytes, int unreadable);

        void onError(String message);
    }

    public static final String MSG_GONE = "المكان اللي اختارته بقى مش متاح. لو الفلاشة أو الكارت اتفصل، وصّله تاني وابدا الفحص من جديد.";
    public static final String MSG_CANCELLED = "اتلغى";
    public static final String MSG_UNREADABLE = "مش قادر أقرا المكان اللي اختارته. جرّب تختار المكان تاني.";

    private static final int PART = 65536;
    private static final int FULL_CHUNK = 262144;
    private static final int MAX_DEPTH = 64;

    public volatile boolean cancelled = false;

    private final TreeSource source;
    private final Set<String> exts;
    private final long minSize;

    public TreeScanner(TreeSource source, Set<String> exts, long minSize) {
        this.source = source;
        this.exts = exts;
        this.minSize = minSize <= 0 ? 1 : minSize;
    }

    private static final class Dir {
        String uri;
        String path;
        int depth;
    }

    public void scan(String rootUri, Listener listener) {
        long files = 0;
        long bytes = 0;
        int unreadable = 0;
        try {
            HashMap<Long, List<TreeFile>> bySize = new HashMap<>();
            ArrayDeque<Dir> queue = new ArrayDeque<>();
            HashSet<String> seen = new HashSet<>();
            Dir root = new Dir();
            root.uri = rootUri;
            root.path = "";
            root.depth = 0;
            queue.push(root);
            long lastTick = 0;

            while (!queue.isEmpty()) {
                if (cancelled) {
                    listener.onError(MSG_CANCELLED);
                    return;
                }
                Dir dir = queue.pop();
                if (!seen.add(dir.uri)) {
                    continue;
                }
                List<TreeSource.DocNode> kids;
                try {
                    kids = source.children(dir.uri);
                } catch (Exception e) {
                    if (!source.alive()) {
                        listener.onError(MSG_GONE);
                        return;
                    }
                    if (dir.depth == 0) {
                        listener.onError(MSG_UNREADABLE);
                        return;
                    }
                    unreadable++;
                    continue;
                }
                if (kids == null) {
                    if (!source.alive()) {
                        listener.onError(MSG_GONE);
                        return;
                    }
                    continue;
                }
                for (TreeSource.DocNode node : kids) {
                    if (cancelled) {
                        listener.onError(MSG_CANCELLED);
                        return;
                    }
                    if (node == null) {
                        continue;
                    }
                    if (node.directory) {
                        if (dir.depth + 1 <= MAX_DEPTH) {
                            Dir child = new Dir();
                            child.uri = node.uri;
                            child.path = dir.path.length() == 0 ? node.name : dir.path + "/" + node.name;
                            child.depth = dir.depth + 1;
                            queue.push(child);
                        }
                        continue;
                    }
                    if (node.size <= 0 || node.size < minSize) {
                        continue;
                    }
                    if (exts != null && !matchesExt(node.name)) {
                        continue;
                    }
                    TreeFile f = new TreeFile();
                    f.uri = node.uri;
                    f.name = node.name;
                    f.folder = dir.path;
                    f.size = node.size;
                    List<TreeFile> bucket = bySize.get(node.size);
                    if (bucket == null) {
                        bucket = new ArrayList<>();
                        bySize.put(node.size, bucket);
                    }
                    bucket.add(f);
                    files++;
                    bytes += node.size;
                    long now = System.currentTimeMillis();
                    if (now - lastTick > 300) {
                        lastTick = now;
                        listener.onProgress("بيجمع الملفات…", label(f), files, bytes, 0);
                    }
                }
            }

            int hashed = 0;
            HashMap<String, List<TreeFile>> byPartial = new HashMap<>();
            for (Map.Entry<Long, List<TreeFile>> entry : bySize.entrySet()) {
                List<TreeFile> bucket = entry.getValue();
                if (bucket.size() < 2) {
                    continue;
                }
                for (TreeFile f : bucket) {
                    if (cancelled) {
                        listener.onError(MSG_CANCELLED);
                        return;
                    }
                    String partial = hashPartial(f);
                    hashed++;
                    if (partial == null) {
                        if (!source.alive()) {
                            listener.onError(MSG_GONE);
                            return;
                        }
                        unreadable++;
                        continue;
                    }
                    String key = f.size + ":" + partial;
                    List<TreeFile> group = byPartial.get(key);
                    if (group == null) {
                        group = new ArrayList<>();
                        byPartial.put(key, group);
                    }
                    group.add(f);
                    if (hashed % 20 == 0) {
                        listener.onProgress("بيقارن الملفات المتشابهة…", label(f), files, bytes, hashed);
                    }
                }
            }

            HashMap<String, List<TreeFile>> byFull = new HashMap<>();
            for (List<TreeFile> group : byPartial.values()) {
                if (group.size() < 2) {
                    continue;
                }
                for (TreeFile f : group) {
                    if (cancelled) {
                        listener.onError(MSG_CANCELLED);
                        return;
                    }
                    String full = hashFull(f);
                    if (full == null) {
                        if (!source.alive()) {
                            listener.onError(MSG_GONE);
                            return;
                        }
                        unreadable++;
                        continue;
                    }
                    List<TreeFile> done = byFull.get(full);
                    if (done == null) {
                        done = new ArrayList<>();
                        byFull.put(full, done);
                    }
                    done.add(f);
                    listener.onProgress("بيتأكد من التطابق الكامل…", label(f), files, bytes, hashed);
                }
            }

            ArrayList<TreeGroup> groups = new ArrayList<>();
            for (Map.Entry<String, List<TreeFile>> entry : byFull.entrySet()) {
                List<TreeFile> list = entry.getValue();
                if (list.size() < 2) {
                    continue;
                }
                TreeGroup g = new TreeGroup();
                g.hash = entry.getKey();
                g.files = list;
                g.size = list.get(0).size;
                list.sort(new Comparator<TreeFile>() {
                    @Override
                    public int compare(TreeFile a, TreeFile b) {
                        int c = a.folder.compareTo(b.folder);
                        return c != 0 ? c : a.name.compareTo(b.name);
                    }
                });
                groups.add(g);
            }
            groups.sort(new Comparator<TreeGroup>() {
                @Override
                public int compare(TreeGroup a, TreeGroup b) {
                    return Long.compare(b.wasted(), a.wasted());
                }
            });
            listener.onDone(groups, files, bytes, unreadable);
        } catch (Throwable t) {
            if (!source.alive()) {
                listener.onError(MSG_GONE);
            } else {
                String message = t.getMessage();
                listener.onError(message != null && message.length() > 0 ? message : "حصل خطأ وأنا بفحص المكان. جرّب تاني.");
            }
        }
    }

    private boolean matchesExt(String name) {
        int dot = name.lastIndexOf(46);
        if (dot < 0 || dot == name.length() - 1) {
            return false;
        }
        return exts.contains(name.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    private static String label(TreeFile f) {
        return f.folder.length() == 0 ? f.name : f.folder + "/" + f.name;
    }

    private String hashPartial(TreeFile f) {
        InputStream in = null;
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            in = source.open(f.uri);
            if (in == null) {
                return null;
            }
            byte[] buf = new byte[PART];
            int read = fill(in, buf, PART);
            if (read > 0) {
                md.update(buf, 0, read);
            }
            if (f.size > PART) {
                long skip = f.size - PART;
                while (skip > 0) {
                    long s = in.skip(skip);
                    if (s <= 0) {
                        if (in.read() < 0) {
                            break;
                        }
                        skip--;
                    } else {
                        skip -= s;
                    }
                }
                int tail = fill(in, buf, PART);
                if (tail > 0) {
                    md.update(buf, 0, tail);
                }
            }
            return hex(md.digest());
        } catch (Exception e) {
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private String hashFull(TreeFile f) {
        InputStream in = null;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            in = source.open(f.uri);
            if (in == null) {
                return null;
            }
            byte[] buf = new byte[FULL_CHUNK];
            while (true) {
                int read = in.read(buf);
                if (read <= 0) {
                    break;
                }
                md.update(buf, 0, read);
            }
            return hex(md.digest());
        } catch (Exception e) {
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static int fill(InputStream in, byte[] buf, int want) throws Exception {
        int total = 0;
        while (total < want) {
            int read = in.read(buf, total, want - total);
            if (read <= 0) {
                break;
            }
            total += read;
        }
        return total;
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
