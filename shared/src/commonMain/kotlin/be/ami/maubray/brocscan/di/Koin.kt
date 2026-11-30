package be.ami.maubray.brocscan.di

import be.ami.maubray.brocscan.DeviceVibrator
import be.ami.maubray.brocscan.SoundPlayer
import be.ami.maubray.brocscan.createDeviceVibrator
import be.ami.maubray.brocscan.createSoundPlayer
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Singleton
import org.koin.dsl.KoinAppDeclaration
import org.koin.mp.KoinPlatformTools
import org.koin.plugin.module.dsl.startKoin

@Module
@ComponentScan("be.ami.maubray.brocscan")
class AppModule {
    @Singleton
    fun provideDeviceVibrator(): DeviceVibrator = createDeviceVibrator()
	
	@Singleton
	fun provideSoundPlayer(): SoundPlayer = createSoundPlayer()
}

@KoinApplication(modules = [AppModule::class])
object BrocKoinApp

fun initKoin(appDeclaration: KoinAppDeclaration = {}) {
    if (KoinPlatformTools.defaultContext().getOrNull() != null) return
    startKoin<BrocKoinApp> { appDeclaration() }
}
