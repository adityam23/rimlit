package app.rimlit

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.util.Log

private const val TAG = "Keyguard"

val Context.isKeyguardLocked: Boolean
    get() = getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true

fun Activity.dismissKeyguard(done: (unlocked: Boolean) -> Unit) {
    val keyguard = getSystemService(KeyguardManager::class.java)
    if (keyguard?.isKeyguardLocked != true) {
        done(true)
        return
    }
    keyguard.requestDismissKeyguard(
        this,
        object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() = done(true)

            override fun onDismissCancelled() = done(false)

            override fun onDismissError() {
                Log.w(TAG, "Couldn't dismiss the keyguard; not opening")
                done(false)
            }
        },
    )
}
