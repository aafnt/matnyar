package ir.matnyar.app.core;

/** ساختار شناسایی‌شدهٔ یک کتاب: الگوی نشانی و محل متن در صفحه. */
public final class Profile {
    public final String template;  // مثال: https://lib.eshia.ir/12016/1/{p}
    public final String selector;
    public Profile(String template, String selector) { this.template = template; this.selector = selector; }
    public String url(int page) { return template.replace("{p}", Integer.toString(page)); }
}
