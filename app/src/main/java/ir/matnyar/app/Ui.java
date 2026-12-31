package ir.matnyar.app;

import android.app.Activity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    static LinearLayout column(Activity a) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int p = (int) (14 * a.getResources().getDisplayMetrics().density);
        l.setPadding(p, p, p, p);
        return l;
    }
    static TextView text(LinearLayout parent, String s, int sp) {
        TextView t = new TextView(parent.getContext());
        t.setText(s);
        t.setTextSize(sp);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setPadding(0, 8, 0, 8);
        parent.addView(t);
        return t;
    }
    static Button button(LinearLayout parent, String s, Runnable r) {
        Button b = new Button(parent.getContext());
        b.setText(s);
        b.setAllCaps(false);
        b.setOnClickListener(v -> r.run());
        parent.addView(b);
        return b;
    }
    static EditText input(LinearLayout parent, String hint, String value) {
        text(parent, hint, 13);
        EditText e = new EditText(parent.getContext());
        e.setText(value);
        e.setSingleLine(true);
        parent.addView(e);
        return e;
    }
}
