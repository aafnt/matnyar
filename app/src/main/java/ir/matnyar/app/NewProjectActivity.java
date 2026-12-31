package ir.matnyar.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import ir.matnyar.app.core.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.jsoup.nodes.Document;

/** نشانی ← شناسایی ساختار ← تأیید نمونه ← ساخت پروژه. */
public class NewProjectActivity extends Activity {
    private EditText url, template, name, from, to, skip;
    private TextView status, preview;
    private LinearLayout details;
    private Document first, second;
    private int firstPage, secondPage, choice;
    private List<String> selectors = new ArrayList<>();
    private int request;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = Ui.column(this);
        url = Ui.input(l, "نشانی یک صفحهٔ پرمتن از کتاب", "");
        url.setHint("https://lib.eshia.ir/12016/1/7");
        Ui.button(l, "شناسایی ساختار", () -> analyze(null));
        status = Ui.text(l, "", 14);
        details = Ui.column(this);
        details.setPadding(0, 0, 0, 0);
        details.setVisibility(LinearLayout.GONE);
        l.addView(details);
        name = Ui.input(details, "نام پروژه (هر جلد یک پروژه)", "");
        template = Ui.input(details, "الگوی نشانی ({p} = شمارهٔ صفحه)", "");
        Ui.button(details, "بررسی دوباره با این الگو", () -> analyze(template.getText().toString().trim()));
        Ui.text(details, "نمونهٔ متن — اگر درست نیست، دکمهٔ زیر را بزنید:", 15);
        preview = Ui.text(details, "", 15);
        Ui.button(details, "متن درست نیست ← تشخیص بعدی", () -> {
            if (!selectors.isEmpty()) { choice = (choice + 1) % selectors.size(); show(); }
        });
        from = Ui.input(details, "صفحهٔ شروع", "1");
        to = Ui.input(details, "صفحهٔ پایان", "");
        skip = Ui.input(details, "صفحه‌های حذفی (مثال: ۳، ۵، ۱۰-۱۲)", "");
        Ui.button(details, "تأیید ساختار و ساخت پروژه", this::create);
        ScrollView s = new ScrollView(this);
        s.addView(l);
        setContentView(s);
    }

    private void analyze(String custom) {
        String u = Structure.normalizeUrl(url.getText().toString());
        String t = custom != null ? custom : Structure.guessTemplate(u);
        if (!t.contains("{p}")) { status.setText("شمارهٔ صفحه در نشانی پیدا نشد؛ نشانی یک صفحهٔ داخلی کتاب را بدهید."); return; }
        int mine = ++request;
        details.setVisibility(LinearLayout.GONE);
        status.setText("در حال دریافت…");
        new Thread(() -> {
            try {
                int a = Structure.pageOf(u, t);
                if (a < 0) a = 1;
                Profile p = new Profile(t, "");
                Document d1 = Fetcher.get(p.url(a));
                Document d2 = Fetcher.get(p.url(a + 1));
                int page = a;
                runOnUiThread(() -> {
                    if (mine != request || isFinishing()) return;
                    first = d1; second = d2; firstPage = page; secondPage = page + 1; choice = 0;
                    selectors = Structure.candidates(d1);
                    template.setText(t);
                    String title = Structure.title(d1);
                    String[] parts = t.split("/");
                    if (t.contains("lib.eshia.ir") && parts.length > 4) title += " - جلد " + parts[parts.length - 2];
                    name.setText(title);
                    int last = Structure.lastPage(d1, t);
                    to.setText(last > 0 ? String.valueOf(last) : "");
                    status.setText(last > 0 ? "آخرین صفحهٔ شناسایی‌شده: " + last : "آخرین صفحه پیدا نشد؛ خودتان وارد کنید.");
                    details.setVisibility(LinearLayout.VISIBLE);
                    show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> { if (mine == request) status.setText("خطا: " + e.getMessage()); });
            }
        }).start();
    }

    private void show() {
        preview.setText(sample(first, firstPage) + "\n\n" + sample(second, secondPage));
    }

    private String sample(Document d, int page) {
        try {
            PageResult r = PageParser.parse(d, selectors.get(choice), page);
            String s = r.kind == PageResult.Kind.TEXT ? r.text : r.kind == PageResult.Kind.BLANK ? "(خالی)" : "(تصویری)";
            return "◆ صفحهٔ " + page + ":\n" + (s.length() > 500 ? s.substring(0, 500) + "…" : s);
        } catch (Exception e) {
            return "◆ صفحهٔ " + page + ": " + e.getMessage();
        }
    }

    private void create() {
        try {
            int a = Integer.parseInt(Digits.latin(from.getText().toString().trim()));
            int b = Integer.parseInt(Digits.latin(to.getText().toString().trim()));
            if (a < 0 || b < a || b - a > 100000) throw new IllegalArgumentException("محدودهٔ صفحات نادرست است");
            Set<Integer> out = Digits.pageList(skip.getText().toString());
            List<Integer> pages = new ArrayList<>();
            for (int i = a; i <= b; i++) if (!out.contains(i)) pages.add(i);
            if (pages.isEmpty()) throw new IllegalArgumentException("صفحه‌ای باقی نماند");
            String t = template.getText().toString().trim();
            if (!t.contains("{p}")) throw new IllegalArgumentException("الگو باید {p} داشته باشد");
            long id = Db.get(this).create(name.getText().toString().trim(), new Profile(t, selectors.get(choice)), pages);
            startActivity(new Intent(this, ProjectActivity.class).putExtra("id", id));
            finish();
        } catch (NumberFormatException e) {
            Toast.makeText(this, "صفحهٔ شروع و پایان را وارد کنید", Toast.LENGTH_LONG).show();
        } catch (IllegalArgumentException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
