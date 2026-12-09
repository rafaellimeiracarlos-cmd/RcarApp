# RCarPremium v3.5.7 — Correção de logout e cabeçalho da loja

## Problema reportado
Após tocar em **Sair da conta** no perfil, o aplicativo abria a loja, porém o cabeçalho continuava mostrando **PERFIL** como se o usuário ainda estivesse conectado.

## Correções feitas
- `RcarLocalStore.kt`: saída síncrona com marca persistente `session_revoked`, impedindo que uma sessão obsoleta seja aceita novamente. Somente um novo login com autenticação pode remover essa marca. Não apaga contas, carrinhos, pedidos ou endereços.
- `SessaoRcar.kt`: verifica que não há sessão válida antes de navegar; abre a loja com `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK`, sem `finish()` adicional após iniciar a vitrine.
- `MainActivitycomprasonline.kt`: quando a tela recebe `SESSAO_ENCERRADA`, reforça a remoção da sessão antes de construir a interface. O cabeçalho público mostra **FAÇA LOGIN** e **CADASTRO**, e `onResume` revalida o estado.
- `MainActivity.kt`, `MainActivityAcessoInterno.kt` e `MainActivityTrocarSenhaInicial.kt`: validam a gravação persistente do login antes de abrir telas autenticadas.

## Como instalar sem perder os seus cadastros
1. **Faça backup dos dados locais** antes de substituir o APK. Evite limpar dados ou desinstalar a versão anterior se quiser preservar o catálogo, clientes e pedidos locais.
2. Extraia o ZIP e abra a pasta `work_rcar` no Android Studio.
3. Execute a sincronização Gradle e `Build > Rebuild Project`.
4. Se a compilação passar, execute no mesmo dispositivo com a mesma `applicationId`, preferencialmente como atualização do aplicativo instalado.

## Teste sugerido
1. Faça login na conta DEV/CEO.
2. Entre em **Perfil > Sair da conta** e confirme.
3. A loja deve permanecer aberta e mostrar **FAÇA LOGIN** + **CADASTRO** no cabeçalho.
4. Abra o menu lateral; deve apresentar opção **Fazer login**, não **Meu perfil**.
5. Toque em **Perfil** do rodapé; deve solicitar login.
6. Feche e reabra o aplicativo; deve continuar deslogado.
7. Faça login com uma segunda conta; valide que o novo perfil aparece normalmente.
8. Repita com um usuário Cliente e um Funcionário.

## Testes realizados
- Teste de Kotlin **isolado**, usando simulação de SharedPreferences para exercitar: login, logout, bloqueio de tentativa de restauração obsoleta de sessão, login em segunda conta e segundo logout: aprovado.
- Arquivos XML do projeto: 101 analisados e bem formados.
- Revisão estática de caminhos de navegação e estados do botão Login: aprovada.
- **Compilação Android/emulador: ainda não executada**: Gradle 9.4.1 não disponível no ambiente.

## Segurança
O sistema atual usa autenticação local de demonstração. A segurança de múltiplos dispositivos e operações comerciais exige backend com tokens revogáveis no servidor.
