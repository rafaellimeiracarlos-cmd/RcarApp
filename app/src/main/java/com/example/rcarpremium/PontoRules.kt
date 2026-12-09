package com.example.rcarpremium

/** Motor puro de transição de batidas para evitar entradas duplicadas e sequências inválidas. */
object PontoRules {
    const val ENTRADA = "ENTRADA"
    const val SAIDA_ALMOCO = "SAIDA_ALMOCO"
    const val VOLTA_ALMOCO = "VOLTA_ALMOCO"
    const val SAIDA = "SAIDA"
    val sequence = listOf(ENTRADA, SAIDA_ALMOCO, VOLTA_ALMOCO, SAIDA)

    fun next(existing: List<String>): String? {
        if (existing.size >= sequence.size) return null
        if (existing != sequence.take(existing.size)) return null
        return sequence[existing.size]
    }
    fun canRegister(existing: List<String>, proposed: String): Boolean = next(existing) == proposed
    fun label(value: String?): String = when(value) {
        ENTRADA -> "Entrada"
        SAIDA_ALMOCO -> "Saída para intervalo"
        VOLTA_ALMOCO -> "Volta do intervalo"
        SAIDA -> "Saída"
        else -> "Jornada encerrada"
    }

    /** Somente períodos completos são somados. São valores estimados, não espelho legal. */
    fun workedMinutes(events: List<Pair<String, Long>>): Int {
        val sorted = events.sortedBy { it.second }
        var current: Long? = null
        var totalMs = 0L
        for ((type, time) in sorted) {
            when(type) {
                ENTRADA, VOLTA_ALMOCO -> current = time
                SAIDA_ALMOCO, SAIDA -> {
                    if (current != null && time >= current) totalMs += time - current
                    current = null
                }
            }
        }
        return (totalMs / 60000L).toInt().coerceAtLeast(0)
    }
}
