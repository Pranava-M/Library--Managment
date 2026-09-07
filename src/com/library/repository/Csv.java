package com.library.repository;

import java.util.ArrayList;
import java.util.List;

/**
 * A small RFC-4180 style CSV codec. It is used both for the internal data files
 * and for the export feature, so quoting rules only have to be correct once.
 */
public final class Csv {

    private Csv() { }

    public static String encodeLine(List<String> values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(encodeField(values.get(i)));
        }
        return sb.toString();
    }

    public static String encodeField(String value) {
        if (value == null) return "";
        String v = value.replace("\r", "").replace("\n", "\\n");
        if (v.contains(",") || v.contains("\"")) {
            return '"' + v.replace("\"", "\"\"") + '"';
        }
        return v;
    }

    public static List<String> parseLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                out.add(field.toString().replace("\\n", "\n"));
                field.setLength(0);
            } else {
                field.append(c);
            }
        }
        out.add(field.toString().replace("\\n", "\n"));
        return out;
    }
}
