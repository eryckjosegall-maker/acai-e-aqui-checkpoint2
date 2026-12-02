package com.example.acaieaqui.ui.components

import java.text.NumberFormat
import java.util.Locale

private val formatoReal: NumberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"))

fun Double.paraReal(): String = formatoReal.format(this)

/** "2026-11-30 19:53:08" (formato do banco) -> "30/11/2026 às 19:53" */
fun String.paraDataHora(): String {
    val partes = split(" ")
    if (partes.size < 2) return this
    val data = partes[0].split("-")
    if (data.size != 3) return this
    return "${data[2]}/${data[1]}/${data[0]} às ${partes[1].take(5)}"
}
