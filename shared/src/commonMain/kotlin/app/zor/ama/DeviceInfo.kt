package app.zor.ama

/**
 * What the author needs to know about the device to give support (GUIA.md section 10, improvement 25): the version of
 * the app, the system, the device and the folder of the app data. Each platform gives it. It has no name and no personal
 * datum, but [dataDir] on desktop has the user name of the PC, so it only goes on the screen, never in the log.
 */
class DeviceInfo(val appVersion: String, val system: String, val device: String, val dataDir: String)

/** Writes the start of the app in the log, at any level: the version, the system and the device. */
fun AppLog.logStart(info: DeviceInfo) =
    always(LogEvent.START, "app" to info.appVersion, "system" to info.system, "device" to info.device)
