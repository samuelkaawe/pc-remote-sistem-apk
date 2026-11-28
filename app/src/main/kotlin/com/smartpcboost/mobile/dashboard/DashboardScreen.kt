package com.smartpcboost.mobile.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smartpcboost.mobile.AppViewModel
import com.smartpcboost.mobile.connection.ConnState
import com.smartpcboost.mobile.monitoring.fmtTemp
import com.smartpcboost.mobile.ui.Fact
import com.smartpcboost.mobile.ui.Gauge
import com.smartpcboost.mobile.ui.Green
import com.smartpcboost.mobile.ui.Neon
import com.smartpcboost.mobile.ui.Purple
import com.smartpcboost.mobile.ui.Red
import com.smartpcboost.mobile.ui.SpbCard

@Composable
fun DashboardScreen(vm: AppViewModel) {
    val s = vm.latest
    // Grade adaptativa: 2 colunas em pé, mais colunas na horizontal
    LazyVerticalGrid(GridCells.Adaptive(170.dp), Modifier.padding(horizontal = 4.dp), contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            SpbCard {
                Text(vm.computer.ifBlank { "Computador" })
                Text(when (vm.conn) {
                    ConnState.CONNECTED -> "● Conectado"; ConnState.CONNECTING -> "Conectando…"
                    ConnState.LOST -> "Conexão perdida — reconectando…"; ConnState.REVOKED -> "Acesso revogado/expirado"
                    ConnState.IDLE -> "Desconectado" })
            }
        }
        item { Gauge("CPU", s?.cpuPct, Neon, subtitle = s?.cpuMhz?.let { "%.0f MHz".format(it) }) }
        item { Gauge("GPU", s?.gpuPct, Green, subtitle = s?.gpuName) }
        item { Gauge("RAM", s?.ramPct, Purple, subtitle = s?.ramUsedGb?.let { "%.1f / %.1f GB".format(it, s.ramTotalGb ?: 0.0) }) }
        item { Fact("Temperaturas", "CPU ${fmtTemp(s?.cpuTemp)} · GPU ${fmtTemp(s?.gpuTemp)}") }
        item { Fact("Jogo em execução", s?.game ?: "Nenhum") }
        item { Fact("FPS", s?.fps?.let { "%.0f".format(it) } ?: "Não disponível") }
        item(span = { GridItemSpan(maxLineSpan) }) {
            SpbCard {
                Text("Alertas", color = com.smartpcboost.mobile.ui.Muted)
                val a = s?.alerts.orEmpty()
                if (a.isEmpty()) Text("Nenhum alerta") else a.forEach { Text("⚠ $it", color = Red) }
            }
        }
    }
}
