package com.sam.mukarrar;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * TreeSource over the Storage Access Framework: one persisted tree grant, walked with
 * DocumentsContract. A removable volume that disappears shows up as a failing query or
 * a FileNotFoundException, which becomes TreeGone so the scan can stop with a plain line.
 */
public class SafTreeSource implements TreeSource {

    private final ContentResolver resolver;
    private final Uri treeUri;

    public SafTreeSource(Context context, Uri treeUri) {
        this.resolver = context.getContentResolver();
        this.treeUri = treeUri;
    }

    @Override
    public List<DocNode> children(String dirUri) throws Exception {
        Uri dir = Uri.parse(dirUri);
        String docId;
        try {
            // The root of the picked tree is a tree URI (content://auth/tree/<id>) and needs
            // getTreeDocumentId; everything below it is a document URI inside that tree.
            if (DocUris.isTreeRoot(dirUri)) {
                docId = DocumentsContract.getTreeDocumentId(dir);
            } else {
                docId = DocumentsContract.getDocumentId(dir);
            }
        } catch (Exception e) {
            throw new TreeGone("مش عارف أوصل للمكان ده.");
        }
        Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId);
        Cursor cursor;
        try {
            cursor = resolver.query(childrenUri, new String[]{
                    Document.COLUMN_DOCUMENT_ID,
                    Document.COLUMN_DISPLAY_NAME,
                    Document.COLUMN_MIME_TYPE,
                    Document.COLUMN_SIZE}, null, null, null);
        } catch (SecurityException e) {
            throw new TreeGone("الصلاحية على المكان ده خلصت.");
        } catch (Exception e) {
            throw new TreeGone("مش قادر أقرا المكان ده.");
        }
        if (cursor == null) {
            throw new TreeGone("مش قادر أقرا المكان ده.");
        }
        ArrayList<DocNode> out = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                String id = cursor.getString(0);
                String name = cursor.isNull(1) ? id : cursor.getString(1);
                String mime = cursor.isNull(2) ? "" : cursor.getString(2);
                long size = cursor.isNull(3) ? 0L : cursor.getLong(3);
                boolean directory = Document.MIME_TYPE_DIR.equals(mime);
                out.add(new DocNode(DocumentsContract.buildDocumentUriUsingTree(treeUri, id).toString(), name, size, directory));
            }
        } finally {
            cursor.close();
        }
        return out;
    }

    @Override
    public InputStream open(String docUri) throws Exception {
        InputStream in;
        try {
            in = resolver.openInputStream(Uri.parse(docUri));
        } catch (FileNotFoundException e) {
            throw new TreeGone("الملف ده مش موجود دلوقتي.");
        } catch (SecurityException e) {
            throw new Exception("مفيش صلاحية تقرا الملف ده");
        }
        if (in == null) {
            throw new Exception("مفيش صلاحية تقرا الملف ده");
        }
        return in;
    }

    @Override
    public void delete(String docUri) throws Exception {
        boolean ok;
        try {
            ok = DocumentsContract.deleteDocument(resolver, Uri.parse(docUri));
        } catch (SecurityException e) {
            throw new Exception("المكان ده مش بيسمح بالمسح (صلاحية قراءة بس)");
        } catch (FileNotFoundException e) {
            throw new Exception("الملف مش موجود أصلًا");
        } catch (Exception e) {
            String message = e.getMessage();
            throw new Exception(message != null && message.length() > 0 ? "المسح فشل: " + message : "المسح فشل");
        }
        if (!ok) {
            throw new Exception("المكان ده مش بيسمح بالمسح");
        }
    }

    @Override
    public boolean alive() {
        try {
            String docId = DocumentsContract.getTreeDocumentId(treeUri);
            Uri doc = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId);
            Cursor cursor = resolver.query(doc, new String[]{Document.COLUMN_DOCUMENT_ID}, null, null, null);
            if (cursor == null) {
                return false;
            }
            try {
                return cursor.moveToFirst();
            } finally {
                cursor.close();
            }
        } catch (Throwable t) {
            return false;
        }
    }
}
