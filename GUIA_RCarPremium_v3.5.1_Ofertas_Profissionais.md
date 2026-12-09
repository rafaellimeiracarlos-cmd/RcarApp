# RCarPremium v3.5.1 — Tela de Ofertas Profissional

## O que foi melhorado
A tela **Produtos em Oferta** foi reconstruída para ficar mais profissional, organizada e útil no dia a dia da gestão.

## Novidades da tela

### 1. Layout mais profissional
- cabeçalho mais organizado
- visão executiva com métricas de promoções
- cards mais limpos e informativos
- separação clara entre criar, editar, visualizar e remover promoção

### 2. Ações por produto
Cada produto agora permite:
- **Ver produto**
- **Criar promoção**
- **Editar promoção**
- **Editar produto**
- **Remover promoção**

### 3. Edição em tempo real
Ao abrir a configuração da oferta, o usuário pode:
- informar o percentual de desconto
- escolher quantos dias a promoção ficará ativa
- selecionar a cor da borda do card promocional
- visualizar uma **prévia em tempo real** antes de salvar

### 4. Destaque visual só para produtos em promoção
Somente os produtos com oferta ativa recebem:
- borda promocional colorida
- preço promocional
- destaque no catálogo
- data final da oferta

### 5. Duração da promoção
Agora quem cria a promoção pode definir o tempo da campanha em dias:
- mínimo: 1 dia
- máximo: 90 dias

Quando o prazo termina, a oferta deixa de ser considerada ativa.

### 6. Catálogo integrado
A lista de produtos e a vitrine de ofertas passam a respeitar a promoção ativa:
- o preço promocional é calculado automaticamente
- a borda customizada aparece no card do produto em oferta
- a data final da oferta aparece na listagem de ofertas

## Arquivos alterados
- `app/src/main/java/com/example/rcarpremium/MainActivityOfertas.kt`
- `app/src/main/java/com/example/rcarpremium/AdminLocalStore.kt`
- `app/src/main/java/com/example/rcarpremium/MainActivityListaProdutos.kt`

## Observação técnica
As ofertas continuam sendo armazenadas localmente no dispositivo para o protótipo atual. Para ambiente comercial e multiusuário, o ideal é sincronizar promoções em backend.
