# RCarPremium v3.5.27 — Preparação de publicação Google Play

**Status geral: PRÉ-PUBLICAÇÃO / NÃO AUTORIZADO PARA LANÇAMENTO PÚBLICO.**

Este projeto contém correções de segurança e um bloqueio intencional no build de produção. A existência de uma API de demonstração, de páginas HTML locais e de telas Android não significa que há uma infraestrutura pública de produção. Não publique um APK debug.

## Matriz de requisitos

| Requisito | Ação aplicada nesta versão | Status real | Próxima providência |
|---|---|---|---|
| Bundle ID / applicationId | Campo `RCAR_APP_ID` configurável no Gradle; namespace Kotlin preservado. | **Pendente: ID definitivo** | Confirmar exclusividade do identificador e definir `-PRCAR_APP_ID=...` antes da primeira versão publicada; `br.com.rcarpremium.app` é apenas sugestão, não um domínio verificado. |
| SDK Android | `targetSdk=36`, `compileSdk=37`, `minSdk=24`, versão `3.5.27`, código 39. | **Alterado; execução API 36 pendente** | Rodar testes de regressão, UI, privacidade, permissões, layouts e Android 16 no dispositivo. |
| Senhas administrativas no APK | Removida criação automática de CEOs e funcionário com senhas embutidas; scripts e READMEs foram saneados. | **Removido no código Android**, mas credenciais de versões anteriores devem ser trocadas. | Trocar senhas usadas anteriormente, remover contas demonstração e provisionar administradores apenas no backend. |
| Auth e autorização | Build release desativa autenticação por SharedPreferences; `verifyPlayReleaseReadiness` impede AAB de produção enquanto o fluxo remoto não existir. | **BLOQUEADOR CRÍTICO** | Implementar login/cadastro, sessões, recuperação, clientes, papéis DEV/CEO/RH, permissões, pedidos, folha e auditoria com API protegida no servidor. Não basta informar URL HTTPS. |
| Exclusão no app | Nova tela no perfil de cliente solicita senha, apaga cadastro e alguns dados locais associados; fluxo de produção não habilitado. | **Parcial** | Vincular à exclusão real do backend e auditar todos os dados/terceiros. |
| Exclusão no servidor | API de referência implementa `DELETE /v1/auth/me` autenticado, apaga usuário comprador, pedidos em rascunho, registros de IA e placa; invalida token ao remover usuário. | **Implementado e testado NO BACKEND DE REFERÊNCIA** | Implantar, testar em HTTPS, migrar contas e vincular login do aplicativo a esse servidor. |
| Exclusão fora do app | Página `backend/public/account-deletion.html` servida em `/account-deletion`. | **Código pronto; URL pública pendente** | Hospedar no domínio real; informar no Play Console; testar acesso sem ter o app. |
| Política de privacidade | Modelo `backend/public/privacy.html` e novo link externo condicionado à URL real no app. | **Modelo incompleto; não publique como política definitiva** | Preencher controlador, contato, retenção, compartilhamentos, bases legais e fornecedores; revisar LGPD; hospedar HTTPS e configurar Play Console. |
| Dados de RH, holerites, documentos | Desativado backup automático, regra de exclusão completa da extração de dados e tráfego HTTP em claro. | **Parcial / insuficiente para uso real** | Armazenar dados criptografados; criptografia em repouso e trânsito; backend com RBAC, isolamento por empresa, logs imutáveis, retenção e governança LGPD. |
| Endereços de clientes | Agora usam `EnderecoPreferences` com arquivo separado por e-mail do usuário; armazenamento global antigo deixa de ser lido e é limpo na exclusão. | **Separação local implementada** | Validar migração dos dados legados com autenticação e backup manual autorizado. |
| AAB e assinatura | Variáveis `RCAR_UPLOAD_*` no Gradle; `.gitignore` protege keystore. | **Pendente: chave e assinatura reais** | Gerar chave de upload no computador do responsável, guardá-la fora do ZIP, gerar AAB assinado e aderir a Play App Signing. |
| D‑U‑N‑S e conta | Sem dados privados nem credenciais no projeto. | **Depende do titular** | Criar/validar conta Google Play Console; conta organização geralmente requer D‑U‑N‑S. |
| Declaração Segurança dos Dados | Mapeamento inicial de categorias de dados nesta documentação. | **Pendente: validação dos fluxos reais** | Declarar práticas reais no Play Console e revisar SDKs, transferência de dados e retenção. |

## Abrir o projeto

Abra `work_rcar` no Android Studio com SDK Android 16 instalado e JDK 17. O código atual utiliza `build.gradle.kts` e o Gradle Wrapper do projeto.

A compilação de **debug** mantém o ambiente offline para testes. As credenciais fixas **foram removidas**: no primeiro acesso ao login administrativo de debug, use **Configurar conta DEV de teste** e escolha uma senha forte nova. Esse cadastro é exclusivamente local e não existe no AAB de produção.

## Build de produção — bloqueio deliberado

