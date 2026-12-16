package com.soundbox.india.detection

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PermissionStatusHelperTest {

    @Test
    fun smsPermissionsAreNotDeclaredInPlaySafeManifestAndReportUnavailable() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        assertFalse(PermissionStatusHelper.isSmsManifestDeclared(context))
        assertEquals(
            PermissionState.UNAVAILABLE,
            PermissionStatusHelper.evaluateSmsPermission(context, activity = null, askedOnce = false)
        )
        assertEquals(
            PermissionState.UNAVAILABLE,
            PermissionStatusHelper.evaluateSmsPermission(context, activity = null, askedOnce = true)
        )
    }

    @Test
    fun runtimePermissionEvaluatesDeniedPermanentlyDeniedAndGrantedStatesHonestly() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(android.app.Activity::class.java).setup().get()

        // Not granted and never asked -> DENIED
        assertEquals(
            PermissionState.DENIED,
            PermissionStatusHelper.evaluateRuntimePermission(
                context = context,
                activity = activity,
                permission = Manifest.permission.POST_NOTIFICATIONS,
                askedOnce = false,
                manifestDeclared = true
            )
        )

        // Asked once with rationale=false -> PERMANENTLY_DENIED
        assertEquals(
            PermissionState.PERMANENTLY_DENIED,
            PermissionStatusHelper.evaluateRuntimePermission(
                context = context,
                activity = activity,
                permission = Manifest.permission.POST_NOTIFICATIONS,
                askedOnce = true,
                manifestDeclared = true
            )
        )

        // Explicitly granted via Android shadow -> GRANTED
        Shadows.shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertEquals(
            PermissionState.GRANTED,
            PermissionStatusHelper.evaluateRuntimePermission(
                context = context,
                activity = activity,
                permission = Manifest.permission.POST_NOTIFICATIONS,
                askedOnce = true,
                manifestDeclared = true
            )
        )
    }

    @Test
    fun notificationAccessSnapshotReflectsGrantedAndRevokedStates() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val listenerComponent = ComponentName(context, PaymentNotificationListener::class.java).flattenToString()

        Settings.Secure.putString(context.contentResolver, "enabled_notification_listeners", "")
        val revokedSnapshot = PermissionStatusHelper.snapshot(
            context = context,
            activity = null,
            notificationAskedOnce = false,
            smsAskedOnce = false,
            smsModeEnabled = false
        )
        assertEquals(PermissionState.DENIED, revokedSnapshot.notificationAccess)

        Settings.Secure.putString(context.contentResolver, "enabled_notification_listeners", listenerComponent)
        val grantedSnapshot = PermissionStatusHelper.snapshot(
            context = context,
            activity = null,
            notificationAskedOnce = false,
            smsAskedOnce = false,
            smsModeEnabled = true
        )
        assertEquals(PermissionState.GRANTED, grantedSnapshot.notificationAccess)
    }
}
