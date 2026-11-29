package app.zor.ama

/**
 * The device data on desktop. The installer (jpackage) sets `jpackage.app-version` for the launcher; when the app runs
 * with Gradle it is missing and the version is "desarrollo".
 */
fun desktopDeviceInfo(): DeviceInfo = DeviceInfo(
    appVersion = System.getProperty("jpackage.app-version") ?: "desarrollo",
    system = "${System.getProperty("os.name")} ${System.getProperty("os.version")}",
    device = "Java ${System.getProperty("java.version")}",
    dataDir = desktopDataDir().absolutePath,
)
