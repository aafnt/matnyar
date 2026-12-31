package ir.matnyar.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import ir.matnyar.app.core.Names;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    }

    @Override protected void onResume() {
        super.onResume();
        LinearLayout l = Ui.column(this);
        Ui.button(l, "＋ پروژهٔ جدید", () -> startActivity(new Intent(this, NewProjectActivity.class)));
        Db db = Db.get(this);
        if (db.ids().size() > 1) Ui.button(l, "خروجی ترکیبی چند جلد", this::combine);
        for (long[] row : db.ids()) {
            long id = row[0];
            int[] n = db.counts(id);
            int total = n[0] + n[1] + n[2] + n[3] + n[4];
            Button btn = Ui.button(l, db.name(id) + "\n" + (total - n[0]) + " از " + total + " صفحه",
                    () -> startActivity(new Intent(this, ProjectActivity.class).putExtra("id", id)));
            btn.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this).setMessage("این پروژه و متن‌هایش حذف شود؟")
                        .setPositiveButton("حذف", (d, w) -> {
                            if (ExtractService.running != id) { db.delete(id); onResume(); }
                        }).setNegativeButton("انصراف", null).show();
                return true;
            });
        }
        if (!db.ids().isEmpty()) Ui.text(l, "برای حذف پروژه، انگشت را روی آن نگه دارید.", 12);
        ScrollView s = new ScrollView(this);
        s.addView(l);
        setContentView(s);
    }

    private void combine() {
        Db db = Db.get(this);
        List<Long> ids = new ArrayList<>();
        for (long[] row : db.ids()) ids.add(row[0]);
        ids.sort((a, b) -> Names.compare(db.name(a), db.name(b)));
        String[] names = new String[ids.size()];
        for (int i = 0; i < names.length; i++) names[i] = db.name(ids.get(i));
        boolean[] on = new boolean[names.length];
        new AlertDialog.Builder(this).setTitle("جلدها را انتخاب کنید")
                .setMultiChoiceItems(names, on, (d, i, c) -> on[i] = c)
                .setPositiveButton("ادامه", (d, w) -> {
                    long[] chosen = new long[ids.size()];
                    int n = 0;
                    for (int i = 0; i < on.length; i++) if (on[i]) chosen[n++] = ids.get(i);
                    if (n > 0) startActivity(new Intent(this, ExportActivity.class).putExtra("ids", Arrays.copyOf(chosen, n)));
                }).setNegativeButton("انصراف", null).show();
    }
}
