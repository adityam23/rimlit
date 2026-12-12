package app.rimlit

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import app.rimlit.ui.editor.EditorTarget
import app.rimlit.ui.editor.LookEditorScreen

class LookEditorActivity : ComponentActivity() {

    private val viewModel by mainViewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = dark, navigationBarStyle = dark)
        val target = EditorTarget.from(intent) ?: return finish()
        setAppContent { LookEditorScreen(viewModel = viewModel, target = target, onClose = ::finish) }
    }

    companion object {
        fun start(context: Context, target: EditorTarget) {
            context.startActivity(target.putIn(Intent(context, LookEditorActivity::class.java)))
        }
    }
}
