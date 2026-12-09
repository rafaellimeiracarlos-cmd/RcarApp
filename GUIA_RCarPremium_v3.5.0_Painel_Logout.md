# RCarPremium v3.5.0 — Painel organizado e logout corrigido

## Alterações de interface

- Painel administrativo organizado por áreas: Acesso rápido, Produtos e Estoque, Vendas e Loja, Resultados e Financeiro, Equipe e Segurança e Testes.
- Mantida a logo do aplicativo e as cores preto/laranja.
- Cabeçalho com identificação dinâmica de DEV, CEO, gerente ou equipe.
- Indicadores: pedidos abertos, vendas de hoje, produtos abaixo do estoque mínimo e notas fiscais de entrada ainda não visualizadas.
- Indicadores sensíveis aparecem apenas para perfis autorizados.
- Rodapé flutuante fixo com **Loja**, **Perfil** e **Sair**.
- Grupos sem opções acessíveis são ocultados automaticamente.
- Todos os atalhos anteriores foram preservados e mantêm os mesmos IDs e destinos.

## Correção do logout

A ação **Sair** no rodapé do painel, assim como **Sair da conta** dentro do Perfil, pede confirmação. Após confirmar, o código:

1. Encerra o modo de compra simulada e remove `session_email` com `SharedPreferences.commit()` (gravação síncrona).
2. Verifica se a sessão não é mais reconhecida.
3. Atualiza o histórico local de acesso, quando disponível.
4. Abre a loja pública usando `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK`, impedindo que o botão Voltar do Android abra o antigo painel autenticado.
5. As Activities de painel e perfil agora conferem a sessão novamente ao retomar a exibição.

O logout **não exclui** cadastro, estoque, histórico, pedidos ou carrinho da conta.

## Roteiro de testes no Android Studio

1. Descompacte o ZIP e abra a pasta `work_rcar` (que contém `settings.gradle.kts`).
2. Aguarde a sincronização do Gradle e execute `Build → Rebuild Project` e `Run`.
3. Entre como CEO ou Analista TI (DEV) e confira se os indicadores e grupos aparecem.
4. Abra Produtos, Vendas, Estoque, Relatórios e retorne ao painel; verifique a navegação.
5. Toque em **Perfil**, depois em **Sair da conta**. Confirme. A loja deverá exibir **LOGIN** e **CADASTRO**.
6. Use o botão/gesto Voltar do Android: o painel antigo não deve reaparecer.
7. Feche e reabra o app: ele deve permanecer desconectado.
8. Entre novamente; a sessão deve permanecer ativa enquanto você navega, até escolher sair.
9. Repita a saída pelo botão **Sair** no rodapé do painel.
10. Inicie o modo teste do CEO, saia da conta e verifique que a simulação foi encerrada.

## Verificação neste ambiente

O pacote e os arquivos XML foram verificados estruturalmente. O Gradle 9.4.1 não pôde ser baixado do servidor de distribuição; portanto, a compilação Android e os testes no emulador **não foram concluídos** aqui.

## Segurança

A autenticação atual ainda é demonstrativa/local e não substitui autorização de um backend central. Para o lançamento comercial, migre a autenticação, a invalidação de sessão e as permissões para o servidor.
