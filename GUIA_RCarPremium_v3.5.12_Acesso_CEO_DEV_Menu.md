# RCarPremium v3.5.12 — Acesso CEO / Analista TI (DEV) no menu lateral

## Alterações

- Criado o botão **Acesso CEO / Analista TI (DEV)** dentro de **AJUDA E EQUIPE** no menu lateral da loja pública.
- Adicionado ícone de escudo ao novo botão.
- Mantido em separado o botão **Acesso de funcionários**.
- O botão administrativo abre `MainActivityAcessoInterno` com o parâmetro `PAPEL=CEO`.
- A tela administrativa mostra o título **Acesso administrativo** e o subtítulo **CEO e Analista de TI (DEV) • acesso mediante credenciais**.
- Permanece obrigatória a validação de e-mail/senha e cargo CEO ou DEV autorizado; o novo atalho não concede privilégios.
- Atualizados `versionName = "3.5.12"` e `versionCode = 27`.

## Como testar

1. Extraia o ZIP. No Android Studio, abra a pasta `work_rcar` que contém `settings.gradle.kts`.
2. Execute `Sync Project with Gradle Files` e `Build > Rebuild Project`.
3. Abra a loja pública desconectado e toque no menu lateral (☰).
4. Em **AJUDA E EQUIPE**, confira o botão **Acesso CEO / Analista TI (DEV)**.
5. Toque nele e confirme que aparece a tela **Acesso administrativo**.
6. Entre usando uma conta CEO ou a conta DEV habilitada. O destino esperado é o painel interno.
7. Saia da conta e verifique que **Acesso de funcionários** continua disponível separadamente.
8. Teste uma conta de funcionário no login administrativo: deve ser recusada.

## Validação e limites

- XMLs, ícone, manifesto e ligações de navegação verificados por análise estática.
- A compilação total Android ainda não foi confirmada: a distribuição Gradle 9.4.1 precisa ser baixada e o ambiente de geração não consegue acessar o servidor.
- A autenticação atual usa dados locais do app. Para produção em diversos aparelhos, é necessária autenticação segura no backend.

## Arquivos modificados

- `app/src/main/java/com/example/rcarpremium/MainActivitycomprasonline.kt`
- `app/src/main/java/com/example/rcarpremium/MainActivityAcessoInterno.kt`
- `app/src/main/res/drawable/ic_rcar_admin.xml` (novo)
- `app/build.gradle.kts`
