package com.smartpcboost.mobile.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smartpcboost.mobile.AppViewModel
import com.smartpcboost.mobile.hardwareRows
import com.smartpcboost.mobile.monitoring.Sample
import com.smartpcboost.mobile.monitoring.Window
import com.smartpcboost.mobile.monitoring.fmtBytesPerSec
import com.smartpcboost.mobile.monitoring.fmtPct
import com.smartpcboost.mobile.monitoring.fmtTemp
import com.smartpcboost.mobile.ui.Fact
import com.smartpcboost.mobile.ui.Green
import com.smartpcboost.mobile.ui.LineChart
import com.smartpcboost.mobile.ui.Neon
import com.smartpcboost.mobile.ui.Page
import com.smartpcboost.mobile.ui.Purple
import com.smartpcboost.mobile.ui.Red

@Composable
private fun WindowPicker(vm: AppViewModel) = Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Window.entries.forEach { w -> FilterChip(vm.window == w, { vm.window = w }, { Text(w.label) }) }
}

@Composable
private fun series(vm: AppViewModel, f: (Sample) -> Double?): List<Double?> {
    vm.historyTick   // lê para recompor a cada amostra
    return vm.history.window(vm.window).map(f)
}

@Composable
fun CpuScreen(vm: AppViewModel) = Page {
    WindowPicker(vm)
    LineChart("CPU", series(vm) { it.cpuPct }, Neon, 100.0, "%")
    Fact("Utilização", fmtPct(vm.latest?.cpuPct))
    Fact("Frequência", vm.latest?.cpuMhz?.let { "%.0f MHz".format(it) } ?: "Não disponível")
}

@Composable
fun GpuScreen(vm: AppViewModel) = Page {
    WindowPicker(vm)
    LineChart("GPU", series(vm) { it.gpuPct }, Green, 100.0, "%")
    LineChart("VRAM usada", series(vm) { it.vramUsedMb }, Purple, vm.latest?.vramTotalMb, "MB")
    Fact("Placa de vídeo", vm.latest?.gpuName ?: "Não disponível")
    Fact("VRAM", vm.latest?.let { s -> s.vramUsedMb?.let { "%.0f / %s MB".format(it, s.vramTotalMb?.let { t -> "%.0f".format(t) } ?: "?") } } ?: "Não disponível")
}

@Composable
fun RamScreen(vm: AppViewModel) = Page {
    WindowPicker(vm)
    LineChart("RAM", series(vm) { it.ramPct }, Purple, 100.0, "%")
    Fact("Em uso", vm.latest?.let { s -> s.ramUsedGb?.let { "%.1f de %.1f GB".format(it, s.ramTotalGb ?: 0.0) } } ?: "Não disponível")
}

@Composable
fun TempScreen(vm: AppViewModel) = Page {
    WindowPicker(vm)
    LineChart("CPU", series(vm) { it.cpuTemp }, Red, 110.0, "°C")
    LineChart("GPU", series(vm) { it.gpuTemp }, Red, 110.0, "°C")
    Fact("Agora", "CPU ${fmtTemp(vm.latest?.cpuTemp)} · GPU ${fmtTemp(vm.latest?.gpuTemp)}")
    Text("“Não disponível” significa que o PC não expõe um sensor confiável (o Windows não informa a temperatura da CPU sem um leitor de sensores).",
        color = com.smartpcboost.mobile.ui.Muted)
}

@Composable
fun StorageScreen(vm: AppViewModel) = Page {
    WindowPicker(vm)
    LineChart("Leitura de disco", series(vm) { it.diskReadBps?.div(1_048_576) }, Neon, null, "MB/s")
    LineChart("Gravação de disco", series(vm) { it.diskWriteBps?.div(1_048_576) }, Purple, null, "MB/s")
    Fact("Espaço livre (unidade do Windows)", vm.latest?.let { s -> s.freeGb?.let { "%.1f GB livres de %.1f GB".format(it, s.totalGb ?: 0.0) } } ?: "Não disponível")
    Fact("Agora", "${fmtBytesPerSec(vm.latest?.diskReadBps)} leitura · ${fmtBytesPerSec(vm.latest?.diskWriteBps)} gravação")
}

@Composable
fun NetworkScreen(vm: AppViewModel) = Page {
    WindowPicker(vm)
    LineChart("Download", series(vm) { it.netDownBps?.div(1024) }, Green, null, "KB/s")
    LineChart("Upload", series(vm) { it.netUpBps?.div(1024) }, Purple, null, "KB/s")
    Fact("Agora", "↓ ${fmtBytesPerSec(vm.latest?.netDownBps)} · ↑ ${fmtBytesPerSec(vm.latest?.netUpBps)}")
}

@Composable
fun HardwareScreen(vm: AppViewModel) = Page {
    LaunchedEffect(Unit) { vm.loadHardware() }
    val hw = vm.hardware
    if (hw == null) Text("Carregando…") else hardwareRows(hw.getJSONObject("snapshot")).forEach { (k, v) -> Fact(k, v) }
}
