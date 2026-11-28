package com.smartpcboost.mobile.remote_control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smartpcboost.mobile.AppViewModel
import com.smartpcboost.mobile.ui.Muted
import com.smartpcboost.mobile.ui.Page
import com.smartpcboost.mobile.ui.SpbCard

/** Apenas esta lista fixa de ações existe (o servidor também a impõe). Não há comando livre. */
private val ACTIONS = listOf(
    Triple("optimize", "⚡ Otimizar PC (modo seguro)", true),
    Triple("game_boost_on", "Ativar Game Boost", true),
    Triple("game_boost_off", "Desativar Game Boost", true),
    Triple("clean", "Iniciar limpeza segura", true),
    Triple("diagnostic", "Executar diagnóstico", false),
    Triple("restore_all", "Restaurar configurações originais", true),
    Triple("monitor_start", "Iniciar monitoramento", false),
    Triple("monitor_stop", "Parar monitoramento", false),
)

@Composable
fun RemoteControlScreen(vm: AppViewModel) = Page {
    var pending by remember { mutableStateOf<Pair<String, String>?>(null) }
    SpbCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Modo Controle Remoto")
            Switch(vm.controlMode, { vm.controlMode = it && vm.canControl }, enabled = vm.canControl)
        }
        Text(if (vm.canControl) "Padrão: somente monitoramento. Cada ação ainda precisa de confirmação aqui E no computador."
             else "Este celular não tem permissão de controle. Autorize em Mobile Connect no Windows.", color = Muted)
    }
    ACTIONS.forEach { (id, label, _) ->
        Button({ pending = id to label }, Modifier.fillMaxWidth().height(56.dp), enabled = vm.controlMode && !vm.busy) { Text(label) }
    }
    if (vm.busy) Text("Aguardando o PC…", color = Muted)
    vm.lastResult?.let { SpbCard { Text("Resultado", color = Muted); Text(it) } }
    pending?.let { (id, label) ->
        AlertDialog(onDismissRequest = { pending = null }, title = { Text("Confirmar") },
            text = { Text("Enviar ao computador: $label?") },
            confirmButton = { TextButton({ pending = null; vm.runAction(id) }) { Text("Enviar") } },
            dismissButton = { TextButton({ pending = null }) { Text("Cancelar") } })
    }
}
