package com.sam.mukarrar;

/**
 * URI-shape helpers for document trees, kept as plain strings so they can be tested off
 * device. A tree root looks like content://authority/tree/<treeId>; a document inside a
 * tree looks like content://authority/tree/<treeId>/document/<docId>. The two need
 * different DocumentsContract calls to get their id, and mixing them up is an
 * IllegalArgumentException at runtime.
 */
public final class DocUris {

    private DocUris() {
    }

    public static boolean isTreeRoot(String uri) {
        if (uri == null) {
            return false;
        }
        int scheme = uri.indexOf("://");
        if (scheme < 0) {
            return false;
        }
        String rest = uri.substring(scheme + 3);
        int query = rest.indexOf('?');
        if (query >= 0) {
            rest = rest.substring(0, query);
        }
        while (rest.endsWith("/")) {
            rest = rest.substring(0, rest.length() - 1);
        }
        String[] parts = rest.split("/");
        return parts.length == 3 && "tree".equals(parts[1]) && parts[2].length() > 0;
    }
}
