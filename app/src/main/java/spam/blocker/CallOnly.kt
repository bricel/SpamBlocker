package spam.blocker

import spam.blocker.util.Permission
import spam.blocker.util.PermissionType

/**
 * This personal build is call-only so a sideloaded APK does not declare the
 * Play Protect internet-sideload triggers: RECEIVE_SMS, READ_SMS,
 * notification listener, or accessibility.
 */
object CallOnly {
    const val enabled = true

    fun isBlockedPermission(perm: PermissionType.Basic): Boolean {
        if (!enabled) return false
        return perm === Permission.receiveSMS ||
            perm === Permission.sendSMS ||
            perm === Permission.receiveMMS ||
            perm === Permission.readSMS ||
            perm === Permission.notificationAccess
    }
}
