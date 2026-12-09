# RCarPremium v3.5.4 — Conferência de peças por câmera, código de barras e contagem manual

## Fluxo operacional

1. No painel interno, abra **Importar NF-e** e selecione o XML da nota.
2. Vincule os itens aos produtos já cadastrados (ou deixe como produto novo).
3. Toque em **Abrir nota para conferência física**. A nota é registrada no status **EM_CONFERENCIA**, com contagens inicialmente zeradas, sem alterar o estoque.
4. Na tela de conferência, toque em **LER CÓDIGO** e aponte a câmera para o código da peça. Cada leitura reconhecida incrementa **1 unidade** na linha correspondente e grava o progresso localmente.
5. Se a caixa contiver várias unidades ou o código não for reconhecido, use **DIGITAR QUANTIDADE / AJUSTAR LOTE**. A alteração manual exige justificativa e fica no histórico.
6. Use **AJUSTAR VÍNCULO COM PRODUTO** se o item fiscal apontar para o produto errado. Não há entrada automática no estoque.
7. Ao terminar, toque em **ENVIAR AO CEO**, descrevendo divergências se houver. A nota passa para **PENDENTE** e não pode mais ser editada sem reabertura.
8. O CEO/DEV confere as quantidades, pode **aprovar e lançar** o estoque real ou **devolver para correção**. A aprovação utiliza o armazenamento conjunto do estoque, fila de conferências e histórico de NF-e.

## Reabertura e permissões

- **Conferente original**: pode reabrir o próprio recebimento enquanto estiver **PENDENTE**, com motivo.
- **Gerente autorizado**: com permissão **conferir_recebimento** ou **gerenciar_estoque**, visualiza as conferências da equipe e pode reabrir uma pendência.
- **CEO e DEV**: podem supervisionar, devolver, reabrir, aprovar e ajustar saldo após aprovação.
- Quando o CEO devolve, o status fica **DEVOLVIDA** e o conferente/gerente autorizado pode corrigir e reenviar.
- **Após APROVADA**, a nota não é reaberta para lançamento, evitando entrada duplicada. Quem conferiu ou a gerência pode registrar **Informar erro após aprovação**; o CEO faz o ajuste de estoque auditado.
- Cada mudança de estado, alteração manual, ajuste de vínculo e reabertura gera evento com usuário e data/hora. Leituras sucessivas são agregadas no histórico periodicamente, mas o saldo contado é salvo a cada leitura.

## Códigos reconhecidos

O Google Code Scanner lê EAN-13, EAN-8, UPC-A, UPC-E, Code 128, Code 39, ITF e QR. O código deve corresponder ao GTIN/SKU da linha na NF-e ou ao código do produto vinculado. Códigos desconhecidos ou ligados a mais de uma linha não são contabilizados automaticamente.

O módulo depende de Google Play Services compatível no dispositivo e pode baixar componentes na primeira utilização. Não exige permissão de câmera diretamente no app, pois a câmera é controlada pelo serviço Google Code Scanner.

## Teste recomendado no Android Studio

1. Execute o aplicativo em um aparelho Android ou emulador com Google Play Services.
2. Com funcionário autorizado, importe uma NF-e de teste com duas linhas.
3. Confira uma linha duas vezes com scanner e outra pela quantidade manual.
4. Verifique que o estoque não mudou antes da aprovação.
5. Envie a contagem e, com gerente autorizado, reabra e altere uma quantidade.
6. Reenvie e aprove como CEO/DEV; confirme que as unidades foram adicionadas **uma única vez**.
7. Tente aprovar a mesma nota novamente: a operação deve ser rejeitada.
8. Registre erro após a aprovação como conferente e realize correção auditada como CEO.

## Limitações de desenvolvimento

- O armazenamento das conferências continua **local**, sem sincronização entre celulares. Para várias pessoas trabalharem em aparelhos diferentes, é necessária integração com backend transacional.
- A leitura depende de GTIN/SKU correspondente. A identificação automática por imagem/foto da embalagem ainda não foi criada.
- A compilação completa desta versão não foi confirmada aqui porque o Gradle 9.4.1 não pôde ser baixado neste ambiente. Os XML, integrações e arquivos foram revisados, mas é necessário rodar o build no Android Studio.
