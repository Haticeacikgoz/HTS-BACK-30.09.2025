package com.siber.siberanaliz.util;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;

import java.util.*;

public class ExcelReaderUtil {

    public static List<String> extractColumnNames(Row r) {
        List<String> c = new ArrayList<>();
        r.forEach(cell -> c.add(cell.getStringCellValue().trim().toLowerCase()));
        return c;
    }

    public static boolean isEndOfSection(Row r) {
        int cnt = 0;
        for (Cell cell : r) {
            if (cell != null && !cell.toString().trim().isEmpty()) cnt++;
        }
        return cnt <= 2;
    }

    public static Map<String,String> mapRow(Row r, List<String> cols) {
        Map<String,String> m = new LinkedHashMap<>();
        int i = 0;
        for (Cell c : r) {
            String key = i < cols.size() ? cols.get(i) : "col_" + i;
            m.put(key, c.toString().trim());
            i++;
        }
        return m;
    }
}