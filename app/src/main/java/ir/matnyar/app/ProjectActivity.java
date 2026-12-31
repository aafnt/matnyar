package ir.matnyar.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.*;
import ir.matnyar.app.core.Exporter;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public class ProjectActivity extends Activity {
    private long id;
    private TextView info;
    private Button run;
    private ArrayAdapter<String> adapter;
    private List<int[]> rows = new ArrayList<>();
    private boolean foot = true, numbers = true, headings = true, docx;
    private String last = "";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() { refresh(); handler.postDelayed(this, 1000); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        id = getIntent().getLongExtra("id", 0);
        if (b != null) {
            docx = b.getBoolean("docx"); foot = b.getBoolean("foot");
            numbers = b.getBoolean("numbers"); headings = b.getBoolean("headings");
        }
        LinearLayout l = Ui.column(this);
        Ui.text(l, Db.get(this).name(id), 18);
        info = Ui.text(l, "", 14);
        run = Ui.button(l, "", this::toggle);
        LinearLayout row = new LinearLayout(this);
        l.addView(row);
        Ui.button(row, "تلاش مجدد ناموفق‌ها", () -> { Db.get(this).retryFailed(id); refresh(); });
        Ui.button(row, "خروجی TXT", () -> export(false));
        Ui.button(row, "DOCX", () -> export(true));
        ListView list = new ListView(this);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<>());
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, pos, x) -> startActivity(
                new Intent(this, PageActivity.class).putExtra("id", id).putExtra("page", rows.get(pos)[0])));
        l.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(l);
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putBoolean("docx", docx); b.putBoolean("foot", foot);
        b.putBoolean("numbers", numbers); b.putBoolean("headings", headings);
    }
    @Override protected void onResume() { super.onResume(); last = ""; handler.post(tick); }
    @Override protected void onPause() { super.onPause(); handler.removeCallbacks(tick); }

    private void toggle() {
        Intent i = new Intent(this, ExtractService.class).putExtra("id", id);
        if (ExtractService.running == id) startService(i.setAction("stop"));
        else if (ExtractService.running != 0) Toast.makeText(this, "پروژهٔ دیگری در حال استخراج است", Toast.LENGTH_LONG).show();
        else startForegroundService(i);
    }

    private void refresh() {
        Db db = Db.get(this);
        int[] n = db.counts(id);
        boolean on = ExtractService.running == id;
        run.setText(on ? "⏸ توقف" : n[0] > 0 ? "▶ شروع / ادامهٔ استخراج" : "استخراج تمام شده");
        run.setEnabled(on || n[0] > 0);
        String s = "استخراج‌شده " + n[1] + " · خالی " + n[2] + " · تصویری " + n[3] + " · ناموفق " + n[4] + " · مانده " + n[0]
                + (ExtractService.message.isEmpty() ? "" : "\n" + ExtractService.message);
        if (s.equals(last)) return;
        last = s;
        info.setText(s);
        rows = db.pages(id);
        adapter.setNotifyOnChange(false);
        adapter.clear();
        for (int[] r : rows) adapter.add("صفحهٔ " + r[0] + " — " + Db.LABEL[r[1]] + (r[2] == 1 ? " (ویرایش‌شده)" : ""));
        adapter.notifyDataSetChanged();
    }

    private void export(boolean word) {
        docx = word;
        int[] n = Db.get(this).counts(id);
        boolean[] on = {foot, numbers, headings};
        new AlertDialog.Builder(this)
                .setTitle(n[0] + n[4] > 0 ? "توجه: " + (n[0] + n[4]) + " صفحه هنوز استخراج نشده" : "محتوای خروجی")
                .setMultiChoiceItems(new String[]{"پاورقی‌ها", "شمارهٔ صفحه", "عنوان‌ها"}, on, (d, i, c) -> on[i] = c)
                .setPositiveButton("ذخیره", (d, w) -> {
                    foot = on[0]; numbers = on[1]; headings = on[2];
                    String file = Db.get(this).name(id).replaceAll("[\\\\/:*?\"<>|]", " ") + (docx ? ".docx" : ".txt");
                    startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                            .setType(docx ? "application/vnd.openxmlformats-officedocument.wordprocessingml.document" : "text/plain")
                            .putExtra(Intent.EXTRA_TITLE, file), 2);
                }).setNegativeButton("انصراف", null).show();
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        if (code != 2 || result != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        try (OutputStream os = getContentResolver().openOutputStream(uri, "wt")) {
            List<Exporter.Page> pages = Db.get(this).export(id);
            if (docx) Exporter.docx(os, pages, foot, numbers, headings);
            else Exporter.txt(os, pages, foot, numbers, headings);
            Toast.makeText(this, "ذخیره شد", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "خطا در ذخیره: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
