package com.jsq.notebook.util;

import java.util.Vector;

/**
 * String utilities tailored for CLDC 1.1 / BlackBerry OS 5.0.
 * Eliminates dependencies on post-Java 1.4 methods (e.g., String.split, String.contains).
 */
public final class StringUtils {

    private StringUtils() {
    }


    /**
     * Splits a string by a delimiter character, returning a Vector of String elements.
     */
    public static Vector split(String source, char delimiter) {
        if (source == null) {
            return new Vector();
        }

        int len = source.length();
        // Pre-count occurrences to size the Vector accurately, avoiding re-allocations
        int count = 1;
        for (int i = 0; i < len; i++) {
            if (source.charAt(i) == delimiter) {
                count++;
            }
        }
        Vector result = new Vector(count);

        int start = 0;
        for (int i = 0; i < len; i++) {
            if (source.charAt(i) == delimiter) {
                result.addElement(source.substring(start, i));
                start = i + 1;
            }
        }
        if (start <= len) {
            result.addElement(source.substring(start));
        }
        return result;
    }

    /**
     * Splits a string by lines (\r\n, \n, or \r).
     */
    public static Vector splitLines(String source) {
        if (source == null) {
            return new Vector();
        }

        int len = source.length();
        int count = 1;
        for (int c = 0; c < len; c++) {
            char ch = source.charAt(c);
            if (ch == '\n' || ch == '\r') {
                count++;
            }
        }
        Vector result = new Vector(count);

        int start = 0;
        int i = 0;
        while (i < len) {
            char c = source.charAt(i);
            if (c == '\r') {
                result.addElement(source.substring(start, i));
                if (i + 1 < len && source.charAt(i + 1) == '\n') {
                    i++;
                }
                start = i + 1;
            } else if (c == '\n') {
                result.addElement(source.substring(start, i));
                start = i + 1;
            }
            i++;
        }
        if (start <= len) {
            result.addElement(source.substring(start));
        }
        return result;
    }

    /**
     * Replaces occurrences of target with replacement in source.
     * Uses StringBuffer to prevent object thrashing, with early bailout if target is not present.
     */
    public static String replace(String source, String target, String replacement) {
        if (source == null || target == null || replacement == null || target.length() == 0) {
            return source;
        }

        int firstIdx = source.indexOf(target);
        if (firstIdx < 0) {
            return source; // Zero allocation when target is not present
        }

        int targetLen = target.length();
        StringBuffer sb = new StringBuffer(source.length() + 16);
        sb.append(source.substring(0, firstIdx));
        sb.append(replacement);
        int start = firstIdx + targetLen;
        int idx;

        while ((idx = source.indexOf(target, start)) >= 0) {
            sb.append(source.substring(start, idx));
            sb.append(replacement);
            start = idx + targetLen;
        }
        sb.append(source.substring(start));
        return sb.toString();
    }

    /**
     * Sanitizes a string for use as a file or directory name on SD Card.
     */
    public static String sanitizeFileName(String name) {
        if (name == null || name.trim().length() == 0) {
            return "untitled";
        }

        StringBuffer sb = new StringBuffer();
        int len = name.length();
        for (int i = 0; i < len; i++) {
            char c = name.charAt(i);
            if (c == '/' || c == '\\' || c == ':' || c == '*' || c == '?' ||
                c == '"' || c == '<' || c == '>' || c == '|' || c < 32) {
                sb.append('_');
            } else {
                sb.append(c);
            }
        }
        String res = sb.toString().trim();
        return res.length() == 0 ? "untitled" : res;
    }

    /**
     * Escapes standard HTML special characters.
     */
    public static String htmlEscape(String text) {
        if (text == null) {
            return "";
        }
        StringBuffer sb = new StringBuffer(text.length() + 16);
        int len = text.length();
        for (int i = 0; i < len; i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&':
                    sb.append("&amp;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                case '\'':
                    sb.append("&#39;");
                    break;
                default:
                    sb.append(c);
                    break;
            }
        }
        return sb.toString();
    }

    /**
     * Checks if a string starts with a given prefix, ignoring case.
     */
    public static boolean startsWithIgnoreCase(String str, String prefix) {
        if (str == null || prefix == null) {
            return false;
        }
        int pLen = prefix.length();
        if (str.length() < pLen) {
            return false;
        }
        for (int i = 0; i < pLen; i++) {
            char c1 = Character.toLowerCase(str.charAt(i));
            char c2 = Character.toLowerCase(prefix.charAt(i));
            if (c1 != c2) {
                return false;
            }
        }
        return true;
    }

    /**
     * Checks if a string contains only numeric digits.
     */
    public static boolean isDigits(String str) {
        if (str == null || str.length() == 0) {
            return false;
        }
        int len = str.length();
        for (int i = 0; i < len; i++) {
            char c = str.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    /**
     * Zero-allocation case-insensitive lexicographical comparison for CLDC 1.1.
     */
    public static int compareIgnoreCase(String a, String b) {
        if (a == b) {
            return 0;
        }
        if (a == null) {
            return -1;
        }
        if (b == null) {
            return 1;
        }
        int lenA = a.length();
        int lenB = b.length();
        int minLen = lenA < lenB ? lenA : lenB;
        for (int i = 0; i < minLen; i++) {
            char ca = Character.toLowerCase(a.charAt(i));
            char cb = Character.toLowerCase(b.charAt(i));
            if (ca != cb) {
                return ca - cb;
            }
        }
        return lenA - lenB;
    }

    public interface ItemComparator {
        int compare(Object a, Object b);
    }

    /**
     * Sorts a Vector in-place using quicksort (CLDC 1.1 compatible).
     */
    public static void sortVector(Vector v, ItemComparator cmp) {
        if (v == null || cmp == null || v.size() <= 1) {
            return;
        }
        quickSort(v, 0, v.size() - 1, cmp);
    }

    private static void quickSort(Vector v, int low, int high, ItemComparator cmp) {
        if (low >= high) {
            return;
        }
        int i = low;
        int j = high;
        Object pivot = v.elementAt((low + high) / 2);
        while (i <= j) {
            while (cmp.compare(v.elementAt(i), pivot) < 0) {
                i++;
            }
            while (cmp.compare(v.elementAt(j), pivot) > 0) {
                j--;
            }
            if (i <= j) {
                if (i != j) {
                    Object tmp = v.elementAt(i);
                    v.setElementAt(v.elementAt(j), i);
                    v.setElementAt(tmp, j);
                }
                i++;
                j--;
            }
        }
        if (low < j) {
            quickSort(v, low, j, cmp);
        }
        if (i < high) {
            quickSort(v, i, high, cmp);
        }
    }
}
