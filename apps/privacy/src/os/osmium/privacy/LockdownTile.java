package os.osmium.privacy;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class LockdownTile extends TileService {
    @Override public void onStartListening() {
        Tile t = getQsTile();
        if (t == null) return;
        t.setState(1); // inactive: this tile is a button, not a switch
        t.updateTile();
    }

    @Override public void onClick() {
        if (Admin.on(this)) {
            Admin.lock(this);
            return;
        }
        // Not set up yet: open the app, where the Lockdown button asks for the permission.
        Intent i = new Intent(this, MainActivity.class).putExtra("lockdown", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, 0x04000000 /* FLAG_IMMUTABLE */));
        } else {
            startActivityAndCollapse(i);
        }
    }
}
