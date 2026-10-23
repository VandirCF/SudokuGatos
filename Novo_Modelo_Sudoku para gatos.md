# 🐾 SUDOKU GATOS — Plano Mestre de Implementação (Claude Code) — v3

> **Como usar este arquivo**
>
> 1. Salve este arquivo na **raiz do repositório** do jogo.
> 2. No Claude Code, envie:
>    *"Leia o arquivo SUDOKU_GATOS_PLANO_FINAL_v3.md por completo e siga as instruções, começando pela Fase 0. Não altere nenhum código antes da minha aprovação."*
> 3. Aprove cada fase antes de liberar a próxima.
>
> Este documento é a **fonte da verdade** do projeto. Em caso de dúvida ou conflito, ele prevalece. Se algo aqui for tecnicamente inviável, **explique e proponha alternativa antes de agir**.
>
> **Novidades:**
> - **v2:** sistema de **Selos de Patinhas**, **Figurinhas Mensais** (normal e brilhante) e **Álbum**, com a Coleção 1 (Nov/2026 a Out/2027) — seção **B9**.
> - **v3:** as Figurinhas Mensais passam a ser tratadas em **todas as fases** (bloco **"🐾 Figurinhas nesta fase"** em cada uma), com a matriz de rastreabilidade **C0**. O sistema é preparado desde a Fase 1 e entregue completo na Fase 6, para estar pronto antes de **Nov/2026**.

---

## SUMÁRIO

- **PARTE A — Contexto e regras de trabalho**
  - A1. Papel
  - A2. Visão do produto
  - A3. Regras de trabalho (obrigatórias)
  - A4. Glossário
- **PARTE B — Especificação do produto**
  - B1. Economia: Sachês e Sachês Dourados
  - B2. Coleção de temas "Gatil"
  - B3. Produtos pagos: Sem Anúncios e Premium (mensal/anual)
  - B4. Modelo de direitos: permanentes, provisórios e ativos
  - B5. Política de expiração do Premium
  - B6. Política de reversão: reembolso e teste grátis sem pagamento
  - B7. Comunicação com o jogador (tom e mensagens)
  - B8. Política de anúncios por evento
  - B9. Selos de Patinhas, Figurinhas Mensais e Álbum
- **PARTE C — Fases de implementação (0 a 7)**
  - C0. Matriz: Figurinhas Mensais em cada fase
- **PARTE D — Referências técnicas**
  - D1. Arquitetura alvo
  - D2. Configuração centralizada (GameConfig)
  - D3. Eventos de analytics
  - D4. Menu de debug
  - D5. Proibições
  - D6. Comece agora

---

# PARTE A — CONTEXTO E REGRAS DE TRABALHO

## A1. Papel

Atue como uma equipe sênior formada por:

- Mobile Game Developer (Android);
- Game Designer especializado em jogos casuais/puzzle;
- Product Manager;
- UX/UI Designer;
- especialista em monetização mobile (**Google AdMob** e **Google Play Billing**).

## A2. Visão do produto

Estou desenvolvendo um **jogo de Sudoku para Android** que será publicado na **Google Play Store**.

O projeto foi customizado inicialmente com um tema fixo de **"Robôs"**, apenas para teste. Agora o produto muda de direção e passa a ser o **Sudoku Gatos**, com:

- sistema de **temas selecionáveis** baseados em cores/raças de gatos;
- economia com **Sachês** (moeda comum) e **Sachês Dourados** (moeda premium);
- **3 vidas** por partida;
- **anúncios por evento**, nunca por tempo;
- compra única **Sem Anúncios**;
- assinatura **Premium mensal e anual**, com teste grátis no anual;
- recursos de **retenção**: Desafio Diário, sequência, **2 missões diárias**, **Selos de Patinhas**, **Figurinhas Mensais** (inspiradas nos desafios mensais do Duolingo), **Álbum de Figurinhas**, conquistas e estatísticas.

**Prioridades do produto (nesta ordem):**

1. Diversão
2. Retenção
3. Recorrência
4. Monetização

**Regra de ouro:** antes de maximizar anúncios, maximize quantas vezes o jogador quer voltar ao jogo.

**Princípio de justiça:** o que o jogador conquistou **pagando ou jogando** é dele. Só é revertido o que foi obtido pelo Premium **sem pagamento efetivo** (reembolso ou teste grátis sem cobrança).

## A3. Regras de trabalho (obrigatórias)

1. **Analise antes de alterar.** Nunca modifique código sem antes ler os arquivos relacionados.
2. **Uma fase por vez.** Siga a ordem das fases. Ao terminar uma fase, **pare e aguarde minha aprovação**.
3. **Git:**
   - crie uma branch por fase (ex.: `fase-1-sistema-de-temas`);
   - faça commits pequenos, frequentes e descritivos;
   - nunca faça push forçado, rebase de histórico publicado ou exclusão de branches sem autorização.
4. **Não remova funcionalidades existentes** sem me avisar e justificar.
5. **Nada hardcoded:** cores, preços, recompensas, IDs de produtos, intervalos, limites, missões e figurinhas ficam em configuração centralizada (seção D2).
6. **Somente IDs de teste** de AdMob e compras de teste do Google Play Billing durante o desenvolvimento.
7. **Não defina preços no Play Console.** Proponha valores em BRL justificados; eu configuro.
8. **Registro de progresso:** crie e mantenha o arquivo `PROGRESSO.md` na raiz com:
   - checklist de todas as fases (`[ ]` / `[x]`);
   - decisões tomadas e justificativas;
   - pendências e perguntas abertas;
   - riscos conhecidos.
9. **Relatório ao final de cada fase:**
   - arquivos criados/alterados;
   - resumo do que foi feito;
   - como testar (passo a passo, incluindo menu de debug);
   - riscos ou problemas conhecidos;
   - próximo passo sugerido.
10. **Pergunte quando houver ambiguidade relevante.** Decisões pequenas: decida, registre no `PROGRESSO.md` e siga.
11. **O projeto deve compilar e rodar ao final de cada fase.**
12. Ao concluir qualquer etapa, revise a seção **D5 — Proibições**.
13. **Internacionalização:** todo texto novo deve ser criado nos 3 idiomas (pt-BR, es, en), seguindo o `GLOSSARIO_I18N.md`.

## A4. Glossário

| Termo | Significado |
|---|---|
| **Sachês** 🐟 | Moeda comum, ganha jogando |
| **Sachês Dourados** ✨🐟 | Moeda premium, obtida somente por compra real ou bônus de produtos pagos |
| **Gatil** | Loja/coleção de temas |
| **Sem Anúncios** | Compra única permanente que remove anúncios intersticiais |
| **Premium** | Assinatura (mensal ou anual) com benefícios completos |
| **Ciclo pago** | Período de assinatura efetivamente cobrado e **não reembolsado** |
| **Ganho provisório** | Item/saldo de origem Premium ainda não confirmado por um ciclo pago |
| **Ganho permanente** | Item/saldo que pertence ao jogador definitivamente |
| **Benefício ativo** | Vantagem que vale só enquanto o Premium está ativo (ex.: +25% Sachês) |
| **Expiração** | Premium termina após ao menos 1 ciclo pago → jogador mantém tudo |
| **Reversão** | Remoção dos ganhos de origem Premium por reembolso ou teste grátis sem cobrança |
| **Selo de Patinha** 🐾 | Ponto ganho ao completar uma missão diária; acumula durante o mês |
| **Figurinha do Mês** | Colecionável mensal ganho ao atingir 60% das patinhas possíveis no mês |
| **Figurinha Brilhante** ✨ | Versão especial da figurinha, ganha ao atingir 100% das patinhas do mês |
| **Álbum** | Coleção anual de figurinhas (12 espaços) |

---

# PARTE B — ESPECIFICAÇÃO DO PRODUTO

## B1. Economia: Sachês e Sachês Dourados

| Moeda | Ícone | Como se obtém | Uso |
|---|---|---|---|
| **Sachês** | 🐟 | Partidas, Desafio Diário, missões, marcos mensais, sequência, conquistas, anúncio recompensado opcional, bônus de +25% do Premium | Vidas, dicas, temas **Gateiro**, proteção de sequência |
| **Sachês Dourados** | ✨🐟 | **Somente** compra real (pacotes), bônus do Premium e Starter Pack | Temas **Gateiro Especial**; opcionalmente vidas, dicas e proteção de sequência |

Regras:

- Todo texto do app usa **"Sachês"**; a palavra "moedas" não aparece para o jogador.
- **Proibido** converter Sachês comuns em Sachês Dourados.
- Converter Sachês Dourados em Sachês comuns é opcional: avalie e proponha a taxa.
- Saldos nunca podem ficar negativos.
- Toda entrada de saldo registra sua **origem** (`source`) — ver B4.

### Ganho de Sachês por partida (valores iniciais, configuráveis)

| Dificuldade | Base |
|---|---|
| Fácil | 10 |
| Médio | 20 |
| Difícil | 35 |
| Especialista | 50 |

| Vidas restantes ao terminar | Bônus |
|---|---|
| 1 | +0% |
| 2 | +10% |
| 3 (Partida Perfeita) | +25% |

Fórmula:

```
recompensa = base_dificuldade × (1 + bônus_vidas)
se Premium ativo: + parcela_premium = recompensa × premium_sachet_bonus  (registrada separadamente, source = premium_bonus)
se o jogador assistir ao rewarded de "dobrar": total × rewarded_multiplier
```

A parcela do Premium deve ser **registrada separadamente** para permitir reversão (B6).

### Calibragem: "um tema Gateiro ≈ 1 semana de jogo"

Simule um jogador ativo típico por 7 dias:

