package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notifications.NotificationHelper
import com.example.ui.navigation.AppNavigation
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.RestaurantXTheme
import com.example.ui.theme.ThemePreferences
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var deepLinkOrderId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper.ensureChannels(applicationContext)
        deepLinkOrderId = intent?.getStringExtra(NotificationHelper.EXTRA_ORDER_ID)
        enableEdgeToEdge()
        setContent {
            val themePreferences = remember { ThemePreferences(applicationContext) }
            val themeMode by themePreferences.themeModeFlow.collectAsStateWithLifecycle(
                initialValue = AppThemeMode.LIGHT
            )
            val scope = rememberCoroutineScope()
            val useDarkTheme = when (themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            RestaurantXTheme(darkTheme = useDarkTheme) {
                AppNavigation(
                    themeMode = themeMode,
                    onSelectThemeMode = { selected ->
                        scope.launch { themePreferences.setThemeMode(selected) }
                    },
                    deepLinkOrderId = deepLinkOrderId,
                    onConsumeDeepLinkOrder = { deepLinkOrderId = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(NotificationHelper.EXTRA_ORDER_ID)?.let { orderId ->
            deepLinkOrderId = orderId
        }
    }
}
