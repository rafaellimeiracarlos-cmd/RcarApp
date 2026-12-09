# RCarPremium 3.5.20 — Ficha completa dos clientes

## Alteração solicitada
Na tela **Clientes**, toque no cartão para abrir uma nova tela **Ficha completa do cliente**, com informações adicionais e edição autorizada. O perfil **CLIENTE** não é alterado por essa função.

## Informações apresentadas
- Identificação: nome, e-mail de login, status da conta e data de cadastro (somente leitura)
- Dados pessoais: CPF, RG e data de nascimento
- Contatos: telefone principal, WhatsApp, telefone alternativo e canal preferido
- Entrega: CEP, rua, número, complemento, bairro, cidade, UF e ponto de referência
- Veículo (opcional): placa e marca/modelo/ano
- Atendimento: observações administrativas
- Compras: quantidade de pedidos, total comprado, últimos pedidos, status e itens (somente leitura)
- Auditoria básica: quem alterou os dados e quando (local)

## Como usar
1. Entre como CEO ou Analista TI (DEV).
2. Acesse **Clientes**.
3. Toque no cartão do cliente.
4. Na ficha, toque em **Editar informações**.
5. Preencha os campos necessários e selecione **Salvar alterações**.
6. Volte à listagem e confira os dados atualizados.

## Proteções
- A função de edição exige sessão CEO/DEV válida e que a conta-alvo seja do tipo **CLIENTE**.
- Cargo/perfil, nome de login, e-mail, senha e status da conta não são editados nessa ficha.
- O histórico de pedidos é somente leitura.
- CPF opcional, se informado deve conter 11 dígitos; CEP opcional, se informado deve conter 8; nascimento usa DD/MM/AAAA. A validação de CPF não verifica dígitos verificadores.
- A edição está armazenada localmente neste aparelho. A produção exige backend, controle de acesso centralizado, logs imutáveis e proteção reforçada para dados pessoais.

## Arquivos alterados
- `app/src/main/java/com/example/rcarpremium/MainActivityFichaCliente.kt` (novo)
- `app/src/main/java/com/example/rcarpremium/MainActivityClientes.kt`
- `app/src/main/java/com/example/rcarpremium/UsuarioLocalRepository.kt`
- `app/src/main/AndroidManifest.xml`
- `app/build.gradle.kts` (versão 3.5.20)

## Testes sugeridos no Android Studio
- Compilar o projeto e abrir a nova ficha.
- Editar campos, salvar e voltar à lista, que deve exibir os dados atualizados.
- Confirmar que o cargo segue como CLIENTE após salvar.
- Confirmar que um usuário não administrador não consegue abrir a ficha administrativa.
- Verificar validação de CPF, CEP, nascimento e UF.
- Validar que os pedidos não podem ser alterados pela ficha.

**Validação realizada neste ambiente:** arquivos XML, registro da activity, campos novos, regra de cargo e versão. A compilação do app ainda precisa ser executada em ambiente Android SDK/Gradle.