Antes de tentar o release será necessário definir uma identidade definitiva e publicar serviços funcionais. O projeto possui o verificador `:app:verifyPlayReleaseReadiness`, que falha intencionalmente enquanto persistir autenticação local, mesmo que sejam preenchidas todas as variáveis.

### Identificação definitiva

Configure em `gradle.properties` **local não versionado** ou com parâmetro no Gradle (somente após verificar que é seu identificador):

```bash
./gradlew :app:bundleRelease -PRCAR_APP_ID=br.com.rcarpremium.app
```

**Atenção:** nunca altere o `applicationId` de um app já publicado. O ID sugerido acima é ilustrativo e não teve sua disponibilidade verificada. O projeto continua usando `com.example.rcarpremium` nos builds de desenvolvimento por compatibilidade com a instalação atual.

### Backend HTTPS

A pasta `backend` é um **protótipo independente** FastAPI/SQLite com API de cadastro, login, catálogo e exclusão. Não está integrado ao fluxo de cadastro/login do Android. Para produção: host HTTPS, banco gerenciado, backups, antifraude, rate-limit, autenticação, RBAC, faturamento/pagamento, auditoria centralizada e contrato de proteção de dados. Gere `RCAR_AUTH_SECRET` forte apenas no servidor; não inclua em apps ou ZIPs.

Exemplo de configuração do ambiente de publicação **sem valores reais**:

```text
RCAR_API_BASE_URL=https://api.seudominio.com.br
RCAR_PRIVACY_POLICY_URL=https://seudominio.com.br/privacy
RCAR_ACCOUNT_DELETION_URL=https://seudominio.com.br/account-deletion
RCAR_UPLOAD_KEYSTORE=C:/CaminhoPrivado/chave-upload.jks
RCAR_UPLOAD_STORE_PASSWORD=SECRET_LOCAL
RCAR_UPLOAD_KEY_ALIAS=upload
RCAR_UPLOAD_KEY_PASSWORD=SECRET_LOCAL
```

**Nunca copie esse bloco como se os URLs fossem verdadeiros.** Senhas/keystores só devem permanecer no computador seguro do proprietário ou em gerenciador de segredos.

### Assinatura

No Android Studio, use **Build → Generate Signed Bundle / APK → Android App Bundle**, crie/seleciona a sua própria chave de upload (JKS), proteja os segredos e habilite **Play App Signing** no Play Console. Não envie a chave privada para terceiros. O projeto **não inclui** keystore, arquivo AAB ou certificado válido.

## Conta Play Console

- Conta pessoal: seguir processo de identidade e eventuais exigências de testes da conta.
- Conta de organização/empresa: nome legal, endereço, website, telefone corporativo, documentação e, geralmente, **D‑U‑N‑S**. Essas informações não são deduzíveis do código.
- Confirmar a lista da loja, categoria, screenshots verdadeiros, faixa etária, políticas de compras, suporte, testes fechados e declarações de dados.

## Privacidade e dados coletados (mapa inicial para revisão)

Verifique: nome, e-mail, CPF, RG, telefones, nascimento, endereço, histórico de compras, preferências/favoritos, registros de RH, holerites PDFs, ponto e geolocalização, relatórios financeiros e logs locais. Não declare que algo está criptografado/anonimizado sem teste e evidência real. Se os módulos de gestão não atenderem LGPD e segurança, **não os exponha a funcionários e clientes reais**.

O campo de localização só deve ser usado para a finalidade explicada e com permissão específica; a política e a declaração de Segurança dos Dados devem contemplar os dados efetivamente tratados.

## Testes mínimos antes de liberar produção

1. Instalação limpa e atualização de instalações antigas; preservação ou migração consentida de dados.
2. Cadastro, login, logout, senha, expiração/revogação e exclusão em múltiplos aparelhos.
3. Cliente não consegue acessar RH, holerite, Financeiro, DEV, CEO ou dados de outro cliente; testes reais de API.
4. Pagamentos, preços, cupons, pedidos, estoque, frete e autorizações validados no servidor.
5. Auditoria de bibliotecas, permissões e rede; Android 16, versões mais antigas e acessibilidade.
6. Backend e domínio publicados; páginas de privacidade e exclusão acessíveis externamente e correspondentes às ações reais.
7. Testes de backup e recuperação, criptografia, retenção e atendimento a solicitações de titulares.
8. AAB assinado, Play App Signing, Play Console verificado e testes internos/fechados concluídos.

## Links oficiais verificados em 30/10/2026

- API 36: https://support.google.com/googleplay/android-developer/answer/11926878?hl=pt-br
- Exclusão de conta e dados: https://support.google.com/googleplay/android-developer/answer/10144311
- Assinatura de apps: https://support.google.com/googleplay/android-developer/answer/9842756
- Conta de desenvolvedor e D‑U‑N‑S: https://support.google.com/googleplay/android-developer/answer/13628312?hl=pt-BR

**Conclusão:** o ZIP é uma base de preparação e segurança, não um app publicável em produção. O bloqueio de release permanecerá até a integração remota real. Isso é intencional para impedir o lançamento de autenticação local vulnerável.
