# RCarPremium v3.5.8 — Logout de verdade

## O que mudou

- O botão **Sair da conta** agora encerra a sessão imediatamente com um toque (sem uma segunda confirmação).
- O e-mail autenticado é removido do armazenamento legado e de uma nova preferência de segurança (`rcar_auth_guard`).
- O estado **sessão revogada** tem precedência sobre qualquer e-mail antigo que seja restaurado por uma tela do Android.
- O aplicativo abre a loja pública com `NEW_TASK | CLEAR_TASK`, evitando voltar ao painel protegido.
- O cabeçalho e o menu lateral da loja mostram **FAÇA LOGIN** para quem está desconectado, em vez de Perfil.
- A versão do aplicativo foi atualizada no Gradle: `versionCode = 24`, `versionName = "3.5.8"`.
- O menu lateral exibe **RCarPremium v3.5.8**. Isso permite identificar se o APK instalado é a versão corrigida.
- Preferências de autenticação foram excluídas do backup do Android. Contas e dados existentes na instalação não são apagados pelo logout.

## Arquivos alterados

- `app/src/main/java/com/example/rcarpremium/RcarLocalStore.kt`
- `app/src/main/java/com/example/rcarpremium/SessaoRcar.kt`
- `app/src/main/java/com/example/rcarpremium/MainActivitycomprasonline.kt`
- `app/src/main/java/com/example/rcarpremium/MainActivityHome.kt`
- `app/src/main/java/com/example/rcarpremium/MainActivityPerfilInterno.kt`
- `app/src/main/java/com/example/rcarpremium/MainActivityPainelInterno.kt`
- `app/build.gradle.kts`
- `app/src/main/res/xml/backup_rules.xml`
- `app/src/main/res/xml/data_extraction_rules.xml`
- `app/src/androidTest/java/com/example/rcarpremium/LogoutRealInstrumentedTest.kt` (novo teste de interface e sessão)
- `scripts/verificar_logout_v358.py` (novo teste estrutural)
- `scripts/verificar_sessao.py` (verificador atualizado)

## Como instalar SEM perder os dados locais

1. Extraia o ZIP em uma pasta **nova**, separada das versões antigas.
2. Feche o projeto antigo no Android Studio.
3. Vá em **File > Open** e escolha a pasta `work_rcar` **deste ZIP**.
4. Confirme em `app/build.gradle.kts` que estão escritos `versionCode = 24` e `versionName = "3.5.8"`.
5. Faça **Sync Project with Gradle Files** e **Build > Rebuild Project**.
6. Execute **Run** no mesmo emulador/aparelho onde a versão anterior estava instalada.
7. Abra o menu lateral: deve aparecer **RCarPremium v3.5.8**.

**Não desinstale o app nem apague os dados de armazenamento para realizar a atualização**, pois produtos e contas locais poderão ser perdidos.

## Teste do logout

1. Entre com uma conta DEV, CEO, funcionário ou cliente.
2. Abra **Perfil > Sair da conta** (ou o botão **Sair** do painel).
3. A loja pública deve ser aberta imediatamente, sem fechar o aplicativo.
4. O botão superior deve mostrar **FAÇA LOGIN** e o outro botão deve mostrar **CADASTRO**.
5. Toque no botão **FAÇA LOGIN**: a tela de entrada deverá aparecer, e não o perfil antigo.
6. Feche e reabra o app: ele deve continuar sem sessão.
7. Entre com outra conta e confira que sua navegação funciona; sair novamente deve repetir o resultado.

Se o menu lateral NÃO indicar `v3.5.8`, você ainda está executando uma instalação anterior ou o APK novo não foi enviado ao dispositivo. Verifique o projeto aberto, sincronize, reconstrua e rode novamente, sem apagar os dados.

## Testes realizados

- `scripts/verificar_sessao.py`: passou.
- `scripts/verificar_logout_v358.py`: passou.
- Compilação isolada do armazenamento e da navegação com `kotlinc`: passou.
- Testes isolados: login, logout, revogação, tentativa de restauração de sessão antiga, carrinho preservado, login com outra conta e abertura da loja com pilha limpa: passaram.
- 101 arquivos XML validados.

**Ainda não foi possível compilar o APK Android completo**, pois o Gradle 9.4.1 não pode ser baixado neste ambiente (`UnknownHostException`). Por isso, o teste Android em aparelho real/emulador é necessário.

O teste instrumentado `LogoutRealInstrumentedTest` foi incluído para executar no Android Studio com um emulador de testes. Ele não foi executado aqui.
