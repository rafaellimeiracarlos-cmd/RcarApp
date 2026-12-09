# RCarPremium v3.5.16 — Módulos Recursos Humanos e Financeiro

## Entrega
Este projeto Android Studio, derivado da versão v3.5.15, integra dois módulos Kotlin à interface administrativa existente. Mantém o visual grafite/preto com detalhes cobre/laranja e um rodapé flutuante nas novas telas.

### Recursos Humanos (RH)
- Diretório de pessoas a partir dos usuários já cadastrados (nome, e-mail, cargo, setor e situação da conta).
- Resumo de colaboradores ativos, setores e solicitações pendentes.
- Registro de solicitações de férias, folga, afastamento e banco de horas, com datas e observações.
- Filtros por todas, pendentes, aprovadas e recusadas.
- Aprovação ou recusa de solicitações pendentes, com data/hora e identidade do responsável.
- Histórico básico de quem criou e alterou o registro no dispositivo.

**Observação:** não gera folha de pagamento oficial, recibos, eSocial ou controle de ponto. Aprovar uma solicitação não implica cálculo automático de saldo de férias.

### Financeiro
- Cadastro de receita e despesa com título, categoria, valor e vencimento.
- Cálculo em centavos inteiros para evitar erros de arredondamento ao armazenar valores.
- Saldo das movimentações baixadas, recebimentos, pagamentos, títulos a pagar e receber.
- Filtros de receitas, despesas e pendências.
- Registro de recebimento ou pagamento com confirmação e identificação da conta responsável.
- Cancelamento de lançamentos ainda pendentes.
- Identificação visual de títulos pendentes vencidos.

**Observação:** o livro financeiro é manual. Não faz transferência Pix, conciliação bancária, cobrança, integração contábil ou sincronização automática dos pedidos da loja.

## Controle de acesso
- **CEO / Analista TI (DEV)**: ambos os módulos.
- **RH**: RH automaticamente; sem acesso automático ao Financeiro.
- **Financeiro / Fiscal / Contabilidade**: Financeiro automaticamente.
- **Outras contas de equipe**: acesso apenas com permissão individual concedida em Gestão de Acessos.
- **Clientes e visitantes**: sem acesso.

As operações verificam a sessão atual e o perfil também na camada de armazenamento local. Permissões concedidas automaticamente pelo cargo não podem ser desligadas por um checkbox isolado; é preciso mudar o cargo da conta.

## Onde acessar
1. Faça login em **Acesso CEO / Analista TI (DEV)** ou **Acesso da equipe**.
2. Abra o painel interno.
3. Use **Resultados e Financeiro → Central financeira** ou **Equipe e Segurança → Recursos Humanos • RH**.
4. Nas novas telas, use o rodapé flutuante Painel / RH / Financeiro (opções segundo as permissões).

## Arquivos novos
- `app/src/main/java/com/example/rcarpremium/RcarRhFinanceiroStore.kt`
- `app/src/main/java/com/example/rcarpremium/RcarAdminUi.kt`
- `app/src/main/java/com/example/rcarpremium/MainActivityRh.kt`
- `app/src/main/java/com/example/rcarpremium/MainActivityFinanceiro.kt`
- `app/src/test/java/com/example/rcarpremium/RcarRhFinanceiroParserTest.kt`

## Integrações alteradas
- `app/src/main/AndroidManifest.xml`: registro das duas Activities, sem exportação externa.
- `app/src/main/res/layout/activity_painel_interno.xml`: atalhos administrativos.
- `app/src/main/java/com/example/rcarpremium/MainActivityPainelInterno.kt`: visibilidade e navegação conforme permissões.
- `app/src/main/java/com/example/rcarpremium/UsuarioLocalRepository.kt`: duas permissões individuais novas.
- `app/src/main/java/com/example/rcarpremium/MainActivityGestaoUsuarios.kt`: controles das permissões.
- `app/build.gradle.kts`: versão **3.5.16**.

## Roteiro de testes
1. Faça login com conta CEO/DEV: verifique se RH e Financeiro aparecem.
2. Em RH, crie solicitação de folga, confirme em Pendentes, aprove e confira em Aprovadas.
3. Em Financeiro, registre receita de R$ 150,00, despesas de R$ 45,90, marque como baixadas e confira saldo de R$ 104,10.
4. Crie uma conta com cargo RH: ela deve acessar apenas RH, além das funções autorizadas separadamente.
5. Crie uma conta com cargo Financeiro: ela deve acessar apenas Financeiro.
6. Conceda permissão financeira a outra conta da equipe na Gestão de Acessos e verifique o atalho.
7. Saia da conta e confirme que os módulos não podem ser acessados sem login.
8. Reabra o app: os dados locais da conta e dos módulos devem continuar armazenados.

## Limitações de validação e produção
Os 124 XMLs foram analisados com parser XML sem falhas, os IDs dos atalhos e registros de tela foram inspecionados, mas **não foi possível compilar o APK no ambiente atual**, pois o Gradle 9.4.1 não pôde ser baixado. Execute `Build > Rebuild Project` e os testes no Android Studio.

Os registros são locais (SharedPreferences/JSON), não sincronizados entre aparelhos. Para uso real com dados trabalhistas e financeiros, implante um servidor com autenticação, autorização por escopo, auditoria imutável, backups, criptografia adequada e políticas de retenção/LGPD. Evite cadastrar dados reais sensíveis nesse protótipo até esta proteção estar pronta.
