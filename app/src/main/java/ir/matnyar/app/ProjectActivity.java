package ir.matnyar.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;

public class ProjectActivity extends Activity {
    private long id;
    private TextView info;
    private Button run;
    private ArrayAdapter<String> adapter;
    private List<int[]> rows = new ArrayList<>();
    private String last = "";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() { refresh(); handler.postDelayed(this, 1000); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        id = getIntent().getLongExtra("id", 0);
        LinearLayout l = Ui.column(this);
        Ui.text(l, Db.get(this).name(id), 18);
        info = Ui.text(l, "", 14);
        run = Ui.button(l, "", this::toggle);
        LinearLayout row = new LinearLayout(this);
        l.addView(row);
        Ui.button(row, "تلاش مجدد ناموفق‌ها", () -> { Db.get(this).retryFailed(id); refresh(); });
        Ui.button(row, "خروجی", () -> startActivity(new Intent(this, ExportActivity.class).putExtra("ids", new long[]{id})));
        ListView list = new ListView(this);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<>());
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, pos, x) -> startActivity(
                new Intent(this, PageActivity.class).putExtra("id", id).putExtra("page", rows.get(pos)[0])));
        l.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(l);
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
}
