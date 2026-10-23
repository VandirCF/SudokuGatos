# PROGRESSO — Sudoku Gatos

Fonte da verdade: `Novo_Modelo_Sudoku para gatos.md` (plano mestre v3).
Última atualização: 2026-10-23 (plano concluído; preparação para publicação em `CHECKLIST_PUBLICACAO.md`).

## Checklist de fases

- [x] **Fase 0 — Diagnóstico** (aprovada em 22/10/2026)
- [x] **Fase 1 — Sistema de temas e migração do "Robôs"** (+ dados das 12 figurinhas, `TimeGuard`) — **aprovada** (ver "Relatório da Fase 1")
- [x] **Fase 2 — Núcleo: vidas, Sachês, fim de partida** — **aprovada** (ver "Relatório da Fase 2")
- [x] **Ajuste — idiomas (pt-BR/es/en) e atalho de temas** — **aprovado** (branch `ajuste-idiomas-e-atalho-tema`; ver "Relatório do ajuste")
- [x] **Fase 3 — Anúncios por evento (AdMob)** — **aprovada** (ver "Relatório da Fase 3"; refeita sobre o ajuste de idiomas)
- [x] **Fase 4 — Loja Gatil e Sachês Dourados** — **aprovada**
- [x] **Fase 5 — Sem Anúncios, Premium, épicos e Pretinho** — **aprovada**
- [x] **Fase 6 — Retenção: Desafio Diário, missões, patinhas, figurinhas, Álbum** — **aprovada**
- [x] **Fase 7 — Analytics, Remote Config, Starter Pack** — **aprovada** (plano concluído)

Branches (em cadeia, cada uma a partir da anterior): `robot-sudoku-tema` → `fase-0-diagnostico` → `fase-1-sistema-de-temas` → `fase-2-nucleo` → `ajuste-idiomas-e-atalho-tema` → `fase-3-anuncios` → `fase-4-gatil` → `fase-5-premium` → `fase-6-retencao` → `fase-7-analytics` → `preparacao-publicacao` → `arte-figurinhas`. Nada foi mesclado na `main` ainda.

---

## 1. Diagnóstico técnico

| Item | Situação |
|---|---|
| Base | Fork de LibreSudoku (kaajjo), **GPL-3.0** |
| Linguagem / UI | Kotlin 2.0.21, Jetpack Compose + Material3, `materialkolor` (tema dinâmico por cor-semente) |
| Build | Gradle 8.9, AGP 8.6.1, **JDK 17** obrigatório, compileSdk/targetSdk 35, minSdk 26 |
| DI / navegação | Hilt, `compose-destinations`, WorkManager (já presente) |
| Persistência | **Room v7** (boards, saved_games, records, folders) + **DataStore** (configurações e tema) |
| Telas | Home, Game, Histórico, Estatísticas, Pastas/Explorar, Criar/Editar, Importar, Aprender, Onboarding, Backup, Configurações (aparência, tema do tabuleiro, jogabilidade, assistência, idioma, avançado), Sobre |
| Idiomas | ~30 locales; novas strings precisam de EN + pt-BR no mínimo |
| Anúncios / Billing / Analytics / Backend | **Nenhum** |
| Permissões | `INTERNET` foi **removida** no upstream (commit d7b2324) |
| applicationId | `com.vandircavalheiro.sudokugatos` (do upstream), versionCode 22 |

### Onde está o tema "Robôs" (a migrar na Fase 1)
- `ui/components/BrushedMetal.kt` (paleta, textura, parafusos, `MetalPanel`)
- `ui/home/HomeScreen.kt` (usa o metal e `R.drawable.robot_logo`)
- `res/drawable`: `robot_logo`, `ic_launcher_background_steel`, `ic_launcher_foreground`, `ic_launcher_monochrome`
- `strings.xml` (en, pt, pt-BR, fr): `app_name`, `home_welcome`, `home_label_*`
- `core/PreferencesConstants.kt`, `data/datastore/ThemeSettingsManager.kt`, `MainActivity.kt` (cor-semente `0xFF78909C`, dynamic colors desligado)
- Fora disso quase não há cores hardcoded (apenas 2 `Color(0x…)` no restante do código).

### O que já existe e pode ser reaproveitado
- **Tema:** `DynamicMaterialTheme` + tela "Tema do tabuleiro" (`ui/settings/boardtheme`) → base natural para `ThemeDefinition`/`ThemeManager`.
- **Vidas:** `mistakesLimit` e `MISTAKES_LIMIT = 3` já existem, hoje como opção (padrão desligado). Viram as 3 vidas.
- **Dicas, estatísticas, recordes:** já existem (tabela `Record`, tela de estatísticas) → base do `StatsManager`.
- **Backup/restauração:** existe. **Risco:** restaurar backup antigo pode "reviver" saldo de Sachês. Decidir na Fase 2 se economia/figurinhas entram no backup (e com assinatura).
- **Desafio Diário / sequência:** não existe; será novo (Fase 6).

### Dívidas técnicas que afetam o plano
1. `GameViewModel` concentra a lógica do jogo e o estado de UI; o princípio D1 (jogo só emite eventos) exige extrair eventos (`onGameCompleted`, `onMistake`, `onGameAbandoned`) sem reescrever o jogo.
2. Sem `INTERNET`: AdMob, Billing, Firebase, hora de rede e download de assets exigem reativá-la.
3. `applicationId` do upstream não pode ser publicado; precisa de ID próprio **antes** do primeiro upload ao Play Console (não dá para trocar depois).
4. Muitos locales: strings novas ficam sem tradução nos demais (cai no inglês); aceitável no início.

---

## 2. Arquitetura alvo (adaptada)

Pacotes novos sob `com.vandircavalheiro.sudokugatos` (a mudança de `applicationId` pode ser separada do `namespace`):

```
domain/game/      GameEvents (eventos emitidos pelo GameViewModel)
theme/            ThemeDefinition, ThemeCatalog, ThemeManager, CollectionManager
economy/          EconomyManager, LivesManager, RewardManager
ads/              AdManager (Fase 3)
billing/          PurchaseManager, EntitlementManager (Fases 4–5)
retention/        DailyChallengeManager, MissionManager, PawSealManager,
                  StickerManager, AchievementManager, StatsManager
core/time/        TimeGuard
config/           GameConfig (+ RemoteConfigManager na Fase 7)
analytics/        AnalyticsManager (interface; sem dados pessoais)
debug/            Menu de debug (apenas buildType debug)
```

- Persistência nova em **Room** (saldos com `source`/`provisional`/`grantedAt`, patinhas, figurinhas) com checksum; preferências leves no DataStore.
- Hilt provê os managers; telas nunca falam com billing (só via `EntitlementManager`).
- O menu de debug fica em `src/debug` para nunca ir ao release.

---

## 3. Simulação de economia (1 semana, jogador típico)

Premissas: 3,5 partidas médias/dia, bônus de vidas médio +10%, Desafio Diário diário (difícil), 2 missões/dia, 1 rewarded/dia (dobra uma partida), gasto médio de 0,5 vida e 0,5 dica por dia.

| Fonte / sumidouro (por dia) | Sachês |
|---|---|
| 3,5 partidas × (20 × 1,10) | +77 |
| Desafio Diário (35 × 1,10) | +38 |
| 2 missões × 15 | +30 |
| Sequência (média) | +10 |
| Marcos mensais (450/30) | +15 |
| Rewarded opcional (dobrar 1 partida) | +22 |
| **Bruto** | **≈ +192** |
| 0,5 vida × 100 | −50 |
| 0,5 dica × 50 | −25 |
| **Líquido** | **≈ +117/dia → ≈ 820 em 7 dias** |