- 3 a 4 partidas/dia em dificuldade média;
- Desafio Diário todos os dias;
- as 2 missões diárias na maioria dos dias;
- marcos mensais proporcionais à semana;
- alguns anúncios recompensados opcionais;
- gastos médios com vidas e dicas.

Ajuste `theme_price_gateiro_sachets` (sugestão inicial: 1.200) para que um tema Gateiro seja comprável em **~7 dias**. Entregue a tabela da simulação.

Garanta **sumidouros** suficientes (vidas, dicas, temas, proteção de sequência) para que os Sachês não percam valor.

### Pacotes de Sachês Dourados

- pacote pequeno;
- pacote médio (**melhor custo-benefício**, destacado);
- pacote grande.

Um tema Gateiro Especial deve custar aproximadamente o pacote pequeno ou médio. Proponha valores e justifique.

---

## B2. Coleção de temas "Gatil"

Os temas representam **cores/raças de gatos**. Cada tema muda a experiência de forma **perceptível**: fundo, botões, cores das fontes, moldura e linhas do tabuleiro, destaques, ícones, ilustração do gato e efeito de vitória.

| # | Tema | Nível | Desbloqueio | Identidade visual sugerida |
|---|---|---|---|---|
| 1 | **Gato Laranja (Tigrado)** | FREE | Liberado | Laranja, creme e marrom; acolhedor |
| 2 | **Gato Cinza** | FREE | Liberado | Cinza-azulado e branco; calmo, minimalista |
| 3 | **Gato Branco** | GATEIRO | Sachês (~1 semana) | Branco, pérola e rosa-claro; olhos azuis |
| 4 | **Gato Siamês** | GATEIRO | Sachês (~1 semana) | Creme, bege e chocolate; destaques azuis |
| 5 | **Gato Frajola** | GATEIRO ESPECIAL | Somente Sachês Dourados | Preto e branco, alto contraste, "smoking" |
| 6 | **Gato Tricolor (Cálico)** | GATEIRO ESPECIAL | Somente Sachês Dourados | Branco, laranja e preto; manchas, alegre |
| 7 | **Gato Bengal** | GATEIRO ÉPICO 👑 | Premium | Dourado rajado, luxuoso, animações sutis |
| 8 | **Nala** | GATEIRO ÉPICO 👑 | Premium ou 500 ✨ | Branquinha de boné tigrado, olhos verde-oliva (inspirada na gatinha do autor) |
| 9 | **Pretinho** 🖤 | GATEIRO LENDÁRIO | Possuir os temas 1 a 8 | Preto profundo, olhos âmbar/verdes brilhantes, efeitos exclusivos |

### Regras do Pretinho (Lendário)

- É o tema **mais especial e caprichado** do jogo.
- **Não pode ser comprado** com nenhuma moeda. É desbloqueado **automaticamente** quando o jogador possui os temas 1 a 8.
- Na loja aparece desde o início como **silhueta misteriosa** com cadeado e progresso da coleção (ex.: "6/8 gatos adotados").
- Ao desbloquear: **cerimônia de revelação** (animação, mensagem comemorativa) e conquista **"Mestre do Gatil"**.
- Efeitos exclusivos: animação de vitória única, olhos brilhando na moldura do tabuleiro, ícone de vida exclusivo.
- Permanência:
  - se todos os temas 1–8 forem **permanentes**, o Pretinho é **permanente**;
  - se algum dos temas 1–8 for **provisório**, o Pretinho e "Mestre do Gatil" também são **provisórios** e seguem o mesmo destino (B4/B6).

### Regras gerais de temas

- Temas são **apenas cosméticos**; nunca dão vantagem no jogo.
- Números do Sudoku sempre **legíveis** (contraste adequado em todos os temas).
- Tema escolhido é salvo e restaurado ao reabrir o app; troca sem reiniciar.
- Estrutura preparada para novos temas (sazonais e novos épicos do Premium).
- Expiração do Premium **nunca** remove nem troca um tema permanente.

---

## B3. Produtos pagos: Sem Anúncios e Premium

O jogo terá **dois produtos de acesso distintos**, para públicos diferentes, além dos pacotes de Sachês Dourados.

### B3.1 Visão geral

| | **Sem Anúncios** | **Premium Mensal** | **Premium Anual** |
|---|---|---|---|
| Tipo no Google Play | Produto in-app **não consumível** | Assinatura — base plan mensal | Assinatura — base plan anual |
| ID sugerido | `no_ads` | `premium` / `premium-monthly` | `premium` / `premium-yearly` |
| Público | Quem só quer parar de ver anúncios | Quem quer experimentar | Jogador fiel/colecionador |
| Duração | Permanente | Renovação mensal | Renovação anual |
| Preço | Baixo | Referência | Equivalente a **6 a 8 meses** do mensal (35–50% de desconto) |
| Destaque | — | — | **"Melhor opção"** + preço convertido por mês |
| Teste grátis | — | — | **7 dias**, só para quem nunca assinou |

Implementação no Google Play:

- `no_ads` → produto in-app não consumível.
- `premium` → **uma assinatura** com dois base plans: `premium-monthly` e `premium-yearly`.
- Teste grátis de 7 dias = **oferta de introdução** vinculada ao `premium-yearly`, elegível apenas para quem nunca assinou.
- Desconto para quem já possui Sem Anúncios = **oferta de desenvolvedor** na primeira assinatura (configurável).

### B3.2 Benefícios por produto

| Benefício | Sem Anúncios | Premium (mensal ou anual) |
|---|---|---|
| Remove interstitials | ✅ permanente | ✅ enquanto ativo |
| Rewarded opcional continua disponível | ✅ | ✅ |
| +25% Sachês por partida | ❌ | ✅ enquanto ativo |
| Temas épicos Bengal e Nala | ❌ | ✅ (provisórios até o 1º ciclo pago; depois permanentes) |
| Estatísticas avançadas | ❌ | ✅ enquanto ativo |
| Selo/coroa no perfil | ❌ | ✅ enquanto ativo |
| Sachês Dourados de bônus | ❌ | ✅ por ciclo (mensal: X; anual: valor maior — proponha) |
| Conteúdo novo periódico | ❌ | ✅ |
| Missões, Patinhas e Figurinhas | Iguais para todos | Iguais para todos (**sem vantagem**) |

### B3.3 Regras de combinação

- `adsRemoved = ownsNoAds || isPremiumActive`
- Quem tem Sem Anúncios e assina Premium recebe todos os benefícios do Premium.
- Se o Premium expirar e o jogador tiver Sem Anúncios, **os anúncios continuam desligados**.
- Na tela do Premium, se o jogador já tiver Sem Anúncios, informe isso e mostre o desconto, para que ele não sinta que paga duas vezes pela mesma coisa.

### B3.4 Valor recorrente do Premium

Assinatura só se sustenta com novidade. Proponha e registre no `PROGRESSO.md` um **calendário de conteúdo Premium**, por exemplo:

- um novo tema épico por trimestre;
- temas sazonais (Natal, Halloween etc.);
- desafios exclusivos mensais.

Sempre que possível, novos temas devem entrar via configuração/download de assets, sem exigir grande refatoração.

### B3.5 Upgrade, downgrade e situações de cobrança

- **Mensal → Anual:** permitir troca com os recursos de substituição de plano do Google Play Billing; documente o modo de proration escolhido.
- **Anual → Mensal:** aplicar na próxima renovação.
- **Grace period (carência):** manter benefícios ativos.
- **Account hold (conta em espera):** suspender benefícios ativos; ganhos provisórios continuam provisórios; ganhos permanentes continuam permanentes.
- **Renovação:** creditar o bônus de Sachês Dourados do ciclo **uma única vez** (idempotente).

---

## B4. Modelo de direitos: permanentes, provisórios e ativos

Todo item, tema, figurinha, conquista e entrada de saldo deve registrar:

| Campo | Exemplos |
|---|---|
| `source` | `gameplay`, `reward_ad`, `golden_purchase`, `premium_unlock`, `premium_bonus`, `premium_cycle_bonus`, `collection`, `starter_pack`, `no_ads_purchase`, `monthly_challenge`, `album_reward` |
| `provisional` | `true` / `false` |
| `relatedPurchaseToken` | token da compra/assinatura que originou o ganho (quando houver) |
| `grantedAt` | data/hora |

### Três categorias

1. **Permanentes** — pertencem ao jogador para sempre:
   - temas FREE, Gateiro (Sachês) e Gateiro Especial (Sachês Dourados pagos);
   - Sachês ganhos jogando;
   - Sachês Dourados comprados em pacotes;
   - Sem Anúncios;
   - **Selos de Patinhas, Figurinhas (normais e brilhantes) e recompensas do Álbum** — sempre;
   - ganhos de origem Premium **após** o primeiro ciclo pago e não reembolsado.
2. **Provisórios** — ganhos de origem Premium **antes** do primeiro ciclo pago:
   - temas épicos;
   - Sachês Dourados de bônus;
   - parcela de +25% dos Sachês;
   - Pretinho e "Mestre do Gatil" quando dependerem de item provisório.
3. **Benefícios ativos** — valem só enquanto o Premium está ativo:
   - sem interstitials (salvo Sem Anúncios);
   - +25% Sachês por partida;
   - estatísticas avançadas;
   - selo/coroa.

### Promoção de provisório para permanente

- Quando o **primeiro ciclo pago** for confirmado e **não reembolsado**, todos os ganhos provisórios daquela assinatura passam a `provisional = false`.
- Ganhos Premium obtidos **depois** disso já nascem permanentes.
- Se um ciclo posterior for reembolsado, aplicar B6 somente aos ganhos de origem Premium **daquele ciclo**.

