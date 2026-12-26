package com.realpooriya.gravityscreen;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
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
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = Prefs.get(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        Button access = new Button(this);
        access.setText("فعال‌سازی دسترسی (Accessibility)");
        access.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(access);

        toggle("روشن / خاموش", "enabled");
        number("تأخیر (ثانیه)", "seconds", 2, 4);
        number("تأخیر (میلی‌ثانیه)", "millis", 0, 3);
        slider("حساسیت حرکت", "sensitivity", 1, 10, 6);
        slider("حداکثر شیب (درجه)", "tilt", 1, 45, 10);
        modes();
        toggle("هنگام پخش صدا قفل نشود", "keepWhileSound");

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(16);
        view.setPadding(0, 32, 0, 8);
        root.addView(view);
        return view;
    }

    private void toggle(String title, String key) {
        Switch view = new Switch(this);
        view.setText(title);
        view.setTextSize(16);
        view.setPadding(0, 32, 0, 8);
        view.setChecked(prefs.getBoolean(key, true));
        view.setOnCheckedChangeListener((b, on) -> prefs.edit().putBoolean(key, on).apply());
        root.addView(view);
    }

    private void number(String title, String key, int fallback, int maxDigits) {
        label(title);
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(maxDigits)});
        input.setText(String.valueOf(prefs.getInt(key, fallback)));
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
        root.addView(input);
    }

    private void slider(String title, String key, int min, int max, int fallback) {
        int current = prefs.getInt(key, fallback);
        TextView text = label(title + ": " + current);
        SeekBar bar = new SeekBar(this);
        bar.setMin(min);
        bar.setMax(max);
        bar.setProgress(current);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int value, boolean fromUser) {
                text.setText(title + ": " + value);
                prefs.edit().putInt(key, value).apply();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        root.addView(bar);
    }

    private void modes() {
        label("حالت");
        RadioGroup group = new RadioGroup(this);
        String[] names = {"هر دو طرف", "فقط صفحه رو به بالا", "فقط صفحه رو به پایین"};
        int current = prefs.getInt("mode", Prefs.MODE_BOTH);
        for (int i = 0; i < names.length; i++) {
            RadioButton button = new RadioButton(this);
            button.setId(i + 1);
            button.setText(names[i]);
            group.addView(button);
        }
        group.check(current + 1);
        group.setOnCheckedChangeListener((g, id) -> prefs.edit().putInt("mode", id - 1).apply());
        root.addView(group);
    }
}
