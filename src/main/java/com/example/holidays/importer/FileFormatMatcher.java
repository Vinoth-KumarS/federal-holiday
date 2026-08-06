package com.example.holidays.importer;

import java.util.Collection;
import java.util.Locale;


final class FileFormatMatcher {

    private FileFormatMatcher() {
    }

    static boolean matches(String filename, String contentType, String extension, Collection<String> contentTypes) {
        if (filename != null && filename.toLowerCase(Locale.ROOT).endsWith(extension)) {
            return true;
        }
        if (contentType == null) {
            return false;
        }
        String normalised = contentType.toLowerCase(Locale.ROOT).split(";")[0].trim();
        return contentTypes.contains(normalised);
    }
}
