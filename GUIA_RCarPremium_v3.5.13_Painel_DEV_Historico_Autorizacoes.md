# RCarPremium v3.5.13 — Painel DEV, paleta profissional e histórico de autorizações editável

## O que foi ajustado

### 1) Painel do Analista TI (DEV)
- Botão **Sair** do rodapé com contraste alto e texto visível.
- Rodapé com paleta mais profissional em tons grafite/cobre.
- Botões de destaque com laranja mais sóbrio.

### 2) Gestão de acessos
- Botões principais com paleta mais equilibrada.
- **Ver histórico de autorizações** agora abre uma área própria com lista de registros.
- Cada registro do histórico agora permite:
  - **Editar autorização** (reaplicar/alterar o cargo autorizado)
  - **Remover registro** do histórico local
- O ajuste de autorização continua exigindo confirmação da credencial DEV.

## Arquivos principais alterados
- `app/src/main/java/com/example/rcarpremium/MainActivityGestaoUsuarios.kt`
- `app/src/main/java/com/example/rcarpremium/UsuarioLocalRepository.kt`
- `app/src/main/res/layout/activity_painel_interno.xml`
- `app/src/main/res/drawable/bg_dashboard_action_accent.xml`
- `app/src/main/res/drawable/bg_dashboard_footer_action.xml`
- `app/src/main/res/drawable/bg_dashboard_footer_logout.xml`

## Como testar
1. Abra o painel DEV.
2. Verifique o rodapé e confirme se o texto do botão **Sair** está legível.
3. Entre em **Gestão de acessos**.
4. Toque em **Ver histórico de autorizações**.
5. Valide se a lista abre corretamente.
6. Toque em **Editar autorização** em um item e altere o cargo.
7. Toque em **Remover** para excluir apenas o registro do histórico local.

## Observação
Neste ambiente eu consegui validar a estrutura dos arquivos alterados, mas a compilação completa precisa ser confirmada no Android Studio, porque o download do Gradle pode não estar disponível aqui.
