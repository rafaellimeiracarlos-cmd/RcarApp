# RCarPremium v3.5.10 — Correção de Pedidos e Perfil sem login

## Problema
Ao tocar em **Pedidos** ou **Perfil** no rodapé flutuante sem estar autenticado, o app podia encerrar em vez de informar que era necessário fazer login.

## Correção
- O rodapé agora verifica a sessão válida antes de tentar abrir telas privadas.
- Visitante recebe um aviso dentro da loja: **Acesse sua conta**.
- O aviso oferece: **Fazer login**, **Cancelar • Continuar na loja** e **Cadastre-se**.
- O aviso é implementado sobre a tela atual, sem `AlertDialog` e sem `finish()`; tocar em Pedidos, Perfil ou Carrinho não fecha o app.
- Após fazer login, o destino solicitado continua sendo preservado.
- Início e Categorias seguem públicos.
- O menu lateral de **Meus pedidos** / **Carrinho** usa a mesma validação.
- Versão Android atualizada para `3.5.10` (versionCode 26); aparece no rodapé do menu lateral.

## Arquivos modificados
- `app/src/main/java/com/example/rcarpremium/BottomNav.kt`
- `app/src/main/java/com/example/rcarpremium/MainActivitycomprasonline.kt`
- `app/build.gradle.kts`

## Arquivos novos
- `app/src/main/java/com/example/rcarpremium/RcarLoginPrompt.kt`
- `app/src/main/java/com/example/rcarpremium/RcarGuestAccessRule.kt`
- `app/src/test/java/com/example/rcarpremium/RcarGuestAccessRuleTest.kt`

## Como testar no Android Studio
1. Abra `work_rcar` e execute **Sync Project with Gradle Files**.
2. Em seguida, execute **Build → Rebuild Project** e **Run**.
3. **Sem login**, toque em **Pedidos**: deve aparecer o aviso "Acesse sua conta" e a loja deve continuar aberta.
4. Toque em **Cancelar • Continuar na loja** e repita em **Perfil**.
5. Experimente **Fazer login**; após autenticar, abra o pedido ou perfil normalmente.
6. Repita com **Carrinho** no rodapé e **Meus pedidos** no menu lateral.
7. Abra o menu lateral e confira **RCarPremium v3.5.10**.

## Verificação realizada
- 117 XML válidos e destinos principais registrados no manifesto.
- Regra pura de navegação testada com 8 casos para visitante e conta conectada.
- Conferência estática dos caminhos de navegação da tela comercial.
- A compilação Android completa não foi possível neste ambiente: o Gradle wrapper tenta baixar `gradle-9.4.1-bin.zip` e recebe `UnknownHostException`.

**Nota:** não foi possível identificar a exceção original sem o Logcat. A alteração elimina o `AlertDialog` do fluxo de acesso restrito pelo rodapé e impede o encaminhamento de visitantes para telas que exigem sessão; caso continue encerrando, o Logcat `FATAL EXCEPTION` do dispositivo será necessário.
