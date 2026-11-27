package pt.nesthub.tablet.ui.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

object HomeLauncher {
    private const val HOME_ALIAS = "pt.nesthub.tablet.HomeLauncher"

    fun isHomeRoleEnabled(context: Context): Boolean =
        context.packageManager.getComponentEnabledSetting(ComponentName(context, HOME_ALIAS)) ==
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED

    fun enableHomeRole(context: Context) {
        context.packageManager.setComponentEnabledSetting(
            ComponentName(context, HOME_ALIAS),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
    }

    fun promptChooseHome(context: Context) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(intent)
    }
}