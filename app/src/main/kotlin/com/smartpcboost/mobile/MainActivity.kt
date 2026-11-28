package com.smartpcboost.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smartpcboost.mobile.dashboard.CpuScreen
import com.smartpcboost.mobile.dashboard.DashboardScreen
import com.smartpcboost.mobile.dashboard.GpuScreen
import com.smartpcboost.mobile.dashboard.HardwareScreen
import com.smartpcboost.mobile.dashboard.NetworkScreen
import com.smartpcboost.mobile.dashboard.RamScreen
import com.smartpcboost.mobile.dashboard.StorageScreen
import com.smartpcboost.mobile.dashboard.TempScreen
import com.smartpcboost.mobile.remote_control.RemoteControlScreen
import com.smartpcboost.mobile.ui.Bg
import com.smartpcboost.mobile.ui.GamesScreen
import com.smartpcboost.mobile.ui.PairingScreen
import com.smartpcboost.mobile.ui.ProcessesScreen
import com.smartpcboost.mobile.ui.SettingsScreen
import com.smartpcboost.mobile.ui.SpbTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SpbTheme { Root(vm) } }
    }
}

private val TABS = listOf("Dashboard", "CPU", "GPU", "RAM", "Temperaturas", "Armazenamento", "Rede", "Jogos", "Processos", "Hardware", "Controle remoto", "Configurações")

@Composable
private fun Root(vm: AppViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(Modifier.fillMaxSize().background(Bg).systemBarsPadding(), containerColor = Bg) { pad ->
        Column(Modifier.padding(pad)) {
            vm.message?.let { Text(it, Modifier.padding(12.dp)) }
            if (vm.pairing == null) { PairingScreen(vm); return@Column }
            ScrollableTabRow(tab, containerColor = Bg, edgePadding = 8.dp) {
                TABS.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) }
            }
            when (tab) {
                0 -> DashboardScreen(vm); 1 -> CpuScreen(vm); 2 -> GpuScreen(vm); 3 -> RamScreen(vm)
                4 -> TempScreen(vm); 5 -> StorageScreen(vm); 6 -> NetworkScreen(vm); 7 -> GamesScreen(vm)
                8 -> ProcessesScreen(vm); 9 -> HardwareScreen(vm); 10 -> RemoteControlScreen(vm); else -> SettingsScreen(vm)
            }
        }
    }
}
