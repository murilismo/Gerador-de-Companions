package com.gerador.personagens

import android.content.Context
import org.json.JSONObject

const val LIMITE = 58_000
val ROTULOS = listOf("Muito informal", "Informal", "Formal", "Muito formal")

enum class Campo(val titulo: String) {
    APARENCIA("Aparência física"),
    PERSONALIDADE("Personalidade"),
    ESCRITA("Jeito de escrever"),
    FORMALIDADE("Nível de formalidade")
}

class Item(val m: String, val f: String, val tags: Set<String>)
class Banco(val itens: Map<String, List<Item>>, val conflitos: Map<String, Set<String>>)

private fun lerItem(s: String): Item {
    val p = s.split("#")
    val tags = if (p.size > 1) p[1].split(",").map { it.trim() }.toSet() else emptySet()
    val g = p[0].split("|")
    return Item(g[0].trim(), g.getOrElse(1) { g[0] }.trim(), tags)
}

fun carregarBanco(ctx: Context): Banco {
    val json = JSONObject(ctx.assets.open("dados.json").bufferedReader().use { it.readText() })
    val cat = json.getJSONObject("categorias")
    val itens = cat.keys().asSequence().associateWith { k ->
        val a = cat.getJSONArray(k)
        (0 until a.length()).map { lerItem(a.getString(it)) }
    }
    val con = json.getJSONObject("conflitos")
    val conflitos = con.keys().asSequence().associateWith { k ->
        val a = con.getJSONArray(k)
        (0 until a.length()).map { a.getString(it) }.toSet()
    }
    return Banco(itens, conflitos)
}

class Gerador(private val b: Banco) {
    private class Sorteio(val fem: Boolean, val nivel: Int?) { val tags = mutableSetOf<String>() }

    private fun conflita(novas: Set<String>, atuais: Set<String>) =
        novas.any { t -> b.conflitos[t].orEmpty().any { it in atuais } } ||
        atuais.any { t -> b.conflitos[t].orEmpty().any { it in novas } }

    private fun pick(cat: String, s: Sorteio, n: Int = 1): List<String> {
        val saida = mutableListOf<String>()
        for (i in b.itens[cat].orEmpty().shuffled()) {
            if (saida.size == n) break
            val nv = i.tags.filter { it.startsWith("nv") }
            if (s.nivel != null && nv.isNotEmpty() && "nv${s.nivel}" !in nv) continue
            val tags = i.tags - nv.toSet()
            if (conflita(tags, s.tags)) continue
            s.tags += tags
            saida += if (s.fem) i.f else i.m
        }
        return saida
    }

    private fun um(cat: String, s: Sorteio) = pick(cat, s).firstOrNull().orEmpty()

    private fun lista(l: List<String>) =
        if (l.size <= 1) l.joinToString() else l.dropLast(1).joinToString(", ") + " e " + l.last()

    fun aparencia(fem: Boolean): String {
        val s = Sorteio(fem, null)
        val ele = if (fem) "Ela" else "Ele"
        return "$ele é ${um("altura", s)} e tem porte ${um("porte", s)}, com pele ${um("pele", s)}. " +
            "Seus cabelos são ${um("cabelo", s)} e seus olhos são ${um("olhos", s)}. " +
            "${um("marca", s)} Costuma usar ${um("roupa", s)}."
    }

    fun personalidade(fem: Boolean): String {
        val s = Sorteio(fem, null)
        val ele = if (fem) "Ela" else "Ele"
        val tracos = lista(pick("tracos", s, 3))
        return "$ele é $tracos. Sua maior qualidade é ${um("qualidade", s)}, " +
            "mas sua maior fraqueza é ${um("defeito", s)}. " +
            "Seu maior medo é ${um("medo", s)}. No fundo, quer ${um("motivacao", s)}."
    }

    fun escrita(nivel: Int, fem: Boolean): String {
        val s = Sorteio(fem, nivel)
        return listOf("estrutura", "tom", "pontuacao", "emoji", "vicio")
            .map { um(it, s) }.filter { it.isNotEmpty() }.joinToString(" ")
    }
}
