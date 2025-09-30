package com.siber.siberanaliz.util;

import com.siber.siberanaliz.repository.verideposu.iban.DinamikSheetTabloOlusturmaRepository;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.apache.poi.xssf.usermodel.XSSFComment;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class StreamingSheetHandler implements XSSFSheetXMLHandler.SheetContentsHandler {
    private final DinamikSheetTabloOlusturmaRepository repo;
    private final String sicil, workspaceName, fileName, tableName;

    private List<String> rawHeader;
    private List<String> normalizedHeaders;
    private PipedOutputStream pos;
    private BufferedWriter writer;
    private boolean headerDone = false;
    private List<String> currentRow;

    public StreamingSheetHandler(DinamikSheetTabloOlusturmaRepository repo,
                                 String sicil,
                                 String workspaceName,
                                 String fileName,
                                 String tableName) {
        this.repo = repo;
        this.sicil = sicil;
        this.workspaceName = workspaceName;
        this.fileName = fileName;
        this.tableName = tableName;
    }

    @Override
    public void startRow(int rowNum) {
        currentRow = new ArrayList<>();
    }

    @Override
    public void cell(String ref, String value, XSSFComment comment) {
        int idx = getColumnIndex(ref);
        while (currentRow.size() <= idx) currentRow.add("");
        currentRow.set(idx, value);
    }

    @Override
    public void endRow(int rowNum) {
        if (!headerDone) {
            if (currentRow.stream().filter(v->v!=null && !v.isBlank()).count() >= 2) {
                rawHeader = new ArrayList<>(currentRow);
                normalizedHeaders = normalize(rawHeader);
                try {
                    pos = repo.startSheetCopy(normalizedHeaders, tableName, sicil, workspaceName, fileName);
                    writer = new BufferedWriter(new OutputStreamWriter(pos, StandardCharsets.UTF_8));
                } catch (Exception e) {
                    throw new RuntimeException("COPY init failed", e);
                }
                headerDone = true;
            }
        } else {
            while (currentRow.size() < rawHeader.size()) currentRow.add("");
            writeCsv(currentRow);
        }
    }

    @Override public void headerFooter(String text, boolean isHeader, String tagName) {}

    public void close() throws IOException {
        if (writer != null) writer.close();
    }

    private List<String> normalize(List<String> raw) {
        List<String> out = new ArrayList<>();
        HashSet<String> seen = new HashSet<>();
        for (String col : raw) {
            String norm = ColumnNameUtil.normalize(col);
            String uniq = norm;
            int i = 1;
            while (seen.contains(uniq)) uniq = norm + "_" + i++;
            out.add(uniq);
            seen.add(uniq);
        }
        return out;
    }

    private void writeCsv(List<String> row) {
        try {
            // meta
            List<String> vals = new ArrayList<>();
            vals.add(sicil); vals.add(workspaceName); vals.add(fileName); vals.add(tableName);
            vals.addAll(row);
            for (int i=0; i<vals.size(); i++) {
                String v = vals.get(i)==null? "" : vals.get(i).replace("\"","\"\"");
                writer.write('"'); writer.write(v); writer.write('"');
                if (i<vals.size()-1) writer.write(',');
            }
            writer.newLine();
            writer.flush();
        } catch (IOException e) {
            throw new RuntimeException("CSV write failed", e);
        }
    }

    private int getColumnIndex(String ref) {
        int idx = 0;
        for (char c: ref.toCharArray()) {
            if (Character.isLetter(c)) idx = idx*26 + (c-'A'+1);
            else break;
        }
        return idx-1;
    }
}