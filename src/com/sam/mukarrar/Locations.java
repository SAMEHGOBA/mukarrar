package com.sam.mukarrar;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;

/** The one picked location: its persisted tree URI and a label to show. */
public final class Locations {

    private static final String PREFS = "mukarrar_location";
    private static final String KEY_URI = "tree_uri";
    private static final String KEY_LABEL = "tree_label";
    private static final String KEY_PICKED_AT = "picked_at";

    private Locations() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static Uri uri(Context context) {
        String value = prefs(context).getString(KEY_URI, null);
        if (value == null || value.length() == 0) {
            return null;
        }
        try {
            return Uri.parse(value);
        } catch (Exception e) {
            return null;
        }
    }

    public static String label(Context context) {
        String value = prefs(context).getString(KEY_LABEL, "");
        return value == null ? "" : value;
    }

    public static long pickedAt(Context context) {
        return prefs(context).getLong(KEY_PICKED_AT, 0L);
    }

    public static void save(Context context, Uri tree, String label) {
        prefs(context).edit()
                .putString(KEY_URI, tree.toString())
                .putString(KEY_LABEL, label == null ? "" : label)
                .putLong(KEY_PICKED_AT, System.currentTimeMillis())
                .apply();
    }

    public static void clear(Context context) {
        prefs(context).edit().remove(KEY_URI).remove(KEY_LABEL).remove(KEY_PICKED_AT).apply();
    }

    /** True while the remembered tree still resolves. A missing flash drive is false, not an error. */
    public static boolean resolves(Context context, Uri tree) {
        if (tree == null) {
            return false;
        }
        Cursor cursor = null;
        try {
            String docId = DocumentsContract.getTreeDocumentId(tree);
            Uri doc = DocumentsContract.buildDocumentUriUsingTree(tree, docId);
            cursor = context.getContentResolver().query(doc, new String[]{Document.COLUMN_DOCUMENT_ID}, null, null, null);
            return cursor != null && cursor.moveToFirst();
        } catch (Throwable t) {
            return false;
        } finally {
            if (cursor != null) {
                try {
                    cursor.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    /** Display name of the tree root, or "" when it cannot be read. */
    public static String nameOf(Context context, Uri tree) {
        if (tree == null) {
            return "";
        }
        Cursor cursor = null;
        try {
            String docId = DocumentsContract.getTreeDocumentId(tree);
            Uri doc = DocumentsContract.buildDocumentUriUsingTree(tree, docId);
            cursor = context.getContentResolver().query(doc, new String[]{Document.COLUMN_DISPLAY_NAME}, null, null, null);
            if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getString(0);
            }
        } catch (Throwable ignored) {
        } finally {
            if (cursor != null) {
                try {
                    cursor.close();
                } catch (Exception ignored) {
                }
            }
        }
        return "";
    }

    /** Short human line for the root, e.g. the volume name the picker reported. */
    public static String describe(Context context, Uri tree) {
        String name = nameOf(context, tree);
        if (name.length() > 0) {
            return name;
        }
        String label = label(context);
        if (label.length() > 0) {
            return label;
        }
        return "المكان المختار";
    }

    public static Intent pickerIntent(Uri initial) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        if (initial != null) {
            try {
                intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, initial);
            } catch (Throwable ignored) {
            }
        }
        return intent;
    }

    /** Takes the durable read+write grant the picker returned. Returns true when it stuck. */
    public static boolean take(Context context, Intent data) {
        if (data == null || data.getData() == null) {
            return false;
        }
        Uri tree = data.getData();
        int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        if (flags == 0) {
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION;
        }
        try {
            context.getContentResolver().takePersistableUriPermission(tree, flags);
        } catch (Exception e) {
            return false;
        }
        save(context, tree, nameOf(context, tree));
        return true;
    }

    public static void release(Context context) {
        Uri tree = uri(context);
        if (tree != null) {
            try {
                ContentResolver resolver = context.getContentResolver();
                resolver.releasePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception ignored) {
            }
        }
        clear(context);
    }
}