### Estados da assinatura (`PremiumState`)

| Estado | Comportamento |
|---|---|
| `NEVER_SUBSCRIBED` | Free; épicos aparecem como "Exclusivo Premium" |
| `TRIAL` | Benefícios ativos; ganhos de origem Premium são **provisórios** |
| `ACTIVE` | Benefícios ativos; ganhos permanentes se já houve ciclo pago |
| `GRACE_PERIOD` | Benefícios ativos |
| `ON_HOLD` | Benefícios suspensos; nada é revertido |
| `CANCELED_ACTIVE` | Cancelou a renovação, mas o período atual ainda vale: benefícios ativos até o fim |
| `EXPIRED` | Após ≥ 1 ciclo pago → **B5** (mantém tudo) |
| `TRIAL_ENDED_UNPAID` | Teste grátis terminou sem cobrança → **B6** (reversão) |
| `REFUNDED` / `REVOKED` | Reembolso/estorno → **B6** (reversão) |

Crie um `EntitlementManager` responsável por calcular `ownsNoAds`, `isPremiumActive`, `PremiumState` e `adsRemoved`. Nenhuma tela deve consultar o billing diretamente.

---

## B5. Política de expiração do Premium (após ≥ 1 ciclo pago)

**Princípio:** quem pagou recebeu o que pagou. Retirar algo conquistado seria injusto, ruim para a marca e causaria desengajamento.

| Item | O que acontece |
|---|---|
| Temas épicos, Pretinho e "Mestre do Gatil" (permanentes) | ✅ Mantidos |
| Tema em uso | ✅ Continua em uso |
| Saldos de Sachês e Sachês Dourados | ✅ Mantidos |
| Temas Gateiro e Gateiro Especial | ✅ Mantidos |
| Patinhas, Figurinhas e Álbum | ✅ Mantidos |
| Conquistas, estatísticas, histórico e sequência | ✅ Mantidos |
| Estatísticas avançadas | Dados preservados; visualização avançada volta a ser Premium |
| Selo/coroa Premium | Removido (opcional: selo "Apoiador") |
| +25% Sachês por partida | ❌ Volta à regra do gratuito |
| Interstitials | ❌ Voltam — **exceto** se o jogador tiver Sem Anúncios |
| Comparativo "No Premium você receberia..." | Volta a aparecer |

---

## B6. Política de reversão: reembolso e teste grátis sem pagamento

**Princípio:** os ganhos do Premium só se tornam do jogador após **pelo menos um ciclo efetivamente pago e não reembolsado**. Sem pagamento efetivo, os ganhos de origem Premium **retornam ao Gatil**. O objetivo é evitar o uso indevido do tipo "assinar/testar → desbloquear tudo → cancelar ou pedir reembolso", **sem nunca acusar o jogador** (ver B7).

### B6.1 Quando a reversão se aplica

| Situação | Política |
|---|---|
| Teste grátis terminou sem cobrança | **Reversão** |
| Cancelou durante o teste grátis | Aproveita até o último dia do teste; ao terminar sem cobrança → **Reversão** |
| Primeiro pagamento reembolsado | **Reversão** (na prática, nunca pagou) |
| Qualquer ciclo posterior reembolsado | **Reversão** dos ganhos de origem Premium daquele ciclo |
| Cancelou após ≥ 1 ciclo pago e não reembolsado | **Expiração** — mantém tudo (B5) |
| Pagamento em atraso / account hold | Benefícios suspensos; **nada é revertido** |
| Sem Anúncios reembolsado | Interstitials voltam (salvo Premium ativo); nada mais muda |

### B6.2 O que é revertido

| Item | Resultado |
|---|---|
| Benefícios ativos do Premium | ❌ Encerrados |
| Temas épicos Bengal e Nala (provisórios) | ❌ Removidos |
| Pretinho e "Mestre do Gatil" (se dependiam dos épicos provisórios) | ❌ Removidos |
| Sachês Dourados de bônus do Premium | ❌ Debitados |
| Parcela de +25% dos Sachês | ❌ Debitada |
| Tema em uso, se removido | Trocado pelo último tema possuído usado (ou Gato Laranja) |
| Temas Gateiro e Gateiro Especial comprados à parte | ✅ Mantidos |
| Sachês ganhos jogando e Sachês Dourados comprados | ✅ Mantidos |
| **Patinhas, Figurinhas e recompensas do Álbum** | ✅ **Mantidos** (foram ganhos jogando) |
| Estatísticas, histórico, sequência e demais conquistas | ✅ Mantidos |

### B6.3 Regras de débito

- **Nunca** deixar saldo negativo: debite até zerar aquela moeda e encerre a cobrança. Não criar dívida.
- Item comprado com Sachês de origem Premium: se não for possível rastrear com precisão, **mantenha o item** (na dúvida, favoreça o jogador). Registre no `PROGRESSO.md`.
- O jogo continua **totalmente jogável** no modo gratuito após a reversão.
- Reversão **idempotente**: executar mais de uma vez não pode debitar em dobro.
- Se o jogador assinar novamente, os épicos voltam a ser liberados (provisórios até o novo ciclo pago) e o Pretinho volta ao completar a coleção.
- Se a compra veio dentro do **Starter Pack**, a mesma política vale para o conteúdo de origem Premium do pacote.

### B6.4 Detecção técnica

- Verificar estado das compras e assinaturas ao **abrir o app** e ao **voltar do segundo plano**.
- Usar o estado da compra no Google Play Billing e, quando houver backend, a **Google Play Developer API** (estado de assinaturas e **Voided Purchases API**). Documente as limitações caso não haja backend.
- Confirmar (acknowledge) compras e assinaturas dentro do prazo exigido.
- Registrar evento de analytics da reversão, sem dados pessoais.

---

## B7. Comunicação com o jogador (tom e mensagens)

> ⚠️ **Tom obrigatório:** neutro, transparente e gentil. **Nunca** usar "má-fé", "fraude", "abuso", "violação", "punição" ou qualquer insinuação. Reembolsos legítimos existem; o jogador deve se sentir respeitado.

Regras para todas as mensagens:

- visual do tema ativo e ilustração de gato fofo (nunca triste/acusatório);
- listar somente o que realmente mudou para aquele jogador;
- exibir **uma única vez**;
- botão principal é **"Entendi"**; convite a planos é secundário e discreto;
- não usar a situação como gatilho de ofertas insistentes.

### B7.1 Antes da compra (tela de planos)

Linha curta e visível, não escondida em termos longos:

> *"Os gatos épicos e bônus do Premium passam a ser seus para sempre depois do primeiro mês pago, mesmo que você não renove. Em caso de reembolso ou se o teste grátis terminar sem assinatura, eles voltam para o Gatil."*

Também exibir: preço, período, data da primeira cobrança após o teste, renovação automática e como cancelar pela Google Play.

### B7.2 Durante o teste grátis

- Selo discreto **"No teste grátis"** nos temas épicos e no perfil.
- Texto informativo:

> *"Aproveite os gatos épicos durante o teste grátis! 🐾 Eles passam a ser seus para sempre depois do primeiro mês pago."*

### B7.3 Fim do teste sem assinatura

> **Seu teste grátis terminou 🐾**
>
> Esperamos que você tenha curtido! Os gatos épicos e os bônus do teste voltaram para o Gatil.
> Seus outros gatos, figurinhas, conquistas, estatísticas e sequência continuam com você.
>
> Quando quiser, é só assinar e eles voltam para casa. 😺
>
> **[Entendi]**   [Ver planos]

### B7.4 Após reembolso

> **Seu reembolso foi processado 🐾**
>
> Tudo certo! Como o Premium foi reembolsado, os itens que vieram com ele voltaram para o Gatil:
> - *(lista apenas do que foi removido)*
>
> Seus outros gatos, figurinhas, conquistas, estatísticas e sequência continuam com você.
>
> Se quiser, você pode voltar ao Premium quando quiser, e seus gatos especiais estarão esperando. 😺
>
> **[Entendi]**   [Conhecer o Premium]

### B7.5 Após expiração (com ≥ 1 ciclo pago)

> **Seu Premium terminou 🐾**
>
> Seus gatos, figurinhas e conquistas continuam com você!
> Renove para voltar a jogar sem anúncios e ganhar +25% de Sachês.
>
> **[Entendi]**   [Renovar]

*(Se o jogador tiver Sem Anúncios, não mencionar anúncios.)*

---

## B8. Política de anúncios por evento

> ⚠️ **Proibido exibir anúncios por tempo** (ex.: a cada 5 minutos). Anúncios só aparecem em **pausas naturais** disparadas por **eventos**.

### B8.1 Interstitial (somente quando `adsRemoved == false`)

**Pontos permitidos:**

- após a tela de resultado, quando o jogador toca em **Novo jogo** ou **Menu**;
- ao sair de um Desafio Diário concluído.

**Nunca exibir:**

- durante uma partida em andamento;
- ao pausar o jogo;
- na abertura do app;
- logo após uma compra;
- logo após um anúncio recompensado;
- durante cerimônias de revelação (figurinha, tema, Pretinho);
- durante o tutorial ou nas primeiras partidas de um novo usuário;
- para quem tem Sem Anúncios ou Premium ativo.

**Elegibilidade (configurável):**

| Parâmetro | Sugestão | Papel |
|---|---|---|
| `interstitial_every_n_games` | 2 | **Gatilho**: a cada N partidas concluídas |
| `interstitial_min_cooldown_seconds` | 180 | **Somente trava** de segurança, nunca gatilho |
| `interstitial_max_per_session` | configurável | Limite |
| `interstitial_max_per_day` | configurável | Limite |
| `new_user_ad_free_games` | 3 | Carência para novos jogadores |

