package be.ami.maubray.brocscan

import androidx.compose.ui.window.ComposeUIViewController
import be.ami.maubray.brocscan.di.initKoin

fun MainViewController() = ComposeUIViewController {
    initKoin()
    App()
}
