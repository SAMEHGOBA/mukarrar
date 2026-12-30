package com.sam.mukarrar;

import java.util.ArrayList;
import java.util.List;

/**
 * Deletes the files the user ticked, one document at a time. A file that cannot be
 * deleted is reported by name and reason and the rest of the batch carries on.
 */
public class TreeDeleter {

    public static class Failure {
        public String name;
        public String uri;
        public String reason;
    }

    public static class Outcome {
        public int deleted = 0;
        public List<Failure> failures = new ArrayList<>();
    }

    public static Outcome delete(TreeSource source, List<TreeFile> files) {
        Outcome outcome = new Outcome();
        if (files == null) {
            return outcome;
        }
        for (TreeFile f : files) {
            try {
                source.delete(f.uri);
                outcome.deleted++;
            } catch (Throwable t) {
                Failure failure = new Failure();
                failure.name = f.name;
                failure.uri = f.uri;
                failure.reason = reasonOf(t);
                outcome.failures.add(failure);
            }
        }
        return outcome;
    }

    private static String reasonOf(Throwable t) {
        String message = t.getMessage();
        if (message != null && message.length() > 0) {
            return message;
        }
        return t.getClass().getSimpleName();
    }
}