**Fluxo:**

```
Partida concluída
  → Tela de resultado
  → Jogador escolhe a recompensa
  → Toca em "Novo jogo" / "Menu"
  → AdManager.isInterstitialEligible(evento)?
       SIM → exibe interstitial (se já carregado) → segue
       NÃO → segue normalmente
```

Nunca travar a tela esperando anúncio carregar.

### B8.2 Rewarded (todos os jogadores, sempre opcional)

Usos:

- recuperar 1 vida;
- dobrar Sachês no fim da partida;
- ganhar 1 dica;
- dobrar os **Sachês** de uma missão diária (**nunca** as patinhas);
- pequena quantidade de Sachês na loja (limite diário).

Regras:

- sempre iniciado pelo jogador;
- recompensa entregue **somente** no callback de conclusão;
- falha/indisponibilidade → mensagem amigável, sem prejudicar a partida;
- `rewarded_max_per_day` configurável.

### B8.3 Boas práticas

- Seguir as políticas do AdMob e da Google Play.
- Consentimento de privacidade via **UMP** (LGPD/GDPR).
- Sem botões enganosos, botão de fechar escondido ou anúncio disfarçado de conteúdo.

---

## B9. Selos de Patinhas, Figurinhas Mensais e Álbum

**Objetivo:** criar um motivo **mensal** para voltar ao jogo, somando pequenas metas diárias a uma recompensa colecionável que só pode ser conquistada no próprio mês — inspirado nos desafios mensais do Duolingo.

**Princípio:** a figurinha representa **esforço**. Ela não pode ser comprada, não pode ser ganha com anúncio e **nunca** é revertida.

### B9.1 Missões diárias (2 por dia)

| Missão | Tipo | Exemplos | Recompensa |
|---|---|---|---|
| **Missão 1** | Fixa | Completar o **Desafio Diário** | Sachês + **1 Selo de Patinha** 🐾 |
| **Missão 2** | Variável (sorteada de um pool) | "Termine uma partida sem erros", "Complete um Sudoku médio", "Use no máximo 1 dica", "Complete 2 Sudokus", "Termine um Sudoku em menos de X minutos" | Sachês + **1 Selo de Patinha** 🐾 |

Regras:

- As missões renovam à **meia-noite local**.
- A Missão 2 vem de um **pool configurável**, com dificuldade compatível com o nível do jogador. Evitar repetir a mesma missão em dias seguidos.
- Missões **não acumulam**: missão não feita no dia é simplesmente perdida, sem mensagem negativa.
- O anúncio recompensado pode **dobrar os Sachês** da missão, **nunca** as patinhas.
- **Patinhas não podem ser compradas** (nem com Sachês, nem com Sachês Dourados, nem com dinheiro) e **não existe "proteção de patinhas"**. A meta de 60% já é a margem de perdão.
- Jogadores Free e Premium têm **exatamente** as mesmas missões e patinhas.

### B9.2 Meta mensal

```
patinhas_possíveis = 2 × dias_elegíveis_no_mês
meta_figurinha     = arredondar_para_cima(patinhas_possíveis × 0,60)
meta_brilhante     = patinhas_possíveis (100%)
```

| Mês | Patinhas possíveis | Meta 60% | Dias completos equivalentes |
|---|---|---|---|
| 28 dias | 56 | 34 | ~17 |
| 30 dias | 60 | 36 | 18 |
| 31 dias | 62 | 38 | 19 |

**Jogador que começa no meio do mês:** `dias_elegíveis` conta a partir do **primeiro dia em que o jogador abriu o app naquele mês** (inclusive) até o fim do mês. Assim, quem instala no dia 20 também tem uma chance justa.

- Mínimo configurável de dias elegíveis (sugestão: 7). Abaixo disso, o mês funciona como "aquecimento": as patinhas valem para os marcos de Sachês, e a figurinha do próximo mês aparece como prévia.

### B9.3 Marcos do mês

| Progresso | Recompensa |
|---|---|
| 25% | Sachês (configurável) |
| 50% | Sachês (configurável) |
| **60%** | **Figurinha do Mês** (normal) + Sachês |
| **100%** | **Figurinha Brilhante** ✨ (substitui a normal no Álbum) |

### B9.4 Figurinhas

- Cada mês tem **duas versões**:
  - **Normal:** ilustração completa do tema do mês;
  - **Brilhante:** mesma ilustração com acabamento especial (borda dourada, fundo diferenciado, brilho holográfico e animação sutil).
- Figurinhas são **permanentes**: `source = monthly_challenge`, `provisional = false`. Ficam **fora** de qualquer regra de expiração ou reversão do Premium (B5/B6).
- Só podem ser conquistadas **dentro do próprio mês**. Na virada do mês, o progresso zera.
- **Arte original obrigatória:** memes de gatos aparecem apenas como **situações** desenhadas no estilo do jogo. **Nunca** reproduzir fotos, personagens ou imagens de memes existentes (direitos de imagem).
- Estrutura de dados de cada figurinha: `id` (ex.: `2026-11`), `mês/ano`, `nome`, `descrição curta`, `asset_normal`, `asset_brilhante`, `animação_brilhante` (opcional), `cor_destaque`, `coleção`.

### B9.5 Coleção 1 — "Ano 1 do Gatil" (Nov/2026 a Out/2027)

**Deixe as 12 figurinhas preparadas, nas versões normal e brilhante (24 assets):** dados cadastrados e assets prontos. Se a arte final depender de mim ou de um ilustrador, crie **placeholders de boa qualidade** e o arquivo `FIGURINHAS_BRIEFING.md` com o briefing detalhado de cada uma (composição, paleta, expressão do gato, elementos de fundo e diferenças da versão brilhante).

| Mês | Nome | Tema / data | Ilustração (normal) | Toque da versão brilhante ✨ |
|---|---|---|---|---|
| **Nov/26** | **Nova Casa** | Lançamento do jogo | Gatinho espiando de dentro de uma caixa de papelão usada como caminha | Caixa com laço dourado e confetes cintilantes |
| **Dez/26** | **Presente de Natal** | Natal | Gato com gorro natalino dentro de uma caixa de presente aberta, ao lado da árvore | Luzes da árvore piscando e neve brilhante |
| **Jan/27** | **Férias na Praia** | Verão / Ano-Novo | Gato de óculos escuros numa toalha de praia, com bolinha ao lado | Sol dourado e reflexos na água |
| **Fev/27** | **Folia Felina** | Carnaval | Gato com máscara de carnaval brincando com serpentina | Confetes holográficos e máscara dourada |
| **Mar/27** | **Gato-Coelho** | Páscoa | Gato com orelhinhas de coelho abraçando um ovo de Páscoa | Ovo com padrão dourado e brilho |
| **Abr/27** | **Ops, Caiu!** | Situação de meme: gato derrubando o copo | Gato na beira da mesa empurrando um copo com a patinha, olhar travesso | Copo em "câmera lenta" com gotas cintilantes |
| **Mai/27** | **Mamãe Gata** | Dia das Mães | Gata com filhotes aconchegados numa caminha de lã | Coração dourado e brilho suave |
| **Jun/27** | **Arraiá do Gatil** | Festa Junina | Gato com chapéu de palha, bandeirinhas e fogueira de brinquedo | Bandeirinhas e fagulhas douradas |
| **Jul/27** | **Inverno Quentinho** | Férias de julho / inverno | Gato enrolado em cobertor na caminha, ao lado de uma xícara | Vapor da xícara e cobertor com bordado dourado |
| **Ago/27** | **Dia do Gato** | Dia Internacional do Gato (8/8) | Gato pulando para pegar a varinha com pena, com bolo de aniversário | Pena dourada e balões cintilantes |
| **Set/27** | **Home Office** | Primavera / situação de meme: gato no teclado | Gato deitado sobre o teclado do notebook, com flores na janela | Tela brilhante e pétalas douradas |
| **Out/27** | **Noite do Pretinho** | Halloween / Dia das Crianças | Gato preto com abóbora, brincando com bolinha de lã | Olhos âmbar brilhando e abóbora iluminada |

Observações:

- A figurinha de **Nov/26** deve funcionar como boas-vindas também para quem instalar no fim do mês (regra de B9.2).
- Datas comemorativas seguem o **calendário brasileiro**; deixe os textos preparados para tradução futura.
- As 24 ilustrações devem ter **o mesmo estilo** (traço, proporções, paleta-base), formando um álbum coeso.

### B9.6 Coleções futuras

- As figurinhas a partir de **Nov/2027** serão definidas por mim depois. **Não crie** figurinhas além de Out/2027.
- Toda figurinha nova exige **nome e descrição nos 3 idiomas** (pt-BR, es, en).
- A estrutura deve permitir adicionar novas coleções **somente com dados e assets** (configuração/Remote Config + download de assets), sem alterar a lógica.
- Se não houver figurinha cadastrada para o mês atual, o app **não pode quebrar**: o sistema de patinhas continua, a figurinha aparece como "Em breve" e os 60% concedem Sachês. Registrar evento no analytics.
- Gerar um aviso no `PROGRESSO.md` lembrando que a Coleção 2 precisa estar cadastrada antes de **Nov/2027**.

### B9.7 Álbum de Figurinhas

- Tela **Álbum**, com uma página por coleção (Coleção 1 = Nov/26 a Out/27, 12 espaços).
- Estados de cada espaço:
  - **Brilhante** ✨ (100%);
  - **Normal** (60%);
  - **Vazio:** mês encerrado sem figurinha → silhueta e nome do mês, **sem** mensagem de cobrança ou culpa;
  - **Mês atual:** barra de progresso das patinhas;
  - **Futuro:** silhueta com "?".
