// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraManager;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.HashSet;
import java.util.Set;

public final class ShutterService extends AccessibilityService {
    // UK J8110 GPIO layout. Half-press is a different scan code (528).
    private static final int FULL_PRESS = 766;
    private static final String FLASH = "0";
    private final Handler main = new Handler(Looper.getMainLooper());
    private final DoubleClick clicks = new DoubleClick();
    private final Runnable expire = clicks::reset;
    private final Set<String> busy = new HashSet<>();
    private CameraManager cameras;
    private boolean connected, rearReady, torchAvailable, lit;
    private static boolean active;

    static boolean running() { return active; }

    private void cancelPair() {
        main.removeCallbacks(expire);
        clicks.reset();
    }

    private final CameraManager.AvailabilityCallback availability =
            new CameraManager.AvailabilityCallback() {
        @Override public void onCameraAvailable(String id) {
            busy.remove(id);
            if (FLASH.equals(id)) rearReady = true;
        }
        @Override public void onCameraUnavailable(String id) {
            if (FLASH.equals(id)) rearReady = false;
            busy.add(id);
            cancelPair();
        }
    };

    private final CameraManager.TorchCallback torch = new CameraManager.TorchCallback() {
        @Override public void onTorchModeChanged(String id, boolean enabled) {
            if (!FLASH.equals(id)) return;
            torchAvailable = true;
            lit = enabled;
            cancelPair();
        }
        @Override public void onTorchModeUnavailable(String id) {
            if (!FLASH.equals(id)) return;
            torchAvailable = lit = false;
            cancelPair();
        }
    };

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        if (connected) return;
        // Binding is the user's explicit choice in Android Accessibility.
        if (!FeaturePolicy.flashlight(Features.supportedLight(), Features.standaloneLight(this), true)) {
            Toast.makeText(this,"Check device support and turn off standalone Shutter Light first.",
                    Toast.LENGTH_LONG).show();
            disableSelf();
            return;
        }
        cameras = getSystemService(CameraManager.class);
        if (cameras == null) {
            disableSelf();
            return;
        }
        try {
            cameras.registerAvailabilityCallback(availability, main);
            cameras.registerTorchCallback(torch, main);
            active = connected = true;
        } catch (SecurityException | IllegalArgumentException ex) {
            cameras.unregisterAvailabilityCallback(availability);
            Toast.makeText(this, "Torch controls unavailable. Shortcut disabled.", Toast.LENGTH_LONG).show();
            disableSelf();
        }
    }

    @Override protected boolean onKeyEvent(KeyEvent event) {
        // No window events or window content requested. Never intercept any key.
        if (event.getKeyCode() != KeyEvent.KEYCODE_CAMERA || event.getScanCode() != FULL_PRESS) {
            return false;
        }
        if (!canToggle() || event.isCanceled() || event.getRepeatCount() != 0 || event.isLongPress()) {
            cancelPair();
            return false;
        }

        main.removeCallbacks(expire);
        switch (event.getAction()) {
            case KeyEvent.ACTION_DOWN:
                clicks.press(event.getDownTime());
                main.postDelayed(expire, DoubleClick.MAX_HOLD_MS + 100);
                break;
            case KeyEvent.ACTION_UP:
                if (clicks.release(event.getDownTime(), event.getEventTime())) {
                    // Return the original key to Android before performing the torch operation.
                    main.post(this::toggle);
                } else {
                    main.postDelayed(expire, DoubleClick.MAX_GAP_MS + 100);
                }
                break;
            default:
                cancelPair();
        }
        return false;
    }

    private boolean canToggle() {
        // The screen may be off. Never wake the display or dismiss the keyguard.
        return connected && torchAvailable && rearReady && busy.isEmpty();
    }

    private void toggle() {
        if (!canToggle()) return;
        if (Features.standaloneLight(this)) {
            disableSelf();
            return;
        }
        try {
            cameras.setTorchMode(FLASH, !lit);
            // The callback supplies the actual state, including changes from Quick Settings.
        } catch (CameraAccessException | IllegalArgumentException | SecurityException ex) {
            Toast.makeText(this, "Flashlight unavailable. Try Quick Settings.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { cancelPair(); }

    @Override public boolean onUnbind(Intent intent) {
        if (connected) {
            active = connected = false;
            cameras.unregisterTorchCallback(torch);
            cameras.unregisterAvailabilityCallback(availability);
        }
        main.removeCallbacksAndMessages(null);
        cancelPair();
        busy.clear();
        rearReady = torchAvailable = lit = false;
        return super.onUnbind(intent);
    }

    @Override protected void dump(FileDescriptor fd, PrintWriter out, String[] args) {
        // USB diagnostic state only. No pressed keys, timestamps or app names.
        out.println("Shutter Light connected=" + connected + " cameraIdle=" + (rearReady && busy.isEmpty())
                + " torchAvailable=" + torchAvailable + " torchOn=" + lit);
    }
}
