package com.example.rcarpremium

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/** Exportação mensal demonstrativa; este PDF não substitui documento oficial de registro de jornada. */
object RcarPontoPdf {
    fun write(output: OutputStream, nome: String, email: String, mes: String, dias: List<RcarRhFinanceiroStore.DiaPonto>) {
        val doc = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val width = 595
        val height = 842
        val left = 42f
        var pageNumber = 0
        var y = 0f
        var canvas: android.graphics.Canvas? = null
        var current: PdfDocument.Page? = null

        fun drawLine(text: String, size: Float = 11f, bold: Boolean = false, color: Int = Color.DKGRAY) {
            paint.color = color
            paint.textSize = size
            paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            canvas?.drawText(text.take(100), left, y, paint)
            y += size + 10f
        }
        fun newPage() {
            current?.let { doc.finishPage(it) }
            pageNumber++
            current = doc.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
            canvas = current!!.canvas
            canvas?.drawColor(Color.WHITE)
            y = 48f
            drawLine("RCarPremium | Espelho de ponto (demonstrativo)", 16f, true, Color.rgb(33, 103, 200))
            drawLine("Colaborador: $nome", 12f, true)
            drawLine("Conta: $email", 10f)
            drawLine("Competencia: $mes", 10f)
            y += 8f
        }
        fun hm(mins: Int): String = "%02dh%02d".format(mins / 60, mins % 60)
        try {
            newPage()
            if (dias.isEmpty()) drawLine("Nenhum registro no periodo selecionado.")
            var totalTrabalhado = 0
            var totalExtras = 0
            dias.sortedBy { it.data }.forEach { dia ->
                if (y > 700f) newPage()
                totalTrabalhado += dia.minutosTrabalhados
                totalExtras += dia.minutosExtras
                drawLine("${dia.data} | Trabalho ${hm(dia.minutosTrabalhados)} | Intervalo ${hm(dia.minutosIntervalo)}", 10f, true)
                drawLine("Extras estimadas ${hm(dia.minutosExtras)} | ${if (dia.completo) "Jornada encerrada" else "Jornada incompleta"}", 9f)
                dia.eventos.forEach { ev ->
                    if (y > 760f) newPage()
                    drawLine("  ${PontoRules.label(ev.tipo)}: ${java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(ev.registradoEm))} ${if (ev.latitude != null) "| GPS registrado" else "| sem GPS"}", 9f)
                }
                y += 8f
            }
            if (y > 670f) newPage()
            y += 12f
            drawLine("Total trabalhado: ${hm(totalTrabalhado)}", 12f, true)
            drawLine("Total de horas extras estimadas: ${hm(totalExtras)}", 12f, true)
            drawLine("Atencao: dados armazenados localmente no dispositivo.", 9f)
            drawLine("DSR, folha e horas extras dependem de escala e validacao do RH.", 9f)
            current?.let { doc.finishPage(it) }
            doc.writeTo(output)
        } finally {
            doc.close()
        }
    }
}