**Conclusão:** com os custos de D2 (vida 100, dica 50), um tema Gateiro em ~7 dias custa **≈ 850 Sachês**, não 1.200 (1.200 levaria ~10 dias). Sugestão: `theme_price_gateiro_sachets = 850`. Valores de missão (15) e marcos são chutes iniciais e serão recalibrados com dados reais (Fase 7). **Decisão pendente sua.**

## 4. Preços sugeridos (BRL — você configura no Play Console)

| Produto | Sugestão | Justificativa |
|---|---|---|
| Sachês Dourados pequeno | 250 ✨ — R$ 4,99 | Preço de entrada; ≈ 1 tema Especial |
| Sachês Dourados médio (destaque) | 700 ✨ — R$ 12,99 | ~7% mais ✨ por real que o pequeno |
| Sachês Dourados grande | 1.600 ✨ — R$ 27,99 | ~14% mais ✨ por real |
| Tema Gateiro Especial | 350 ✨ (era 250) | Decisão do autor: acima do pacote pequeno |
| Tema Gateiro Épico (Bengal e Nala) | 500 ✨, ou incluído no Premium | Decisão do autor; todos os 4 temas em ✨ somam 1.700, então o pacote grande (1.600) deixa faltar um pouco |
| Sem Anúncios (único) | R$ 14,99 | ~1,5 mês do Premium mensal; compra de impulso |
| Premium mensal | R$ 9,90 | Referência |
| Premium anual | R$ 69,90 (≈ R$ 5,83/mês) | ≈ 7 meses do mensal, ~41% de desconto; 7 dias grátis |
| Bônus de ✨ por ciclo | mensal 50 ✨ / anual 700 ✨ | Reforça o anual sem inflar a economia |

Preços de teste/regionais: o Play converte automaticamente; revisar após testes fechados.

---

## 5. Backend: necessário?

- **Início (Fases 1–5): não.** Billing client-side + `EntitlementManager` cobre compra, restauração, acknowledge e estados da assinatura.
- **Limitação sem backend:** não há acesso à *Voided Purchases API* nem à *Developer API*; reembolsos são detectados pelo desaparecimento/estado da compra ao abrir o app (menos preciso), e a data confiável fica limitada ao relógio + horário de rede.
- **Recomendação:** começar sem backend e, na Fase 5, avaliar Firebase (Cloud Functions + RTDN) só para reversão/estado de assinatura e hora do servidor. Custo: complexidade e LGPD; benefício: reversão confiável e menos fraude.

## 6. Plano das figurinhas (24 assets)

- **Formato:** WebP, 1024×1024 (normal e brilhante), ≈ 60–150 KB cada → **≈ 2–4 MB** no AAB. Cabe no app; download sob demanda só vale para coleções futuras (exige `INTERNET`).
- **Fluxo de arte (proposta mista):** Fase 1 gera **placeholders** vetoriais coerentes (normal ≠ brilhante) + `FIGURINHAS_BRIEFING.md`; a arte final vem de um ilustrador ou ferramenta de geração aprovada por você, com **mesmo estilo nas 24**. Nunca reproduzir memes existentes.
- **Fonte de data (`TimeGuard`):** relógio local + âncora monotônica (`elapsedRealtime`) + sincronização com hora de rede quando houver internet; salto de data suspeito → não conceder as patinhas do dia e registrar evento, sem acusação.
- **Onde ficam:** card de progresso na Home (entre cabeçalho e seletores), **Álbum** como destino novo acessível da Home e do Gatil, cerimônias como diálogo em tela cheia.
- **Notificações locais / animações:** suportadas (WorkManager já presente; Compose anima). Exige permissão `POST_NOTIFICATIONS` (Android 13+).

## 7. Cronograma e prazo de Nov/2026

Hoje é **22/10/2026**: faltam ~10 dias para a figurinha "Nova Casa" (Nov/26). O sistema completo (Fase 6) **não ficará pronto antes de 1º/11**.

Estimativa (a validar): Fase 1 ≈ 1–2 sem · Fase 2 ≈ 1–2 sem · Fase 3 ≈ 1 sem · Fase 4 ≈ 2 sem · Fase 5 ≈ 2–3 sem · Fase 6 ≈ 3–4 sem · Fase 7 ≈ 1–2 sem.

**Regra proposta (conforme o guia):** a primeira figurinha ativa é a do **mês do lançamento**; meses anteriores aparecem no Álbum como **"Antes da sua chegada"**. Os 12 espaços de Nov/26–Out/27 permanecem cadastrados.

**Atenção Play Store:** contas pessoais novas precisam de **teste fechado com ≥ 12 testadores por 14 dias** antes da produção (verificar a política vigente no Play Console). Isso entra no cronograma.

---

## 8. Decisões tomadas
- Plano publicado no GitHub; Fase 0 sem alteração de código.
- **Figurinhas antes do lançamento:** vale a regra "Antes da sua chegada" (meses anteriores ao lançamento aparecem no Álbum assim, não como espaço perdido). Implementação na Fase 6.
- **Tema Robô removido por completo** (código `BrushedMetal.kt`, `robot_logo`, ícones, textos, cor-semente de aço).
- **Nome do app:** "Sudoku para Gatos" (provisório; `app_name` em `strings.xml`).
- **Arte das figurinhas:** placeholders vetoriais por enquanto; arte final depois (ver `FIGURINHAS_BRIEFING.md`).
- **`applicationId` = `com.vandircavalheiro.sudokugatos`.** O pedido veio escrito `ccom.vandircavalheiro…`, tratado como erro de digitação de `com.` (**confirmar**; trocar depois do primeiro upload ao Play Console não é possível).
- **`namespace`/pacote do código mantido** (`com.vandircavalheiro.sudokugatos`): é invisível ao jogador e à Play Store (só o `applicationId` conta). Renomear tocaria ~200 arquivos, geraria ruído no histórico e dificultaria trazer correções futuras do projeto original (GPL). Pode ser feito depois, isoladamente, com baixo risco. O `applicationId` antigo não aparece mais em manifest, build, recursos ou arquivos de configuração (o `app/release/output-metadata.json`, artefato de build que o citava, foi removido do Git). Não há Firebase/AdMob ainda.
- **Appearance:** removidos Material You, cores-semente e estilo de paleta, substituídos pelo seletor de temas de gato. Os campos antigos continuam no `ThemeSettingsManager`/backup apenas por compatibilidade (inativos). Modo escuro e "preto puro" continuam.
- Menu de debug: tela dentro do app, visível só quando `BuildConfig.DEBUG` (o código ainda é compilado no release; separar em `src/debug` fica como melhoria).
- Campos de tema do guia (ícones de vida/Sachê, sons, efeito de vitória) ficam para as fases que os usam (2 e 5), para não criar código morto.
- `.claude/settings.json` criado com permissões de leitura (`update_plan`, `wrap_up`, `context7 query-docs`).

## 9. Pendências de decisão
1. **Preço do tema Gateiro** — decisão depende de pesquisa de mercado. Hoje é `GameConfig.THEME_PRICE_GATEIRO_SACHETS = 850` (**valor provisório de desenvolvimento**, calibrado pela simulação da seção 3); Especial = 250 ✨ também provisório. Sem esse número não fecho a economia final (Fase 2).
2. **Confirmar o `applicationId`** (ver acima).
3. **Nome definitivo da loja** (hoje "Sudoku para Gatos").
4. **Arte final das figurinhas** (ilustrador/ferramenta) — antes da Fase 6.

## 9.8 Relatório da Fase 7 — Analytics, Remote Config e Starter Pack

> ⏰ **Calendário:** a Coleção 1 termina em **Out/2027**. O app já avisa (log e evento `collection_calendar_alert`) a partir de **1º/Set/2027** (60 dias). A Coleção 2 precisa estar cadastrada **antes de Nov/2027**: siga o `COLECAO_2_GUIA.md`.

