package com.karvo

import android.app.Activity
import android.content.Context
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import java.time.LocalDate

/**
 * Play build: every time Karvo is opened, if Play has a newer Karvo, Play's update dialog appears; the download runs
 * while Karvo stays usable, then Karvo offers to restart into the new version (now or later; Play also installs it when
 * Karvo is closed). "No thanks" on a version keeps its dialog away until the next day.
 */
object StoreUpdates {
    @Suppress("UNUSED_PARAMETER")
    fun check(activity: AppCompatActivity, offer: Boolean) {
        val manager = AppUpdateManagerFactory.create(activity)
        val prefs = activity.getSharedPreferences("play_updates", Context.MODE_PRIVATE)
        // The version whose dialog is open, kept across a rotation: closing it brings Karvo back to the front (its result
        // arrives before onStart, so a "No thanks" is noted before the next look).
        val launcher = activity.registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
            val offered = prefs.getString("offered", null)?.substringBefore(' ')
            prefs.edit().remove("offered").apply {
                if (it.resultCode != Activity.RESULT_OK && offered != null) putString("declined", "$offered ${LocalDate.now()}")
            }.apply()
        }
        var asking: AlertDialog? = null
        fun askRestart() {
            if (asking?.isShowing == true || activity.isFinishing) return
            asking = AlertDialog.Builder(activity)
                .setTitle(R.string.play_update_ready_title)
                .setMessage(R.string.play_update_ready_text)
                .setPositiveButton(R.string.play_update_restart) { _, _ -> manager.completeUpdate() }
                .setNegativeButton(R.string.play_update_later, null)
                .show()
        }
        val listener = InstallStateUpdatedListener { if (it.installStatus() == InstallStatus.DOWNLOADED) askRestart() }
        manager.registerListener(listener)
        val busy = setOf(InstallStatus.PENDING, InstallStatus.DOWNLOADING, InstallStatus.DOWNLOADED, InstallStatus.INSTALLING)
        fun offer() {
            manager.appUpdateInfo.addOnSuccessListener { info ->
                val version = info.availableVersionCode()
                if (activity.isFinishing || prefs.getString("offered", null)?.endsWith(" ${LocalDate.now()}") == true || info.installStatus() in busy) return@addOnSuccessListener
                if (prefs.getString("declined", null) == "$version ${LocalDate.now()}") return@addOnSuccessListener
                if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE && info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                    // Dated, so if Karvo is killed with the dialog open (no result ever comes) it's offered again tomorrow.
                    prefs.edit().putString("offered", "$version ${LocalDate.now()}").apply()
                    if (!manager.startUpdateFlowForResult(info, launcher, AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build()))
                        prefs.edit().remove("offered").apply()
                }
            } // no Play / offline: nothing happens
        }
        activity.lifecycle.addObserver(object : DefaultLifecycleObserver {
            // Every opening (also coming back from the background) looks for a newer Karvo on Play.
            override fun onStart(owner: LifecycleOwner) = offer()
            // Downloaded while Karvo was in the background: ask when it comes back.
            override fun onResume(owner: LifecycleOwner) {
                manager.appUpdateInfo.addOnSuccessListener { if (it.installStatus() == InstallStatus.DOWNLOADED) askRestart() }
            }
            override fun onDestroy(owner: LifecycleOwner) = manager.unregisterListener(listener)
        })
    }
}
