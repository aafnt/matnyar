package ir.matnyar.app.core;

import java.util.Set;
import java.util.TreeSet;

public final class Digits {
    public static String latin(String s) {
        StringBuilder b = new StringBuilder(s);
        for (int i = 0; i < b.length(); i++) {
            char c = b.charAt(i);
            if (c >= '۰' && c <= '۹') b.setCharAt(i, (char) ('0' + c - '۰'));
            else if (c >= '٠' && c <= '٩') b.setCharAt(i, (char) ('0' + c - '٠'));
        }
        return b.toString();
    }

    /** «۳، ۵، ۱۰-۱۲» را به مجموعهٔ شماره‌ها تبدیل می‌کند. */
    public static Set<Integer> pageList(String s) {
        Set<Integer> out = new TreeSet<>();
        String t = latin(s).replace('،', ',').replaceAll("\\s*[-–]\\s*", "-");
        for (String part : t.split("[,\\s]+")) {
            if (part.isEmpty()) continue;
            if (!part.matches("\\d{1,6}(-\\d{1,6})?")) throw new IllegalArgumentException("ورودی نامعتبر: " + part);
            String[] r = part.split("-");
            int a = Integer.parseInt(r[0]), b = Integer.parseInt(r[r.length - 1]);
            if (b < a || b - a > 100000) throw new IllegalArgumentException("بازهٔ نامعتبر: " + part);
            for (int i = a; i <= b; i++) out.add(i);
        }
        return out;
    }
}
