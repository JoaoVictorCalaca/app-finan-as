package com.financaspessoais.app.domain

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

val BrLocale: Locale = Locale.forLanguageTag("pt-BR")

object Money {
    /** 110000 -> "R$ 1.100,00". Sempre sem sinal. */
    fun format(cents: Long): String {
        val nf = NumberFormat.getCurrencyInstance(BrLocale)
        return nf.format(BigDecimal.valueOf(abs(cents), 2)).replace(' ', ' ')
    }

    /** Com sinal explícito: "+R$ 10,00" ou "−R$ 10,00". Zero sai sem sinal. */
    fun signed(cents: Long): String = when {
        cents > 0 -> "+" + format(cents)
        cents < 0 -> "−" + format(cents)
        else -> format(0)
    }

    /** Saldo: negativo com "−", positivo sem sinal. */
    fun balance(cents: Long): String = if (cents < 0) "−" + format(cents) else format(cents)

    /**
     * Entrada no estilo de app de banco: só dígitos, os dois últimos são centavos.
     * "34290" -> 34290. Limitado a 12 dígitos.
     */
    fun centsFromDigits(input: String): Long =
        input.filter { it.isDigit() }.trimStart('0').take(12).ifEmpty { "0" }.toLong()
}

/** Variação percentual de [previous] para [current]; null se não houver base. */
fun percentChange(previous: Long, current: Long): Double? =
    if (previous == 0L) null else (current - previous).toDouble() / previous * 100.0

fun formatPercent(value: Double): String {
    val sign = if (value > 0) "+" else if (value < 0) "−" else ""
    return sign + String.format(BrLocale, "%.1f%%", abs(value))
}
