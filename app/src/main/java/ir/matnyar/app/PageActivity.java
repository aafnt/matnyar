package ir.matnyar.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/** بازبینی و اصلاح دستی متن یک صفحه. */
public class PageActivity extends Activity {
    private long id;
    private int page;
    private EditText editor;
    private String original = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        id = getIntent().getLongExtra("id", 0);
        page = getIntent().getIntExtra("page", 0);
        Db db = Db.get(this);
        LinearLayout l = Ui.column(this);
        String error = db.error(id, page);
        Ui.text(l, "صفحهٔ " + page + (error == null ? "" : " — خطا: " + error), 16);
        editor = new EditText(this);
        editor.setGravity(Gravity.TOP);
        editor.setTextDirection(View.TEXT_DIRECTION_RTL);
        String t = db.text(id, page);
        original = t == null ? "" : t;
        editor.setText(original);
        l.addView(editor, new LinearLayout.LayoutParams(-1, 0, 1));
        Ui.button(l, "ذخیرهٔ اصلاحات", () -> { save(); finish(); });
        Ui.button(l, "استخراج دوبارهٔ این صفحه", () -> new AlertDialog.Builder(this)
                .setMessage("اصلاحات دستی این صفحه پاک می‌شود و صفحه در صف استخراج قرار می‌گیرد.")
                .setPositiveButton("ادامه", (d, w) -> {
                    db.edit(id, page, null);
                    db.getWritableDatabase().execSQL("UPDATE page SET status=0 WHERE project=" + id + " AND num=" + page);
                    original = editor.getText().toString();
                    finish();
                }).setNegativeButton("انصراف", null).show());
        setContentView(l);
    }

    private void save() {
        String now = editor.getText().toString();
        if (!now.equals(original)) { Db.get(this).edit(id, page, now); original = now; }
    }

    @Override protected void onPause() { super.onPause(); save(); }
}
