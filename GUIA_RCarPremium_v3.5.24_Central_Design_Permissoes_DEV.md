# RCarPremium v3.5.24 — Central de Design + Autorização DEV

## Pedido implementado
Funcionários podem acessar e modificar a Central de Design da Loja **somente após autorização individual do Analista TI (DEV)**. O CEO e o DEV continuam com acesso ao editor.

## Como o DEV libera a função
1. Entre no aplicativo com a conta DEV.
2. Abra **Contas e permissões / Gestão de Acessos**.
3. Localize a conta do colaborador.
4. Em Permissões operacionais, ative **Design da loja • DEV**.
5. O colaborador poderá entrar no próprio painel e verá **Central de Design da Loja**.
6. Para cancelar, desative a mesma permissão na conta do colaborador.

A conta CEO pode usar a Central de Design, mas não pode conceder a permissão especial aos funcionários. O RH, mesmo autorizado a delegar funções operacionais, também não consegue autorizar o design.

## Central de Design da Loja
- Escolha entre quatro paletas: Preto & Laranja, Grafite & Dourado, Azul & Prata e Verde & Preto.
- Visualize a prévia do tema antes de salvar.
- Troque a logo do cabeçalho da loja por uma imagem da galeria.
- Troque imagens dos banners do carrossel (até oito posições, dependendo dos anúncios ativos).
- Mantenha o botão do banner ligado à página de produto correspondente.
- Restaure fotos padrão e o design original, preservando produtos e demais registros.

## Segurança e dados
- As permissões são checadas no menu, ao abrir o editor, ao escolher imagens, ao salvar a paleta e ao restaurar o visual.
- Somente DEV autenticado pode conceder ou revogar a permissão `editar_design_loja`.
- As alterações e a permissão ficam salvas **no dispositivo**, pois este projeto permanece offline para essas funções.
- Foto importada: imagem PNG/JPEG até 6 MB; cópia no armazenamento privado do aplicativo.
- Para disponibilizar o design editado em todos os celulares dos clientes, ainda será necessário um backend que sincronize temas e imagens.

## Arquivos alterados
- `UsuarioLocalRepository.kt`: nova permissão especial e regra DEV.
- `MainActivityGestaoUsuarios.kt`: controle de permissão na conta do funcionário.
- `MainActivityPainelInterno.kt` e `activity_painel_interno.xml`: botão com acesso controlado.
- `MainActivityDesignLoja.kt`: nova Central de Design.
- `RcarDesignLojaStore.kt`: preferências e imagens da loja.
- `MainActivitycomprasonline.kt`: aplicação da paleta e imagens na vitrine.
- `AndroidManifest.xml`: registro da nova tela.
- `app/build.gradle.kts`: versão 3.5.24.

## Roteiro de testes no Android Studio
1. Instale com a versão 3.5.24 e entre como DEV.
2. Confirme que a Central de Design abre; selecione uma paleta e salve.
3. Troque a logo e o primeiro banner; volte à loja para conferir as mudanças.
4. Autorize um funcionário em Gestão de Acessos.
5. Faça login com o funcionário e confirme que o atalho aparece e a edição funciona.
6. Faça logout, entre com CEO e confira que pode editar, mas não liberar a permissão especial.
7. Entre novamente como DEV e retire o acesso; no próximo retorno ao painel do funcionário o atalho não deverá aparecer.
8. Teste outro funcionário sem permissão: não deve ter acesso ao editor.

## Validação realizada
- XML analisado com parser local e conferência das referências de tela/ação.
- A compilação Android completa ficou indisponível no ambiente, pois o Gradle 9.4.1 não pôde ser baixado. Execute **Sync Project with Gradle Files → Build → Rebuild Project** no Android Studio e valide no emulador.
