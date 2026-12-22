package os.osmium.privacy;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/** Lockdown: an admin lock makes Android refuse fingerprint until the PIN is entered. */
public class Admin extends DeviceAdminReceiver {
    static ComponentName name(Context c) { return new ComponentName(c, Admin.class); }

    static DevicePolicyManager dpm(Context c) {
        return (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
    }

    static boolean on(Context c) { return dpm(c).isAdminActive(name(c)); }

    static Intent ask(Context c) {
        return new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, name(c))
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, c.getString(R.string.admin_why));
    }

    static void lock(Context c) { dpm(c).lockNow(); }
}
