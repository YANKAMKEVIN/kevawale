package dev.kevin.kevawale

import androidx.compose.ui.window.ComposeUIViewController
import dev.kevin.kevawale.data.online.OnlineService
import dev.kevin.kevawale.di.appModules
import dev.kevin.kevawale.presentation.AppConfig
import dev.kevin.kit.ui.IosHaptics
import dev.kevin.kit.ui.IosSounds
import dev.kevin.kit.ui.IosStore
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform
import platform.Foundation.NSBundle
import platform.Foundation.NSCalendar
import platform.Foundation.NSDate
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIViewController

/**
 * Point d'entrée iOS, appelé par la coquille SwiftUI. Arguments de lancement des parcours automatisés :
 * `-rapide` (animations instantanées), `-capia N` (profondeur maximale de l'IA) et `-sansintro`
 * (arrive sur l'accueil au lieu de la première partie guidée).
 */
@Suppress("FunctionNaming")
fun MainViewController(): UIViewController {
    startGame()
    return ComposeUIViewController { App() }
}

private fun startGame() {
    if (KoinPlatform.getKoinOrNull() != null) return
    val args = NSProcessInfo.processInfo.arguments.map { it.toString() }
    val cap = args.indexOf("-capia").takeIf { it >= 0 }?.let { args.getOrNull(it + 1)?.toIntOrNull() } ?: 0
    val version =
        NSBundle.mainBundle.infoDictionary
            ?.get("CFBundleShortVersionString")
            ?.toString()
            .orEmpty()
    val config =
        AppConfig(
            fast = "-rapide" in args,
            aiCap = cap,
            version = version,
            skipIntro = "-sansintro" in args,
            utcOffsetSeconds = ::utcOffsetSeconds,
        )
    val services = PlatformServices(IosStore(), IosHaptics(), IosSounds(), edgeSwipeBack = true)
    startKoin { modules(appModules(services, config, OnlineService.rooms())) }
}

/** Décalage du fuseau du téléphone, pour savoir quel jour on est (coup du jour). */
private fun utcOffsetSeconds(): Int {
    val zone = NSCalendar.currentCalendar.timeZone
    return zone.secondsFromGMTForDate(NSDate()).toInt()
}
