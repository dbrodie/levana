package ninja.doskey.app.levana.update

/**
 * Represents the channel through which this APK was installed.
 *
 * Detection is done via [android.content.pm.PackageManager.getInstallSourceInfo]
 * (API 30+, always available on minSdk 34).
 */
sealed interface UpdateSource {
    /**
     * Sideloaded GitHub APK installed by hand — through `adb install` or by tapping the
     * APK in a browser or file manager (the system package installer). Checks GitHub Releases.
     */
    data object GitHubRelease : UpdateSource

    /** Installed via Google Play — Play handles its own update flow. */
    data object PlayStore : UpdateSource

    /** Installed via F-Droid — F-Droid handles its own update flow. */
    data object FDroid : UpdateSource

    /**
     * Installed by any other app (F-Droid Basic, Droid-ify, Neo Store, Obtainium, another
     * store, an OEM installer, …). That app presumably keeps Levana updated, so no GitHub check.
     */
    data object OtherInstaller : UpdateSource

    companion object {
        private const val INSTALLER_PLAY_STORE = "com.android.vending"
        private const val INSTALLER_FDROID = "org.fdroid.fdroid"

        /**
         * System package installers recorded when an APK is tapped in a browser or file
         * manager. The Google one was observed on API 36 (TASK-63); the AOSP name is the
         * same component on non-Google builds.
         */
        private val MANUAL_INSTALLERS = setOf(
            "com.google.android.packageinstaller",
            "com.android.packageinstaller",
        )

        /**
         * Maps an `installingPackageName` to its update source. Only manual installs check
         * GitHub: no installer of record (`adb install`, observed on API 36; also an
         * installer that has since been uninstalled) or a system package installer. Any
         * other installer skips the check, so an unrecognised one fails towards no network
         * request rather than a duplicate update prompt.
         */
        fun fromInstaller(installingPackageName: String?): UpdateSource =
            when (installingPackageName) {
                null, in MANUAL_INSTALLERS -> GitHubRelease
                INSTALLER_PLAY_STORE -> PlayStore
                INSTALLER_FDROID -> FDroid
                else -> OtherInstaller
            }
    }
}
