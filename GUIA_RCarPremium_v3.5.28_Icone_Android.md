# RCarPremium v3.5.28 — Logo no ícone Android

## O que foi feito

A imagem da marca existente no projeto (`app/src/main/res/drawable/logo_rcar_header.png`) foi reutilizada para criar os recursos de ícone de instalação e de publicação. O Android não utilizará mais o ícone verde padrão do Android Studio.

- **Ícone Android 8+**: ícone adaptativo com fundo escuro da marca e imagem em primeiro plano.
- **Ícone monocromático**: preparado para ícones temáticos do Android 13+.
- **Ícones clássicos**: `ic_launcher.png` e `ic_launcher_round.png` nos cinco tamanhos de densidade (mdpi, hdpi, xhdpi, xxhdpi, xxxhdpi), utilizados conforme o aparelho.
- **Google Play**: imagem RGB de 512 × 512 pixels em `PUBLICACAO/RCarPremium_Icone_Google_Play_512.png`.
- **Nome do app**: corrigido para `RCarPremium` em `strings.xml`.
- **Versão**: `versionCode = 40` e `versionName = "3.5.28"`.

## Arquivos criados

- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
- `app/src/main/res/drawable/ic_launcher_background.xml`
- `app/src/main/res/drawable-nodpi/ic_launcher_foreground.png`
- `app/src/main/res/drawable-nodpi/ic_launcher_monochrome.png`
- `app/src/main/res/mipmap-*/ic_launcher.png`
- `app/src/main/res/mipmap-*/ic_launcher_round.png`
- `PUBLICACAO/RCarPremium_Icone_Google_Play_512.png`

## Arquivos atualizados

- `app/src/main/res/values/strings.xml`
- `app/build.gradle.kts`

Os antigos arquivos verdes `ic_launcher.webp` / `ic_launcher_round.webp` foram removidos dos diretórios `mipmap-*` para evitar recursos duplicados. O `AndroidManifest.xml` já apontava para `@mipmap/ic_launcher` e `@mipmap/ic_launcher_round`, por isso não precisou mudar.

## Como visualizar no emulador/celular

1. Abra a pasta **work_rcar** no Android Studio.
2. Execute **Build → Clean Project** e, depois, **Build → Rebuild Project**.
3. Execute o aplicativo em seu emulador ou aparelho Android.
4. Volte à tela inicial/à lista de apps do Android e confira o novo ícone RCarPremium.
5. Se ainda aparecer o ícone antigo devido ao cache do launcher, remova o atalho e crie outro ou reinstale o aplicativo de teste, lembrando que desinstalar o app pode apagar dados locais.

## Publicação na Google Play Store

O ícone em `PUBLICACAO/` está pronto como arquivo de arte. Isso **não** significa que o aplicativo já esteja apto para publicação: as pendências de autenticação, backend, política de privacidade, assinatura e testes Android da v3.5.27 permanecem. O bloqueio do build release não foi desativado.

## Validações

Os arquivos XML de recursos foram analisados estruturalmente e as imagens de todas as densidades foram verificadas quanto a tamanho/formato. A compilação Android completa não foi confirmada neste ambiente.
