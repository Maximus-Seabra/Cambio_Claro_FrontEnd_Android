package com.cambioclaro.app

import java.text.NumberFormat
import java.util.GregorianCalendar
import java.util.Locale

/** Formatação de números e datas no padrão brasileiro. */
object Formatters {
    private val BR = Locale("pt", "BR")

    fun money(v: Double): String = NumberFormat.getCurrencyInstance(BR).format(v)

    fun rate(v: Double): String = "R$ " + String.format(BR, "%.4f", v)

    fun percent(v: Double): String = String.format(BR, "%.2f", v) + " %"

    fun decimal(v: Double): String = String.format(BR, "%.2f", v)

    /** "2026-11-24" -> "24/11/2026" */
    fun isoToBr(iso: String): String {
        val p = iso.take(10).split("-")
        return if (p.size == 3) "${p[2]}/${p[1]}/${p[0]}" else iso
    }

    /** "2026-11-24T20:01:02" -> "24/11/2026 20:01" */
    fun dateTime(iso: String): String {
        val data = isoToBr(iso)
        return if (iso.length >= 16 && iso[10] == 'T') "$data ${iso.substring(11, 16)}" else data
    }

    /** "24/11/2026" -> "2026-11-24" (ou null se a data for inválida). */
    fun brToIso(br: String): String? {
        val m = Regex("^(\\d{2})/(\\d{2})/(\\d{4})$").matchEntire(br) ?: return null
        val (dia, mes, ano) = m.destructured
        return try {
            val cal = GregorianCalendar()
            cal.isLenient = false
            cal.set(ano.toInt(), mes.toInt() - 1, dia.toInt())
            cal.time // lança exceção se a data não existir (ex.: 31/02)
            "$ano-$mes-$dia"
        } catch (e: Exception) {
            null
        }
    }
}
