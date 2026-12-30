package com.sam.mukarrar;

import java.util.ArrayList;
import java.util.List;

/** Files inside a picked tree that share one content hash. */
public class TreeGroup {
    public String hash;
    public long size;
    public List<TreeFile> files = new ArrayList<>();
    public transient boolean[] checked;

    public long wasted() {
        return size * (files.size() - 1);
    }
}
