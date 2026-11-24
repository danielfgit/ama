package app.zor.ama

import android.content.Context
import android.os.Build

/** The device data on Android: the `versionName` of the app, the Android version and the maker and model of the phone. */
fun androidDeviceInfo(context: Context): DeviceInfo = DeviceInfo(
    appVersion = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
    } catch (e: Exception) {
        "?"
    },
    system = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
    device = "${Build.MANUFACTURER} ${Build.MODEL}",
    dataDir = context.filesDir.absolutePath,
)
