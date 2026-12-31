package ir.matnyar.app.core;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.Elements;

/** استخراج متن یک صفحه. عنوان‌ها با «# » و پاورقی‌ها پس از خط جداکننده ذخیره می‌شوند. */
public final class PageParser {
    public static final String FOOT = "----- پاورقی -----";

    public static PageResult parse(Document source, String selector, int expectedPage) throws Exception {
        Document doc = source.clone();
        for (Element s : doc.select(".current_book_Page")) {
            String t = Digits.latin(s.text());
            if (expectedPage >= 0 && t.contains("صفحه")) {
                String n = t.replaceAll("\\D", "");
                if (!n.isEmpty() && Integer.parseInt(n) != expectedPage)
                    throw new Exception("سایت صفحهٔ " + n + " را به‌جای " + expectedPage + " داد");
            }
        }
        Element box = doc.selectFirst(selector);
        if (box == null) throw new Exception("محل متن در صفحه پیدا نشد (ساختار متفاوت است)");
        box.select("script, style, noscript, form, button, select, .sticky-menue, ul.tools").remove();

        Elements notes = box.select(".footnotes, #footnotes");
        if (notes.isEmpty()) notes = doc.select(".footnotes, #footnotes");
        StringBuilder foot = new StringBuilder();
        for (Element n : notes) { walk(n, foot); newline(foot); n.remove(); }

        StringBuilder body = new StringBuilder();
        walk(box, body);
        String main = body.toString().trim();
        String f = foot.toString().trim();
        // سایت برای صفحهٔ سفید چاپی یک یادداشت می‌گذارد
        if (f.isEmpty() && main.length() < 200 && main.contains("هذه الصفحة فارغة"))
            return new PageResult(PageResult.Kind.BLANK, "");
        if (main.isEmpty() && f.isEmpty()) {
            boolean image = !box.select("img, canvas, svg").isEmpty();
            return new PageResult(image ? PageResult.Kind.IMAGE : PageResult.Kind.BLANK, "");
        }
        return new PageResult(PageResult.Kind.TEXT, f.isEmpty() ? main : main + "\n" + FOOT + "\n" + f);
    }

    private static boolean heading(Element e) {
        return e.tagName().matches("h[1-6]|miscbooktitr[23]?") || e.className().toLowerCase().contains("titr");
    }

    private static void walk(Node node, StringBuilder out) {
        if (node instanceof TextNode) {
            String t = ((TextNode) node).getWholeText().replaceAll("[ \\t\\r\\n]+", " ");
            if (out.length() == 0 || out.charAt(out.length() - 1) == '\n' || out.charAt(out.length() - 1) == ' ')
                t = t.startsWith(" ") ? t.substring(1) : t;
            out.append(t);
            return;
        }
        if (!(node instanceof Element)) return;
        Element e = (Element) node;
        if (e.tagName().equals("br")) { newline(out); return; }
        if (heading(e)) {
            newline(out);
            String t = e.text().trim();
            if (!t.isEmpty()) out.append("# ").append(t);
            newline(out);
            return;
        }
        boolean block = e.tagName().matches("p|div|li|tr|table|ul|ol|blockquote|hr|section|article");
        if (block) newline(out);
        for (Node c : e.childNodes()) walk(c, out);
        if (block) newline(out);
    }

    private static void newline(StringBuilder b) {
        while (b.length() > 0 && b.charAt(b.length() - 1) == ' ') b.setLength(b.length() - 1);
        if (b.length() > 0 && b.charAt(b.length() - 1) != '\n') b.append('\n');
    }
}
