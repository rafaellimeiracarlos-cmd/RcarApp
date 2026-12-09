# RCarPremium v3.5.14 — Alterar cargo e setor

## Alterações realizadas

- Botões "ALTERAR CARGO • DEV" e "ALTERAR CARGO DO CEO • DEV" renomeados para **ALTERAR CARGO**.
- Novo formulário com dois campos separados: **Cargo / Função** e **Setor / Departamento**.
- 25 opções de cargo, incluindo CEO e Cliente (mas excluindo DEV, que permanece protegido).
- 23 setores para seleção independente, incluindo Administração, Fiscal, Comercial, Qualidade, Expedição, Logística, TI, Financeiro e RH.
- Os cargos adicionais de equipe começam **sem permissões operacionais**. O CEO/DEV pode conceder permissões no cartão individual depois do cadastro.
- Novas contas podem ser criadas já com cargo e setor definidos.
- As contas existentes mostram seu setor e podem ser buscadas também pelo setor ou pelo nome do cargo.
- O histórico registra as mudanças de cargo e setor, quando executadas pelo DEV.
- Somente a conta DEV autorizada pode conceder ou retirar o cargo de CEO. A conta DEV não pode ser rebaixada.

## Como utilizar
1. Abra o aplicativo como Analista TI (DEV).
2. Vá em **Gestão de acessos**, localize o usuário e toque em **ALTERAR CARGO**.
3. Escolha o cargo e o setor nas duas listas.
4. Confirme e digite sua senha DEV para registrar a alteração.
5. Se o cargo mudou, revise as permissões operacionais da conta: elas são zeradas para evitar acessos indevidos.
6. Consulte o histórico para verificar as alterações e os setores anterior/novo.

## Segurança e limitações
- A autorização é verificada no armazenamento local do aplicativo; a sincronização segura entre vários aparelhos dependerá de um backend.
- A troca de senha provisória continua obrigatória para usuários criados pela administração.
- A compilação Android completa não pôde ser executada aqui porque o Gradle 9.4.1 não está disponível para download. Verifique a sincronização e execute **Build > Rebuild Project** no Android Studio.

## Arquivos principais atualizados
- `app/src/main/java/com/example/rcarpremium/RcarCargosSetores.kt` (novo)
- `app/src/main/java/com/example/rcarpremium/UsuarioLocalRepository.kt`
- `app/src/main/java/com/example/rcarpremium/MainActivityGestaoUsuarios.kt`
- `app/src/main/java/com/example/rcarpremium/MainActivitycomprasonline.kt`
- `app/build.gradle.kts`
