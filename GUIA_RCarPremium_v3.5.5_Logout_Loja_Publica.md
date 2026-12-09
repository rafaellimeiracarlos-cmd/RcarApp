# RCarPremium v3.5.5 — Logout sem fechar o aplicativo

## O problema
Ao escolher **Sair da conta**, o aplicativo podia terminar a tela de origem logo após limpar a pilha de Activities, fazendo a navegação retornar à tela inicial do Android em vez de exibir a vitrine pública.

## Alterações

1. `SessaoRcar.kt`
   - A loja é aberta como nova Activity raiz do app, com `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK`.
   - Retirado `activity.finish()` após `startActivity`. A limpeza da pilha já é feita pelas flags.
   - O logout confirma a remoção da sessão antes da navegação.
   - O histórico de sessões é auxiliar: falha nele não impede a volta à loja.
   - Tratamento para falhas em iniciar a Activity pública.
2. `RcarLocalStore.kt`
   - A sessão continua sendo apagada de forma síncrona.
   - Carrinhos e contas não são excluídos ao sair.
   - O token remoto também é limpo após o logout confirmado.
3. `MarketplaceRemoteApi.kt`
   - Adicionada limpeza de autenticação do backend armazenada em memória.
4. `MainActivitycomprasonline.kt`
   - Após sair, o cabeçalho público mostra **Cadastro** e **Login**, prontos para o próximo usuário.

## Teste recomendado

1. Abra a pasta `work_rcar` no Android Studio e rode no emulador ou celular.
2. Entre como CEO, DEV, funcionário ou cliente.
3. Use Perfil → Sair da conta (ou Sair no rodapé administrativo).
4. Confirme. A tela esperada é a vitrine pública, com logo, banner, categorias, **Cadastro** e **Login**.
5. Pressione Voltar: o painel protegido não pode reaparecer.
6. Feche e reabra o app: ele deve continuar desconectado.
7. Entre com outra conta: devem aparecer apenas os dados dela; não deve herdar o carrinho da conta anterior.
8. Entre novamente com a conta original: os itens do carrinho devem permanecer salvos nela.

## Diagnóstico se ainda fechar
Se o app voltar à tela inicial do Android em vez da loja, abra **Logcat** no Android Studio, filtre por `AndroidRuntime` e copie as linhas de **FATAL EXCEPTION** (incluindo as linhas `Caused by:`). Um crash durante a inicialização da loja é diferente do logout e exige o erro de execução para identificar o arquivo e a linha exatos.

## Validação
Checagem estática dos arquivos XML e da navegação concluída. A compilação do APK e os testes reais no emulador não puderam ser concluídos neste ambiente sem a distribuição/SDK Android exigidos pelo Gradle.
