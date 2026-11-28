package com.gerador.personagens

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONObject

typealias Personagem = Map<Campo, String>

data class Estado(
    val fem: Boolean = false,
    val valores: Personagem = emptyMap(),
    val travados: Set<Campo> = emptySet(),
    val favoritos: List<Personagem> = emptyList()
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val gerador = Gerador(carregarBanco(app))
    private val prefs = app.getSharedPreferences("favoritos", Context.MODE_PRIVATE)

    var estado by mutableStateOf(Estado(favoritos = lerFavoritos()))
        private set

    init { gerarTudo() }

    private fun gera(c: Campo, v: Personagem, fem: Boolean): String = when (c) {
        Campo.APARENCIA -> gerador.aparencia(fem)
        Campo.PERSONALIDADE -> gerador.personalidade(fem)
        Campo.ESCRITA -> gerador.escrita(v[Campo.FORMALIDADE]?.toIntOrNull() ?: 2, fem)
        Campo.FORMALIDADE -> (1..4).random().toString()
    }

    fun gerarTudo() {
        val v = estado.valores.toMutableMap()
        // Formalidade primeiro, pois filtra o jeito de escrever
        listOf(Campo.FORMALIDADE, Campo.APARENCIA, Campo.PERSONALIDADE, Campo.ESCRITA).forEach { c ->
            if (c !in estado.travados || c !in v) v[c] = gera(c, v, estado.fem)
        }
        estado = estado.copy(valores = v)
    }

    fun regenerar(c: Campo) {
        val v = estado.valores.toMutableMap()
        v[c] = gera(c, v, estado.fem)
        if (c == Campo.FORMALIDADE && Campo.ESCRITA !in estado.travados) v[Campo.ESCRITA] = gera(Campo.ESCRITA, v, estado.fem)
        estado = estado.copy(valores = v)
    }

    fun definirFormalidade(n: Int) {
        val v = estado.valores.toMutableMap()
        v[Campo.FORMALIDADE] = n.toString()
        if (Campo.ESCRITA !in estado.travados) v[Campo.ESCRITA] = gera(Campo.ESCRITA, v, estado.fem)
        estado = estado.copy(valores = v)
    }

    fun definirGenero(fem: Boolean) { estado = estado.copy(fem = fem) }

    fun alternarTrava(c: Campo) {
        val t = estado.travados
        estado = estado.copy(travados = if (c in t) t - c else t + c)
    }

    fun textoCompleto() = Campo.values().joinToString("\n\n") { "${it.titulo}:\n${estado.valores[it].orEmpty()}" }
    fun totalCaracteres() = textoCompleto().length

    fun favoritar() {
        if (estado.valores in estado.favoritos) return
        salvar(listOf(estado.valores) + estado.favoritos)
    }

    fun excluirFavorito(i: Int) = salvar(estado.favoritos.filterIndexed { idx, _ -> idx != i })

    private fun salvar(l: List<Personagem>) {
        val arr = JSONArray()
        l.forEach { p ->
            val o = JSONObject()
            p.forEach { (c, v) -> o.put(c.name, v) }
            arr.put(o)
        }
        prefs.edit().putString("lista", arr.toString()).apply()
        estado = estado.copy(favoritos = l)
    }

    private fun lerFavoritos(): List<Personagem> {
        val arr = JSONArray(prefs.getString("lista", "[]"))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Campo.values().associateWith { o.optString(it.name) }
        }
    }
}
