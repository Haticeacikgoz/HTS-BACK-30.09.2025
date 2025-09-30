// com/siber/siberanaliz/service/verideposu/hts/SectionSaxHandler.java
package com.siber.siberanaliz.service.verideposu.hts;

import com.siber.siberanaliz.writer.DatabaseWriter;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.model.StylesTable;
import org.xml.sax.Attributes;
import org.xml.sax.helpers.DefaultHandler;

import java.util.*;
import java.util.function.Supplier;

public class SectionSaxHandler extends DefaultHandler {

    private final Supplier<List<String>> headersSupplier;
    private final DatabaseWriter writer;
    private final long recordId;
    private final String source, excelName;
    private final ReadOnlySharedStringsTable sst;
    private final StylesTable styles;

    private String currentSection;
    private boolean expectingHeader;
    private List<String> headers = new ArrayList<>();
    private List<String> row     = new ArrayList<>();
    private boolean inValue;
    private String  cellType;
    private final StringBuilder buf = new StringBuilder();

    public SectionSaxHandler(
            Supplier<List<String>> headersSupplier,
            DatabaseWriter writer,
            long recordId,
            String source,
            String excelName,
            ReadOnlySharedStringsTable sst,
            StylesTable styles
    ) {
        this.headersSupplier = headersSupplier;
        this.writer          = writer;
        this.recordId        = recordId;
        this.source          = source;
        this.excelName       = excelName;
        this.sst             = sst;
        this.styles          = styles;
    }

    @Override
    public void startElement(String uri, String local, String qName, Attributes atts) {
        if ("row".equals(qName)) {
            row.clear();
        } else if ("c".equals(qName)) {
            cellType = atts.getValue("t");
            inValue  = false;
            buf.setLength(0);
        } else if ("v".equals(qName)) {
            inValue = true;
        }
    }

    @Override
    public void characters(char[] ch, int st, int len) {
        if (inValue) buf.append(ch, st, len);
    }

    @Override
    public void endElement(String uri, String local, String qName) {
        if ("v".equals(qName)) {
            String text = "s".equals(cellType)
                    ? sst.getItemAt(Integer.parseInt(buf.toString())).toString()
                    : buf.toString();
            row.add(text.trim());
            inValue = false;
            return;
        }

        if (!"row".equals(qName) || row.isEmpty()) return;

        String first = row.get(0).trim();

        // 1) Section başlığı
        if (headersSupplier.get().contains(first)) {
            currentSection  = first;
            expectingHeader = true;
            return;
        }

        // 2) Header satırı
        if (expectingHeader) {
            headers = new ArrayList<>(row);
            expectingHeader = false;
            return;
        }

        // 3) Data satırı (currentSection açıkken)
        if (currentSection != null) {
            Map<String,String> data = new LinkedHashMap<>();
            for (int i = 0; i < headers.size() && i < row.size(); i++) {
                data.put(headers.get(i), row.get(i));
            }
            try {
                writer.appendRowCsv(
                        recordId, source, excelName, currentSection, data
                );
            } catch (Exception ex) {
                throw new RuntimeException(
                        "CSV append error for section=" + currentSection, ex
                );
            }
        }
    }
}