**Entregue (branch `fase-7-analytics`):**
- **`AnalyticsManager`** (pacote `analytics`): camada abstrata com **todos os eventos de D3** (`AnalyticsEvent`, ids estáveis) mais `starter_pack_refunded`, `remote_config_applied` e `collection_calendar_alert`. Sem dados pessoais: só enumerações curtas (dificuldade, origem, plano, mês, mensagem) e contagens, com valores truncados em 40 caracteres. Backends plugáveis (`AnalyticsBackend`); hoje o padrão é o **log local** (`Log.i("Analytics")`), porque não há projeto de analytics configurado. O jogador pode desligar em Configurações → Outro → "Estatísticas anônimas" (padrão ligado). O acesso é pelo ponto único `Analytics.track(...)`, instalado na inicialização do app, e `AnalyticsCoordinator` traduz os eventos do jogo e os lançamentos da economia.
- **Instrumentação:** jogo (iniciado, concluído, abandonado, vida perdida e recuperada com a origem), anúncios (rewarded oferecido, iniciado, concluído e falho; interstitial elegível, exibido e pulado com o motivo), economia (Sachês ganhos e gastos, Sachês Dourados comprados e gastos), temas (pré-visualizado, desbloqueado, selecionado, coleção completa), produtos (Sem Anúncios, Premium em todas as transições, reversão, Starter Pack), retenção (desafio, sequência, proteção, missão, conquista) e **todos os eventos de patinhas e figurinhas** (`paw_seal_earned`, `monthly_milestone_reached` 25/50/60/100, `sticker_earned` normal e brilhante, `sticker_month_missed`, `album_viewed`, `sticker_shared`, `album_reward_unlocked`, `sticker_missing_for_month`, `suspicious_date_change`).
- **Remote Config** (pacote `config`): `GameSettings` guarda os valores em uso, com os padrões vindos do `GameConfig`. Um JSON parcial muda só o que informa. Cobre limiar da figurinha (`stickerThreshold`) e do brilhante, dias mínimos, pool de missões, recompensas (missão, marcos 25/50/60/100, Álbum, sequência, proteção), notificações por semana, frequência do comparativo Premium, o **Starter Pack** e o **cadastro de coleções de figurinhas**. Tudo é **validado por inteiro** (faixas, missões conhecidas, nome e descrição em pt, es e en, meses sem conflito, https): configuração inválida é recusada e a anterior continua. A última configuração válida fica no aparelho e é buscada de novo a cada 12 h. A **fonte** é plugável (`RemoteConfigSource`): vem uma fonte HTTP (`-PremoteConfigUrl=https://...`); o **Firebase Remote Config** entra implementando a mesma interface (nenhum projeto Firebase foi criado, pois exigiria o `google-services.json` real). Os demais parâmetros da economia (preços de tema, anúncios, vidas) continuam locais e podem migrar pelo mesmo padrão.
- **Coleções por configuração e download sob demanda:** uma coleção nova aparece no Álbum **sem alterar código** (verificado no emulador com a "Coleção de teste" e coberto por teste). As figurinhas seguem as mesmas regras de patinhas; os textos vêm por idioma e as imagens (PNG, https, limite de 2 MB, tempo limite) são baixadas na primeira vez e guardadas; falha de rede nunca derruba o app. Coleções cadastradas **não** têm recompensas do Álbum (só a Coleção 1).
- **Alerta de calendário:** ao abrir o app, se faltarem 60 dias ou menos para o fim da última coleção (embutida ou por configuração), registra log e evento uma vez por dia. Também registra `sticker_month_missed` (uma vez por mês, sem mensagem ao jogador).
- **Starter Pack** (`billing/StarterPackManager`, produto `starter_pack`): oferta única para jogadores novos. Conteúdo **proposto:** **Sem Anúncios permanente + 600 Sachês + 150 Sachês Dourados + o tema Gato Branco**, a **R$ 19,99** (compra única, sem assinatura). **Momento:** depois de **5 partidas concluídas**, como card na Home enquanto vale e diálogo aberto no máximo **1 vez por dia e 3 no total**; a oferta dura **7 dias a partir da primeira exibição** (prazo real, sem contagem regressiva falsa) e some ao comprar, para quem já tem Sem Anúncios ou Premium e depois do prazo. "Agora não" sempre visível. Entrega idempotente pelo token da compra. **Sem conteúdo de origem Premium** (nenhum item provisório). **Nunca inclui patinhas ou figurinhas** (teste automatizado). Reembolso: o Sem Anúncios acaba (se não houver outro), Sachês e Sachês Dourados do pacote voltam só até o saldo (nunca negativo, idempotente) e o tema fica com o jogador (na dúvida, favorece o jogador).
- **Debug:** seção "Config remota, Starter Pack e analytics" (coleção de teste, configuração inválida, voltar ao local, liberar a oferta, comprar e reembolsar o Starter, últimos eventos).
- Textos em pt-BR, es e en (`strings_starter.xml`).

**Painel de analytics proposto (figurinhas):** (1) funil mensal: % de jogadores ativos no mês que passam de 25, 50, 60 e 100% (`monthly_milestone_reached` por `month`); (2) dia médio do mês em que a figurinha normal e a brilhante são conquistadas (`sticker_earned` com a data do evento); (3) retenção D7 e D30 de quem conquistou a figurinha do mês contra quem não conquistou; (4) compartilhamentos (`sticker_shared` por mês e por tipo) e visitas ao Álbum (`album_viewed`); (5) meses sem figurinha cadastrada (`sticker_missing_for_month`) e meses perdidos (`sticker_month_missed`); (6) alerta de calendário (`collection_calendar_alert`). Montar no Firebase/BigQuery ou no serviço escolhido, assim que houver projeto.

**Preço do Starter Pack (BRL; você configura no Play Console, não configurei nada):** produto in-app **não consumível** `starter_pack` a **R$ 19,99**. Justificativa: junta Sem Anúncios (R$ 14,99 sozinho) com um tema Gateiro e as moedas por pouco mais que o Sem Anúncios, para ser a primeira compra de baixo atrito. Ajuste o preço e o conteúdo pelo Remote Config (`starterPack`) ou pelo Play Console.

**Testes:** 390 testes, 0 falhas (novos: `AnalyticsTest`, `RemoteConfigTest`, `StarterPackTest`). Verificado no emulador: configuração remota aplicada pelo debug e a coleção de teste aparecendo no Álbum sem alterar código.

**Limitações e decisões:**
- Sem projeto de analytics ou Firebase configurado, os eventos vão só para o log local; trocar o backend é implementar `AnalyticsBackend`. Em regiões com consentimento obrigatório, o backend remoto deve respeitar o consentimento (UMP) antes de enviar.
- Sem endereço de configuração (`remoteConfigUrl`), nada é baixado: o app usa os valores locais. A busca da configuração e o download das imagens não foram exercitados contra um servidor real.
- A moldura "Ano 1" e as recompensas do Álbum valem só para a Coleção 1; a Coleção 2 precisa de recompensas definidas por você.
- O `PlayAccessProvider` do Starter Pack segue a mesma limitação das Fases 4 e 5: não foi exercitado em aparelho com a loja.
- Fora do escopo desta fase e ainda abertos: criar os produtos e preços na Play Console (`golden_*`, `no_ads`, `premium`, `starter_pack`), arte final das 24 figurinhas, projeto de analytics e servidor para a Google Play Developer API (reembolso de assinatura sem servidor é inferido).

**Plano concluído:** as Fases 0 a 7 estão entregues. Próximos passos sugeridos: Play Console (produtos, ofertas, testadores de licença), projeto Firebase (analytics e Remote Config), arte final das figurinhas, Coleção 2 até Out/2027 e a verificação de assinaturas em servidor.

