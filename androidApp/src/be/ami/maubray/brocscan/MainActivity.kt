package be.ami.maubray.brocscan

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import be.ami.maubray.brocscan.di.initKoin
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.init
import org.koin.android.ext.koin.androidContext
import qrgenerator.AppContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK)
        )
        super.onCreate(savedInstanceState)
        AndroidVibratorContext.applicationContext = applicationContext
        AppContext.set(applicationContext)
        FileKit.init(this)
        initKoin { androidContext(applicationContext) }

        setContent {
            App()
        }
    }
}
