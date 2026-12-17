package io.freemytv;

import android.accessibilityservice.AccessibilityService;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Routes the Philco IR Exit key to RetroArch's keyboard quit binding. */
public final class RetroExitService extends AccessibilityService {
    private static final String PLAYER = "com.retroarch.browser.retroactivity.RetroActivity";
    private static final String QUIT =
            "if dumpsys window | grep mCurrentFocus | grep -qF 'com.retroarch.ra32/" + PLAYER
            + "'; then input keyboard keyevent 111; fi";

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private boolean inGame;

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        CharSequence activity = event.getClassName();
        inGame = RetroGames.PACKAGE.contentEquals(String.valueOf(event.getPackageName()))
                && activity != null && activity.toString().startsWith(PLAYER);
    }

    @Override protected boolean onKeyEvent(KeyEvent event) {
        if (!inGame || event.getKeyCode() != KeyEvent.KEYCODE_BACK || event.getScanCode() != 158)
            return false;

        InputDevice device = event.getDevice();
        if (device == null || device.getVendorId() != 0x3697 || device.getProductId() != 1)
            return false;

        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0)
            worker.execute(this::quitGame);
        return true;
    }

    private void quitGame() {
        try (Adb adb = Adb.connectIfAuthorized(this)) {
            if (adb != null) adb.shell(QUIT);
            else AppLog.w("RetroArch Exit: local debugging connection unavailable");
        } catch (IOException e) {
            AppLog.w("RetroArch Exit: " + e.getMessage());
        }
    }

    @Override public void onInterrupt() {}

    @Override public void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
