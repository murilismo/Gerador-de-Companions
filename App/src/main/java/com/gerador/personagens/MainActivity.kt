package com.gerador.personagens

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Color as AColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

private val Lilas = Color(0xFFB79CED)
private val Esquema = darkColorScheme(
    background = Color(0xFF000000),
    surface = Color(0xFF121212),
    surfaceVariant = Color(0xFF1A1A1A),
    outline = Color(0xFF262626),
    onBackground = Color(0xFFEDEDED),
    onSurface = Color(0xFFEDEDED),
    onSurfaceVariant = Color(0xFF9A9A9A),
    primary = Lilas,
    onPrimary = Color(0xFF1A1030),
    primaryContainer = Color(0xFF2A2140),
    onPrimaryContainer = Lilas,
    secondaryContainer = Color(0xFF2A2140),
    onSecondaryContainer = Lilas,
    error = Color(0xFFF2B8B5)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val barras = SystemBarStyle.dark(AColor.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barras, navigationBarStyle = barras)
        setContent {
            MaterialTheme(colorScheme = Esquema) { Tela() }
        }
    }
}

@Composable
fun Caixa(destaque: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (destaque) Lilas else MaterialTheme.colorScheme.outline)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun Tela(vm: MainViewModel = viewModel()) {
    val e = vm.estado
    val ctx = LocalContext.current
    var verFavs by remember { mutableStateOf(false) }
    BackHandler(verFavs) { verFavs = false }

    val copiar: (String) -> Unit = { t ->
        ctx.getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText("personagem", t.take(LIMITE)))
        Toast.makeText(ctx, "Copiado!", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!verFavs) Button(
                onClick = { vm.gerarTudo() },
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) { Text("Gerar personagem") }
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(if (verFavs) "Favoritos" else "Personagens", style = MaterialTheme.typography.headlineSmall)
                TextButton({ verFavs = !verFavs }) { Text(if (verFavs) "Voltar" else "Favoritos (${e.favoritos.size})") }
            }

            if (verFavs) {
                if (e.favoritos.isEmpty()) Text("Nenhum favorito ainda.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                e.favoritos.forEachIndexed { i, p ->
                    Caixa {
                        Campo.values().forEach { c ->
                            Text(c.titulo, color = Lilas, style = MaterialTheme.typography.labelMedium)
                            Text(p[c].orEmpty())
                            TextButton({ copiar(p[c].orEmpty()) }) { Text("Copiar") }
                        }
                        TextButton({ vm.excluirFavorito(i) }) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!e.fem, { vm.definirGenero(false) }, { Text("Masculino") })
                    FilterChip(e.fem, { vm.definirGenero(true) }, { Text("Feminino") })
                }
                Campo.values().forEach { c ->
                    val trav = c in e.travados
                    val v = e.valores[c].orEmpty()
                    Caixa(destaque = trav) {
                        Text(c.titulo, color = Lilas, style = MaterialTheme.typography.labelLarge)
                        if (c == Campo.FORMALIDADE) {
                            Text("$v · ${ROTULOS.getOrElse((v.toIntOrNull() ?: 1) - 1) { "" }}")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                (1..4).forEach { n -> FilterChip(v == n.toString(), { vm.definirFormalidade(n) }, { Text("$n") }) }
                            }
                        } else Text(v)
                        Row {
                            TextButton({ vm.regenerar(c) }, enabled = !trav) { Text("Regenerar") }
                            TextButton({ vm.alternarTrava(c) }) { Text(if (trav) "Destravar" else "Travar") }
                            TextButton({ copiar(v) }) { Text("Copiar") }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ vm.favoritar() }, Modifier.weight(1f)) { Text("Favoritar") }
                    OutlinedButton({ copiar(vm.textoCompleto()) }, Modifier.weight(1f)) { Text("Copiar tudo") }
                }
                Text("${vm.totalCaracteres()} / 58.000 caracteres", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
