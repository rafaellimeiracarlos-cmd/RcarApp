import com.example.rcarpremium.PedidoStatusCatalog

fun main() {
    val opcoes = PedidoStatusCatalog.opcoes
    check(opcoes.size >= 20) { "Esperava 20+ status; foram encontrados ${opcoes.size}" }
    check(opcoes.map { it.nome }.toSet().size == opcoes.size) { "Status duplicados" }
    check(PedidoStatusCatalog.grupos.all { grupo -> opcoes.any { it.grupo == grupo } })
    check(opcoes.all { it.etapa in 0..3 && it.descricao.isNotBlank() })
    check(PedidoStatusCatalog.etapa("Em andamento") == 0)
    check(PedidoStatusCatalog.etapa("Separando produtos") == 1)
    check(PedidoStatusCatalog.etapa("Enviado") == 2)
    check(PedidoStatusCatalog.etapa("Entregue") == 3)
    check(PedidoStatusCatalog.eFinal("Cancelado"))
    check(PedidoStatusCatalog.eFinal("Reembolsado"))
    check(PedidoStatusCatalog.grupo("Pagamento pendente") == PedidoStatusCatalog.PAGAMENTO)
    check(PedidoStatusCatalog.grupo("Saiu para entrega") == PedidoStatusCatalog.ENTREGA)
    check(PedidoStatusCatalog.descricao("Nota fiscal emitida").isNotBlank())
    println("PASSOU: ${opcoes.size} status, grupos, descrições, etapas e compatibilidade anterior")
}
