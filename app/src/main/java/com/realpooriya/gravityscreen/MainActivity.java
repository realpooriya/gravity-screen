package com.realpooriya.gravityscreen;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private LinearLayout root, card;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = Prefs.get(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(18), dp(24), dp(18), dp(24));

        TextView title = text("Gravity Screen", 28, R.color.text);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);
        root.addView(text("خاموش شدن خودکار صفحه روی میز", 14, R.color.muted));

        newCard();
        toggle("روشن / خاموش", "enabled");

        newCard();
        heading("تأخیر خاموش شدن");
        LinearLayout row = new LinearLayout(this);
        number(row, "ثانیه", "seconds", 2, 4);
        number(row, "میلی‌ثانیه", "millis", 0, 3);
        card.addView(row);

        newCard();
        slider("حساسیت حرکت", "sensitivity", 1, 10, 6);
        slider("حداکثر شیب (درجه)", "tilt", 1, 45, 10);

        newCard();
        heading("حالت");
        modes();

        newCard();
        toggle("هنگام پخش صدا قفل نشود", "keepWhileSound");

        Button access = new Button(this);
        access.setText("فعال‌سازی دسترسی (Accessibility)");
        access.setAllCaps(false);
        access.setTextSize(16);
        access.setTextColor(getColor(R.color.bg));
        access.setBackground(box(R.color.accent, 16));
        access.setStateListAnimator(null);
        access.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(54));
        params.topMargin = dp(20);
        root.addView(access, params);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable box(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(getColor(color));
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(getColor(color));
        return view;
    }

    private void newCard() {
        card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(box(R.color.card, 20));
        card.setPadding(dp(18), dp(14), dp(18), dp(14));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(14);
        root.addView(card, params);
    }

    private void heading(String value) {
        TextView view = text(value, 14, R.color.muted);
        view.setPadding(0, 0, 0, dp(10));
        card.addView(view);
    }

    private void toggle(String title, String key) {
        Switch view = new Switch(this);
        view.setText(title);
        view.setTextSize(16);
        view.setMinHeight(dp(48));
        view.setChecked(prefs.getBoolean(key, true));
        view.setOnCheckedChangeListener((b, on) -> prefs.edit().putBoolean(key, on).apply());
        card.addView(view);
    }

    private void number(LinearLayout row, String title, String key, int fallback, int maxDigits) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(maxDigits)});
        input.setText(String.valueOf(prefs.getInt(key, fallback)));
        input.setTextSize(24);
        input.setGravity(Gravity.CENTER);
        input.setBackground(box(R.color.field, 14));
        input.setPadding(dp(8), dp(12), dp(8), dp(12));
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) {
                int value = 0;
                try {
                    value = Integer.parseInt(s.toString());
                } catch (NumberFormatException ignored) {
                    // empty field counts as zero
                }
                prefs.edit().putInt(key, value).apply();
            }
        });
        column.addView(input, new LinearLayout.LayoutParams(-1, -2));
        TextView caption = text(title, 12, R.color.muted);
        caption.setGravity(Gravity.CENTER);
        caption.setPadding(0, dp(6), 0, 0);
        column.addView(caption, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
        params.setMargins(dp(5), 0, dp(5), 0);
        row.addView(column, params);
    }

    private void slider(String title, String key, int min, int max, int fallback) {
        int current = prefs.getInt(key, fallback);
        TextView label = text(title + ": " + current, 16, R.color.text);
        label.setPadding(0, dp(6), 0, dp(6));
        card.addView(label);
        SeekBar bar = new SeekBar(this);
        bar.setMin(min);
        bar.setMax(max);
        bar.setProgress(current);
        bar.setPadding(dp(12), dp(10), dp(12), dp(14));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int value, boolean fromUser) {
                label.setText(title + ": " + value);
                prefs.edit().putInt(key, value).apply();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        card.addView(bar);
    }

    private void modes() {
        RadioGroup group = new RadioGroup(this);
        group.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = {"هر دو", "رو به بالا", "رو به پایین"};
        int[][] states = {{android.R.attr.state_checked}, {}};
        for (int i = 0; i < names.length; i++) {
            RadioButton button = new RadioButton(this);
            button.setId(i + 1);
            button.setText(names[i]);
            button.setButtonDrawable(null);
            button.setGravity(Gravity.CENTER);
            StateListDrawable background = new StateListDrawable();
            background.addState(states[0], box(R.color.accent, 12));
            background.addState(states[1], box(R.color.field, 12));
            button.setBackground(background);
            button.setTextColor(new ColorStateList(states,
                    new int[] {getColor(R.color.bg), getColor(R.color.text)}));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(46), 1);
            params.setMargins(dp(3), 0, dp(3), 0);
            group.addView(button, params);
        }
        group.check(prefs.getInt("mode", Prefs.MODE_BOTH) + 1);
        group.setOnCheckedChangeListener((g, id) -> prefs.edit().putInt("mode", id - 1).apply());
        card.addView(group);
    }
}