## 9.7 Relatório da Fase 6 — Retenção: Desafio Diário, missões, Patinhas, Figurinhas, Álbum, conquistas e estatísticas

> ⚠️ **Aviso:** a **Coleção 2** de figurinhas precisa estar cadastrada (dados + assets, nome e descrição nos 3 idiomas) **antes de Nov/2027**. Sem ela, o app não quebra: as patinhas continuam, o mês mostra "figurinha em breve" e os 60% concedem Sachês (evento registrado em log; analytics na Fase 7).

**Entregue (branch `fase-6-retencao`), pacote `retention/`:**
- **`DailyChallengeManager`:** um Sudoku 9x9 por dia gerado pela **semente da data** (o mesmo dia gera o mesmo tabuleiro com o mesmo código; teste automatizado compara com uma geração independente). Dificuldade por dia da semana (`GameConfig.DAILY_DIFFICULTIES`). O tabuleiro do dia fica guardado, então reabrir o app não gera outro. **Sequência 🔥** com prêmios em 1, 3, 7 e 30 dias (idempotentes) e **proteção de sequência** (150 Sachês ou 10 Sachês Dourados, máximo 2; mantém a sequência se faltar 1 dia). Perder um dia nunca zera o resto do progresso; a maior sequência é mantida.
- **`MissionManager`:** 2 missões por dia. Missão 1 = Desafio Diário; missão 2 sorteada do pool configurável (sem repetir a do dia anterior, repetível pela data). Cada missão concede **Sachês + 1 Selo de Patinha**, no máximo 1 por missão e dia. O anúncio recompensado dobra **só os Sachês** (testado: a patinha não muda). Renovam à meia-noite local; missão não feita só fica sem marca.
- **`PawSealManager`:** metas do mês (`patinhas_possíveis = 2 × dias_elegíveis`; figurinha em 60% arredondando para cima; brilhante em 100%) com **meta proporcional para quem começa no meio do mês** e **mês de aquecimento** abaixo de 7 dias elegíveis (sem figurinha, mas com Sachês). Marcos de 25%, 50%, 60% e 100%, progresso zerado na virada do mês, concessão idempotente. **Proteção de data:** com o relógio do aparelho suspeito (`TimeGuard`) a patinha não é concedida e o fato é registrado em log, sem acusar o jogador.
- **`StickerManager` e Álbum:** estados Brilhante, Normal, Vazio (mês encerrado, sem cobrança), Mês atual (barra de patinhas) e Futuro ("?"); tela ampliada com nome, descrição, mês e data; **compartilhar** (imagem com a figurinha, o nome e o nome do jogo, via FileProvider); **recompensas do Álbum** (6 figurinhas → 300 Sachês; 12 → 500 Sachês + moldura "Ano 1" no tabuleiro + selo; 12 brilhantes → selo "Gateiro Lendário do Ano 1" e brilho na moldura), todas permanentes. Fallback "Em breve" para meses sem figurinha.
- **Cerimônias de revelação** (a silhueta vira a figurinha; a brilhante tem borda dourada e chuva de faíscas), da recompensa do Álbum e de conquista nova, uma por vez e nunca durante uma partida. **Lembretes opcionais** (desligados por padrão, desativáveis no Álbum): WorkManager às 19h, só quando faltam de 1 a 4 patinhas, no máximo 3 por semana, sem tom de culpa.
- **`AchievementManager`:** 13 conquistas com nomes temáticos (Primeiro Miau, 10 e 100 Sudokus, Patinhas Perfeitas, 10 Partidas Perfeitas, Gato Especialista, Sete Vidas, sequência de 30 dias, Colecionador, **Mestre do Gatil** derivada do Pretinho em tempo real, Primeira Figurinha, Primeira Brilhante, Álbum Completo — Ano 1). Tela Conquistas.
- **`StatsManager`:** partidas concluídas, taxa de conclusão, Partidas Perfeitas, sequência atual e maior, figurinhas, patinhas por mês e melhor/médio por dificuldade; **Premium:** gráfico de evolução do tempo médio por mês e histórico detalhado (sem Premium os dados continuam guardados e aparece um convite discreto).
- **Interface:** Home com o card do Desafio Diário (dificuldade, recompensa, sequência) e o resumo do mês (figurinha em silhueta, barra com marcos 25% / 50% / 60% 🎁 / 100% ✨, missões de hoje, dias restantes); "missões concluídas" na tela de resultado; Álbum e Conquistas no menu Mais; "Meu progresso" em Estatísticas.
- **`RetentionCoordinator`:** escuta os eventos do jogo (o jogo não conhece missões nem figurinhas) e aciona tudo de forma idempotente. Estado em DataStore (`RetentionState`); patinhas, figurinhas e recompensas do Álbum continuam no banco, assinadas.
- **Debug:** seção "Retenção" (concluir desafio, partida simulada, patinhas até 60% ou 100%, estado, zerar) e o "+30 dias" que já existia para avançar a data.
- Textos em pt-BR, es e en (`strings_retention.xml`, termos do glossário).

**Figurinhas nesta fase:** paridade total (as mesmas missões, patinhas, metas e figurinhas para Free, Sem Anúncios e Premium: nenhum caminho da retenção consulta direitos de compra); figurinhas e recompensas do Álbum não são afetadas por expiração, reembolso ou teste grátis do Premium (testes das Fases 5 e 6); nenhuma mensagem de culpa por missão ou mês perdido; nada se compra nem se ganha com anúncio (só os Sachês das missões dobram).

**Testes:** 354 testes, 0 falhas (novos: `RetentionRulesTest` e `RetentionFlowTest`, incluindo a **jornada Nov/26 → Out/27** com as 12 figurinhas normais e brilhantes e as 3 recompensas do Álbum). Verificado no emulador: card do Desafio Diário e do mês, abrir o desafio do dia, conclusão (sequência 🔥, 2 missões, patinhas e meta proporcional), Álbum, Conquistas, Estatísticas, cerimônia da figurinha normal e da brilhante, mês sem figurinha ("em breve").

**Como testar:** Mais → Configurações → Debug → "Retenção" (e "+30 dias" para virar o mês; a data de debug volta ao reiniciar o app).

**Arte das 24 figurinhas:** continuam **placeholders** de boa qualidade (mesmo estilo nas 24, para o Álbum já ficar coeso). A arte final depende de ilustrador; o briefing de cada uma está em `FIGURINHAS_BRIEFING.md` e basta trocar os arquivos mantendo os nomes (`sticker_c1_AAAA_MM_normal` e `_brilhante`).

**Limitações e decisões:**
- O Desafio Diário é o mesmo para todos **com o mesmo código**; o gerador tem um limite de tempo por tabuleiro que, em um aparelho muito lento, poderia gerar outro. Um servidor ou um tabuleiro pré-gerado por data resolveria; fica para a Fase 7 se for necessário.
- A proteção de data usa só o relógio ancorado do `TimeGuard`; a hora de rede/servidor (B9.9) entra na Fase 7.
- Recompensa opcional "prévia gratuita de um tema por 24h" (6.1) **não** implementada (é opcional; evita um terceiro estado de posse de tema).
- O pool da missão 2 ainda não adapta a dificuldade ao nível do jogador.
- Notificações e compartilhamento de imagem foram escritos e testados em lógica, mas a entrega real da notificação e a folha de compartilhamento não foram exercitadas no emulador.
- Analytics (evento de mês sem figurinha, relógio suspeito) por enquanto só em log; entram na Fase 7.

**Próximo passo:** aprovar a Fase 6 e abrir a Fase 7 (analytics, Remote Config, Starter Pack e `COLECAO_2_GUIA.md`).

## 9.6 Relatório da Fase 5 — Sem Anúncios, Premium e temas Épicos/Lendário

