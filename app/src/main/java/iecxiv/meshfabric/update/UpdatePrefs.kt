package iecxiv.meshfabric.update

import android.content.Context

/** Update preferences. Automatic checks are OFF by default (opt-in, as required by F-Droid policy). */
class UpdatePrefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("app_updates", Context.MODE_PRIVATE)

    var autoCheck: Boolean
        get() = sp.getBoolean("auto_check", false)
        set(v) = sp.edit().putBoolean("auto_check", v).apply()

    var lastCheck: Long
        get() = sp.getLong("last_check", 0L)
        set(v) = sp.edit().putLong("last_check", v).apply()

    var notifiedTag: String?
        get() = sp.getString("notified_tag", null)
        set(v) = sp.edit().putString("notified_tag", v).apply()

    fun due(): Boolean = autoCheck && System.currentTimeMillis() - lastCheck > 24L * 3600_000L
}
