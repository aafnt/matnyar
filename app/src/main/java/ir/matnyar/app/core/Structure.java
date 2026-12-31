package ir.matnyar.app.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/** شناسایی ساختار صفحهٔ کتاب. */
public final class Structure {
    private static final Pattern ESHIA = Pattern.compile("^(https?://(?:[a-z]+\\.)?lib\\.(?:eshia|efatwa)\\.ir/\\d+/\\d+/)(\\d+)(?:[/?#].*)?$");
    private static final Pattern NUMBER = Pattern.compile("\\d+");

    public static String normalizeUrl(String url) {
        url = url.trim();
        return url.startsWith("http") ? url : "https://" + url;
    }

    /** آخرین عدد نشانی، شمارهٔ صفحه فرض می‌شود؛ کاربر می‌تواند الگو را اصلاح کند. */
    public static String guessTemplate(String url) {
        Matcher e = ESHIA.matcher(url);
        if (e.matches()) return e.group(1) + "{p}";
        int hostEnd = url.indexOf('/', url.indexOf("//") + 2);
        if (hostEnd < 0) return url;
        Matcher m = NUMBER.matcher(url);
        int s = -1, t = -1;
        while (m.find(hostEnd)) { s = m.start(); t = m.end(); hostEnd = t; }
        return s < 0 ? url : url.substring(0, s) + "{p}" + url.substring(t);
    }

    public static int pageOf(String url, String template) {
        int i = template.indexOf("{p}");
        if (i < 0 || url.length() < i) return -1;
        Matcher m = NUMBER.matcher(url.substring(i));
        return m.lookingAt() ? Integer.parseInt(m.group()) : -1;
    }

    /** نامزدهای محل متن، از محتمل‌ترین به بعد. */
    public static List<String> candidates(Document doc) {
        List<String> out = new ArrayList<>();
        for (String known : new String[]{"#book-page-content", ".book-page-show"}) {
            if (doc.selectFirst(known) != null) { out.add(known); break; }
        }
        List<Element> els = new ArrayList<>(doc.select("article, main, div, td, section"));
        els.sort(Comparator.comparingInt(Structure::score).reversed());
        for (Element el : els) {
            if (out.size() >= 6 || score(el) < 40) break;
            String sel = el.cssSelector();
            if (!out.contains(sel)) out.add(sel);
        }
        if (out.isEmpty()) out.add("body");
        return out;
    }

    /** متنِ پاراگراف‌های مستقیم و متن خود عنصر، منهای پیوندها. */
    private static int score(Element el) {
        int n = el.ownText().length();
        for (Element c : el.children()) {
            if (c.is("p, h1, h2, h3, h4, h5, h6, blockquote")) n += c.text().length() - c.select("a").text().length();
            else if (c.is("span, b, i, font, strong, em")) n += c.text().length();
        }
        return n;
    }

    /** بزرگ‌ترین شمارهٔ صفحه در پیوندهایی که با الگو سازگارند؛ اگر پیدا نشد ۱-. */
    public static int lastPage(Document doc, String template) {
        int max = -1;
        int i = template.indexOf("{p}");
        if (i < 0) return max;
        String prefix = template.substring(0, i), suffix = template.substring(i + 3);
        for (Element a : doc.select("a[href]")) {
            String h = a.absUrl("href");
            if (h.startsWith(prefix) && h.endsWith(suffix) && h.length() > prefix.length() + suffix.length()) {
                String num = h.substring(prefix.length(), h.length() - suffix.length());
                if (num.matches("\\d{1,6}")) max = Math.max(max, Integer.parseInt(num));
            }
        }
        return max;
    }

    public static String title(Document doc) {
        Element name = doc.selectFirst(".current_book_name");
        if (name != null) {
            String own = name.ownText().replace('\u00a0', ' ').trim();
            if (!own.isEmpty()) return own;
        }
        return doc.title().trim();
    }
}
