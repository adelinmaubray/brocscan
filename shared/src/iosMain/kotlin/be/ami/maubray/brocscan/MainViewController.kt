package be.ami.maubray.brocscan

import androidx.compose.ui.window.ComposeUIViewController
import be.ami.maubray.brocscan.database.BrocRepository
import be.ami.maubray.brocscan.database.createIosSqlDriver

private val repository by lazy { BrocRepository(createIosSqlDriver()) }

fun MainViewController() = ComposeUIViewController { App(repository = repository) }