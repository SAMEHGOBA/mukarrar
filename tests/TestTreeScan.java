package com.sam.mukarrar;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Runs the real tree-scan core (TreeScanner, TreeDeleter) on a plain JVM against a fake
 * document tree, so the document-URI path, the hash ladder, the unplugged-drive stop and
 * the delete loop are exercised without an Android device.
 */
public class TestTreeScan {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        testDuplicateGroupThroughUris();
        testHashLadderStopsAtPartial();
        testIdenticalFilesReachFullHash();
        testDriveUnpluggedMidScan();
        testDeleteReportsPerFileFailure();
        testCancelStopsScan();
        testUnreadableFileIsSkipped();
        testDocUriShapes();
        System.out.println();
        System.out.println("PASSED " + passed + " / FAILED " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ---------------------------------------------------------------- tests

    private static void testDuplicateGroupThroughUris() throws Exception {
        File root = tempDir("dup");
        write(root, "a/one.txt", repeat('A', 4000));
        write(root, "b/copy.txt", repeat('A', 4000));
        write(root, "b/other.txt", repeat('B', 4000));
        write(root, "c/small.txt", repeat('C', 900));

        FakeTree tree = new FakeTree(root);
        final List<TreeGroup> got = new ArrayList<>();
        final List<String> errors = new ArrayList<>();
        TreeScanner scanner = new TreeScanner(tree, null, 1);
        scanner.scan(tree.rootUri(), listener(got, errors, new int[2]));

        check("duplicate: one group", got.size() == 1, "groups=" + got.size() + " errors=" + errors);
        if (got.size() == 1) {
            TreeGroup g = got.get(0);
            check("duplicate: two files", g.files.size() == 2, "files=" + g.files.size());
            check("duplicate: size", g.size == 4000, "size=" + g.size);
            check("duplicate: wasted", g.wasted() == 4000, "wasted=" + g.wasted());
            boolean allUris = true;
            for (TreeFile f : g.files) {
                if (!f.uri.startsWith("content://fake/tree/ROOT1/document/")) {
                    allUris = false;
                }
            }
            check("duplicate: identity is a document uri, not a path", allUris, uris(g));
            check("duplicate: folder recorded", folders(g).contains("a") && folders(g).contains("b"), folders(g));
        }
        check("duplicate: no errors", errors.isEmpty(), errors.toString());
    }

    private static void testHashLadderStopsAtPartial() throws Exception {
        File root = tempDir("ladder");
        write(root, "x1.bin", repeat('1', 2000000));
        write(root, "x2.bin", repeat('2', 2000000));
        write(root, "x3.bin", repeat('3', 2000000));
        write(root, "y.bin", repeat('4', 1000));

        FakeTree tree = new FakeTree(root);
        final List<TreeGroup> got = new ArrayList<>();
        final List<String> errors = new ArrayList<>();
        new TreeScanner(tree, null, 1).scan(tree.rootUri(), listener(got, errors, new int[2]));

        check("ladder: no false group", got.isEmpty(), "groups=" + got.size());
        check("ladder: only same-size files hashed (3)", tree.opens == 3, "opens=" + tree.opens);
        long full = 3L * 2000000L;
        check("ladder: read far less than the whole tree (" + tree.bytesRead + " of " + full + ")",
                tree.bytesRead < full / 4, "bytesRead=" + tree.bytesRead);
    }

    private static void testIdenticalFilesReachFullHash() throws Exception {
        File root = tempDir("full");
        byte[] payload = new byte[2000000];
        for (int i = 0; i < payload.length; i++) {
            payload[i] = (byte) (i * 31 % 251);
        }
        write(root, "p/one.bin", payload);
        write(root, "q/two.bin", payload);

        FakeTree tree = new FakeTree(root);
        final List<TreeGroup> got = new ArrayList<>();
        final List<String> errors = new ArrayList<>();
        new TreeScanner(tree, null, 1).scan(tree.rootUri(), listener(got, errors, new int[2]));

        check("full: group found", got.size() == 1, "groups=" + got.size() + " errors=" + errors);
        check("full: two opens per file (partial then full)", tree.opens == 4, "opens=" + tree.opens);
        check("full: hash is sha-256 hex", got.size() == 1 && got.get(0).hash.length() == 64,
                got.isEmpty() ? "" : got.get(0).hash);
    }

    private static void testDriveUnpluggedMidScan() throws Exception {
        File root = tempDir("unplug");
        for (int i = 0; i < 6; i++) {
            write(root, "d" + i + "/f" + i + ".txt", repeat((char) ('a' + i), 3000));
        }
        FakeTree tree = new FakeTree(root);
        tree.unplugAfterChildren = 2;
        final List<TreeGroup> got = new ArrayList<>();
        final List<String> errors = new ArrayList<>();
        new TreeScanner(tree, null, 1).scan(tree.rootUri(), listener(got, errors, new int[2]));

        check("unplug: stops with the plain Arabic line", errors.size() == 1 && TreeScanner.MSG_GONE.equals(errors.get(0)),
                errors.toString());
        check("unplug: no results reported", got.isEmpty(), "groups=" + got.size());
        check("unplug: nothing thrown out of scan", true, "");
    }

    private static void testDeleteReportsPerFileFailure() throws Exception {
        File root = tempDir("delete");
        write(root, "one.txt", repeat('A', 1200));
        write(root, "two.txt", repeat('A', 1200));
        write(root, "three.txt", repeat('A', 1200));

        FakeTree tree = new FakeTree(root);
        List<TreeFile> all = tree.allFiles();
        check("delete: three files listed", all.size() == 3, "files=" + all.size());
        tree.deleteFails.add(all.get(1).uri);

        TreeDeleter.Outcome outcome = TreeDeleter.delete(tree, all);
        check("delete: two deleted", outcome.deleted == 2, "deleted=" + outcome.deleted);
        check("delete: one failure", outcome.failures.size() == 1, "failures=" + outcome.failures.size());
        if (outcome.failures.size() == 1) {
            TreeDeleter.Failure f = outcome.failures.get(0);
            check("delete: failure names the file", "two.txt".equals(f.name), "name=" + f.name);
            check("delete: failure carries a reason", f.reason != null && f.reason.length() > 0, "reason=" + f.reason);
        }
        check("delete: the other two really went", tree.deleted.size() == 2, "deletedUris=" + tree.deleted);
    }

    private static void testCancelStopsScan() throws Exception {
        File root = tempDir("cancel");
        write(root, "a.txt", repeat('A', 500));
        write(root, "b.txt", repeat('A', 500));
        FakeTree tree = new FakeTree(root);
        TreeScanner scanner = new TreeScanner(tree, null, 1);
        scanner.cancelled = true;
        final List<TreeGroup> got = new ArrayList<>();
        final List<String> errors = new ArrayList<>();
        scanner.scan(tree.rootUri(), listener(got, errors, new int[2]));
        check("cancel: reports cancelled", errors.size() == 1 && TreeScanner.MSG_CANCELLED.equals(errors.get(0)), errors.toString());
    }

    private static void testUnreadableFileIsSkipped() throws Exception {
        File root = tempDir("unreadable");
        write(root, "a.txt", repeat('A', 5000));
        write(root, "b.txt", repeat('A', 5000));
        write(root, "c.txt", repeat('A', 5000));
        FakeTree tree = new FakeTree(root);
        List<TreeFile> all = tree.allFiles();
        tree.openFails.add(all.get(2).uri);
        final List<TreeGroup> got = new ArrayList<>();
        final List<String> errors = new ArrayList<>();
        int[] counters = new int[2];
        new TreeScanner(tree, null, 1).scan(tree.rootUri(), listener(got, errors, counters));
        check("unreadable: scan finishes", errors.isEmpty(), errors.toString());
        check("unreadable: remaining pair still grouped", got.size() == 1 && got.get(0).files.size() == 2,
                "groups=" + got.size());
        check("unreadable: counted", counters[1] >= 1, "unreadable=" + counters[1]);
    }

    private static void testDocUriShapes() {
        check("uris: tree root recognised", DocUris.isTreeRoot("content://com.android.externalstorage.documents/tree/1A2B-3C4D"), "");
        check("uris: tree root with trailing slash", DocUris.isTreeRoot("content://auth/tree/primary%3A/"), "");
        check("uris: document inside a tree is not a root",
                !DocUris.isTreeRoot("content://auth/tree/1A2B-3C4D/document/1A2B-3C4D%3Aphoto.jpg"), "");
        check("uris: plain document uri is not a root",
                !DocUris.isTreeRoot("content://auth/document/primary%3ADownload"), "");
        check("uris: null is not a root", !DocUris.isTreeRoot(null), "");
    }

    // ---------------------------------------------------------------- helpers

    private static TreeScanner.Listener listener(final List<TreeGroup> groups, final List<String> errors, final int[] counters) {
        return new TreeScanner.Listener() {
            @Override
            public void onProgress(String phase, String detail, long files, long bytes, int hashed) {
            }

            @Override
            public void onDone(List<TreeGroup> result, long files, long bytes, int unreadable) {
                groups.addAll(result);
                counters[0] = (int) files;
                counters[1] = unreadable;
            }

            @Override
            public void onError(String message) {
                errors.add(message);
            }
        };
    }

    private static String uris(TreeGroup g) {
        StringBuilder sb = new StringBuilder();
        for (TreeFile f : g.files) {
            sb.append(f.uri).append(' ');
        }
        return sb.toString();
    }

    private static String folders(TreeGroup g) {
        StringBuilder sb = new StringBuilder();
        for (TreeFile f : g.files) {
            sb.append(f.folder).append(' ');
        }
        return sb.toString();
    }

    private static File tempDir(String name) throws IOException {
        File dir = Files.createTempDirectory("mukarrar-" + name).toFile();
        return dir;
    }

    private static byte[] repeat(char c, int count) {
        byte[] bytes = new byte[count];
        for (int i = 0; i < count; i++) {
            bytes[i] = (byte) c;
        }
        return bytes;
    }

    private static void write(File root, String path, byte[] content) throws IOException {
        File file = new File(root, path);
        file.getParentFile().mkdirs();
        OutputStream out = new FileOutputStream(file);
        try {
            out.write(content);
        } finally {
            out.close();
        }
    }

    private static void check(String name, boolean ok, String detail) {
        if (ok) {
            passed++;
            System.out.println("ok   " + name);
        } else {
            failed++;
            System.out.println("FAIL " + name + "  [" + detail + "]");
        }
    }

    /** Document tree over a temp directory. Every node is addressed by a content:// uri. */
    static class FakeTree implements TreeSource {
        private static final String ROOT = "content://fake/tree/ROOT1";
        private final File root;
        private final Map<String, File> nodes = new LinkedHashMap<>();
        private final Map<String, List<String>> dirs = new LinkedHashMap<>();
        private final Map<String, String> names = new LinkedHashMap<>();
        private final Map<String, Long> sizes = new LinkedHashMap<>();

        boolean plugged = true;
        int unplugAfterChildren = -1;
        int childrenCalls = 0;
        int opens = 0;
        long bytesRead = 0;
        final Set<String> deleteFails = new HashSet<>();
        final Set<String> openFails = new HashSet<>();
        final List<String> deleted = new ArrayList<>();

        FakeTree(File root) {
            this.root = root;
            index(root);
            dirs.put(ROOT, childrenOf(root));
            names.put(ROOT, "root");
        }

        String rootUri() {
            return ROOT;
        }

        private void index(File dir) {
            for (File child : dir.listFiles()) {
                String uri = uriFor(child);
                nodes.put(uri, child);
                names.put(uri, child.getName());
                if (child.isDirectory()) {
                    index(child);
                    dirs.put(uri, childrenOf(child));
                } else {
                    sizes.put(uri, child.length());
                }
            }
        }

        /** Same shape as a real tree: root is .../tree/<id>, documents are .../tree/<id>/document/<id>. */
        private String uriFor(File file) {
            String rel = root.toURI().relativize(file.toURI()).getPath();
            while (rel.endsWith("/")) {
                rel = rel.substring(0, rel.length() - 1);
            }
            return ROOT + "/document/" + rel.replace("/", "%2F");
        }

        private List<String> childrenOf(File dir) {
            List<String> out = new ArrayList<>();
            for (File child : dir.listFiles()) {
                out.add(child.getAbsolutePath());
            }
            return out;
        }

        List<TreeFile> allFiles() {
            List<TreeFile> out = new ArrayList<>();
            for (Map.Entry<String, File> e : nodes.entrySet()) {
                if (e.getValue().isFile()) {
                    TreeFile f = new TreeFile();
                    f.uri = e.getKey();
                    f.name = e.getValue().getName();
                    f.folder = "";
                    f.size = e.getValue().length();
                    out.add(f);
                }
            }
            return out;
        }

        private String uriOf(File file) {
            return uriFor(file);
        }

        @Override
        public List<DocNode> children(String dirUri) throws Exception {
            childrenCalls++;
            if (unplugAfterChildren >= 0 && childrenCalls > unplugAfterChildren) {
                plugged = false;
            }
            if (!plugged) {
                throw new IOException("volume not available");
            }
            List<String> kids = dirs.get(dirUri);
            if (kids == null) {
                throw new IOException("no such directory");
            }
            List<DocNode> out = new ArrayList<>();
            for (String absolute : kids) {
                File child = new File(absolute);
                String uri = uriOf(child);
                out.add(new DocNode(uri, child.getName(), child.isDirectory() ? 0 : child.length(), child.isDirectory()));
            }
            return out;
        }

        @Override
        public InputStream open(String docUri) throws Exception {
            if (!plugged) {
                throw new FileNotFoundException("volume not available");
            }
            if (openFails.contains(docUri)) {
                throw new IOException("مفيش صلاحية تقرا الملف ده");
            }
            File file = nodes.get(docUri);
            if (file == null) {
                throw new FileNotFoundException(docUri);
            }
            opens++;
            return new CountingStream(new FileInputStream(file), this);
        }

        @Override
        public void delete(String docUri) throws Exception {
            if (!plugged) {
                throw new IOException("volume not available");
            }
            if (deleteFails.contains(docUri)) {
                throw new Exception("المكان ده مش بيسمح بالمسح");
            }
            File file = nodes.get(docUri);
            if (file == null) {
                throw new FileNotFoundException(docUri);
            }
            if (!file.delete()) {
                throw new IOException("مش قادر أمسح الملف");
            }
            deleted.add(docUri);
            nodes.remove(docUri);
            for (List<String> kids : dirs.values()) {
                kids.remove(file.getAbsolutePath());
            }
        }

        @Override
        public boolean alive() {
            return plugged;
        }
    }

    static class CountingStream extends InputStream {
        private final InputStream inner;
        private final FakeTree tree;

        CountingStream(InputStream inner, FakeTree tree) {
            this.inner = inner;
            this.tree = tree;
        }

        @Override
        public int read() throws IOException {
            int b = inner.read();
            if (b >= 0) {
                tree.bytesRead++;
            }
            return b;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) throws IOException {
            int n = inner.read(buffer, offset, length);
            if (n > 0) {
                tree.bytesRead += n;
            }
            return n;
        }

        @Override
        public long skip(long n) throws IOException {
            return inner.skip(n);
        }

        @Override
        public void close() throws IOException {
            inner.close();
        }
    }
}
