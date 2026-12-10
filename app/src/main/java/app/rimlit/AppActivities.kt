package app.rimlit

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import app.rimlit.ui.glow.ProvideDeviceConditions
import app.rimlit.ui.theme.AppTheme

fun ComponentActivity.mainViewModel(): Lazy<MainViewModel> = viewModels { MainViewModel.Factory }

fun ComponentActivity.setAppContent(content: @Composable () -> Unit) {
    setContent {
        AppTheme { ProvideDeviceConditions(content) }
    }
}
