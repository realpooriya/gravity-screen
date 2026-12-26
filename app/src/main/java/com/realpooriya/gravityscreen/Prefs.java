package com.realpooriya.gravityscreen;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static final int MODE_BOTH = 0, MODE_FACE_UP = 1, MODE_FACE_DOWN = 2;

    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }
}
