package com.example.rcarpremium

/** Catálogo local de cargos e setores. Não concede permissões automaticamente. */
object RcarCargosSetores {
    data class Cargo(val codigo: String, val nome: String)

    val equipe = listOf(
        Cargo(UsuarioLocalRepository.PAPEL_FUNCIONARIO, "Funcionário"),
        Cargo(UsuarioLocalRepository.PAPEL_GERENTE, "Gerente"),
        Cargo(UsuarioLocalRepository.PAPEL_SUPERVISOR, "Supervisor"),
        Cargo(UsuarioLocalRepository.PAPEL_COORDENADOR, "Coordenador"),
        Cargo(UsuarioLocalRepository.PAPEL_ADMINISTRATIVO, "Administrativo"),
        Cargo(UsuarioLocalRepository.PAPEL_RH, "Recursos Humanos (RH)"),
        Cargo(UsuarioLocalRepository.PAPEL_FINANCEIRO, "Financeiro"),
        Cargo(UsuarioLocalRepository.PAPEL_FISCAL, "Fiscal"),
        Cargo(UsuarioLocalRepository.PAPEL_CONTABILIDADE, "Contabilidade"),
        Cargo(UsuarioLocalRepository.PAPEL_COMERCIAL, "Comercial"),
        Cargo(UsuarioLocalRepository.PAPEL_VENDAS, "Vendas"),
        Cargo(UsuarioLocalRepository.PAPEL_MARKETING, "Marketing"),
        Cargo(UsuarioLocalRepository.PAPEL_ESTOQUE, "Estoque"),
        Cargo(UsuarioLocalRepository.PAPEL_QUALIDADE, "Qualidade"),
        Cargo(UsuarioLocalRepository.PAPEL_EXPEDICAO, "Expedição"),
        Cargo(UsuarioLocalRepository.PAPEL_LOGISTICA, "Logística"),
        Cargo(UsuarioLocalRepository.PAPEL_TRANSPORTE, "Transporte"),
        Cargo(UsuarioLocalRepository.PAPEL_COMPRAS, "Compras"),
        Cargo(UsuarioLocalRepository.PAPEL_SUPORTE, "Suporte"),
        Cargo(UsuarioLocalRepository.PAPEL_ATENDIMENTO, "Atendimento"),
        Cargo(UsuarioLocalRepository.PAPEL_POS_VENDAS, "Pós-venda"),
        Cargo(UsuarioLocalRepository.PAPEL_TI_SUPORTE, "TI / Suporte técnico"),
        Cargo(UsuarioLocalRepository.PAPEL_AUDITORIA, "Auditoria"),
    )

    val todos = listOf(Cargo(UsuarioLocalRepository.PAPEL_CEO, "CEO")) +
        equipe + Cargo(UsuarioLocalRepository.PAPEL_CLIENTE, "Cliente")

    val setores = listOf(
        "Diretoria", "Administração", "Recursos Humanos", "Financeiro", "Fiscal",
        "Contabilidade", "Comercial", "Vendas", "Marketing", "Estoque", "Qualidade",
        "Expedição", "Logística", "Transporte", "Compras", "Suporte",
        "Atendimento", "Pós-venda", "Tecnologia da Informação", "Auditoria", "Operações",
        "Loja / E-commerce", "Cliente"
    )

    fun nome(codigo: String): String = todos.firstOrNull { it.codigo == codigo }?.nome
        ?: if (codigo == UsuarioLocalRepository.PAPEL_DEV) "Analista de TI (DEV)" else codigo

    fun setorPadrao(cargo: String): String = when (cargo) {
        UsuarioLocalRepository.PAPEL_DEV -> "Tecnologia da Informação"
        UsuarioLocalRepository.PAPEL_CEO -> "Diretoria"
        UsuarioLocalRepository.PAPEL_CLIENTE -> "Cliente"
        UsuarioLocalRepository.PAPEL_GERENTE, UsuarioLocalRepository.PAPEL_COORDENADOR,
        UsuarioLocalRepository.PAPEL_SUPERVISOR, UsuarioLocalRepository.PAPEL_ADMINISTRATIVO -> "Administração"
        UsuarioLocalRepository.PAPEL_RH -> "Recursos Humanos"
        UsuarioLocalRepository.PAPEL_FINANCEIRO -> "Financeiro"
        UsuarioLocalRepository.PAPEL_FISCAL -> "Fiscal"
        UsuarioLocalRepository.PAPEL_CONTABILIDADE -> "Contabilidade"
        UsuarioLocalRepository.PAPEL_COMERCIAL -> "Comercial"
        UsuarioLocalRepository.PAPEL_MARKETING -> "Marketing"
        UsuarioLocalRepository.PAPEL_ESTOQUE -> "Estoque"
        UsuarioLocalRepository.PAPEL_QUALIDADE -> "Qualidade"
        UsuarioLocalRepository.PAPEL_EXPEDICAO -> "Expedição"
        UsuarioLocalRepository.PAPEL_LOGISTICA -> "Logística"
        UsuarioLocalRepository.PAPEL_TRANSPORTE -> "Transporte"
        UsuarioLocalRepository.PAPEL_COMPRAS -> "Compras"
        UsuarioLocalRepository.PAPEL_SUPORTE -> "Suporte"
        UsuarioLocalRepository.PAPEL_ATENDIMENTO -> "Atendimento"
        UsuarioLocalRepository.PAPEL_POS_VENDAS -> "Pós-venda"
        UsuarioLocalRepository.PAPEL_TI_SUPORTE -> "Tecnologia da Informação"
        UsuarioLocalRepository.PAPEL_AUDITORIA -> "Auditoria"
        UsuarioLocalRepository.PAPEL_VENDAS -> "Vendas"
        else -> "Operações"
    }
}