**Entregue (branch `fase-5-premium`):**
- **Camada de acesso** (`billing/`): `AccessBillingProvider` com `PlayAccessProvider` (Play Billing: `no_ads` não consumível e assinatura `premium` com base plans `premium-monthly` e `premium-yearly`, ofertas por tag `trial` e `noads-discount`) e `SimulatedAccessProvider` (modo de teste, padrão em debug; simula teste grátis, cobrança, renovação, cancelamento, carência, conta em espera, expiração e reembolsos). `RoutingAccessProvider` segue o mesmo seletor "simulado/Play real" da Fase 4.
- **`EntitlementManager`** (única fonte de verdade): `ownsNoAds`, `isPremiumActive`, `PremiumState` (tabela B4: NEVER_SUBSCRIBED, TRIAL, ACTIVE, GRACE_PERIOD, ON_HOLD, CANCELED_ACTIVE, EXPIRED, TRIAL_ENDED_UNPAID, REFUNDED), `adsRemoved = ownsNoAds || isPremiumActive`, mais `premiumProvisional`, plano e mensagem pendente. O estado é salvo (`EntitlementStore`), então o app abre offline com os anúncios certos.
- **`AccessManager`** (orquestra a loja): consulta ao abrir o app, ao voltar do segundo plano (`onStart`), após cada compra e em "Restaurar compras"; confirma (acknowledge) compras e assinaturas; concede épicos e bônus de Sachês Dourados por ciclo (idempotente por `premium_cycle:<token>:<n>`); promove a permanentes quando a 1ª cobrança confirmada completa **30 dias** sem reembolso (`PREMIUM_PROMOTION_DELAY_DAYS`, provisório); aplica expiração (B5) e reversão (B6).
- **Reversão (B6):** remove os épicos e o Pretinho dependente, debita os Sachês Dourados de bônus e a parcela de +25% (sempre até o saldo, nunca negativo, idempotente), troca o tema em uso pelo último tema possuído (ou Gato Laranja). Reembolso de ciclo posterior reverte só os ganhos daquele ciclo. Conta em espera suspende benefícios sem reverter nada. Sem Anúncios reembolsado: só os interstitials voltam. **Patinhas, figurinhas e recompensas do Álbum nunca são tocadas.**
- **Temas provisórios:** `ThemeManager` agora distingue permanentes e provisórios; o Pretinho é derivado dos temas 1 a 8 e é provisório se algum deles for.
- **Tela de planos** (`ui/premium/PlansScreen`): anual pré-selecionado, "Melhor opção", preço por mês, selo de 7 dias grátis (só anual e só para quem nunca assinou), data da 1ª cobrança após o teste, renovação automática, link para gerenciar/cancelar, Restaurar compras, botão de fechar sempre visível, sem contagem regressiva falsa, texto de transparência B7.1, informação e desconto para quem tem Sem Anúncios, e Sem Anúncios como compra única. **Não cita figurinhas como benefício.** Acessos: menu Mais, Gatil (cartão e botão "Ver planos" nos épicos).
- **Mensagens B7.2 a B7.5** (uma única vez, botão principal "Entendi", convite secundário): durante o teste (texto na tela do Premium e no detalhe do tema), fim do teste sem assinatura, reembolso (lista só o que voltou) e expiração (sem citar anúncios para quem tem Sem Anúncios). Selo "No teste grátis" nos épicos e coroa 👑 na Home.
- **Comparativo no fim da partida** (sem Premium, 1 a cada 3 partidas, `PREMIUM_COMPARISON_FREQUENCY`): "No Premium você receberia X 🐟 nesta partida (+25%) e ..." (variante com Sem Anúncios cita os gatos épicos). +25% só com Premium ativo; Sem Anúncios não dá +25% nem épicos.
- **Épicos e Pretinho:** gato animado (brilho dos olhos e faíscas no Bengal, Nala e Pretinho) no detalhe, na tela de resultado e na cerimônia; efeito de vitória exclusivo (chuva de faíscas na cor do tema); Pretinho com patinhas de vida âmbar brilhantes e olhos espiando sobre a moldura do tabuleiro. **Cerimônia de revelação** do Pretinho com a conquista "Mestre do Gatil" (aviso extra quando depende de gatos provisórios).
- **Debug:** seção "Premium e Sem Anúncios (simulado)" com todos os cenários, mais o deslocamento de data que já existia ("+30 dias") para promover ganhos.
- Textos em pt-BR, es e en (`strings_premium.xml`, termos do glossário).

**Figurinhas nesta fase:** paridade total (Free, Sem Anúncios e Premium com as mesmas missões, patinhas, metas e figurinhas); reversão e expiração ignoram `monthly_challenge` e `album_reward`; as mensagens B7.3 e B7.4 citam as figurinhas entre os itens mantidos; a tela de planos não as lista como benefício; teste automatizado: figurinha ganha durante o teste grátis permanece após o teste terminar sem cobrança.

**Testes:** 318 testes, 0 falhas (26 novos em `AccessManagerTest`). Verificado no emulador: planos, teste grátis, "No teste grátis", fim do teste sem cobrança (reversão), reembolso com a mensagem B7.4, cerimônia do Pretinho, Pretinho na Home e na partida.

**Preços propostos (BRL; você configura no Play Console, não configurei nada):**

| Produto | Preço | Justificativa |
|---|---|---|
| `no_ads` (única) | R$ 14,99 | cerca de 1,5 mês do Premium mensal; quem só quer parar os anúncios paga uma vez |
| `premium-monthly` | R$ 9,99/mês | referência, na faixa de apps casuais com assinatura |
| `premium-yearly` | R$ 69,99/ano (R$ 5,83/mês) | equivale a ~7 meses do mensal (≈ 42% de desconto), dentro da faixa 35–50% do plano |
| Oferta de apoiador (1ª assinatura, quem tem Sem Anúncios) | 20% (`NO_ADS_OWNER_PREMIUM_DISCOUNT`): R$ 7,99 (mensal) / R$ 55,99 (anual) | evita a sensação de pagar duas vezes |
| Bônus de Sachês Dourados por ciclo | 50 (mensal) / 700 (anual) | provisório, ver `GameConfig` |

**Como criar na Play Console:** produto in-app não consumível `no_ads`; assinatura `premium` com base plans `premium-monthly` (mensal, renovação automática) e `premium-yearly` (anual); oferta de introdução de 7 dias grátis no anual para novos clientes com a tag `trial`; oferta de desenvolvedor para quem tem `no_ads` com a tag `noads-discount`; ativar período de carência e conta em espera; (recomendado) notificações em tempo real do desenvolvedor para um servidor.

**Calendário de conteúdo Premium (B3.4, proposta):** um novo gato épico por trimestre (ex.: 1º tri/2027 Maine Coon, 2º tri Sphynx de gala, 3º tri Persa, 4º tri Siamês Sagrado); temas sazonais (Halloween em outubro, Natal em dezembro, Carnaval em fevereiro, Festa Junina em junho), liberados enquanto o Premium estiver ativo e permanentes depois do 1º mês pago; um desafio exclusivo por mês (sem vantagem em patinhas e figurinhas, que são iguais para todos). Novos temas entram pelo catálogo (`ThemeCatalog`), sem refatoração.

**Limitações e decisões:**
- Sem servidor, o Play Billing no aparelho não informa o base plan, o ciclo cobrado nem reembolsos: o plano e o teste grátis são lembrados no momento da compra e o resto é inferido pelo tempo desde a compra. Conta em espera não aparece nas compras do aparelho (o app a trata como assinatura encerrada). A detecção exata (reembolso de ciclo, conta em espera, Voided Purchases) exige a Google Play Developer API em um servidor — fora do escopo atual.
- Na dúvida sobre rastrear um item comprado com Sachês de origem Premium, o item é mantido (favorece o jogador). Hoje não há item comprado com esses Sachês que dependa do bônus, mas a regra fica registrada.
- Troca mensal → anual: o app orienta pelo botão "Gerenciar assinatura" da Google Play. A troca dentro do app (substituição com proration `WITH_TIME_PRORATION` na subida e `DEFERRED` na descida) ficou para quando houver validação no servidor.
- Estatísticas avançadas (visualização Premium) entram com a tela de estatísticas da Fase 6; o selo/coroa por ora é a 👑 na Home.
- O `PlayAccessProvider` real não foi exercitado em aparelho com a loja.
- Analytics da reversão (B6.4) entram na Fase 7.

