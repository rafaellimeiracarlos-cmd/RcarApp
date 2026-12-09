# RCarPremium v3.5.3 — Correção do seletor de status e ampliação das etapas

## O que mudou

- Substituído o seletor nativo `AlertDialog.setItems()` por uma janela personalizada escura com grupos, descrição de cada etapa e botão explícito **Salvar status**. Isso evita o caminho do diálogo anterior que estava associado ao fechamento relatado do aplicativo.
- Inclusão de tratamento de erros ao abrir o seletor, salvar a alteração e atualizar a listagem. Falhas agora são registradas em `Logcat` com a tag `RcarPedidoStatus` e geram mensagem na tela, sem encerrar intencionalmente a Activity.
- Persistência síncrona (`SharedPreferences.commit`) de status e histórico em uma única gravação local, preservando compatibilidade com pedidos antigos.
- Histórico das alterações (pedido, status anterior, novo status, autor e data), apresentado ao cliente no acompanhamento (sem expor dados internos do funcionário).
- Ampliação de 5 para **25 status** operacionais, agrupados em Pedido, Pagamento, Preparação, Entrega e Ocorrências.
- Novos filtros na gestão: Recebidos, Pagamento, Preparação, Transporte, Entregues, Ocorrências.
- Atualização de cores, resumo do status, barra de progresso e linha do tempo do cliente para os novos estados.

## Status disponíveis

**Pedido:** Em andamento; Pedido confirmado.

**Pagamento:** Pagamento pendente; Pagamento aprovado; Pagamento recusado.

**Preparação:** Separando produtos; Em conferência; Aguardando nota fiscal; Nota fiscal emitida; Pronto para envio.

**Entrega:** Aguardando coleta; Enviado; Em transporte; Saiu para entrega; Tentativa de entrega; Entregue.

**Ocorrências:** Entrega atrasada; Endereço não localizado; Cancelamento solicitado; Cancelado; Devolução solicitada; Em devolução; Devolvido; Reembolso em análise; Reembolsado.

## Como testar no Android Studio

1. Extraia o projeto e abra a pasta `work_rcar`.
2. Sincronize o Gradle e execute `Build > Rebuild Project`.
3. Entre com a conta CEO ou DEV (ou funcionário que tenha permissão para gerenciar pedidos).
4. Acesse **Gestão de pedidos > Atualizar status** em um pedido existente.
5. Escolha uma etapa e toque em **Salvar status**; volte aos pedidos para confirmar a atualização.
6. Abra **Acompanhar entrega** no pedido e confira o status, a linha do tempo e o histórico das alterações.
7. Repita com: Pagamento pendente, Em conferência, Nota fiscal emitida, Enviado, Saiu para entrega, Entregue, Cancelado e Reembolsado.
8. Confirme que usuários sem permissão não conseguem editar o status e que o aplicativo não fecha ao abrir ou salvar.

## Se o aplicativo ainda fechar

Abra **Logcat**, filtre a tag `RcarPedidoStatus` ou por `FATAL EXCEPTION` e envie o trecho correspondente. A captura de tela do fechamento não contém a exceção original, então ela não permite identificar com certeza a causa raiz anterior.

## Limites atuais

- Os status são registros **manuais** da loja: mudar para “Pagamento aprovado” não confirma um Pix com o banco; “Em transporte” não representa localização em tempo real.
- As alterações continuam locais até integrar o backend para sincronização entre celulares.
- Foi feita auditoria estrutural do código, XMLs e catálogo de status. Não foi possível executar o Gradle Android completo por falta do download da distribuição 9.4.1 neste ambiente, então a compilação e o comportamento no emulador ainda dependem do seu Android Studio.

## Arquivos principais

- `app/src/main/java/com/example/rcarpremium/PedidoStatusCatalog.kt` (novo)
- `app/src/main/java/com/example/rcarpremium/PedidoLocalStore.kt`
- `app/src/main/java/com/example/rcarpremium/MainActivityPedidos.kt`
- `app/src/main/java/com/example/rcarpremium/MainActivityAcompanharPedido.kt`
- `tools/TesteCatalogoStatus.kt` (teste de regras do catálogo)
