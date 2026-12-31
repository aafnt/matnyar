package ir.matnyar.app.core;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** خروجی TXT و DOCX با حفظ ترتیب صفحات. */
public final class Exporter {
    public static final class Page {
        final int number; final String text; final boolean gapBefore; final String volume;
        /** gapBefore: صفحه‌ای پیش از این جا افتاده است. volume: عنوان جلد، فقط برای اولین صفحهٔ آن. */
        public Page(int number, String text, boolean gapBefore, String volume) {
            this.number = number; this.text = text; this.gapBefore = gapBefore; this.volume = volume;
        }
    }
    public static final class Options {
        public boolean foot = true, numbers = false, headings = true, join = true;
    }
    private static final class Line {
        final char type; final String text; // t=عنوان جلد n=شماره h=عنوان p=متن f=پاورقی
        Line(char type, String text) { this.type = type; this.text = text; }
    }

    /** آیا جمله در پایان پاراگراف تمام شده است؟ */
    private static boolean finished(String s) {
        return s.trim().matches(".*[.!?؟:۔…][»\")\\]﴾ ]*$");
    }

    private static List<Line> lines(List<Page> pages, Options o) {
        List<Line> out = new ArrayList<>();
        List<Line> notes = new ArrayList<>(); // پاورقی‌ها تا پایان پاراگراف نگه داشته می‌شوند
        boolean join = o.join && !o.numbers;
        int open = -1; // پاراگراف ناتمام صفحهٔ قبل
        for (Page p : pages) {
            if (p.volume != null || p.gapBefore) open = -1;
            if (open < 0) flush(out, notes);
            if (p.volume != null) out.add(new Line('t', p.volume));
            if (o.numbers) out.add(new Line('n', "[صفحه " + p.number + "]"));
            boolean inFoot = false, first = true;
            int lastPara = -1;
            for (String s : p.text.split("\n")) {
                if (s.trim().isEmpty()) continue;
                if (s.trim().equals(PageParser.FOOT)) {
                    inFoot = true;
                    if (o.foot) notes.add(new Line('f', "—————"));
                } else if (inFoot) {
                    if (o.foot) notes.add(new Line('f', s.startsWith("# ") ? s.substring(2) : s));
                } else if (s.startsWith("# ")) {
                    if (o.headings) { flush(out, notes); out.add(new Line('h', s.substring(2))); }
                    first = false; lastPara = -1;
                } else {
                    if (first && open >= 0) {
                        out.set(open, new Line('p', out.get(open).text + " " + s.trim()));
                        lastPara = open;
                    } else {
                        flush(out, notes);
                        out.add(new Line('p', s));
                        lastPara = out.size() - 1;
                    }
                    first = false;
                }
            }
            open = join && lastPara >= 0 && !finished(out.get(lastPara).text) ? lastPara : -1;
            if (!join) flush(out, notes);
        }
        flush(out, notes);
        return out;
    }

    private static void flush(List<Line> out, List<Line> notes) {
        out.addAll(notes);
        notes.clear();
    }

    public static void txt(OutputStream os, List<Page> pages, Options o) throws IOException {
        StringBuilder b = new StringBuilder("\ufeff");
        for (Line l : lines(pages, o)) b.append(l.text).append("\n\n");
        os.write(b.toString().getBytes(StandardCharsets.UTF_8));
        os.flush();
    }

    public static void docx(OutputStream os, List<Page> pages, Options o) throws IOException {
        ZipOutputStream z = new ZipOutputStream(os);
        String x = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>";
        String w = "xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"";
        put(z, "[Content_Types].xml", x + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
                + "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/></Types>");
        put(z, "_rels/.rels", x + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>");
        put(z, "word/_rels/document.xml.rels", x + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/></Relationships>");
        put(z, "word/styles.xml", x + "<w:styles " + w + ">"
                + style("Normal", "Normal", 28, "") + style("Heading1", "heading 1", 34, "<w:b/><w:bCs/>")
                + style("Foot", "Foot", 22, "") + style("PageNo", "PageNo", 20, "<w:color w:val=\"808080\"/>") + "</w:styles>");
        StringBuilder d = new StringBuilder(x).append("<w:document ").append(w).append("><w:body>");
        boolean started = false;
        for (Line l : lines(pages, o)) {
            String s = l.type == 'h' || l.type == 't' ? "Heading1" : l.type == 'f' ? "Foot" : l.type == 'n' ? "PageNo" : "Normal";
            d.append("<w:p><w:pPr><w:pStyle w:val=\"").append(s).append("\"/>").append(l.type == 't' && started ? "<w:pageBreakBefore/>" : "").append("<w:bidi/><w:jc w:val=\"both\"/></w:pPr>")
             .append("<w:r><w:rPr><w:rtl/></w:rPr><w:t xml:space=\"preserve\">").append(escape(l.text)).append("</w:t></w:r></w:p>");
            started = true;
        }
        d.append("<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1440\" w:right=\"1440\" w:bottom=\"1440\" w:left=\"1440\" w:header=\"708\" w:footer=\"708\" w:gutter=\"0\"/><w:bidi/></w:sectPr></w:body></w:document>");
        put(z, "word/document.xml", d.toString());
        z.finish();
        z.flush();
    }

    private static String style(String id, String name, int size, String extra) {
        return "<w:style w:type=\"paragraph\" w:styleId=\"" + id + "\"" + (id.equals("Normal") ? " w:default=\"1\"" : "") + ">"
                + "<w:name w:val=\"" + name + "\"/>" + (id.equals("Heading1") ? "<w:pPr><w:keepNext/><w:outlineLvl w:val=\"0\"/></w:pPr>" : "")
                + "<w:rPr><w:rFonts w:cs=\"Arial\"/>" + extra + "<w:sz w:val=\"" + size + "\"/><w:szCs w:val=\"" + size + "\"/><w:lang w:bidi=\"fa-IR\"/></w:rPr></w:style>";
    }

    private static void put(ZipOutputStream z, String name, String content) throws IOException {
        z.putNextEntry(new ZipEntry(name));
        z.write(content.getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
    }

    private static String escape(String s) {
        return s.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "").replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