- Ao tocar em uma figurinha: visualização ampliada com nome, descrição, mês e data da conquista.
- **Compartilhar:** gerar imagem da figurinha com o nome do jogo, para redes sociais.
- **Recompensas do Álbum** (configuráveis, permanentes, nunca revertidas):
  - 6 figurinhas na coleção → Sachês;
  - 12 figurinhas → **moldura de tabuleiro exclusiva "Ano 1"** + selo de perfil;
  - 12 brilhantes → selo **"Gateiro Lendário do Ano 1"** + efeito especial na moldura.

### B9.8 Experiência na Home

```
┌──────────────────────────────────┐
│  🐾 NOVEMBRO — "Nova Casa"       │
│  [figurinha em silhueta]         │
│                                  │
│  ██████████░░░░░░  22/36 🐾     │
│  25% ✓  50% ✓  60% 🎁  100% ✨  │
│                                  │
│  Hoje:                           │
│  ☑ Desafio Diário        +1 🐾  │
│  ☐ Partida sem erros     +1 🐾  │
│                                  │
│  Faltam 8 dias                   │
└──────────────────────────────────┘
```

- Ao ganhar a figurinha: **cerimônia de revelação** (a silhueta vira a figurinha, com animação e som).
- A brilhante tem uma cerimônia ainda mais especial.
- Notificações opcionais, desativáveis e com limite de frequência. Exemplo: *"Faltam só 4 patinhas para a figurinha de Novembro! 🐾"*. Nunca usar tom de culpa.

### B9.9 Proteção técnica

- Proteger contra manipulação do relógio do dispositivo (ex.: horário de rede/servidor quando disponível; detecção de saltos de data). Em caso de suspeita, **não conceder** as patinhas do dia suspeito e registrar no analytics, sem acusar o jogador.
- Concessão **idempotente**: cada missão concede no máximo 1 patinha por dia; cada figurinha é concedida uma única vez.
- Registrar no histórico o dia e a missão de cada patinha.

---

# PARTE C — FASES DE IMPLEMENTAÇÃO

## C0. Matriz: Figurinhas Mensais em cada fase

As Figurinhas Mensais (B9) **não são um recurso isolado da Fase 6**. Cada fase prepara uma parte, para que a Fase 6 apenas conecte peças já existentes. Toda fase tem um bloco **"🐾 Figurinhas nesta fase"** com tarefas e critérios próprios.

| Fase | O que a fase entrega para as Figurinhas |
|---|---|
| **0 — Diagnóstico** | Viabilidade de assets (24), fonte de data confiável, onde ficam Home/Álbum/card, cronograma até Nov/2026 |
| **1 — Temas** | `StickerDefinition`, cadastro das 12 figurinhas (dados), pasta de assets, placeholders, `FIGURINHAS_BRIEFING.md`, `TimeGuard` base, Álbum/card respeitando o tema ativo |
| **2 — Núcleo** | Parâmetros no `GameConfig`, persistência de patinhas/figurinhas, `source = monthly_challenge`, eventos do `GameManager` usados pelas missões, espaço reservado na tela de resultado |
| **3 — Anúncios** | Nenhum anúncio em cerimônias/Álbum; rewarded nunca concede patinhas; interstitial bloqueado logo após uma revelação |
| **4 — Loja Gatil** | Figurinhas e patinhas **não vendáveis**; atalho para o Álbum; pré-visualização de temas sem afetar o Álbum |
| **5 — Premium** | Paridade Free/Premium; figurinhas fora de expiração e reversão; mensagens citando figurinhas como mantidas |
| **6 — Retenção** | Implementação completa: missões, patinhas, marcos, figurinhas, Álbum, cerimônias, notificações, artes finais |
| **7 — Otimização** | Analytics, Remote Config de coleções, Starter Pack sem figurinhas, processo da Coleção 2, alerta de calendário |

**Prazo crítico:** a figurinha **Nov/26 "Nova Casa"** é a primeira. Se o lançamento acontecer depois de novembro de 2026, a primeira figurinha ativa será a do mês do lançamento; as dos meses anteriores aparecem no Álbum como **"Antes da sua chegada"** (não como espaço perdido) — confirme comigo essa regra na Fase 0.


## FASE 0 — Diagnóstico (sem alterar código)

**Objetivo:** entender o projeto antes de qualquer mudança.

### Tarefas

- [ ] Identificar linguagem, framework, SDK mínimo/alvo, build system e estrutura de pastas.
- [ ] Mapear telas e fluxo de navegação.
- [ ] Localizar **tudo** do tema "Robôs": cores, imagens, fontes, textos, nomes de assets, estilos e referências hardcoded.
- [ ] Identificar como o estado do jogo é salvo.
- [ ] Verificar dependências existentes de anúncios, billing, analytics ou backend.
- [ ] Listar dívidas técnicas que afetam o plano.
- [ ] Propor a arquitetura alvo (D1) adaptada ao projeto.
- [ ] Apresentar a **simulação de economia de 1 semana** (B1) e tabela de preços sugerida (Sachês, Sachês Dourados, Sem Anúncios, Premium mensal/anual).
- [ ] Avaliar se é necessário um backend para validação de compras e de data (B9.9) e explicar prós/contras.
- [ ] Avaliar como produzir e armazenar os **24 assets de figurinhas** (12 normais + 12 brilhantes) e propor o fluxo de arte.
- [ ] Criar `PROGRESSO.md`.

### 🐾 Figurinhas nesta fase

- [ ] Avaliar se o projeto suporta a produção dos **24 assets** (12 normais + 12 brilhantes): formato (PNG/WebP/vetor), resolução, tamanho total do APK/AAB e necessidade de download sob demanda.
- [ ] Propor o fluxo de arte: gerado pelo Claude, placeholders + ilustrador, ou misto.
- [ ] Definir a **fonte de data confiável** (horário de rede, servidor ou somente local com detecção de saltos) para o `TimeGuard`.
- [ ] Mapear onde ficarão o **card de progresso** na Home, a tela **Álbum** e as **cerimônias de revelação** no fluxo de navegação atual.
- [ ] Verificar suporte a notificações locais e animações no framework usado.
- [ ] Montar um **cronograma** que garanta o sistema de figurinhas funcionando antes do lançamento e, idealmente, antes de **Nov/2026**; se não for viável, apontar o impacto e propor a regra para meses anteriores ao lançamento.

### Entrega

Relatório de diagnóstico + arquitetura + simulação + preços sugeridos + plano de figurinhas + roadmap confirmado. **Aguarde minha aprovação.**

---

## FASE 1 — Sistema de temas e migração do tema "Robôs"

**Objetivo:** remover o acoplamento do tema "Robôs" e criar temas selecionáveis.

### 1.1 Modelo de tema (`ThemeDefinition`)

- `id`, `nome`, `descrição curta`
- `nível`: `FREE`, `GATEIRO`, `GATEIRO_ESPECIAL`, `GATEIRO_EPICO`, `GATEIRO_LENDARIO`
- `tipo de desbloqueio` e `preço`
- **Cores gerais:** fundo principal (sólido/gradiente/imagem), fundo secundário/cards, primária, destaque
- **Botões:** normal, pressionado, desabilitado, texto
- **Textos:** principal, secundário, títulos
- **Tabuleiro:** moldura externa; linhas grossas 3x3; linhas finas; fundo das células; célula selecionada; destaque de linha/coluna/bloco; destaque de números iguais; números fixos; números do jogador; números errados; anotações
- **Ícones:** vida (patinha), Sachê, Sachê Dourado
- **Ilustrações do gato:** menu, vitória, derrota, loja
- **Tipografia** (se o projeto permitir)
- **Efeito de vitória** (opcional por tema)
- **Sons** (estrutura preparada)

### 1.2 `ThemeManager`

- [ ] Carregar temas a partir de configuração centralizada.
- [ ] Aplicar o tema em **todas** as telas e popups.
- [ ] Trocar sem reiniciar o app.
- [ ] Persistir e restaurar o tema escolhido.
- [ ] Fallback seguro se o tema salvo não existir mais ou não for mais possuído.

### 1.3 Migração do "Robôs"

- [ ] Substituir todas as referências hardcoded pelo tema ativo.
- [ ] Transformar "Robôs" em tema apenas de debug **ou** removê-lo — **pergunte antes de remover**.
- [ ] Renomear título, textos e assets que mencionem robôs.

### 1.4 Temas desta fase

- [ ] **Gato Laranja** e **Gato Cinza** completos.
- [ ] Demais 7 temas cadastrados com paletas e placeholders, bloqueados.

### 1.5 Seletor simples

- [ ] Seleção entre temas possuídos nas configurações (a loja completa vem na Fase 4).
- [ ] Iniciar o **menu de debug** (D4).

### 🐾 Figurinhas nesta fase

- [ ] Criar o modelo `StickerDefinition` (B9.4) e o modelo `StickerCollection`.
- [ ] Cadastrar em configuração os **dados das 12 figurinhas da Coleção 1 (Nov/26 a Out/27)**: id, mês, nome, descrição, cor de destaque e caminhos de asset normal e brilhante.
- [ ] Criar a **estrutura de pastas** dos assets (ex.: `stickers/colecao_1/2026-11_normal`, `2026-11_brilhante`).
- [ ] Gerar **placeholders** para as 24 figurinhas (distinguíveis entre normal e brilhante).
- [ ] Criar `FIGURINHAS_BRIEFING.md` com o briefing de arte das 24 versões.
- [ ] Criar a base do `TimeGuard` (data atual confiável, mês corrente, virada de dia/mês na meia-noite local).
- [ ] Garantir que as telas futuras do **Álbum** e do **card de progresso** usem as cores do **tema ativo** (moldura, fundo, textos), enquanto **as figurinhas em si não mudam com o tema**.
- [ ] Menu de debug: listar as 24 figurinhas cadastradas e visualizar os placeholders.

