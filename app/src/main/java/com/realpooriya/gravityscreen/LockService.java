package com.realpooriya.gravityscreen;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

public class LockService extends AccessibilityService implements SensorEventListener {
    private static final float ARM_MARGIN_DEGREES = 3f;

    private SensorManager sensors;
    private AudioManager audio;
    private SharedPreferences prefs;
    private final float[] gravity = new float[3];
    private boolean listening, hasSample;
    // Armed only after the phone has left the resting position while the screen is on,
    // so waking a phone that is still lying on the table does not lock it again.
    private boolean armed;
    private long restingSince;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private View blackout;

    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_SCREEN_ON.equals(intent.getAction())) {
                removeBlackout();
                start();
            } else {
                stop();
            }
        }
    };

    @Override
    protected void onServiceConnected() {
        sensors = (SensorManager) getSystemService(SENSOR_SERVICE);
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        prefs = Prefs.get(this);
        IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        registerReceiver(screenReceiver, filter);
        if (((PowerManager) getSystemService(POWER_SERVICE)).isInteractive()) start();
    }

    private void start() {
        if (listening) return;
        Sensor accelerometer = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (accelerometer == null) return;
        hasSample = false;
        armed = false;
        listening = sensors.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
    }

    private void stop() {
        if (!listening) return;
        sensors.unregisterListener(this);
        listening = false;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        long now = SystemClock.elapsedRealtime();
        if (!hasSample) {
            System.arraycopy(event.values, 0, gravity, 0, 3);
            hasSample = true;
            restingSince = now;
            return;
        }
        float dx = event.values[0] - gravity[0];
        float dy = event.values[1] - gravity[1];
        float dz = event.values[2] - gravity[2];
        for (int i = 0; i < 3; i++) gravity[i] += 0.2f * (event.values[i] - gravity[i]);

        if (!prefs.getBoolean("enabled", true)) {
            armed = false;
            restingSince = now;
            return;
        }

        double norm = Math.sqrt(gravity[0] * gravity[0] + gravity[1] * gravity[1]
                + gravity[2] * gravity[2]);
        if (norm < 1) return;
        double tilt = Math.toDegrees(Math.acos(Math.min(1, Math.abs(gravity[2]) / norm)));
        int mode = prefs.getInt("mode", Prefs.MODE_BOTH);
        boolean sideAllowed = mode == Prefs.MODE_BOTH
                || (mode == Prefs.MODE_FACE_UP && gravity[2] > 0)
                || (mode == Prefs.MODE_FACE_DOWN && gravity[2] < 0);
        int maxTilt = prefs.getInt("tilt", 10);

        if (!sideAllowed || tilt > maxTilt + ARM_MARGIN_DEGREES) armed = true;

        // sensitivity 1..10 maps to a movement threshold of 1.5..0.15 m/s^2
        float threshold = 0.15f * (11 - prefs.getInt("sensitivity", 6));
        boolean moving = Math.sqrt(dx * dx + dy * dy + dz * dz) > threshold;

        if (!sideAllowed || tilt > maxTilt || moving || blockedByAudio()) {
            restingSince = now;
            return;
        }
        long delay = prefs.getInt("seconds", 2) * 1000L + prefs.getInt("millis", 0);
        if (armed && now - restingSince >= delay) {
            armed = false;
            lockInstantly();
        }
    }

    // The system always fades the screen out when locking. Covering it with black first
    // makes the screen go dark at once, so the fade is not visible.
    private void lockInstantly() {
        showBlackout();
        handler.postDelayed(() -> performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN), 60);
        handler.postDelayed(this::removeBlackout, 1200);
    }

    private void showBlackout() {
        if (blackout != null) return;
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_FULLSCREEN,
                PixelFormat.OPAQUE);
        params.screenBrightness = 0f;
        params.windowAnimations = 0;
        if (Build.VERSION.SDK_INT >= 30) {
            params.setFitInsetsTypes(0);
            params.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        } else {
            params.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        View view = new View(this);
        view.setBackgroundColor(Color.BLACK);
        ((WindowManager) getSystemService(WINDOW_SERVICE)).addView(view, params);
        blackout = view;
    }

    private void removeBlackout() {
        if (blackout == null) return;
        ((WindowManager) getSystemService(WINDOW_SERVICE)).removeView(blackout);
        blackout = null;
    }

    private boolean blockedByAudio() {
        // Never lock during a call or while ringing.
        if (audio.getMode() != AudioManager.MODE_NORMAL) return true;
        return prefs.getBoolean("keepWhileSound", true) && audio.isMusicActive();
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}

    @Override
    public boolean onUnbind(Intent intent) {
        stop();
        handler.removeCallbacksAndMessages(null);
        removeBlackout();
        unregisterReceiver(screenReceiver);
        return super.onUnbind(intent);
    }
}
