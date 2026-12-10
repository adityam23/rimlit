package app.rimlit

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity

class UnlockActivity : ComponentActivity() {

    private var action: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val taken = intent.getStringExtra(EXTRA_ID)?.let { pending.take(it) }
        action = taken.takeIf { savedInstanceState == null }
        if (action == null) {
            finish()
            return
        }
        dismissKeyguard(::done)
    }

    private fun done(unlocked: Boolean) {
        val run = action
        action = null
        if (unlocked) run?.invoke()
        finish()
    }

    override fun onDestroy() {
        action = null
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_ID = "app.rimlit.UnlockActivity.ID"

        private val pending = PendingUnlockActions()

        fun runUnlocked(context: Context, action: () -> Unit) {
            val intent = context.uniqueTaskIntent(UnlockActivity::class.java)
            val id = checkNotNull(intent.identifier)
            pending.add(id, action)
            context.startActivity(intent.putExtra(EXTRA_ID, id))
        }
    }
}