**Próximo passo:** aprovar a Fase 5 e abrir a Fase 6 (retenção: Desafio Diário, missões, patinhas, figurinhas, Álbum, conquistas e estatísticas).

## 9.5 Relatório da Fase 4 — Gatil, Sachês Dourados e pré-visualização

**Entregue (branch `fase-4-gatil`):**
- **Compras de Sachês Dourados** (consumíveis): pacotes `golden_small/medium/large` = 250 / 700 / 1600 (provisório, em `GameConfig`), preços sugeridos **R$ 4,99 / 12,99 / 27,99** (configure no Play Console; o app mostra o preço da loja quando disponível e usa esses valores como reserva). O pacote médio vem destacado ("Melhor custo-benefício").
- **Camada de cobrança:** `BillingProvider` com `PlayBillingProvider` (Play Billing 7.1.1) e `SimulatedBillingProvider` (modo de teste, padrão em debug), escolhidos por `RoutingBillingProvider`. `PurchaseManager` credita uma única vez (chave idempotente por token), consome só depois de creditar, recupera compras pagas não consumidas ao abrir o app, trata pendente/cancelada/erro/estornada e mostra mensagens amigáveis.
- **Estorno:** retira no máximo o saldo existente (nunca fica negativo) e é idempotente.
- **Gatil** (`ui/gatil/`): saldos no topo, pacotes, grade de temas com selo de nível, estados (Em uso / Desbloqueado / preço em Sachês / preço em Sachês Dourados / Premium / Complete a coleção), diálogo de detalhes, confirmação antes de gastar, diálogo de saldo insuficiente (jogar mais ou anúncio recompensado de +30 Sachês), silhueta do Pretinho com "X/8 gatos adotados" e atalho para o Álbum (sem preço).
- **Pré-visualização:** tela cheia com o tema aplicado a um tabuleiro de exemplo; não grava nada e não desbloqueia.
- **Regras:** Gateiro só com Sachês; Especial só com Dourados; Épicos e Pretinho não são comprados. Compra de tema é idempotente e `reconcile()` libera tema pago e não liberado.
- **Vida com Sachês Dourados** no diálogo de fim de vidas (5 Dourados).
- **Álbum mínimo** (12 slots da coleção 1; completo na Fase 6).
- **Visual:** contorno fino nos gatos; Branco, Siamês, Frajola e Tricolor completos.
- **Debug:** seção "Compras (loja simulada)" (sucesso, pendente, cancelar, erro, aprovar, reembolsar, falha de consumo, recuperar, alternar Play real).
- Textos em pt-BR, es e en (`strings_gatil.xml`). A tela antiga `ui/themes` foi substituída pelo Gatil.

**Figurinhas nesta fase:** nenhum produto concede patinhas ou figurinhas; o atalho do Álbum não tem preço; a pré-visualização não altera dados; nenhuma tela de compra cita figurinhas como benefício pago (cobertos por testes).

**Testes:** 292 testes, 0 falhas (novos: `ThemeStoreTest`, `PurchaseManagerTest`, gasto idempotente, estorno, vida com Dourados). Verificado no emulador: compra simulada (+250), confirmação, saldo insuficiente, pré-visualização, adoção do Frajola com Dourados.

**Como testar:** Mais → Debug para escolher o resultado da compra; Home → Tema para abrir o Gatil.

**Para a loja real (você faz):** criar no Play Console os produtos consumíveis `golden_small`, `golden_medium`, `golden_large` com os preços acima e testadores de licença. O `PlayBillingProvider` real ainda não foi exercitado em aparelho com a loja.

**Limitações:** estorno só é detectado sem servidor quando o app recebe a atualização (sem a API de compras anuladas); Álbum é mínimo até a Fase 6; preços de temas e pacotes seguem provisórios.

**Próximo passo:** aprovar a Fase 4 e abrir a Fase 5 (Sem Anúncios, Premium, temas Épicos e Pretinho).

## 9.4 Relatório da Fase 3

**Branch:** `fase-3-anuncios` (sobre `ajuste-idiomas-e-atalho-tema`)

**Feito**
- **SDK e privacidade:** Google Mobile Ads (`play-services-ads` 23.6.0) com **IDs de teste** do AdMob em um único lugar (`manifestPlaceholders` e `GameConfig`); consentimento **UMP** (`ConsentManager`) antes de iniciar o SDK; item "Privacidade e anúncios" nas Configurações quando a região exige. A permissão de internet foi reativada.
- **`EntitlementManager`** (stub da Fase 5): `adsRemoved = ownsNoAds || isPremiumActive`, hoje sempre falso; o menu de debug simula "Sem Anúncios".
- **`AdManager`** com pré-carregamento de interstitial e rewarded, sem nunca travar a tela esperando anúncio. O interstitial só pode ser pedido por 3 eventos (`RESULT_NEW_GAME`, `RESULT_MENU`, `DAILY_CHALLENGE_EXIT`): não existe caminho para partida em andamento, pausa, abertura do app ou compra.
- **Política (`InterstitialPolicy`, testada):** nada com Sem Anúncios/Premium; carência de 3 partidas para novos jogadores; gatilho a cada **2 partidas concluídas** (o tempo nunca é gatilho); cooldown de 180 s só como trava; limites por sessão (4) e por dia (10); bloqueio por 90 s depois de revelação, compra ou rewarded; bloqueio total em telas protegidas (cerimônias e Álbum, via `ProtectedFromAds`/`AdGuard`). Contadores persistidos em DataStore.
- **Rewarded (sempre opcional, iniciado pelo jogador):** recuperar 1 vida, dobrar os Sachês da partida, ganhar 1 dica, Sachês na loja (API pronta; a tela é da Fase 4) e dobrar os Sachês de uma missão (API pronta; a tela é da Fase 6). A recompensa só é entregue quando o anúncio é concluído; qualquer falha mostra uma mensagem amigável e não afeta a partida. Limite diário de rewarded: 10.
- **Dobrar nunca concede patinhas:** `RewardManager.grantMissionDouble` só mexe em Sachês e o teste confirma que as patinhas ficam intactas.
- **Dicas passam a ter estoque** (sumidouro previsto em B1): cada dica da partida consome 1; estoque inicial único de 3; sem estoque abre um diálogo para comprar 1 por 50 Sachês ou ganhar 1 com anúncio. O botão de dica mostra o saldo.
- **Textos** de anúncios, dicas e privacidade nos 3 idiomas (termo "sugerencia" no espanhol, "Dica/Sugerencia/Hint" no glossário).
- **Debug:** tentar e forçar interstitial, rewarded de teste, simular falha, Sem Anúncios, cerimônia aberta, registrar revelação, estado dos contadores, zerar e apagar consentimento.
- **Testes:** 270 passam (novos: política, `AdManager` com provedor falso, dicas, recompensas de anúncio, fluxos de dica/vida/dobrar no `GameViewModel`).

**Como testar:** instalar o debug; Mais → Configurações → Debug → "Anúncios" (Forçar mostra o anúncio de teste do Google; Rewarded entrega a recompensa só ao concluir; depois do rewarded, "Tentar" retorna `RECENT_BLOCKING_EVENT`; "Cerimônia" + "Tentar" retorna `PROTECTED_SCREEN`).

