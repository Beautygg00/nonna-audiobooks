/*
 * MIT License
 *
 * Copyright (c) 2026 Marcin Simonides
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.studio4plus.homerplayer2.fullkioskmode

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.UserManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import com.studio4plus.homerplayer2.settingsui.usecases.ChangeFullKioskModeSetting
import org.koin.core.annotation.Factory
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import timber.log.Timber

/** Changes when the app becomes, or stops being, the device owner while it's running. */
internal val deviceOwnerChanges = MutableStateFlow(0)

/** Turns the tablet into a dedicated audiobook player when the app is the device owner. */
@Factory
class KioskDeviceOwner(
    private val appContext: Context,
    private val dpm: DevicePolicyManager,
) {
    private val admin = ComponentName(appContext, KioskDeviceAdminReceiver::class.java)

    fun isOwner(): Boolean = dpm.isDeviceOwnerApp(appContext.packageName)

    /** Safe to call repeatedly. */
    fun applyPolicies() {
        if (!isOwner()) return
        Timber.i("Applying device owner policies")
        dpm.setLockTaskPackages(admin, arrayOf(appContext.packageName))
        dpm.setKeyguardDisabled(admin, true)
        deviceOwnerChanges.update { it + 1 }
    }

    fun setAsHome(enabled: Boolean) {
        if (!isOwner()) return
        dpm.clearPackagePersistentPreferredActivities(admin, appContext.packageName)
        if (enabled) {
            val homeFilter = IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addCategory(Intent.CATEGORY_DEFAULT)
            }
            dpm.addPersistentPreferredActivity(
                admin, homeFilter, ComponentName(appContext, HOME_ACTIVITY))
        }
    }

    fun setOverlaysBlocked(blocked: Boolean) {
        if (!isOwner()) return
        if (blocked) dpm.addUserRestriction(admin, UserManager.DISALLOW_CREATE_WINDOWS)
        else dpm.clearUserRestriction(admin, UserManager.DISALLOW_CREATE_WINDOWS)
    }

    /** Can be undone only with a computer. */
    @Suppress("DEPRECATION")
    fun removeOwnership() {
        if (!isOwner()) return
        setAsHome(false)
        setOverlaysBlocked(false)
        dpm.setKeyguardDisabled(admin, false)
        dpm.setLockTaskPackages(admin, emptyArray())
        dpm.clearDeviceOwnerApp(appContext.packageName)
        deviceOwnerChanges.update { it + 1 }
    }

    private companion object {
        const val HOME_ACTIVITY = "com.studio4plus.homerplayer2.app.HomeActivity"
    }
}

class KioskDeviceAdminReceiver : android.app.admin.DeviceAdminReceiver(), KoinComponent {

    private val deviceOwner: KioskDeviceOwner by inject()
    private val changeFullKioskModeSetting: ChangeFullKioskModeSetting by inject()

    override fun onEnabled(context: Context, intent: Intent) {
        deviceOwner.applyPolicies()
        // The lock may have been turned off in the settings before.
        changeFullKioskModeSetting(ChangeFullKioskModeSetting.FullKioskModeSetValue.Enable)
    }

    override fun onLockTaskModeEntering(context: Context, intent: Intent, pkg: String) {
        deviceOwner.setOverlaysBlocked(true)
    }

    override fun onLockTaskModeExiting(context: Context, intent: Intent) {
        deviceOwner.setOverlaysBlocked(false)
    }
}