### Critérios de aceite

- Nenhuma cor/imagem do tema antigo hardcoded nas telas.
- As 12 figurinhas existem como dados, cada uma com caminho de asset normal e brilhante válido (placeholder ou final).
- `FIGURINHAS_BRIEFING.md` criado.
- `TimeGuard` retorna o mês corrente corretamente e é usado como única fonte de data do jogo.
- Alternar Laranja ↔ Cinza muda visivelmente todas as telas.
- Tema persiste após reabrir o app.
- Números legíveis em ambos os temas.

---

## FASE 2 — Núcleo: vidas, Sachês e fim de partida

**Objetivo:** economia básica e tela de resultado.

### 2.1 `GameConfig`

- [ ] Criar com todos os parâmetros de D2.

### 2.2 `LivesManager`

- [ ] 3 vidas por partida (ícone do tema).
- [ ] Cada erro remove 1 vida, com feedback visual/sonoro.
- [ ] Ao zerar, popup com:
  - 🎬 rewarded → +1 vida *(ativado na Fase 3; preparado/oculto agora)*;
  - 🐟 Sachês → +1 vida;
  - ✨🐟 Sachês Dourados → +1 vida *(ativado na Fase 4)*;
  - Reiniciar partida.
- [ ] Respeitar `max_life_recoveries_per_game`.
- [ ] Nunca criar dificuldade artificial para vender vidas.

### 2.3 `EconomyManager`

- [ ] Saldos de Sachês e Sachês Dourados com registro de `source`, `provisional` e `grantedAt` (B4).
- [ ] Operações atômicas de ganho/gasto; nunca saldo negativo.
- [ ] Proteção mínima contra edição simples dos dados locais (checksum/assinatura).

### 2.4 `RewardManager`

- [ ] Fórmula de B1, com parcela Premium registrada separadamente.

### 2.5 Tela de fim de partida

Com o visual do tema ativo:

- tempo, dificuldade, erros, vidas restantes;
- Sachês base, bônus de vidas/Partida Perfeita, total;
- recorde pessoal;
- ilustração do gato (feliz na vitória, fofo na derrota);
- *(a partir da Fase 6)* missões concluídas na partida e patinhas ganhas.

Botões:

```
[Receber 40 🐟]
[🎬 Assistir e receber 80 🐟]   ← ativo na Fase 3

[Novo jogo]  [Desafio Diário]  [Menu]
```

### 🐾 Figurinhas nesta fase

- [ ] Incluir no `GameConfig` todos os parâmetros de missões, patinhas e figurinhas (D2).
- [ ] `StorageManager`: estrutura para persistir patinhas do mês (dia, missão, data), progresso por mês, figurinhas obtidas (normal/brilhante, data) e recompensas do Álbum.
- [ ] `EconomyManager`/`RewardManager`: aceitar `source = monthly_challenge` e `album_reward` (Sachês dos marcos 25/50/60%), sempre `provisional = false`.
- [ ] `GameManager`: garantir que os eventos (`onGameCompleted` com dificuldade, erros, dicas usadas, tempo, se foi Desafio Diário) tragam **todos os dados que as missões precisarão** na Fase 6.
- [ ] Tela de fim de partida: **reservar espaço** para "Missões concluídas" e "+1 🐾" (oculto até a Fase 6).

### Critérios de aceite

- Vidas e recuperação com Sachês funcionando.
- Eventos de fim de partida contêm dados suficientes para avaliar qualquer missão do pool.
- Estrutura de persistência de patinhas e figurinhas criada e testada com dados de debug.
- Recompensas corretas em todas as dificuldades e quantidades de vidas.
- Saldos persistidos, protegidos e com origem registrada.
- Tabela de simulação de economia entregue/atualizada.

---

## FASE 3 — Anúncios por evento (AdMob)

**Objetivo:** implementar a política B8.

### Tarefas

- [ ] Integrar Google Mobile Ads SDK com **IDs de teste**.
- [ ] Integrar consentimento **UMP**.
- [ ] Criar `AdManager` com pré-carregamento.
- [ ] Interstitial por evento com todas as travas de B8.1.
- [ ] Rewarded: vida, dobrar Sachês, dica, Sachês na loja (B8.2).
- [ ] Consultar `adsRemoved` via `EntitlementManager` (inicialmente sempre `false`).

### 🐾 Figurinhas nesta fase

- [ ] `AdManager`: **bloquear** interstitial durante cerimônias de revelação (figurinha normal, brilhante, tema, Pretinho), dentro do **Álbum** e logo após uma revelação.
- [ ] Rewarded de missão: estruturar o fluxo "dobrar Sachês da missão" garantindo que **nunca** concede patinhas.
- [ ] Não exibir interstitial ao tocar no card de progresso de figurinhas na Home.

### Critérios de aceite

- Nenhum anúncio durante a partida.
- Nenhum anúncio durante cerimônias ou no Álbum (testado via debug).
- Nenhum caminho de anúncio altera o contador de patinhas.
- Travas testadas via debug (carência, N partidas, cooldown, limites).
- Rewarded entrega recompensa somente quando concluído.
- Falha de anúncio não prejudica o jogo.

---

## FASE 4 — Loja "Gatil", Sachês Dourados e pré-visualização

**Objetivo:** loja de temas e moeda premium.

### 4.1 Pacotes de Sachês Dourados

- [ ] Google Play Billing (consumíveis) em modo de teste.
- [ ] Pacotes pequeno, médio (destacado) e grande (B1).
- [ ] Tratar compra pendente, cancelada, com erro e reembolsada.
- [ ] Consumir/confirmar corretamente.

### 4.2 Tela "Gatil"

- [ ] Grade de cards com **prévia** (miniatura do tabuleiro nas cores do tema).
- [ ] Selos: FREE / GATEIRO / GATEIRO ESPECIAL / GATEIRO ÉPICO 👑 / LENDÁRIO 🖤.
- [ ] Estados: `Em uso` / `Possuído` / preço em 🐟 / preço em ✨🐟 / `Premium` / `No teste grátis` / `Complete a coleção`.
- [ ] **Pré-visualizar** antes de comprar (não desbloqueia).
- [ ] Confirmação antes de gastar.
- [ ] Saldo insuficiente → jogar mais, rewarded (Sachês) ou loja de Sachês Dourados.
- [ ] **Pretinho:** silhueta, cadeado, progresso "X/8 gatos adotados".
- [ ] Temas Gateiro só com Sachês; temas Gateiro Especial só com Sachês Dourados.

### 4.3 Temas desta fase

- [ ] Visual completo de **Gato Branco**, **Siamês**, **Frajola** e **Tricolor**.

### 🐾 Figurinhas nesta fase

- [ ] Garantir que **nenhum** produto da loja, pacote de Sachês Dourados ou item comprável conceda patinhas ou figurinhas.
- [ ] Incluir no Gatil um **atalho para o Álbum** ("Minhas Figurinhas"), separado da área de compras, sem preço.
- [ ] Pré-visualização de temas: o Álbum e o card de progresso podem aparecer com as cores do tema em prévia, sem alterar nenhum dado.
- [ ] Nenhuma tela de compra mencionar figurinhas como benefício pago.

### Critérios de aceite

- Compra de tema Gateiro com Sachês funciona e persiste.
- Nenhuma compra altera patinhas ou figurinhas.
- Compra de Sachês Dourados (teste) e de tema Gateiro Especial funciona.
- Pré-visualização não desbloqueia nada.

---

## FASE 5 — Sem Anúncios, Premium e temas Épicos/Lendário

**Objetivo:** implementar B3 a B7 por completo.

### 5.1 Produtos

- [ ] `no_ads` (não consumível).
- [ ] Assinatura `premium` com base plans `premium-monthly` e `premium-yearly`.
- [ ] Oferta de **7 dias grátis** no anual (só quem nunca assinou).
- [ ] Oferta de desconto na 1ª assinatura para quem tem Sem Anúncios.
- [ ] Propor preços em BRL justificados (não configurar no Play Console).

### 5.2 `EntitlementManager`

- [ ] Calcular `ownsNoAds`, `isPremiumActive`, `PremiumState` (tabela B4) e `adsRemoved`.
- [ ] Verificar estados ao abrir o app e ao voltar do segundo plano.
- [ ] Restaurar compras.
- [ ] Acknowledge dentro do prazo.

### 5.3 Tela de planos

```
┌────────────────────────────────────┐
│        👑 SUDOKU GATOS PREMIUM      │
│                                    │
│  ┌──────────────────────────────┐  │
│  │ ⭐ MELHOR OPÇÃO               │  │
│  │ ANUAL — R$ X/ano             │  │
│  │ equivale a R$ Y/mês          │  │
│  │ 7 dias grátis                │  │
│  └──────────────────────────────┘  │
│  ┌──────────────────────────────┐  │
│  │ MENSAL — R$ Z/mês            │  │
│  └──────────────────────────────┘  │
│                                    │
│  ── ou apenas ──                   │
│  🚫 Sem Anúncios — R$ W (única)    │
│                                    │
│  Aviso de transparência (B7.1)     │
│  Renovação automática • cancele    │
│  quando quiser na Google Play      │
│  [Restaurar compras]               │
└────────────────────────────────────┘
```

