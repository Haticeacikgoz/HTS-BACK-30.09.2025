package com.siber.siberanaliz.util;

public class ColumnNameUtil {
    public static String normalize(String col) {
        if (col==null) return "";
        String s = col.toLowerCase()
                .replace("ç","c").replace("ğ","g")
                .replace("ı","i").replace("ö","o")
                .replace("ş","s").replace("ü","u");
        s = s.replaceAll("[^a-z0-9_]", "_");
        s = s.replaceAll("_+", "_").replaceAll("^_+|_+$", "");
        if (s.isEmpty() || Character.isDigit(s.charAt(0))) s = "col_"+s;
        if ("id".equals(s)) s = "col_id";
        return s;
    }
}
