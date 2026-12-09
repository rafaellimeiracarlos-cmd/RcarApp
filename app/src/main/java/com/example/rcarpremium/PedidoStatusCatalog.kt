package com.example.rcarpremium

/**
 * Estados operacionais do pedido. São atualizados manualmente pela equipe autorizada;
 * não constituem confirmação bancária ou rastreamento de transportadora.
 * Os nomes antigos são mantidos para compatibilidade com pedidos já salvos.
 */
data class PedidoStatusOpcao(
    val nome: String,
    val grupo: String,
    val descricao: String,
    /** 0 recebido, 1 preparação, 2 transporte, 3 concluído */
    val etapa: Int
)

object PedidoStatusCatalog {
    const val PEDIDO = "Pedido"
    const val PAGAMENTO = "Pagamento"
    const val PREPARACAO = "Preparação"
    const val ENTREGA = "Entrega"
    const val OCORRENCIAS = "Ocorrências"

    val opcoes: List<PedidoStatusOpcao> = listOf(
        PedidoStatusOpcao("Em andamento", PEDIDO, "Pedido registrado e aguardando avanço.", 0),
        PedidoStatusOpcao("Pedido confirmado", PEDIDO, "O pedido foi confirmado pela loja.", 0),
        PedidoStatusOpcao("Pagamento pendente", PAGAMENTO, "Aguardando a confirmação do pagamento.", 0),
        PedidoStatusOpcao("Pagamento aprovado", PAGAMENTO, "Pagamento indicado como aprovado pela operação.", 0),
        PedidoStatusOpcao("Pagamento recusado", PAGAMENTO, "Há uma pendência que impede a continuidade.", 0),
        PedidoStatusOpcao("Separando produtos", PREPARACAO, "Peças sendo separadas para o pedido.", 1),
        PedidoStatusOpcao("Em conferência", PREPARACAO, "Itens e quantidades em conferência.", 1),
        PedidoStatusOpcao("Aguardando nota fiscal", PREPARACAO, "Aguardando emissão ou vinculação da NF-e.", 1),
        PedidoStatusOpcao("Nota fiscal emitida", PREPARACAO, "A nota fiscal foi registrada pela operação.", 1),
        PedidoStatusOpcao("Pronto para envio", PREPARACAO, "Pedido embalado e pronto para despacho.", 1),
        PedidoStatusOpcao("Aguardando coleta", ENTREGA, "Aguardando retirada pela transportadora.", 1),
        PedidoStatusOpcao("Enviado", ENTREGA, "A remessa foi despachada.", 2),
        PedidoStatusOpcao("Em transporte", ENTREGA, "Remessa em deslocamento informado pela operação.", 2),
        PedidoStatusOpcao("Saiu para entrega", ENTREGA, "Entrega prevista para a rota final.", 2),
        PedidoStatusOpcao("Tentativa de entrega", ENTREGA, "Uma tentativa de entrega foi registrada.", 2),
        PedidoStatusOpcao("Entregue", ENTREGA, "Entrega concluída e registrada.", 3),
        PedidoStatusOpcao("Entrega atrasada", OCORRENCIAS, "A entrega está atrasada; consulte a loja.", 2),
        PedidoStatusOpcao("Endereço não localizado", OCORRENCIAS, "O endereço precisa ser confirmado.", 2),
        PedidoStatusOpcao("Cancelamento solicitado", OCORRENCIAS, "Solicitação de cancelamento em análise.", 0),
        PedidoStatusOpcao("Cancelado", OCORRENCIAS, "Pedido cancelado.", 0),
        PedidoStatusOpcao("Devolução solicitada", OCORRENCIAS, "Solicitação de devolução em análise.", 3),
        PedidoStatusOpcao("Em devolução", OCORRENCIAS, "Devolução em andamento.", 3),
        PedidoStatusOpcao("Devolvido", OCORRENCIAS, "Devolução concluída.", 3),
        PedidoStatusOpcao("Reembolso em análise", OCORRENCIAS, "Reembolso sob análise da loja.", 3),
        PedidoStatusOpcao("Reembolsado", OCORRENCIAS, "Reembolso registrado pela operação.", 3)
    )

    val grupos: List<String> = listOf(PEDIDO, PAGAMENTO, PREPARACAO, ENTREGA, OCORRENCIAS)
    val statusDisponiveis: List<String> = opcoes.map { it.nome }
    val finais = setOf("Entregue", "Cancelado", "Devolvido", "Reembolsado")
    val problemas = setOf("Pagamento recusado", "Tentativa de entrega", "Entrega atrasada", "Endereço não localizado", "Cancelamento solicitado", "Cancelado", "Devolução solicitada", "Em devolução", "Devolvido", "Reembolso em análise", "Reembolsado")

    fun opcao(status: String): PedidoStatusOpcao? = opcoes.firstOrNull { it.nome == status }
    fun descricao(status: String): String = opcao(status)?.descricao ?: "Pedido registrado. Consulte a loja para mais informações."
    fun grupo(status: String): String = opcao(status)?.grupo ?: PEDIDO
    fun etapa(status: String): Int = opcao(status)?.etapa ?: 0
    fun eFinal(status: String): Boolean = status in finais
    fun eProblema(status: String): Boolean = status in problemas
    fun eEntrega(status: String): Boolean = status in setOf("Entregue", "Devolução solicitada", "Em devolução", "Devolvido", "Reembolso em análise", "Reembolsado")
}