- [ ] Anual pré-selecionado.
- [ ] Preço, período, data da 1ª cobrança após o teste, renovação automática e link para gerenciar/cancelar.
- [ ] Sem contagem regressiva falsa; botão de fechar visível.
- [ ] Se possuir Sem Anúncios: informar e mostrar o desconto.

### 5.4 Direitos, expiração e reversão

- [ ] Registrar ganhos de origem Premium com `provisional = true` até o 1º ciclo pago e não reembolsado; depois promover para permanente (B4).
- [ ] Bônus de Sachês Dourados por ciclo, idempotente.
- [ ] Upgrade/downgrade, grace period e account hold (B3.5).
- [ ] Expiração após ≥ 1 ciclo pago → B5.
- [ ] Teste sem cobrança, 1º pagamento reembolsado e reembolso de ciclo → B6, com reversão idempotente.
- [ ] Reembolso do Sem Anúncios → apenas interstitials voltam (salvo Premium ativo).
- [ ] Mensagens B7.1 a B7.5.

### 5.5 Comparativo no fim da partida (jogadores sem Premium)

- [ ] Mensagem discreta, frequência `premium_comparison_frequency` (1 a cada 3 partidas):
  - sem Sem Anúncios: *"No Premium você receberia 50 🐟 nesta partida (+25%) e jogaria sem anúncios."*
  - com Sem Anúncios: *"No Premium você receberia 50 🐟 nesta partida (+25%) e teria os gatos épicos."*

### 5.6 Temas Épicos e Pretinho

- [ ] Visual completo de **Bengal** e **Nala** (animações e vitória exclusivas).
- [ ] `CollectionManager`: detectar posse dos temas 1–8 e liberar o **Pretinho** (permanente ou provisório conforme B2).
- [ ] Cerimônia de revelação + conquista "Mestre do Gatil".
- [ ] Visual completo do Pretinho (o mais caprichado do jogo).

### 5.7 Calendário de conteúdo Premium

- [ ] Propor e registrar no `PROGRESSO.md` (B3.4).

### 🐾 Figurinhas nesta fase

- [ ] **Paridade:** Free, Sem Anúncios e Premium têm exatamente as mesmas missões, patinhas, metas e figurinhas.
- [ ] `EntitlementManager`: a reversão (B6) e a expiração (B5) **ignoram** `source = monthly_challenge` e `album_reward`.
- [ ] Mensagens B7.3, B7.4 e B7.5 citam as figurinhas entre os itens mantidos.
- [ ] A tela de planos **não** lista figurinhas como benefício do Premium.
- [ ] Testes de debug: ganhar figurinha durante o teste grátis → teste termina sem cobrança → figurinha permanece.

### Critérios de aceite

- Sem Anúncios remove interstitials permanentemente e **não** libera épicos nem +25%.
- Figurinhas e recompensas do Álbum permanecem intactas em todos os cenários de expiração, teste grátis sem cobrança e reembolso.
- Premium mensal e anual removem interstitials e liberam épicos.
- Teste de 7 dias só no anual e só para quem nunca assinou.
- Teste terminado sem cobrança → reversão + mensagem B7.3.
- 1º pagamento reembolsado → reversão + mensagem B7.4.
- Cancelamento após ≥ 1 ciclo pago → mantém tudo + mensagem B7.5.
- Quem tem Sem Anúncios e perde o Premium continua sem anúncios.
- Saldo nunca negativo; reversão não duplica; bônus de ciclo não duplica.
- Nenhum texto acusatório.
- Restauração de compras funciona.

---

## FASE 6 — Retenção: Desafio Diário, missões, Patinhas, Figurinhas, Álbum, conquistas e estatísticas

**Objetivo:** criar os motivos diário e mensal para voltar ao jogo. Esta fase **conecta** o que foi preparado nas Fases 1 a 5 (modelos, dados, persistência, eventos, travas de anúncio e paridade Premium) e entrega o sistema de Figurinhas completo.

### 6.1 `DailyChallengeManager`

- [ ] Um Sudoku por dia, igual para todos (**seed da data**).
- [ ] Card de destaque na Home: dificuldade, recompensa e sequência 🔥.
- [ ] Recompensas de sequência em 1, 3, 7 e 30 dias (configuráveis).
- [ ] **Proteção de sequência** comprável com Sachês ou Sachês Dourados; perder um dia não deve ser punitivo demais. *(Não se aplica às patinhas.)*
- [ ] Recompensa especial opcional: **prévia gratuita de um tema por 24h**.

### 6.2 `MissionManager` — 2 missões diárias (B9.1)

- [ ] Missão 1 fixa: completar o Desafio Diário.
- [ ] Missão 2 sorteada do pool configurável, sem repetição em dias seguidos.
- [ ] Cada missão concede Sachês + 1 Selo de Patinha.
- [ ] 🎬 Rewarded dobra **somente os Sachês**.
- [ ] Renovação à meia-noite local.

### 6.3 `PawSealManager` — Selos de Patinhas (B9.2, B9.3)

- [ ] Contagem de patinhas do mês, `dias_elegíveis` e metas, incluindo jogador que começa no meio do mês e o mínimo de dias elegíveis.
- [ ] Marcos de 25%, 50%, 60% (figurinha normal) e 100% (figurinha brilhante).
- [ ] Zerar progresso na virada do mês (meia-noite local do dia 1).
- [ ] Concessão idempotente e proteção de data (B9.9).

### 6.4 `StickerManager` — Figurinhas e Álbum (B9.4 a B9.8)

- [ ] Cadastrar as **12 figurinhas da Coleção 1 (Nov/26 a Out/27)**, versões **normal e brilhante**, com os dados de B9.5.
- [ ] Substituir os placeholders da Fase 1 pelos **24 assets finais** (ou registrar no `PROGRESSO.md` quais ainda dependem de arte externa).
- [ ] Revisar a coerência visual do Álbum completo (mesmo estilo nas 24 artes).
- [ ] Fallback "Em breve" para meses sem figurinha (B9.6).
- [ ] Tela **Álbum** com todos os estados, visualização ampliada e compartilhamento (B9.7).
- [ ] Recompensas do Álbum (6 figurinhas, 12 figurinhas, 12 brilhantes).
- [ ] Card de progresso na Home e cerimônias de revelação (B9.8).
- [ ] Notificações opcionais, desativáveis e com limite de frequência.

### 6.5 `AchievementManager` (nomes temáticos)

- Primeiro Miau (primeiro Sudoku)
- 10 / 100 Sudokus concluídos
- Patinhas Perfeitas (1ª Partida Perfeita) / 10 Partidas Perfeitas
- Gato Especialista (Sudoku Especialista concluído)
- Sete Vidas (sequência de 7 dias) / sequência de 30 dias
- Colecionador (4 temas)
- **Mestre do Gatil** (Pretinho desbloqueado)
- Primeira Figurinha / Primeira Figurinha Brilhante
- Álbum Completo — Ano 1

### 6.6 `StatsManager`

- [ ] Partidas concluídas e taxa de conclusão; melhor tempo e tempo médio por dificuldade; Partidas Perfeitas; sequência atual e maior; patinhas por mês; figurinhas conquistadas.
- [ ] **Premium:** gráficos de evolução e histórico detalhado.

### Critérios de aceite

- Desafio Diário idêntico para a mesma data; troca à meia-noite local.
- Sequência, proteção e missões testáveis via "avançar data" no debug.
- Cada missão concede no máximo 1 patinha por dia; rewarded nunca concede patinhas.
- Figurinha normal concedida exatamente ao atingir 60%; brilhante ao atingir 100%.
- Jogador que começa no meio do mês tem meta proporcional.
- As 12 figurinhas (Nov/26 a Out/27) existem nas versões normal e brilhante e aparecem corretamente no Álbum.
- Mês sem figurinha cadastrada não quebra o app.
- Figurinhas e recompensas do Álbum não são afetadas por expiração, reembolso ou teste grátis do Premium.
- Nenhuma mensagem de culpa por missão ou mês perdido.
- Teste de ponta a ponta via debug: percorrer Nov/26 → Out/27 ganhando figurinhas normais e brilhantes e verificar o Álbum completo e suas recompensas.

---

## FASE 7 — Analytics, Remote Config e Starter Pack

### 7.1 `AnalyticsManager`

- [ ] Camada abstrata com os eventos de D3, sem dados pessoais desnecessários.

### 7.2 Remote Config

- [ ] Conectar `GameConfig` a Remote Config (ex.: Firebase), com valores locais como fallback.
- [ ] Incluir pool de missões, metas de patinhas e cadastro de coleções de figurinhas.

### 7.3 Starter Pack

Oferta única para novos jogadores após algumas partidas, por exemplo:

- Sem Anúncios (ou 1º mês de Premium com desconto — avalie);
- pacote de Sachês;
- Sachês Dourados;
- 1 tema Gateiro.

- [ ] Propor conteúdo, preço e momento ideal de exibição.
- [ ] Conteúdo de origem Premium no pacote segue B4/B6.
- [ ] O Starter Pack **nunca** inclui patinhas ou figurinhas.

### 🐾 Figurinhas nesta fase

- [ ] Analytics: implementar todos os eventos de patinhas e figurinhas (D3) e propor um **painel** com: % de jogadores que atingem 25/50/60/100% por mês, dia médio em que a figurinha é conquistada, retenção de quem conquista vs. quem não conquista, compartilhamentos.
- [ ] Remote Config: permitir ajustar `sticker_threshold`, pool de missões, recompensas dos marcos e **cadastrar novas coleções** sem nova versão do app.
- [ ] Download de assets sob demanda para coleções futuras (se aprovado na Fase 0).
- [ ] Criar `COLECAO_2_GUIA.md`: passo a passo para eu cadastrar a Coleção 2 (Nov/2027 a Out/2028), exigindo nome e descrição nos 3 idiomas (pt-BR, es, en) — formato dos dados, padrão de nomes, tamanho e estilo dos assets, como testar no debug.
- [ ] **Alerta de calendário:** aviso em log/analytics e no `PROGRESSO.md` quando faltarem 60 dias para o fim da última coleção cadastrada.

