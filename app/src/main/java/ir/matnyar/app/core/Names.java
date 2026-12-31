package ir.matnyar.app.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** ترتیب طبیعی نام‌ها: «جلد 2» پیش از «جلد 10». */
public final class Names {
    private static final Pattern PART = Pattern.compile("\\d+|\\D+");

    public static int compare(String a, String b) {
        Matcher x = PART.matcher(Digits.latin(a)), y = PART.matcher(Digits.latin(b));
        while (true) {
            boolean p = x.find(), q = y.find();
            if (!p || !q) return Boolean.compare(p, q);
            String s = x.group(), t = y.group();
            int r = Character.isDigit(s.charAt(0)) && Character.isDigit(t.charAt(0))
                    ? new java.math.BigInteger(s).compareTo(new java.math.BigInteger(t)) : s.compareTo(t);
            if (r != 0) return r;
        }
    }
}
