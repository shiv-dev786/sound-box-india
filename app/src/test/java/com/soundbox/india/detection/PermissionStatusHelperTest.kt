package com.soundbox.india.detection

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.soundbox.india.SoundboxApp
import com.soundbox.india.testutil.FakeAndroidKeyStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PermissionStatusHelperTest {

    companion object {
        @BeforeClass
        @JvmStatic
        fun setUpKeystore() {
            FakeAndroidKeyStore.install()
        }
    }

    @Test
    fun mergedManifestExcludesAllHighRiskAndRestrictedPermissions() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        }
        val declaredPermissions = packageInfo.requestedPermissions?.toSet().orEmpty()
        val forbiddenPermissions = setOf(
            Manifest.permission.READ_SMS,
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.REQUEST_INSTALL_PACKAGES,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            "android.permission.MANAGE_EXTERNAL_STORAGE",
            "android.permission.QUERY_ALL_PACKAGES",
            Manifest.permission.SYSTEM_ALERT_WINDOW,
            "android.permission.USE_FULL_SCREEN_INTENT",
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.WRITE_CONTACTS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.WRITE_CALL_LOG,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
        val presentForbidden = declaredPermissions.intersect(forbiddenPermissions)
        assertTrue(
            "Merged manifest must not declare high-risk permissions, found: $presentForbidden",
            presentForbidden.isEmpty()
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
            smsModeEnabled = false
        )
        assertEquals(PermissionState.DENIED, revokedSnapshot.notificationAccess)
        assertFalse(revokedSnapshot.smsNotificationBackupEnabled)

        Settings.Secure.putString(context.contentResolver, "enabled_notification_listeners", listenerComponent)
        val grantedSnapshot = PermissionStatusHelper.snapshot(
            context = context,
            activity = null,
            notificationAskedOnce = false,
            smsModeEnabled = true
        )
        assertEquals(PermissionState.GRANTED, grantedSnapshot.notificationAccess)
        assertTrue(grantedSnapshot.smsNotificationBackupEnabled)
    }

    @Test
    fun detectionPipelineFailsClosedOnUnrelatedAppsAndGatesSmsMessagingBySetting() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<SoundboxApp>()
        app.container.startupMaintenanceJob.join()
        val detection = app.container.detection

        // Alerts enabled, SMS backup disabled: UPI app allowed, SMS/messaging & unrelated apps blocked
        detection.syncSettingsSnapshot(alertsEnabled = true, smsMode = false)
        assertTrue(detection.isSupportedPackage("com.phonepe.app"))
        assertFalse(detection.isSupportedPackage("com.google.android.apps.messaging"))
        assertFalse(detection.isSupportedPackage("com.instagram.android"))
        assertFalse(detection.isSupportedPackage("com.unrelated.banking.app"))

        // SMS backup enabled: SMS messaging package allowed while unrelated apps remain blocked
        detection.syncSettingsSnapshot(alertsEnabled = true, smsMode = true)
        assertTrue(detection.isSupportedPackage("com.google.android.apps.messaging"))
        assertFalse(detection.isSupportedPackage("com.instagram.android"))

        // Alerts disabled: all packages fail closed
        detection.syncSettingsSnapshot(alertsEnabled = false, smsMode = true)
        assertFalse(detection.isSupportedPackage("com.phonepe.app"))
        assertFalse(detection.isSupportedPackage("com.google.android.apps.messaging"))
    }
}
