package app.rimlit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import app.rimlit.ui.AppNavHost

class MainActivity : ComponentActivity() {

    private val viewModel by mainViewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setAppContent { AppNavHost(viewModel = viewModel) }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }
}
