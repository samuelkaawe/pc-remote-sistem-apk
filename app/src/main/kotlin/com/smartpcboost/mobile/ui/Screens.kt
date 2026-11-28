package com.smartpcboost.mobile.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.smartpcboost.mobile.AppViewModel
import kotlinx.coroutines.delay

@Composable
fun PairingScreen(vm: AppViewModel) = Page {
    val ctx = LocalContext.current
    var manual by remember { mutableStateOf("") }
    val scan = rememberLauncherForActivityResult(ScanContract()) { r -> r.contents?.let { vm.pair(it) } }
    SpbCard {
        Text("Parear com o computador")
        Text("1) No Windows: Mobile Connect → INICIAR SERVIDOR → Gerar QR Code.\n2) Toque abaixo e escaneie.\n3) Aprove o pareamento na janela que abrir no PC. Celular e PC precisam estar no mesmo Wi-Fi.", color = Muted)
        Button({ scan.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setPrompt("Aponte para o QR Code do Smart PC Boost").setBeepEnabled(false).setOrientationLocked(false)) },
            Modifier.fillMaxWidth().height(56.dp), enabled = !vm.busy) { Text("Escanear QR Code") }
    }
    SpbCard {
        Text("Alternativa: colar o conteúdo do QR Code", color = Muted)
        OutlinedTextField(manual, { manual = it }, Modifier.fillMaxWidth(), singleLine = false)
        OutlinedButton({ if (manual.isNotBlank()) vm.pair(manual.trim()) else Toast.makeText(ctx, "Cole o conteúdo do QR", Toast.LENGTH_SHORT).show() },
            enabled = !vm.busy) { Text("Parear") }
    }
}

@Composable
fun GamesScreen(vm: AppViewModel) = Page {
    LaunchedEffect(Unit) { while (true) { vm.loadGames(); delay(5000) } }
    Fact("Jogo em execução", vm.latest?.game ?: "Nenhum")
    Fact("Game Boost", if (vm.boostActive) "Ativo" else "Inativo")
    Fact("FPS", vm.latest?.fps?.let { "%.0f".format(it) } ?: "Não disponível (sem fonte confiável)")
    SpbCard {
        Text("Jogos detectados", color = Muted)
        if (vm.running.isEmpty()) Text("Nenhum") else vm.running.forEach { Text("• ${it.name} (${it.exe})") }
    }
}

@Composable
fun ProcessesScreen(vm: AppViewModel) = Page {
    LaunchedEffect(Unit) { while (true) { vm.loadProcesses(); delay(4000) } }
    Text("Somente consulta. Encerrar processos é feito no computador.", color = Muted)
    vm.processes.take(40).forEach { p ->
        SpbCard {
            Text(p.name)
            Text("PID ${p.pid} · CPU ${p.cpu?.let { "%.1f%%".format(it) } ?: "—"} · RAM ${p.ramMb?.let { "%.0f MB".format(it) } ?: "—"} · ${p.klass}", color = Muted)
        }
    }
}

@Composable
fun SettingsScreen(vm: AppViewModel) = Page {
    SpbCard {
        Text("Intervalo de atualização", color = Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..3).forEach { s -> FilterChip(vm.interval == s, { vm.setIntervalSeconds(s) }, { Text("$s s") }) }
        }
    }
    Fact("Computador pareado", vm.computer.ifBlank { "—" })
    OutlinedButton({ vm.unpair() }, Modifier.fillMaxWidth()) { Text("Esquecer este computador (desparear)") }
    Text("Para revogar o acesso deste celular pelo PC: Mobile Connect → REVOGAR ACESSO.", color = Muted)
}
