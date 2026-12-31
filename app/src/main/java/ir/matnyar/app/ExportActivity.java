package ir.matnyar.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;
import ir.matnyar.app.core.Exporter;
import java.io.OutputStream;

/** خروجی یک جلد یا چند جلد در یک فایل. */
public class ExportActivity extends Activity {
    private long[] ids;
    private CheckBox join, numbers, foot, headings;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ids = getIntent().getLongArrayExtra("ids");
        Db db = Db.get(this);
        LinearLayout l = Ui.column(this);
        int missing = 0;
        for (long id : ids) {
            Ui.text(l, db.name(id), 17);
            int[] n = db.counts(id);
            missing += n[Db.PENDING] + n[Db.FAILED];
        }
        if (missing > 0) Ui.text(l, "توجه: " + missing + " صفحه هنوز استخراج نشده است.", 14);
        join = box(l, "اتصال متن بین صفحه‌ها", "join", true);
        numbers = box(l, "شمارهٔ صفحه (اتصال متن را غیرفعال می‌کند)", "numbers", false);
        foot = box(l, "پاورقی‌ها", "foot", true);
        headings = box(l, "عنوان‌ها", "headings", true);
        Ui.button(l, "ذخیرهٔ DOCX", () -> choose(true));
        Ui.button(l, "ذخیرهٔ TXT", () -> choose(false));
        ScrollView s = new ScrollView(this);
        s.addView(l);
        setContentView(s);
    }

    private CheckBox box(LinearLayout l, String label, String key, boolean def) {
        CheckBox c = new CheckBox(this);
        c.setText(label);
        c.setChecked(prefs().getBoolean(key, def));
        c.setOnCheckedChangeListener((v, on) -> prefs().edit().putBoolean(key, on).apply());
        l.addView(c);
        return c;
    }

    private SharedPreferences prefs() { return getSharedPreferences("export", MODE_PRIVATE); }

    private void choose(boolean docx) {
        String name = Db.get(this).name(ids[0]);
        if (ids.length > 1) name = name.replaceAll("\\s*-\\s*جلد\\s*\\d+\\s*$", "") + " - مجموعه " + ids.length + " جلد";
        name = name.replaceAll("[\\\\/:*?\"<>|]", " ") + (docx ? ".docx" : ".txt");
        startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType(docx ? "application/vnd.openxmlformats-officedocument.wordprocessingml.document" : "text/plain")
                .putExtra(Intent.EXTRA_TITLE, name), docx ? 2 : 3);
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        if (result != RESULT_OK || data == null) return;
        Exporter.Options o = new Exporter.Options();
        o.join = join.isChecked(); o.numbers = numbers.isChecked();
        o.foot = foot.isChecked(); o.headings = headings.isChecked();
        try (OutputStream os = getContentResolver().openOutputStream(data.getData(), "wt")) {
            if (code == 2) Exporter.docx(os, Db.get(this).export(ids), o);
            else Exporter.txt(os, Db.get(this).export(ids), o);
            Toast.makeText(this, "ذخیره شد", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "خطا در ذخیره: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
