package com.bahrdar_university.incident_reporting_system.util;

import java.util.List;

/**
 * Minimal RFC-4180 CSV helper.
 * Each cell is quoted and internal double-quotes are escaped by doubling them.
 */
public final class CsvUtil {

    private CsvUtil() {
    }

    /** Returns one CRLF-terminated CSV row from the given cell values. */
    public static String row(List<?> cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(cells.get(i)));
        }
        sb.append("\r\n");
        return sb.toString();
    }

    private static String escape(Object value) {
        if (value == null) {
            return "\"\"";
        }
        String s = value.toString().replace("\"", "\"\"");
        return "\"" + s + "\"";
    }
}
