# RCarPremium v3.5.6 — Conferência com ou sem nota fiscal

## O que mudou no estoque

Ao tocar em **CONFERIR** ao lado de uma peça, o aplicativo exibe duas alternativas:

- **COM NOTA FISCAL**: abre a central de conferência filtrada para NF-e. É possível abrir uma conferência já importada ou selecionar/importar o XML da NF-e. A conferência de nota mostra as quantidades previstas do documento.
- **SEM NOTA FISCAL**: abre diretamente uma conferência avulsa, com a peça escolhida já selecionada. Não exige XML nem número de NF-e. Permite informar referência opcional, quantidade prevista opcional e quantidade já recebida opcional.

Foi adicionada uma área de atalhos **Conferência de recebimentos** acima da lista de produtos, para criar conferências com ou sem NF-e sem precisar escolher uma peça antes.

## Conferência sem nota: passo a passo

1. Em Controle de Estoque, toque em **CONFERIR** ao lado da peça.
2. Escolha **SEM NOTA FISCAL**.
3. Confira a peça pré-selecionada. Opcionalmente, informe uma referência e uma previsão da quantidade recebida.
4. Toque em **COMEÇAR CONFERÊNCIA**. O registro é criado como **EM_CONFERENCIA**, sem aumentar estoque.
5. No formulário de contagem, use **LER CÓDIGO** para abrir a câmera, digite o código/SKU e toque em **REGISTRAR CÓDIGO DIGITADO** ou use **DIGITAR QUANTIDADE / AJUSTAR LOTE**.
6. Confira o total e toque em **ENVIAR AO CEO**.
7. Somente a aprovação do CEO/DEV soma as unidades ao estoque real.

Se não houver quantidade prevista, a tela mostra **não informado** em vez de sinalizar uma divergência fictícia. Caso haja quantidade prevista e a contagem não coincida, a justificativa continua obrigatória.

## Reabertura e correção

- O conferente da peça e o gerente autorizado podem reabrir conferências **pendentes**, indicando motivo. Não pode haver dupla entrada: o estoque só aumenta em uma aprovação.
- O CEO/DEV pode aprovar, devolver à equipe, ajustar quantidades aprovadas ou registrar correções auditadas após uma aprovação.
- Recebimentos ligados a **solicitações de reposição** preservam o identificador `REPO:` e verificam a autorização original.

## Arquivos modificados

- `app/src/main/java/com/example/rcarpremium/MainActivityEstoque.kt`
- `app/src/main/java/com/example/rcarpremium/MainActivityConferenciaEstoque.kt`
- `app/src/main/java/com/example/rcarpremium/EstoqueConferenciaStore.kt`

## Verificações no Android Studio

1. Abra a pasta `work_rcar` da versão nova.
2. Execute **Sync Project with Gradle Files**, **Build > Rebuild Project** e **Run**.
3. Teste uma peça *sem nota*, primeiro digitando a quantidade, depois usando um código de barras cadastrado.
4. Confirme que não há alteração do estoque quando o conferente envia ao CEO.
5. Aprove no CEO e confirme que o estoque cresce **uma única vez**.
6. Teste *com NF-e*, importando XML, contando por scanner e aprovando.
7. Teste reabertura antes da aprovação e correção após aprovação.
8. Faça o teste em um celular com Google Play Services para validar a câmera; se indisponível, a digitação permanece disponível.

**Limitações:** o projeto ainda utiliza registros locais para conferência e estoque; não sincroniza conferências entre celulares diferentes. A compilação completa do APK não foi confirmada neste ambiente porque a distribuição Gradle 9.4.1 não está instalada e não pôde ser baixada anteriormente.