**Verificado no emulador:** inicialização com UMP (região sem exigência de consentimento), interstitial e rewarded de teste reais exibidos e fechados, bloqueio após rewarded, bloqueio em tela protegida, selo de dicas na partida.
**Verificado só por testes automatizados:** carência, N partidas, cooldown, limites, rewarded sem conclusão, dobrar/recuperar vida/ganhar dica dentro da partida, "Sem Anúncios".
**Não verificado:** formulário UMP em região do EEE (exige configurar a mensagem no AdMob), build `release` com R8, aparelho real.

**Decisões e pendências**
- Valores **provisórios** em `GameConfig`: estoque inicial de dicas (3), Sachês do rewarded da loja (30), limites de interstitial por sessão/dia e de rewarded por dia, bloqueio de 90 s e carência de 3 partidas.
- **Mudança de comportamento:** as dicas antes eram ilimitadas e gratuitas (+30 s no tempo); agora consomem estoque. A dica avançada (explicações) continua gratuita.
- Antes de publicar: criar o app e as unidades no AdMob e trocar os IDs de teste; configurar a mensagem UMP e o `app-ads.txt`; declarar anúncios e coleta de dados no formulário de Data Safety da Play Console; confirmar que o app não é voltado a crianças (política de Famílias).
- A tela de resultado só dispara o interstitial em "Novo jogo" e "Menu"; fechar o resultado com o botão voltar não exibe anúncio.

**Próximo passo sugerido:** aprovar a Fase 3 e abrir a Fase 4 (Gatil, Sachês Dourados e pré-visualização de temas; Google Play Billing em modo de teste).

## 9.3 Relatório do ajuste: idiomas e atalho de temas

**Branch:** `ajuste-idiomas-e-atalho-tema` (a partir da Fase 2). A Fase 3 ficou pausada e será refeita em cima deste ajuste, com os textos novos nos 3 idiomas.

**Feito**
- **Estrutura de idiomas:** `values/` = português do Brasil (padrão), `values-en/` e `values-es/` completos. O português antigo (`values-pt`, `values-pt-rBR`) foi fundido no padrão, com **39 textos que faltavam traduzidos**; o espanhol ganhou **83** (9 do projeto original e 74 meus). Os 26 idiomas extras ficam no repositório, mas **fora do app** (`resourceConfigurations` = pt, es, en e o pseudo-locale de debug).
- **Glossário aplicado:** Pouches/Sobres/Sachês, Cattery/Gatería/Gatil, selos de nível curtos, nomes dos temas e das 12 figurinhas (nome e descrição) nos 3 idiomas. Resumos das configurações que citavam recursos removidos foram corrigidos. O app se chama "Sudoku para Gatos" (pt/es) e "Sudoku for Cats" (en), vindo de recurso de string.
- **Lógica de idioma (`LanguageManager`):** 3 idiomas; na primeira abertura usa o idioma do sistema se for pt, es ou en, senão inglês; o idioma escolhido é salvo (AppCompat + Android 13+) e a troca é imediata, sem fechar o app (abaixo do Android 13 a tela é recriada; a partida é salva). `locales_config.xml` lista só pt-BR, es e en.
- **Bandeiras:** 3 ícones vetoriais (BR, ES simplificada, GB) com toque de 48dp, descrição no idioma de destino, bandeira ativa com anel na cor do tema e as outras a 50%. Aparecem no canto superior direito da Home e na tela "Idioma" das Configurações (reduzida a 3 opções). Fade de 350 ms ao trocar.
- **Atalho de temas:** silhueta de gato original na cor primária do tema ativo + "Tema", no canto superior esquerdo da Home (saldos de Sachês desceram para a linha de baixo). Abre a nova tela **Temas** (grade com os 9 temas, estado e preço), preparada para virar o Gatil na Fase 4. Item "Temas" também no menu Mais.
- **Tela Sobre e crash:** removidos doações em cripto, Telegram, Weblate e links do projeto original; ficam GitHub do nosso projeto, créditos "Baseado no LibreSudoku (GPL-3.0), por kaajjo" e licenças. Texto do relatório de falha usa o nome do app. Rótulo "Importar sudoku" do manifest agora vem de recurso.
- **Home rolável:** corrigido corte do cartão e do botão Jogar em tela pequena com fonte grande.
- **Debug:** alternar PT/ES/EN e ligar o pseudo-locale `en-XA` (textos longos).
- **Proteções:** `InternationalizationTest` (mesmas chaves e mesmos parâmetros nos 3 idiomas, só 3 idiomas oferecidos, nenhum texto fixo no código fora do debug). 232 testes passam.
- **Documentos:** `GLOSSARIO_I18N.md` criado; regra de internacionalização acrescentada às "Regras de trabalho" (item 13) e às "Proibições" do plano mestre, mais a exigência de 3 idiomas nas figurinhas futuras e no `COLECAO_2_GUIA.md`.

**Como testar:** instalar o debug; tocar nas bandeiras da Home e conferir Home, barra inferior, Mais, Configurações, Temas e Sobre nos 3 idiomas; Mais → Configurações → Debug para o pseudo-locale; no emulador, `wm size 720x1280` e fonte 1,3 para testar telas pequenas.

**Verificado no emulador:** primeira abertura em inglês (sistema em inglês), troca imediata entre os 3 idiomas, persistência após reabrir, Home/Mais/Configurações/Idioma/Temas, pseudo-locale, tela pequena com fonte grande em espanhol.
**Não verificado:** Android abaixo do 13 (caminho com recriação da tela), trocar o idioma com uma partida aberta (a troca só existe na Home e em Configurações), Sobre e Aprender em todos os idiomas, aparelhos reais.

**Riscos e pendências**
- Os 22 textos da Fase 3 (anúncios, dicas, privacidade) precisam dos 3 idiomas quando ela for refeita.
- Cerca de 93 ícones ainda têm `contentDescription = null` (acessibilidade); não faz parte deste ajuste.
- Textos do português herdados do projeto original podem ter outras estranhezas (corrigi "Aprender", "Pastas", "Backup e restauração"); vale uma revisão geral antes da publicação.
- A listagem da loja (fastlane) ainda só tem en-US e fala do projeto original; localizar em pt-BR, es e en na publicação.
- O nome do app no ícone do celular segue o idioma do sistema, não o do app (limitação do Android).
- A arte placeholder do "Gato Branco" tem pouco contraste no cartão da tela Temas.

**Próximo passo sugerido:** aprovar o ajuste e retomar a Fase 3 sobre esta base.

## 9.2 Relatório da Fase 2

**Branch:** `fase-2-nucleo`

