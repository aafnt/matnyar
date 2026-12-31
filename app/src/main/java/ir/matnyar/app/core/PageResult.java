package ir.matnyar.app.core;

public final class PageResult {
    public enum Kind { TEXT, BLANK, IMAGE }
    public final Kind kind;
    public final String text;
    public PageResult(Kind kind, String text) { this.kind = kind; this.text = text; }
}
