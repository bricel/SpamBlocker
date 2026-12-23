package spam.blocker

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

class CallOnlyManifestTest {
    private val forbidden = listOf(
        "android.permission.READ_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.SEND_SMS",
        "android.permission.RECEIVE_MMS",
        "android.permission.BROADCAST_SMS",
        "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE",
        "android.permission.BIND_ACCESSIBILITY_SERVICE",
        "android.service.notification.NotificationListenerService",
        "android.accessibilityservice.AccessibilityService",
        "android.provider.Telephony.SMS_RECEIVED",
        "android.provider.Telephony.WAP_PUSH_RECEIVED",
        "NotificationListenerService",
        "PublicSMSScreeningService",
        "SmsReceiver",
        "WapPushReceiver",
    )

    @Test
    fun sourceManifestDeclaresNoSmsOrListenerTriggers() {
        val manifest = File("src/main/AndroidManifest.xml").takeIf { it.exists() }
            ?: File("app/src/main/AndroidManifest.xml")
        assertTrue(manifest.exists(), "AndroidManifest.xml not found from ${File(".").absolutePath}")
        val text = manifest.readText()
        forbidden.forEach { item ->
            assertFalse(text.contains(item), "source manifest still contains $item")
        }
    }

    @Test
    fun callOnlyBuildIsEnabled() {
        assertTrue(CallOnly.enabled)
    }
}
