package com.sam.mukarrar;

import java.io.InputStream;
import java.util.List;

/**
 * What the tree scanner needs from a picked document tree. Deliberately free of Android
 * types so the scan logic can be run on a plain JVM (see tests/TestTreeScan.java).
 */
public interface TreeSource {

    final class DocNode {
        public final String uri;
        public final String name;
        public final long size;
        public final boolean directory;

        public DocNode(String uri, String name, long size, boolean directory) {
            this.uri = uri;
            this.name = name;
            this.size = size;
            this.directory = directory;
        }
    }

    /** Thrown when the tree stopped resolving, e.g. the flash drive was unplugged. */
    final class TreeGone extends Exception {
        public TreeGone(String message) {
            super(message);
        }
    }

    /** Children of one directory document. */
    List<DocNode> children(String dirUri) throws Exception;

    /** Byte stream of one file document. */
    InputStream open(String docUri) throws Exception;

    /** Deletes one file document; throws with a plain reason when it cannot. */
    void delete(String docUri) throws Exception;

    /** True while the picked tree still resolves. */
    boolean alive();
}
