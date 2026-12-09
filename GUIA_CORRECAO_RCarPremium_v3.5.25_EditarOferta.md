# RCarPremium v3.5.25 — Correção de compilação em MainActivityEditarOferta.kt

## Erro informado
Android Studio: `:app:compileDebugKotlin` com 3 erros em `MainActivityEditarOferta.kt` (linha 100 na v3.5.24):
- Duas mensagens: `Only safe (?.) or non-null asserted (!!.) calls are allowed on a nullable receiver of type IntArray?`.
- Uma mensagem: `Unresolved reference: second`.

## Causa
Dentro de `GradientDrawable().apply { ... }`, o nome `colors` era resolvido como a propriedade `colors` da classe `GradientDrawable` (`IntArray?`), e não como a lista de pares de cores que pertence à activity (`List<Pair<String, Int>>`).

## Correção aplicada
A cor da borda é obtida fora do `GradientDrawable().apply` e passada como valor `Int` para o `setStroke()`:

```kotlin
val selectedBorderColor = colors.getOrElse(borderChoice.selectedItemPosition) { colors[0] }.second
preview.background = GradientDrawable().apply {
    setColor(Color.rgb(25,27,31))
    cornerRadius = dp(15).toFloat()
    setStroke(dp(2), selectedBorderColor)
}
```

Esta alteração preserva a função de prévia de desconto, os controles da campanha e os acessos já implementados.

## Como instalar
1. Descompacte o ZIP completo.
2. Abra a pasta `work_rcar` no Android Studio.
3. Aguarde a sincronização do Gradle.
4. Use **Build > Clean Project** e depois **Build > Rebuild Project**.
5. Abra **Gestão de promoções > Criar/Editar promoção** e confira a prévia de cores.

Alternativamente, substitua no seu projeto apenas o arquivo `app/src/main/java/com/example/rcarpremium/MainActivityEditarOferta.kt` pelo arquivo corrigido fornecido separadamente.

## Verificações
- Todos os 128 arquivos XML em `app/src/main` foram analisados sem erros de sintaxe.
- O trecho Kotlin responsável pelos três erros foi corrigido.
- A compilação Android completa precisa ser feita no Android Studio com o SDK e as dependências locais.
