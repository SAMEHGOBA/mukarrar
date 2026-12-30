package com.sam.mukarrar;

/** One file found inside a picked tree. Its identity is the document URI, never a file path. */
public class TreeFile {
    public String uri;
    public String name;
    /** Folder path inside the tree, "/" separated, "" for the tree root. */
    public String folder;
    public long size;
}
