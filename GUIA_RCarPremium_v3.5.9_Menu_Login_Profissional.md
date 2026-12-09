# RCarPremium v3.5.9 — Login discreto e menu lateral reorganizado

## Mudanças na tela inicial

- O botão **Cadastro** foi retirado do cabeçalho e transferido exclusivamente para **Menu → Minha conta → Criar conta** quando o visitante não estiver conectado.
- O botão **Entrar** do cabeçalho passou a ter ícone vetorial de login, fundo grafite, borda cinza, letras brancas e proporção mais discreta, sem preenchimento laranja.
- Ao efetuar login, o mesmo botão muda para **Perfil**, com ícone de usuário.
- O ícone para abrir o menu lateral também ganhou o mesmo fundo escuro e desenho vetorial.
- Os banners, as ofertas e o rodapé flutuante mantêm as cores e as funções originais.

## Novo menu lateral

Seções:

1. **Explore a loja:** Início, Categorias, Favoritos, Carrinho, Pedidos.
2. **Minha conta:** Fazer login e Criar conta (desconectado); Meu perfil e Painel administrativo (conectado e autorizado). Se o modo teste estiver ativo, também é exibido Encerrar simulação.
3. **Ajuda e equipe:** Acesso de funcionários (desconectado), Atendimento e suporte, Sobre a RCarPremium.

O menu continua fechado por padrão, abre somente quando o botão de menu for tocado, fecha pelo botão X ou por toque fora, e aceita rolagem vertical.

## Correções para evitar travamentos

- Removidas as referências Kotlin ao antigo ID `btnIrCadastro`. Ocultar um botão sem retirar sua referência poderia causar NullPointerException na abertura da tela.
- O cabeçalho consulta o estado atual da sessão ao abrir/retomar a loja, evitando exibir Perfil depois de uma saída válida.
- Versão Android atualizada no Gradle para `3.5.9` (`versionCode = 25`).

## Arquivos alterados

- `app/src/main/java/com/example/rcarpremium/MainActivitycomprasonline.kt`
- `app/src/main/res/layout/activity_main_activitycomprasonline.xml`
- `app/build.gradle.kts`
- `app/src/main/res/drawable/bg_home_login_outline.xml`
- `app/src/main/res/drawable/bg_drawer_menu_item.xml`
- `app/src/main/res/drawable/bg_drawer_account_card.xml`
- 13 ícones vetoriais `ic_rcar_*.xml` para o login e os itens de navegação.

## Como testar

1. Extraia o ZIP, abra **work_rcar** no Android Studio e sincronize Gradle.
2. Sem login: a loja deve mostrar **Entrar** com ícone, e não deve mostrar Cadastro no cabeçalho.
3. Abra o menu (ícone de três linhas). Em **Minha conta**, toque em **Criar conta**. Confira se abre o cadastro.
4. Volte e toque em **Fazer login**. Confira se abre a tela de login.
5. Acesse sua conta: o botão superior deve mostrar **Perfil** e, dentro do menu, aparecerá **Meu perfil** e, para equipe autorizada, **Painel administrativo**.
6. Efetue logout no perfil. O cabeçalho deve voltar a mostrar **Entrar** e o menu deve voltar ao estado desconectado.
7. Verifique se a versão **3.5.9** aparece ao final do menu lateral.

## Validação

Os 118 arquivos XML do projeto passaram na verificação sintática; os IDs principais, recursos do botão e destinos usados pelo menu foram conferidos. A compilação Android completa não foi possível neste ambiente porque o servidor de download do Gradle 9.4.1 estava inacessível (`UnknownHostException`).
