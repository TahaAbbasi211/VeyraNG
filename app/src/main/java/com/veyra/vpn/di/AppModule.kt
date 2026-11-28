package com.veyra.vpn.di

import com.veyra.vpn.data.preferences.PreferencesRepositoryImpl
import com.veyra.vpn.data.repository.AuthRepositoryImpl
import com.veyra.vpn.data.repository.LogRepositoryImpl
import com.veyra.vpn.data.repository.ServerRepositoryImpl
import com.veyra.vpn.data.repository.VpnControllerImpl
import com.veyra.vpn.data.settings.InstalledAppsLoader
import com.veyra.vpn.domain.repository.AuthRepository
import com.veyra.vpn.domain.repository.LogRepository
import com.veyra.vpn.domain.repository.PreferencesRepository
import com.veyra.vpn.domain.repository.ServerRepository
import com.veyra.vpn.domain.repository.VpnController
import com.veyra.vpn.ui.AppViewModel
import com.veyra.vpn.ui.activation.ActivationViewModel
import com.veyra.vpn.ui.account.AccountViewModel
import com.veyra.vpn.ui.home.HomeViewModel
import com.veyra.vpn.ui.logs.LogsViewModel
import com.veyra.vpn.ui.servers.ServersViewModel
import com.veyra.vpn.ui.settings.SettingsViewModel
import com.veyra.vpn.ui.settings.SplitTunnelViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    single { CoroutineScope(SupervisorJob() + Dispatchers.Default) }

    single<LogRepository> { LogRepositoryImpl() }
    single<PreferencesRepository> { PreferencesRepositoryImpl(androidContext(), get()) }
    single<AuthRepository> { AuthRepositoryImpl(get()) }
    single<ServerRepository> { ServerRepositoryImpl(androidContext(), get(), get()) }
    single<VpnController> { VpnControllerImpl(androidContext(), get(), get()) }
    single { InstalledAppsLoader(androidContext()) }

    viewModelOf(::AppViewModel)
    viewModelOf(::ActivationViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::ServersViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::SplitTunnelViewModel)
    viewModelOf(::LogsViewModel)
    viewModelOf(::AccountViewModel)
}