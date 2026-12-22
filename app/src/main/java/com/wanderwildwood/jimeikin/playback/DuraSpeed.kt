package com.wanderwildwood.jimeikin.playback

import android.content.Context

/**
 * DuraSpeed, MediaTek's background manager on the Kompakt under MuditaOS, closes apps a while
 * after the screen goes dark. KompaktOS has none, and plain Android leaves a playing app alone.
 */
object DuraSpeed {
    private const val PACKAGE = "com.mediatek.duraspeed"

    /**
     * Whether DuraSpeed is on this phone. Not the maker's name: a Kompakt on KompaktOS says Mudita
     * too. Listed in the manifest's <queries>, without which it would never be seen.
     */
    fun isPresent(context: Context): Boolean =
        runCatching { context.packageManager.getApplicationInfo(PACKAGE, 0) }.isSuccess
}
