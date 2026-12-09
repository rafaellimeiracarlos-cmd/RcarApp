package com.example.rcarpremium

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** PDF via Android PdfDocument e DOCX mínimo com Open XML nativo (sem dependências extras). */
object RcarRelatorioMensalExportador {
    private val currency = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    private fun money(cents: Long): String = currency.format(cents / 100.0)
    private fun whenText(date: Long): String = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")).format(Date(date))

    fun lines(f: RcarFechamentoMensalStore.Fechamento): List<String> = buildList {
        add("RCARPREMIUM | FECHAMENTO MENSAL")
        add("Competencia: ${f.periodo}")
        add("Arquivado em: ${whenText(f.criadoEm)} | Responsavel: ${f.criadoPor}")
        add("")
        add("RESUMO DAS VENDAS")
        add("Quantidade de vendas registradas: ${f.qtdVendas}")
        add("Faturamento registrado no periodo: ${money(f.faturamentoCentavos)}")
        add("Receita em itens detalhados: ${money(f.receitaDetalhadaCentavos)}")
        add("Receita dos itens com custo informado: ${money(f.receitaComCustoCentavos)}")
        add("Custo identificado: ${money(f.custoConhecidoCentavos)}")
        add("Lucro bruto estimado (itens com custo): ${money(f.lucroBrutoConhecidoCentavos)}")
        val margem = if (f.receitaComCustoCentavos > 0) 100.0 * f.lucroBrutoConhecidoCentavos / f.receitaComCustoCentavos else 0.0
        add("Margem bruta sobre itens com custo: ${String.format(Locale("pt", "BR"), "%.1f", margem)}%")
        add("Unidades sem custo registrado: ${f.itensSemCusto}")
        add("")
        add("ITENS VENDIDOS (LOG LOCAL)")
        if (f.itens.isEmpty()) add("Nao ha itens detalhados para este periodo.")
        f.itens.forEach { item ->
            add("${item.nome} | ${item.unidades} un. | Venda ${money(item.vendaCentavos)} | Custo conhecido ${money(item.custoConhecidoCentavos)} | Sem custo ${item.unidadesSemCusto} un.")
        }
        add("")
        add("ATENCAO: Lucro bruto estimado NAO e lucro liquido. Despesas, frete, tributos, taxas, folha, cancelamentos e devolucoes podem nao estar refletidos.")
        add("Os totais de vendas e itens detalhados podem divergir quando nao ha vinculacao completa entre pedidos e linhas de produtos.")
        add("Relatorio gerado com os dados locais e arquivados do dispositivo. Nao e demonstracao contabil oficial.")
    }

    fun savePdf(f: RcarFechamentoMensalStore.Fechamento, output: OutputStream) {
        val doc = PdfDocument()
        var pageNo = 1
        var page: PdfDocument.Page? = null
        var y = 0f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f; color = Color.BLACK }
        val width = 595
        val height = 842
        fun newPage() {
            page?.let(doc::finishPage)
            page = doc.startPage(PdfDocument.PageInfo.Builder(width, height, pageNo++).create())
            page!!.canvas.drawColor(Color.WHITE)
            y = 50f
            paint.color = Color.rgb(255, 127, 17)
            paint.textSize = 16f
            paint.typeface = Typeface.DEFAULT_BOLD
            page!!.canvas.drawText("RCarPremium | Fechamento Mensal", 43f, 33f, paint)
            paint.color = Color.rgb(35, 39, 45)
            paint.textSize = 11f
            paint.typeface = Typeface.DEFAULT
        }
        fun draw(s: String) {
            if (y > height - 55) newPage()
            page!!.canvas.drawText(s, 43f, y, paint)
            y += 19f
        }
        try {
            newPage()
            lines(f).forEach { line ->
                if (line.isBlank()) { y += 9f; return@forEach }
                val segments = line.split(' ')
                var current = ""
                segments.forEach { word ->
                    val candidate = if (current.isBlank()) word else "$current $word"
                    if (paint.measureText(candidate) > width - 88 && current.isNotBlank()) {
                        draw(current)
                        current = word
                    } else current = candidate
                }
                if (current.isNotBlank()) draw(current)
            }
            page?.let(doc::finishPage)
            doc.writeTo(output)
        } finally { doc.close() }
    }

    fun saveWord(f: RcarFechamentoMensalStore.Fechamento, output: OutputStream) {
        fun xml(value: String) = value.replace("&", "&amp;").replace("<", "&lt;")
            .replace(">", "&gt;").replace("\"", "&quot;")
        val paragraphs = lines(f).mapIndexed { idx, line ->
            val bold = idx == 0 || line in listOf("RESUMO DAS VENDAS", "ITENS VENDIDOS (LOG LOCAL)")
            "<w:p><w:pPr><w:spacing w:after=\"140\"/></w:pPr>" +
            "<w:r><w:rPr><w:rFonts w:ascii=\"Calibri\" w:hAnsi=\"Calibri\"/>" +
            (if (bold) "<w:b/><w:sz w:val=\"26\"/>" else "<w:sz w:val=\"22\"/>") +
            "</w:rPr><w:t xml:space=\"preserve\">${xml(line)}</w:t></w:r></w:p>"
        }.joinToString("")
        val doc = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
<w:body>$paragraphs<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1040" w:right="1040" w:bottom="1040" w:left="1040"/></w:sectPr></w:body></w:document>"""
        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>"""
        val relationships = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>"""
        val zip = ZipOutputStream(output)
        fun put(name: String, contents: String) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(contents.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        put("[Content_Types].xml", contentTypes)
        put("_rels/.rels", relationships)
        put("word/document.xml", doc)
        zip.finish()
        zip.flush()
    }
}
