package dev.kevin.kevawale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.kevin.kevawale.presentation.AppConfig
import dev.kevin.kevawale.presentation.AppController
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.ui.components.LocalUiFeedback
import dev.kevin.kevawale.ui.navigation.AppNavHost
import dev.kevin.kevawale.ui.navigation.LocalEdgeSwipeBack
import dev.kevin.kevawale.ui.theme.KevAwaleTheme
import dev.kevin.kit.ui.PlatformServices
import org.koin.compose.koinInject

/** Point d'entrée Compose partagé par Android, iOS et le bureau (tests). Koin est démarré par la plateforme. */
@Composable
fun App(
    services: PlatformServices = koinInject(),
    controller: AppController = koinInject(),
    navigator: AppNavigator = koinInject(),
    config: AppConfig = koinInject(),
) {
    remember { controller.openFirstGame(navigator, config) }
    LaunchedEffect(Unit) {
        controller.loadSounds { path -> Res.readBytes(path) }
        controller.followMusic()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { controller.onBackground(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { controller.onBackground(false) }
    KevAwaleTheme {
        CompositionLocalProvider(
            LocalUiFeedback provides controller::uiTap,
            LocalEdgeSwipeBack provides services.edgeSwipeBack,
        ) {
            AppNavHost(navigator)
        }
    }
}