### Critérios de aceite

- Eventos de figurinhas aparecendo no analytics.
- Uma coleção de teste pode ser adicionada via configuração e aparece no Álbum sem alterar código.
- `COLECAO_2_GUIA.md` entregue.

---

# PARTE D — REFERÊNCIAS TÉCNICAS

## D1. Arquitetura alvo

Adapte nomes e padrões ao projeto existente.

| Componente | Responsabilidade |
|---|---|
| `GameManager` | Lógica do Sudoku; **emite eventos** (`onGameCompleted`, `onMistake`, `onGameAbandoned`) |
| `ThemeManager` | Temas, aplicação visual, persistência e fallback |
| `CollectionManager` | Progresso da coleção de temas e Pretinho |
| `EconomyManager` | Saldos com origem e status provisório |
| `LivesManager` | Vidas e recuperação |
| `RewardManager` | Cálculo de recompensas e bônus |
| `AdManager` | AdMob e política por eventos |
| `PurchaseManager` | Google Play Billing: Sachês Dourados, Sem Anúncios, Premium, Starter Pack |
| `EntitlementManager` | `ownsNoAds`, `isPremiumActive`, `PremiumState`, `adsRemoved`, promoção e reversão |
| `DailyChallengeManager` | Desafio Diário e sequência |
| `MissionManager` | 2 missões diárias (fixa + variável) |
| `PawSealManager` | Selos de Patinhas, metas e marcos do mês |
| `StickerManager` | Figurinhas mensais (normal/brilhante), coleções e Álbum |
| `AchievementManager` | Conquistas |
| `StatsManager` | Estatísticas |
| `AnalyticsManager` | Eventos |
| `TimeGuard` | Data/hora confiável e detecção de manipulação de relógio |
| `GameConfig` / `RemoteConfigManager` | Parâmetros centralizados |
| `StorageManager` | Persistência local segura |

**Princípio:** a lógica do Sudoku **não conhece** anúncios, compras, economia, missões ou figurinhas. Ela apenas emite eventos; os demais componentes reagem.

## D2. Configuração centralizada (`GameConfig`)

```
# Vidas
starting_lives                     = 3
max_life_recoveries_per_game       = 2
life_cost_sachets                  = 100
life_cost_golden_sachets           = configurável
hint_cost_sachets                  = 50

# Recompensas
reward_easy                        = 10
reward_medium                      = 20
reward_hard                        = 35
reward_expert                      = 50
bonus_two_lives                    = 0.10
bonus_perfect_game                 = 0.25
premium_sachet_bonus               = 0.25
rewarded_multiplier                = 2

# Temas
theme_price_gateiro_sachets        = 1200   # calibrar pela simulação
theme_price_especial_golden        = configurável

# Anúncios
interstitial_every_n_games         = 2
interstitial_min_cooldown_seconds  = 180    # trava, não gatilho
interstitial_max_per_session       = configurável
interstitial_max_per_day           = configurável
new_user_ad_free_games             = 3
rewarded_max_per_day               = configurável
premium_comparison_frequency       = 3

# Produtos
product_no_ads                     = "no_ads"
product_premium                    = "premium"
base_plan_monthly                  = "premium-monthly"
base_plan_yearly                   = "premium-yearly"
yearly_trial_days                  = 7
no_ads_owner_premium_discount      = configurável
premium_monthly_golden_bonus       = configurável
premium_yearly_golden_bonus        = configurável

# Missões, Patinhas e Figurinhas
daily_missions_count               = 2
mission_1_type                     = "daily_challenge"
mission_2_pool                     = [lista configurável]
mission_sachet_reward              = configurável
paws_per_mission                   = 1
sticker_threshold                  = 0.60
shiny_sticker_threshold            = 1.00
milestone_25_sachets               = configurável
milestone_50_sachets               = configurável
milestone_60_sachets               = configurável
min_eligible_days_for_sticker      = 7
album_6_stickers_reward_sachets    = configurável
sticker_collections                = ["colecao_1_2026_11_a_2027_10"]
sticker_notifications_max_per_week = configurável

# Sequência
streak_rewards                     = {1: x, 3: x, 7: x, 30: x}
streak_protection_cost_sachets     = configurável
streak_protection_cost_golden      = configurável
```

## D3. Eventos de analytics

```
# Jogo
game_started, game_completed, game_abandoned,
life_lost, life_recovered (origem: ad | sachets | golden_sachets),

# Anúncios
rewarded_ad_offered, rewarded_ad_started, rewarded_ad_completed, rewarded_ad_failed,
interstitial_eligible, interstitial_shown, interstitial_skipped (motivo),

# Economia
sachets_earned, sachets_spent,
golden_sachets_purchased, golden_sachets_spent,

# Temas
theme_previewed, theme_unlocked, theme_selected, collection_completed,

# Produtos
no_ads_viewed, no_ads_purchased, no_ads_refunded,
premium_offer_viewed, premium_purchased (plano: monthly | yearly),
premium_trial_started, premium_trial_converted, premium_trial_ended_unpaid,
premium_first_cycle_confirmed, premium_renewed, premium_plan_changed,
premium_on_hold, premium_expired, premium_refunded, premium_reversal_applied,
starter_pack_viewed, starter_pack_purchased,

# Retenção
daily_challenge_started, daily_challenge_completed,
streak_updated, streak_protected, mission_completed, achievement_unlocked,

# Patinhas e Figurinhas
paw_seal_earned, monthly_milestone_reached (25 | 50 | 60 | 100),
sticker_earned (mês, normal | brilhante), sticker_month_missed,
album_viewed, sticker_shared, album_reward_unlocked,
sticker_missing_for_month, suspicious_date_change
```

## D4. Menu de debug (somente builds de desenvolvimento)

- adicionar/zerar Sachês e Sachês Dourados;
- desbloquear/bloquear todos os temas (incluindo testar o Pretinho);
- simular Sem Anúncios ligado/desligado e reembolsado;
- simular Premium: mensal, anual, teste grátis, grace period, account hold, cancelado ativo;
- simular renovação de ciclo (bônus idempotente);
- simular **confirmação do 1º ciclo pago** (promoção provisório → permanente);
- simular **fim do teste grátis sem cobrança**;
- simular **reembolso do 1º pagamento** e de ciclo posterior, inclusive com saldo já gasto;
- simular **expiração após ciclo pago**;
- forçar interstitial e rewarded de teste; simular falha de anúncio;
- avançar a data (Desafio Diário, sequência, missões);
- adicionar/remover Selos de Patinhas e simular 25%, 50%, 60% e 100%;
- simular jogador que começa no meio do mês;
- pular para qualquer mês de **Nov/26 a Out/27** e ver as figurinhas normal e brilhante;
- simular mês sem figurinha cadastrada (ex.: Nov/27);
- simular manipulação de relógio;
- desbloquear todas as figurinhas para revisar o Álbum;
- resetar todo o progresso.

## D5. Proibições

- ❌ Anúncios por tempo ou durante a partida.
- ❌ Rewarded obrigatório.
- ❌ Botões enganosos, fechar escondido, contagem regressiva falsa.
- ❌ Dificuldade artificial para vender vidas.
- ❌ Temas que deem vantagem no jogo.
- ❌ IDs reais de anúncios/compras durante o desenvolvimento.
- ❌ Valores de economia, produtos, missões ou figurinhas fora da configuração centralizada.
- ❌ Remover funcionalidades sem avisar.
- ❌ Retirar temas, saldos ou conquistas **permanentes** — inclusive quando o Premium expira.
- ❌ Tornar permanente qualquer ganho do Premium antes do 1º ciclo pago e não reembolsado.
- ❌ Saldo negativo, dívida ou bloqueio do jogo após reversão.
- ❌ Reversões ou bônus de ciclo aplicados em duplicidade.
- ❌ Termos acusatórios ("má-fé", "fraude", "abuso", "punição") em qualquer texto ao jogador.
- ❌ Esconder preço, período, renovação automática ou forma de cancelar.
- ❌ Telas consultando o billing diretamente (sempre via `EntitlementManager`).
- ❌ Vender patinhas, figurinhas ou "proteção de patinhas", ou concedê-las por anúncio ou Starter Pack.
- ❌ Dar ao Premium qualquer vantagem em missões, patinhas ou figurinhas.
- ❌ Revogar figurinhas ou recompensas do Álbum por qualquer motivo.
- ❌ Reproduzir fotos ou personagens de memes existentes nas figurinhas.
- ❌ Criar figurinhas além de Out/2027 sem minha definição.
- ❌ Mensagens de culpa por missão ou mês perdido.
- ❌ Concluir qualquer fase sem executar o bloco **"🐾 Figurinhas nesta fase"**.
- ❌ Texto visível ao usuário hardcoded ou em apenas um idioma.

## D6. Comece agora

1. Leia este documento inteiro.
2. Execute a **Fase 0** (diagnóstico, sem alterar código).
3. Crie o `PROGRESSO.md`.
4. Apresente relatório, arquitetura, simulação da economia, preços sugeridos, plano das figurinhas (assets, data confiável e cronograma até Nov/2026) e roadmap.
5. **Aguarde minha aprovação** antes de iniciar a Fase 1.