**Feito**
- `GameConfig` completo (D2): vidas, recompensas, temas, anúncios, produtos, missões/patinhas/figurinhas e sequência. Valores ainda sem decisão estão marcados `PROVISÓRIO`.
- **Vidas (`LivesManager`):** 3 por partida, sempre ativas, mostradas como patinhas na tela de jogo. O erro é "valor diferente da solução", independente de o destaque de erros estar ligado. Vidas restantes são derivadas de (erros, recuperações) e a coluna nova `life_recoveries` é persistida, então fechar o app não altera nada. Ao zerar, abre o diálogo: recuperar 1 vida com 100 Sachês (limite de 2 por partida), reiniciar ou encerrar. O botão voltar sai da partida e o diálogo reaparece ao retomar. Recuperar com anúncio (Fase 3) e com Sachês Dourados (Fase 4) ficam ocultos por enquanto.
- **Economia (`EconomyManager`):** livro-razão em Room com `source`, `provisional`, `relatedPurchaseToken`, `grantedAt`, chave de idempotência e assinatura SHA-256 de cada lançamento (lançamentos adulterados são ignorados). Ganho/gasto atômicos, saldo nunca negativo (testado com gastos concorrentes).
- **Recompensa (`RewardManager`):** fórmula de B1 (base × (1 + bônus de vidas), parcela Premium registrada à parte, dobrar multiplica o total). Concedida uma única vez por partida, no momento da conclusão. Partidas personalizadas/importadas não rendem Sachês; "Simple" conta como Fácil.
- **Tela de resultado:** tempo, dificuldade, erros, vidas, recorde pessoal, detalhamento dos Sachês, gato do tema, botões Receber/Novo jogo/Menu e espaço reservado para as missões da Fase 6. "Novo jogo" volta à Home e já inicia outra partida com a mesma dificuldade e tamanho. Saldos de 🐟 e ✨🐟 aparecem na Home.
- **Eventos do jogo (`GameEventBus`):** `Completed` (dificuldade, tipo, tempo, erros, vidas, dicas comuns e avançadas, partida perfeita, desafio diário, personalizada, data), `Mistake` e `Abandoned`. Cobrem todo o pool de missões da B9.1.
- **Figurinhas/patinhas:** tabelas `paw_seal`, `sticker_award` e `album_reward` com `source = monthly_challenge`/`album_reward`, nunca provisórias, idempotentes (1 patinha por dia e missão; brilhante substitui a normal) e assinadas. `StorageManager` expõe as operações; o menu de debug as exercita.
- Banco passou de v7 para v8 com `AutoMigration` (testado no emulador sobre um banco existente).
- Testes: 227 testes passam (novos: economia, recompensa, vidas, armazenamento, simulação; `GameViewModel` atualizado e ampliado).

**Simulação de economia (por dia, jogador típico)** — 3,5 partidas médias, mistura de vidas 50% três / 30% duas / 20% uma, Desafio Diário difícil, 2 missões, sequência e marcos médios, 1 rewarded dobrando uma partida, gastos de 0,5 vida e 0,5 dica:

| Item | Sachês/dia |
|---|---|
| Partidas médias (3,5) | +80,9 |
| Desafio Diário | +40,7 |
| Missões (2 × 15) | +30,0 |
| Sequência (média de 30 dias) | +13,7 |
| Marcos mensais | +15,0 |
| Rewarded opcional | +23,1 |
| **Bruto** | **+203,3** |
| Vidas (0,5 × 100) e dicas (0,5 × 50) | −75,0 |
| **Líquido** | **≈ +128/dia (≈ 898 em 7 dias)** |

Com o preço provisório de **850** o tema Gateiro sai em **6,6 dias**; com 1.200 sairia em 9,4 dias. Missões, marcos e sequência usam valores provisórios (Fase 6) e o teste `RewardAndSimulationTest` recalcula tudo a partir do `GameConfig`.

**Como testar:** instalar o debug; jogar e errar 3 vezes (diálogo de zero vidas); Mais → Configurações → Debug (adicionar Sachês, prévia da tela de resultado, patinhas, figurinha normal e brilhante, resumo).

**Verificado no emulador:** migração do banco, vidas, diálogo de zero vidas (restaurado ao reabrir), recuperar vida com Sachês, saldos na Home, debug de economia/patinhas/figurinhas, tela de resultado (por prévia).
**Não verificado:** completar uma partida inteira no aparelho (a conclusão é coberta por teste do ViewModel), botões "Reiniciar" e "Encerrar" do diálogo no aparelho, traduções fora de EN/pt.

**Decisões e avisos**
- O ajuste "Limite de erros" foi **removido** das configurações de jogo, pois as vidas agora são sempre ativas (a chave continua no armazenamento só por compatibilidade com backups). O destaque de erros continua opcional.
- A recompensa é concedida na conclusão (não ao tocar em "Receber"), para nunca se perder se o app fechar; o botão confirma e fecha. O "assistir e dobrar" da Fase 3 concederá a diferença.
- Backup/restauração **não** inclui economia nem figurinhas, para não permitir reviver saldos antigos; a consequência é que reinstalar perde esses dados até haver backend/Play Games.
- Custo de dica (50) está configurado mas **ainda não é cobrado**: depende do estoque de dicas, previsto com o rewarded da Fase 3. Hoje as dicas seguem gratuitas (+30 s), então o sumidouro "dicas" da simulação ainda não existe de fato.
- O botão "Desafio Diário" da tela de resultado entra na Fase 6.
- Observei uma vez uma partida reaberta já reiniciada logo após reinstalar o app com o diálogo aberto; não consegui reproduzir (provável toque no botão Reiniciar durante o teste automatizado). Vale conferir ao testar.

**Próximo passo sugerido:** aprovar a Fase 2 e abrir a Fase 3 (anúncios por evento, AdMob com IDs de teste). Isso exige reativar a permissão de internet e o consentimento UMP.

## 9.1 Relatório da Fase 1

**Branch:** `fase-1-sistema-de-temas`

**Feito**
- `ThemeDefinition`/`ThemePalette`/`CatLook`, `ThemeCatalog` com os **9 temas** (Laranja e Cinza completos; os outros 7 com paletas claro/escuro e gato próprio, bloqueados) e `ThemeManager` (tema ativo, possuídos, fallback, Pretinho derivado da posse dos temas 1–8).
- Tema aplicado em todo o app via `LibreSudokuTheme` (Material + cores do tabuleiro). Troca sem reiniciar; persiste.
- Home sem textura metálica: gato do tema, título, frase, seletores em cartão, botão Jogar grande.
- Seletor de temas em Aparência (bloqueados com cadeado). Ícone do app e logo: gato.
- `StickerDefinition`/`StickerCollection`/`StickerCatalog` com as **12 figurinhas** (Nov/26–Out/27), textos em EN e pt (`strings_cats.xml`), **24 placeholders** vetoriais (`drawable/sticker_c1_*`), `FIGURINHAS_BRIEFING.md`.
- `TimeGuard`: única fonte de data (âncora monotônica, mês/dia atual, meia-noite, detecção de relógio adulterado, deslocamento de debug, `anchorTo` para hora de rede futura).
- `GameConfig` mínimo (preços provisórios, tema padrão, constantes de figurinhas). Menu de debug (temas, 24 figurinhas, data).
- Testes: contraste ≥ 4,5:1 dos números/textos em todos os temas e modos, Pretinho, fallback, coleção Nov/26–Out/27, assets existentes, `TimeGuard`. Todos passam.

**Como testar:** instalar o debug; Mais → Configurações → Debug (desbloquear temas, ver 24 figurinhas, avançar data) e Aparência (trocar tema).

**Verificado no emulador:** Home laranja/cinza, troca de tema imediata, persistência após reabrir, figurinhas carregando por nome, debug.
**Não verificado:** telas de jogo e demais telas em todos os 9 temas e no modo escuro (só por contraste automatizado); `release` (R8).

**Riscos/observações**
- O restante do app ainda tem textos do projeto original (README, `fastlane/metadata`) citando LibreSudoku; limpar antes da publicação.
- Aviso: Coleção 2 precisa estar cadastrada antes de **Nov/2027**.

**Próximo passo sugerido:** aprovar a Fase 1 e abrir a Fase 2 (núcleo: vidas, Sachês, tela de resultado).

## 10. Riscos conhecidos
- **Licença GPL-3.0:** o app derivado deve permanecer GPL-3.0 com código-fonte disponível; combinar com SDKs proprietários (AdMob, Billing, Firebase) é uma zona cinzenta e exige revisão jurídica antes da publicação. Manter o repositório público e os avisos de licença/autoria do upstream.
- Reativar `INTERNET` muda a política de privacidade e exige formulário de Data Safety e consentimento UMP.
- Backup/restauração pode burlar a economia (ver diagnóstico).
- Primeira figurinha (Nov/26) provavelmente será perdida pelo calendário (ver seção 7).
- **Aviso:** a Coleção 2 precisa estar cadastrada antes de **Nov/2027**.
