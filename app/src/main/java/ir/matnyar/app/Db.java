package ir.matnyar.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import ir.matnyar.app.core.Exporter;
import ir.matnyar.app.core.PageResult;
import ir.matnyar.app.core.Profile;
import java.util.ArrayList;
import java.util.List;

/** پروژه‌ها و صفحه‌ها؛ هر صفحه بلافاصله ذخیره می‌شود تا ادامه از همان‌جا ممکن باشد. */
final class Db extends SQLiteOpenHelper {
    static final int PENDING = 0, OK = 1, BLANK = 2, IMAGE = 3, FAILED = 4;
    static final String[] LABEL = {"در انتظار", "استخراج شد", "خالی", "تصویری", "ناموفق"};
    private static Db instance;

    static synchronized Db get(Context c) {
        if (instance == null) instance = new Db(c.getApplicationContext());
        return instance;
    }
    private Db(Context c) { super(c, "matnyar.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE project(id INTEGER PRIMARY KEY, name TEXT, template TEXT, selector TEXT)");
        d.execSQL("CREATE TABLE page(project INTEGER, num INTEGER, status INTEGER DEFAULT 0, text TEXT, edited TEXT, error TEXT, PRIMARY KEY(project,num))");
    }
    @Override public void onUpgrade(SQLiteDatabase d, int a, int b) { }

    long create(String name, Profile p, List<Integer> pages) {
        SQLiteDatabase d = getWritableDatabase();
        d.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("name", name); v.put("template", p.template); v.put("selector", p.selector);
            long id = d.insertOrThrow("project", null, v);
            for (int n : pages) d.execSQL("INSERT INTO page(project,num) VALUES(?,?)", new Object[]{id, n});
            d.setTransactionSuccessful();
            return id;
        } finally { d.endTransaction(); }
    }

    List<long[]> ids() {
        List<long[]> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id FROM project ORDER BY id DESC", null)) {
            while (c.moveToNext()) out.add(new long[]{c.getLong(0)});
        }
        return out;
    }
    String name(long id) { return one("SELECT name FROM project WHERE id=" + id); }
    Profile profile(long id) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT template,selector FROM project WHERE id=" + id, null)) {
            return c.moveToNext() ? new Profile(c.getString(0), c.getString(1)) : null;
        }
    }
    private String one(String sql) {
        try (Cursor c = getReadableDatabase().rawQuery(sql, null)) { return c.moveToNext() ? c.getString(0) : null; }
    }

    int[] counts(long id) {
        int[] n = new int[5];
        try (Cursor c = getReadableDatabase().rawQuery("SELECT status,COUNT(*) FROM page WHERE project=" + id + " GROUP BY status", null)) {
            while (c.moveToNext()) n[c.getInt(0)] = c.getInt(1);
        }
        return n;
    }
    List<int[]> pages(long id) {
        List<int[]> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT num,status,edited IS NOT NULL FROM page WHERE project=" + id + " ORDER BY num", null)) {
            while (c.moveToNext()) out.add(new int[]{c.getInt(0), c.getInt(1), c.getInt(2)});
        }
        return out;
    }
    /** صفحهٔ بعدیِ در انتظار، یا ۱- */
    int next(long id) {
        String s = one("SELECT MIN(num) FROM page WHERE status=0 AND project=" + id);
        return s == null ? -1 : Integer.parseInt(s);
    }
    void save(long id, int num, PageResult r) {
        int status = r.kind == PageResult.Kind.TEXT ? OK : r.kind == PageResult.Kind.BLANK ? BLANK : IMAGE;
        getWritableDatabase().execSQL("UPDATE page SET status=?,text=?,error=NULL WHERE project=? AND num=?", new Object[]{status, r.text, id, num});
    }
    void fail(long id, int num, String error) {
        getWritableDatabase().execSQL("UPDATE page SET status=4,error=? WHERE project=? AND num=?", new Object[]{error, id, num});
    }
    void retryFailed(long id) { getWritableDatabase().execSQL("UPDATE page SET status=0 WHERE status=4 AND project=" + id); }

    String text(long id, int num) { return one("SELECT COALESCE(edited,text) FROM page WHERE project=" + id + " AND num=" + num); }
    String error(long id, int num) { return one("SELECT error FROM page WHERE project=" + id + " AND num=" + num); }
    void edit(long id, int num, String value) {
        getWritableDatabase().execSQL("UPDATE page SET edited=? WHERE project=? AND num=?", new Object[]{value, id, num});
    }
    /** صفحه‌های یک یا چند جلد به ترتیب؛ عنوان جلد فقط در خروجی ترکیبی می‌آید. */
    List<Exporter.Page> export(long[] ids) {
        List<Exporter.Page> out = new ArrayList<>();
        for (long id : ids) {
            String volume = ids.length > 1 ? name(id) : null;
            int previous = -1;
            boolean gap = false;
            try (Cursor c = getReadableDatabase().rawQuery("SELECT num,status,COALESCE(edited,text) FROM page WHERE project=" + id + " ORDER BY num", null)) {
                while (c.moveToNext()) {
                    int num = c.getInt(0), status = c.getInt(1);
                    String text = c.getString(2);
                    if (previous >= 0 && num != previous + 1) gap = true; // صفحهٔ حذف‌شده
                    previous = num;
                    if (text != null && !text.trim().isEmpty()) {
                        out.add(new Exporter.Page(num, text, gap, volume));
                        volume = null;
                        gap = false;
                    } else if (status == PENDING || status == FAILED) gap = true;
                }
            }
        }
        return out;
    }
    void delete(long id) {
        getWritableDatabase().execSQL("DELETE FROM page WHERE project=" + id);
        getWritableDatabase().execSQL("DELETE FROM project WHERE id=" + id);
    }
}
