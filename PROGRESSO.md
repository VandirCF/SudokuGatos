# PROGRESSO — Sudoku Gatos

Fonte da verdade: `Novo_Modelo_Sudoku para gatos.md` (plano mestre v3).
Última atualização: 2026-10-22.

## Checklist de fases

- [x] **Fase 0 — Diagnóstico** (relatório abaixo; aguardando aprovação)
- [ ] Fase 1 — Sistema de temas e migração do "Robôs" (+ dados das 12 figurinhas, `TimeGuard`)
- [ ] Fase 2 — Núcleo: vidas, Sachês, fim de partida
- [ ] Fase 3 — Anúncios por evento (AdMob)
- [ ] Fase 4 — Loja Gatil e Sachês Dourados
- [ ] Fase 5 — Sem Anúncios, Premium, épicos e Pretinho
- [ ] Fase 6 — Retenção: Desafio Diário, missões, patinhas, figurinhas, Álbum
- [ ] Fase 7 — Analytics, Remote Config, Starter Pack

Branches: `robot-sudoku-tema` (tema de teste), `fase-0-diagnostico` (este relatório). Uma branch por fase a partir daqui.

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
| applicationId | `com.kaajjo.libresudoku` (do upstream), versionCode 22 |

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

Pacotes novos sob `com.kaajjo.libresudoku` (a mudança de `applicationId` pode ser separada do `namespace`):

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
| Tema Gateiro Especial | 250 ✨ | Equivale ao pacote pequeno |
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
- Plano publicado no GitHub na branch `fase-0-diagnostico`.
- Nenhum código alterado na Fase 0.

## 9. Perguntas abertas (preciso da sua resposta para a Fase 1)
1. **Regra de figurinhas antes do lançamento** ("Antes da sua chegada") — confirma?
2. **`theme_price_gateiro_sachets`**: 850 (calibrado) ou manter 1.200?
3. **Tema Robô:** manter como tema de debug ou remover? (o guia manda perguntar antes de remover)
4. **Novo `applicationId`** (ex.: `br.com.<seunome>.sudokugatos`) — qual usar?
5. **Nome do app** na loja: "Sudoku Gatos"?
6. **Arte final das figurinhas:** ilustrador, ferramenta de IA ou só placeholders por enquanto?

## 10. Riscos conhecidos
- **Licença GPL-3.0:** o app derivado deve permanecer GPL-3.0 com código-fonte disponível; combinar com SDKs proprietários (AdMob, Billing, Firebase) é uma zona cinzenta e exige revisão jurídica antes da publicação. Manter o repositório público e os avisos de licença/autoria do upstream.
- Reativar `INTERNET` muda a política de privacidade e exige formulário de Data Safety e consentimento UMP.
- Backup/restauração pode burlar a economia (ver diagnóstico).
- Primeira figurinha (Nov/26) provavelmente será perdida pelo calendário (ver seção 7).
- **Aviso:** a Coleção 2 precisa estar cadastrada antes de **Nov/2027**.
