package app.rimlit

import android.app.Activity
import android.content.Context
import android.content.Intent
import java.util.UUID

fun Context.uniqueTaskIntent(activity: Class<out Activity>): Intent = Intent(this, activity)
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    .setIdentifier(UUID.randomUUID().toString())

fun Context.startNewTask(intent: Intent) {
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
