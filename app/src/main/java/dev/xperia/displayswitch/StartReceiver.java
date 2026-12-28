// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Content-trigger jobs do not survive a restart or an update, so set the watch again. */
public final class StartReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            Watch.apply(context);
        }
    }
}
