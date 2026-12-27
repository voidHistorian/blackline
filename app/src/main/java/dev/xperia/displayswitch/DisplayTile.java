// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.content.pm.PackageManager;
import android.content.Intent;
import android.graphics.Point;
import android.os.Build;
import android.os.IBinder;
import android.os.Parcel;
import android.os.SystemClock;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

/** One device, one display, two matched profiles. No receiver or background service. */
public final class DisplayTile extends TileService {
    static final String GRANT = "android.permission.WRITE_SECURE_SETTINGS";
    private static long nextTap;


    // Android 11 IWindowManager. Verified on this Sony's framework.jar.
    // All writes are checked by WindowManagerService under the app's own UID.
    static final class Display {
        private static final String WM = "android.view.IWindowManager";
        private static final int INITIAL_SIZE=6, BASE_SIZE=7, SET_SIZE=8, RESET_SIZE=9,
            INITIAL_DPI=10, BASE_DPI=11, SET_DPI=12, RESET_DPI=13;
        private final IBinder window;

        Display() throws Exception {
            if (!Profile.supported(Build.VERSION.SDK_INT, Build.MANUFACTURER, Build.MODEL,
                    Build.DISPLAY, android.os.Process.myUid())) {
                throw new IllegalStateException("Unsupported device");
            }
            window = (IBinder) Class.forName("android.os.ServiceManager")
                .getMethod("getService", String.class).invoke(null, "window");
            if (window == null || !WM.equals(window.getInterfaceDescriptor())
                    || !new Point(1096,2560).equals(call(INITIAL_SIZE))
                    || !Integer.valueOf(420).equals(call(INITIAL_DPI))) {
                throw new IllegalStateException("Unexpected display");
            }
        }

        private Object call(int code, int... args) throws Exception {
            Parcel in = Parcel.obtain(), out = Parcel.obtain();
            try {
                in.writeInterfaceToken(WM);
                in.writeInt(0); // primary display
                for (int value : args) in.writeInt(value);
                if (!window.transact(code, in, out, 0)) throw new IllegalStateException();
                out.readException();
                if (code == INITIAL_SIZE || code == BASE_SIZE) {
                    if (out.readInt() == 0) throw new IllegalStateException();
                    return Point.CREATOR.createFromParcel(out);
                }
                if (code == INITIAL_DPI || code == BASE_DPI) return out.readInt();
                return null;
            } finally {
                out.recycle();
                in.recycle();
            }
        }

        Profile read() throws Exception {
            Point p = (Point) call(BASE_SIZE);
            int dpi = (Integer) call(BASE_DPI);
            return Profile.classify(p.x, p.y, dpi);
        }

        private void restore() throws Exception {
            try { call(RESET_DPI, 0); } finally { call(RESET_SIZE); }
        }

        void change(Profile from) throws Exception {
            if (from == Profile.CUSTOM || read() != from) throw new IllegalStateException();
            Profile goal = from == Profile.AUTO ? Profile.HIGH : Profile.AUTO;
            try {
                if (goal == Profile.HIGH) {
                    call(SET_SIZE, 1644, 3840);
                    call(SET_DPI, 630, 0);
                } else restore();
                if (read() != goal) throw new IllegalStateException("Readback failed");
            } catch (Exception e) {
                restore();
                throw e;
            }
        }
    }

    @Override public void onStartListening() { refresh(); }

    private void refresh() {
        Tile tile = getQsTile();
        if (tile == null) return;
        tile.setLabel("4K display");
        tile.setState(Tile.STATE_UNAVAILABLE);
        String description = "Unavailable";
        try {
            if (checkSelfPermission(GRANT) != PackageManager.PERMISSION_GRANTED) {
                description = "Setup needed";
            } else {
                Profile state = new Display().read();
                if (state == Profile.CUSTOM) description = "Custom size";
                else {
                    boolean high = state == Profile.HIGH;
                    tile.setState(high ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
                    description = high ? "3840 × 1644" :
                        state == Profile.PARTIAL ? "Tap to reset" : "Sony Auto";
                }
            }
        } catch (Exception ignored) { /* Stay unavailable on any unexpected build. */ }
        tile.setSubtitle(description);
        tile.setContentDescription("4K display, " + description);
        tile.updateTile();
    }

    @Override public void onClick() {
        if (isLocked()) unlockAndRun(this::toggle);
        else toggle();
    }

    private void toggle() {
        long now = SystemClock.elapsedRealtime();
        if (now < nextTap) return;
        nextTap = now + 1800;
        try {
            if (checkSelfPermission(GRANT) != PackageManager.PERMISSION_GRANTED)
                throw new SecurityException();
            Display display = new Display();
            Profile state = display.read();
            display.change(state);
            startActivityAndCollapse(new Intent(this, Refresh.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION)
                .putExtra("high", state == Profile.AUTO));
        } catch (Exception e) {
            Toast.makeText(this, "Display switch unavailable. Check the tile.", Toast.LENGTH_LONG).show();
        }
        refresh();
    }
}
