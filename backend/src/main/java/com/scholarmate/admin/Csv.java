package com.scholarmate.admin;

import java.util.List;

/**
 * Builds CSV text (RFC 4180) that is also safe to open in Excel or Google Sheets: a cell that
 * starts with =, +, -, @, tab or carriage return is prefixed with an apostrophe, so it is shown
 * as text and never run as a formula.
 */
public final class Csv {

    /** Tells Excel the file is UTF-8, so ₹ and names in Indian scripts show correctly. */
    public static final String BOM = "\uFEFF";

    private final StringBuilder out = new StringBuilder(BOM);

    public Csv row(List<?> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append(cell(cells.get(i)));
        }
        out.append("\r\n");
        return this;
    }

    public Csv row(Object... cells) {
        return row(java.util.Arrays.asList(cells)); // allows empty (null) cells
    }

    @Override
    public String toString() {
        return out.toString();
    }

    static String cell(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString();
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0 && !(value instanceof Number)) {
            text = "'" + text;
        }
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            text = "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
