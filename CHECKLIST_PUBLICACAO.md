# Checklist de publicação na Google Play — Sudoku para Gatos

Tudo o que falta para publicar, **em ordem**. Marque cada item quando concluir. Itens marcados com 🔎 mudam com frequência nas regras do Google: **confirme no Play Console** antes de agir.

Resumo do que já está pronto no app: ver `PROGRESSO.md`. Pacote do app: `com.vandircavalheiro.sudokugatos`. Versão inicial: `1.0.0` (versionCode 1).

---

## 0. Decisões que só você pode tomar (antes de tudo)

- [ ] **Público-alvo** (seção 6): recomendo declarar **13+** (e não "para crianças"), mas isso precisa ser **verdade** para o seu produto.
- [ ] **Nome na loja:** "Sudoku para Gatos" (o nome do app). Confirme que não infringe marcas.
- [ ] **Preços** (seção 4) e a decisão de lançar **sem servidor próprio** (seção 9, recomendação: sim).
- [ ] **Quem é o desenvolvedor** na loja: pessoa física ou empresa (muda os requisitos da conta, seção 1).

---

## 1. Conta de desenvolvedor e perfil de pagamentos

1. [ ] Criar a conta em <https://play.google.com/console> com uma conta Google dedicada ao app (não use a pessoal do dia a dia). Taxa única de **US$ 25**. 🔎
2. [ ] **Verificação de identidade:** documento oficial com foto e comprovante de endereço (pessoa física), telefone e e-mail de contato. Para **organização**, é exigido também o número D-U-N-S. Contas pessoais novas passam por verificação extra. 🔎
3. [ ] **Perfil de pagamentos** (necessário para vender compras no app e assinaturas): dados fiscais, endereço e conta bancária para receber. No Brasil, consulte um contador sobre tributos e emissão de nota. 🔎
4. [ ] Anotar o e-mail de contato público que aparecerá na loja (precisa ser real e monitorado).

> Eu não crio contas nem preencho dados pessoais ou bancários por você. Quando chegar aqui, me avise e eu te acompanho passo a passo, tela por tela.

---

## 2. Build de release assinado (AAB) e a chave de assinatura

**Como o app já está preparado:** o `release` gera um **AAB** com R8 ligado (testado no emulador, sem falhas). A assinatura lê `keystore.properties` (fora do Git). O build de release **falha de propósito** se os IDs do AdMob forem os de teste (seção 8).

### 2.1 Usar o **Play App Signing** (recomendado e obrigatório para AAB)
O Google guarda a chave "de assinatura do app"; você envia os builds com uma **chave de upload** própria. Se perder a chave de upload, dá para pedir a redefinição ao Google (se perdesse a chave de assinatura antiga, o app ficaria preso).

### 2.2 Gerar a chave de upload (uma vez)
```bash
keytool -genkeypair -v -keystore sudokugatos-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```
- Guarde a senha do arquivo e da chave em um **gerenciador de senhas**.
- **Nunca** coloque o `.jks` nem as senhas no Git (já está no `.gitignore`).

### 2.3 Onde guardar a chave com segurança
- [ ] **2 cópias do `.jks`** em lugares separados e criptografados (ex.: gerenciador de senhas com anexo + pen drive guardado offline).
- [ ] Senhas só no gerenciador de senhas (nunca em chat, e-mail ou repositório).
- [ ] Anotar a **impressão digital SHA-256** da chave (`keytool -list -v -keystore ...`): será pedida pelo Firebase e pelo Google.
- [ ] Criar `keystore.properties` na raiz do projeto (já ignorado pelo Git):
  ```properties
  storeFile=C:/caminho/seguro/sudokugatos-upload.jks
  storePassword=...
  keyAlias=upload
  keyPassword=...
  ```

### 2.4 Gerar o AAB
```bash
./gradlew :app:bundleRelease -PadmobAppId=... -PadmobInterstitialId=... -PadmobRewardedId=...
```
Saída: `app/build/outputs/bundle/release/app-release.aab`.
- Para **teste interno/fechado** (sem IDs reais ainda): acrescente `-PallowTestAds=true`.
- [ ] Aumentar `versionCode` a cada envio (o Play recusa repetir).
- [ ] Conferir `targetSdk`: hoje 35. 🔎 O Google exige um alvo recente para apps novos; confira o prazo vigente no Play Console.

---

## 3. Teste interno, teste fechado e requisitos de testadores

1. [ ] No Play Console: **Criar app** (idioma padrão pt-BR, tipo "Jogo", gratuito).
2. [ ] **Teste interno** (até 100 testadores, disponível em minutos): envie o AAB (com `-PallowTestAds=true`), crie a lista de e-mails e compartilhe o link de adesão. Serve para testar compras (seção 5).
3. [ ] **Teste fechado — obrigatório para contas pessoais novas.** 🔎 A regra atual para **contas pessoais criadas depois de nov/2023** é: **mínimo de 12 testadores** com opt-in, por **14 dias seguidos**, antes de poder pedir acesso à produção. **Confirme os números no Play Console, pois mudam.** Contas de organização costumam ficar fora dessa regra.
   - [ ] Reunir 12+ pessoas com conta Google e aparelho Android (família, amigos, comunidades de testadores). Elas precisam **aceitar o convite e permanecer inscritas** os 14 dias.
   - [ ] Mantenha o app **ativo e atualizado** durante o período e colete feedback.
   - [ ] Ao fim, o Play Console libera "Solicitar acesso à produção" e pede um questionário sobre o teste.
4. [ ] Em testes, use **anúncios de teste** (`-PallowTestAds=true`). Clicar em anúncios reais próprios pode suspender a conta do AdMob.

---

## 4. Produtos e assinatura (IDs que o código espera)

Crie em **Monetizar com o Play → Produtos**. Os IDs são **exatos** (não dá para renomear nem reaproveitar depois de apagados). Os preços abaixo são a **proposta** do `PROGRESSO.md`; ajuste como quiser. Eu **não** configurei nada no Play Console.

### 4.1 Compras no app (produtos únicos)
| ID | Tipo | Preço proposto | Observação |
|---|---|---|---|
| `golden_small` | Consumível | R$ 4,99 | +250 Sachês Dourados (o app consome depois de creditar) |
| `golden_medium` | Consumível | R$ 12,99 | +700 (destaque "Melhor custo-benefício") |
| `golden_large` | Consumível | R$ 27,99 | +1600 |
| `no_ads` | **Não consumível** | R$ 14,99 | remove interstitials para sempre |
| `starter_pack` | **Não consumível** | R$ 19,99 | Sem Anúncios + 600 Sachês + 150 Dourados + Gato Branco |

Os valores em Sachês podem ser ajustados depois pelo Remote Config; o app mostra o **preço localizado vindo da loja**.

### 4.2 Assinatura `premium`
Uma assinatura com **dois planos base**:
| Plano base (ID) | Período | Preço proposto |
|---|---|---|
| `premium-monthly` | 1 mês, renovação automática | R$ 9,99 |
| `premium-yearly` | 1 ano, renovação automática | R$ 69,99 (≈ R$ 5,83/mês) |

**Ofertas** (as *tags* são lidas pelo app e precisam ser exatas):
- [ ] **Teste grátis de 7 dias** no `premium-yearly`: tipo "novos clientes", **tag `trial`**. Só quem nunca assinou recebe.
- [ ] **Oferta de apoiador** (desconto de 20% no 1º período, para quem já comprou Sem Anúncios): em cada plano, elegibilidade "determinada pelo desenvolvedor", **tag `noads-discount`** (mensal R$ 7,99, anual R$ 55,99). O app só a usa para quem tem Sem Anúncios.
- [ ] Ativar **período de carência** e **conta em espera** (recomendado: mantém o jogador com benefícios por alguns dias se o cartão falhar). 🔎
- [ ] Ativar **notificações em tempo real do desenvolvedor (RTDN)** só se for criar servidor (seção 9).

### 4.3 Conferências
- [ ] Texto da assinatura na loja claro: preço, período, renovação automática, como cancelar (já está na tela de planos).
- [ ] Marcar os produtos como **Ativos**. Compra só funciona depois que o app com o Play Billing foi enviado a uma faixa de teste.

---

## 5. Testadores de licença (testar compras sem pagar)

1. [ ] Play Console → **Configurações → Testes de licença**: adicione os e-mails Gmail que vão testar (inclua o seu).
2. [ ] Esses e-mails precisam também estar na lista do **teste interno** e ter aceito o convite.
3. [ ] No aparelho, instale o app **pela loja** (link do teste interno), não por `adb install`: a compra real só funciona nesse caso.
4. [ ] Teste: comprar cada pacote de Sachês Dourados, Sem Anúncios, Starter Pack, assinatura mensal e anual (teste grátis), cancelar e reembolsar. Nas assinaturas de teste, as renovações são **aceleradas** (ex.: mensal renova em minutos). 🔎
5. [ ] No app de debug, o botão "Play real" (Debug → Compras) alterna entre a loja simulada e o Play Billing real.
6. [ ] Conferir: crédito único, consumo correto, "pendente" (cartão de teste lento), cancelamento e reversão do Premium.

> O `PlayAccessProvider`/`PlayBillingProvider` reais **nunca foram exercitados com a loja** (só a loja simulada). Esta etapa é a primeira validação de verdade; separe tempo para ajustes.

---

## 6. Política de privacidade, Segurança dos dados, classificação e público-alvo

### 6.1 Política de privacidade com link público (obrigatória)
O app tem **anúncios** (AdMob) e **analytics**, então a política é obrigatória e precisa estar em um **endereço público** (não PDF dentro do app).
- [ ] Rascunho pronto em `POLITICA_PRIVACIDADE_RASCUNHO.md` (pt-BR). **Revise com um advogado** e ajuste ao que você realmente usar (principalmente Firebase).
- [ ] Publicar em um endereço https público e estável (GitHub Pages, Google Sites, site próprio).
- [ ] Informar o link no Play Console (Conteúdo do app → Política de privacidade) e **dentro do app** (posso adicionar um item "Política de privacidade" em Sobre quando você tiver o link).
- [ ] Citar **LGPD** (Brasil) e, para o consentimento de anúncios, o formulário **UMP** já integrado (EEE/Reino Unido e outras regiões).

### 6.2 Formulário "Segurança dos dados"
Declare o que o app **realmente** coleta ou compartilha. Estado atual (confirme ao integrar o Firebase):
| Pergunta | Resposta provável |
|---|---|
| O app coleta ou compartilha dados do usuário? | **Sim** (por anúncios e analytics) |
| Dados pessoais (nome, e-mail, localização exata, contatos) | **Não coleta** (não há conta nem login) |
| **IDs de dispositivo ou outros** (ID de publicidade) | **Sim**, coletado pelo AdMob, finalidade: **publicidade**, compartilhado com o Google |
| **Atividade no app** (interações, eventos de jogo) | **Sim**, finalidade: **análises**; sem identificar a pessoa |
| Histórico de compras | Tratado pelo Google Play; o app só lê os direitos |
| Diagnóstico (falhas/desempenho) | Só se ativar o Crashlytics (hoje não) |
| Dados criptografados em trânsito | **Sim** (https) |
| O usuário pode pedir exclusão? | Os dados do jogo ficam **no aparelho** (desinstalar apaga); para os identificadores, o usuário usa as configurações do Android ("redefinir/excluir ID de publicidade") |

### 6.3 Classificação de conteúdo (questionário IARC)
- [ ] Responda com honestidade: **sem violência, sem conteúdo sexual, sem apostas simuladas, sem linguagem imprópria, sem interação entre usuários, sem compartilhamento de localização**.
- [ ] Marque que o app tem **anúncios** e **compras no app**.
- [ ] Resultado esperado: **Livre / PEGI 3 / Everyone**. Isso **não** é o mesmo que o público-alvo.

### 6.4 Público-alvo e conteúdo (o ponto mais delicado)
Um tema de gatos em estilo desenho pode **atrair crianças**. Se você declarar que o público inclui **crianças menores de 13 anos**, o app entra na **Política para Famílias** e as regras de anúncios ficam bem mais rígidas (só SDKs de anúncios certificados para Famílias, sem anúncio personalizado, sem ID de publicidade, formatos limitados, analytics restritos etc.). 🔎

**Minha recomendação:**
1. **Declare o público como 13+** (ex.: "13–15, 16–17 e 18+"), porque o Sudoku é um jogo de lógica com público majoritariamente adulto/adolescente. **Só faça isso se for verdade** para o seu produto: não declare 13+ apenas para fugir das regras.
2. **Não use** linguagem, personagens ou chamadas voltadas a crianças pequenas na loja (ícone, capturas, descrição). O Google avalia o **apelo real** e pode tratar o app como voltado a crianças mesmo com 13+ declarado.
3. No **AdMob**, defina o **conteúdo máximo dos anúncios** como "PG" ou "T" e mantenha a marcação "não direcionado a crianças".
4. Se quiser atingir crianças de propósito, aí **troque a estratégia**: declare "Famílias", configure o AdMob para tratamento infantil, desligue o ID de publicidade e revise analytics e compras (me avise e eu adapto o app).
5. Lembre que a **LGPD** exige cuidado extra com dados de crianças (art. 14): outro motivo para o app não ser voltado a menores de 13.

### 6.5 Outras declarações obrigatórias
- [ ] **Anúncios:** marcar "contém anúncios".
- [ ] **Acesso a notificações:** o app usa `POST_NOTIFICATIONS` só para o lembrete opcional da figurinha (desligado por padrão).
- [ ] **Exclusão de conta:** não se aplica (não há contas).
- [ ] **App de notícias, saúde, governo, finanças:** não.
- [ ] **ID de publicidade (declaração):** o AdMob usa; marque "sim, para publicidade".

---

## 7. Ficha da loja

- [ ] Ícone 512×512, imagem de destaque 1024×500, **capturas de tela** (mín. 2, recomendo 6+, em pt-BR e com a versão do app que vai ao ar).
- [ ] Descrição curta (80 caracteres) e completa nos 3 idiomas (pt-BR, es, en).
- [ ] Categoria: **Jogos → Quebra-cabeça**.
- [ ] Textos honestos: não prometa ganhos, não cite figurinhas como benefício do Premium (são iguais para todos).

---

## 8. Trocar os IDs de teste do AdMob pelos reais **só no release**

O código já separa: **debug usa sempre IDs de teste**; **release exige IDs reais** (ou `-PallowTestAds=true`).
1. [ ] Criar conta no **AdMob** (<https://admob.google.com>) com o mesmo perfil de pagamentos.
2. [ ] Cadastrar o app (Android, pacote `com.vandircavalheiro.sudokugatos`). Anotar o **ID do app** (`ca-app-pub-XXXX~YYYY`).
3. [ ] Criar **2 blocos de anúncios**: **Intersticial** e **Premiado** (recompensa) e anotar os IDs (`ca-app-pub-XXXX/ZZZZ`).
4. [ ] Colocar no arquivo `~/.gradle/gradle.properties` (fora do projeto):
   ```properties
   admobAppId=ca-app-pub-XXXX~YYYY
   admobInterstitialId=ca-app-pub-XXXX/AAAA
   admobRewardedId=ca-app-pub-XXXX/BBBB
   ```
5. [ ] Gerar o AAB de produção **sem** `-PallowTestAds`. Se faltar algum ID, o build **falha** com uma mensagem clara (proteção contra publicar com anúncio de teste).
6. [ ] Configurar no AdMob: conteúdo máximo dos anúncios (seção 6.4), mensagem de consentimento (UMP/GDPR) e o arquivo `app-ads.txt` se for usar domínio próprio.
7. [ ] Vincular o AdMob ao Google Play (para receita e relatórios) e ao Firebase (opcional).
8. [ ] **Nunca** toque nos seus próprios anúncios reais durante testes.

---

## 9. Firebase (Analytics e Remote Config): passo a passo

**O que você cria** (conta Google, grátis no plano Spark):
1. [ ] <https://console.firebase.google.com> → **Adicionar projeto** → nome "Sudoku para Gatos" → ative o **Google Analytics** (aceite o termo de dados).
2. [ ] **Adicionar app Android**: pacote `com.vandircavalheiro.sudokugatos`; (opcional) apelido; cole a **SHA-1 e SHA-256** da chave de upload **e** da chave de assinatura do Play App Signing (Play Console → Integridade do app → Assinatura).
3. [ ] **Baixar o `google-services.json`**.
4. [ ] **Analytics:** nada a configurar além de ativar; os eventos do app (lista em `PROGRESSO.md`, Fase 7) aparecem em Eventos em até 24 h. Marque os eventos importantes como **conversões** (`premium_purchased`, `starter_pack_purchased`, `sticker_earned`).
5. [ ] **Remote Config:** crie **um** parâmetro de texto chamado `game_config` e cole o JSON descrito em `COLECAO_2_GUIA.md` (pode começar com `{}`); **Publicar alterações**.
6. [ ] **Consentimento:** em Analytics → Configurações, deixe a coleta de dados de publicidade desligada se o app for 13+ sem personalização; e ative o **modo de consentimento** se atender o EEE.
7. [ ] (Opcional) Vincular ao **BigQuery** para o painel de figurinhas descrito na Fase 7.

**O que você me entrega:**
- `google-services.json` (coloque em `app/`; não contém segredos, mas se o repositório for público prefira não commitar).
- O nome do parâmetro (`game_config`) e confirmação de que o Analytics está ativo.

**O que eu faço depois (pequeno):**
- Adicionar o plugin do Google Services e o Firebase BoM; criar o `FirebaseAnalyticsBackend` (implementa o `AnalyticsBackend`) e a `FirebaseRemoteConfigSource` (implementa o `RemoteConfigSource`); respeitar a chave "Estatísticas anônimas" e o consentimento; atualizar a Segurança dos dados e a política de privacidade.

**O que funciona sem Firebase hoje:** tudo. Analytics vai para o log local e o Remote Config só usa os valores locais (ou um JSON em endereço https via `-PremoteConfigUrl`).

---

## 10. Sem servidor próprio: o que funciona e o que fica limitado

### Funciona hoje, sem backend
- Todo o jogo, a economia, missões, patinhas, figurinhas e Álbum (tudo **no aparelho**, com assinatura de integridade nos dados).
- **Compras e assinaturas via Google Play Billing:** o Google processa o pagamento; o app confirma (acknowledge), credita uma vez, consome os pacotes e reconsulta ao abrir o app e ao voltar do segundo plano.
- Reversão do Premium (teste sem cobrança, reembolso do 1º pagamento) e expiração, com a lógica testada, porém **inferindo** o estado no aparelho.
- Analytics e Remote Config via Firebase (sem servidor seu).

### Fica limitado sem backend
| Tema | Limitação |
|---|---|
| **Validação de compras** | O app confia no que o Play Billing informa no aparelho. Em aparelhos modificados (root) pode haver compra forjada de Sachês Dourados ou Premium. O dano é limitado: a economia é cosmética e não dá vantagem de jogo. |
| **Reembolsos** | Reembolso de **pacote já consumido** não é detectável sem a *Voided Purchases API* (servidor): o jogador pode gastar os Sachês e pedir reembolso. Reembolso de **ciclo posterior** de assinatura e **conta em espera** também são inferidos no aparelho (a assinatura em espera some da lista local e é tratada como encerrada). |
| **Estado exato da assinatura** | Sem as notificações em tempo real (RTDN) e a API de assinaturas, o app não sabe com precisão a data de renovação, a falha de pagamento nem o ciclo cobrado. |
| **Data confiável das figurinhas** | O `TimeGuard` detecta mudança de relógio **enquanto o app está aberto**, mas a âncora é refeita a cada abertura: mudar a data **com o app fechado** não é detectado. Quem faz isso pode "ganhar" missões de dias que não jogou. Impacto: só o ranking pessoal de patinhas e a figurinha do próprio jogador (não há ranking entre jogadores). |
| **Desafio Diário idêntico** | É igual para todos com o mesmo código; em aparelho muito lento a geração pode terminar em outro tabuleiro (raro). |

### Recomendação: **lance sem backend** e adicione depois
1. O custo e a complexidade de um servidor (Cloud Functions + Google Play Developer API, RTDN, segurança, LGPD) **não se pagam** antes de existir receita e jogadores. Os riscos acima afetam um app **cosmético e sem ranking**.
2. **Mitigações baratas para o lançamento** (posso implementar antes ou logo depois): (a) **hora confiável** lendo o cabeçalho `Date` de uma requisição https ao Google e ancorando o `TimeGuard` (cobre a mudança de data com o app fechado, sem servidor seu); (b) acompanhar no Firebase os eventos `suspicious_date_change` e os de reembolso para medir fraude real.
3. **Quando adicionar backend:** se a receita de assinaturas ficar relevante, se aparecer fraude mensurável ou se você criar ranking/prêmios reais. Aí: Firebase **Cloud Functions** (ou outro) que valide tokens com a **Google Play Developer API**, receba **RTDN** e a *Voided Purchases API*, e entregue ao app o estado verificado (o `AccessManager` já está pronto para receber esse retrato).

---

## 11. Antes de enviar à produção (revisão final)

- [ ] Rodar `./gradlew :app:testDebugUnitTest` (390 testes) e o AAB de release no aparelho real.
- [ ] Testar: instalação limpa, idiomas (pt-BR, es, en), jogo completo, Desafio Diário, Álbum, compra de teste, restauração de compras, "Estatísticas anônimas" desligado.
- [ ] Conferir que **nenhum texto de teste** ("Debug", "Play real") aparece no release (o menu de debug só existe em builds de debug).
- [ ] Política de privacidade acessível por link; formulários do Play Console completos (Conteúdo do app, Segurança dos dados, Classificação, Público-alvo, Anúncios).
- [ ] Países e preços revisados (o Play converte automaticamente; confira o Brasil).
- [ ] Liberação **gradual** (ex.: 20%) na primeira publicação e acompanhar falhas (Android vitals).
- [ ] **Coleção 2** de figurinhas cadastrada **antes de Nov/2027** (`COLECAO_2_GUIA.md`).

---

## 12. Linha do tempo sugerida

1. Conta de desenvolvedor, perfil de pagamentos e AdMob (1–7 dias, por causa das verificações).
2. Criar app, enviar AAB para **teste interno** e criar os produtos (1–2 dias).
3. Testar compras com testadores de licença e corrigir ajustes no Play Billing real (3–7 dias).
4. Firebase + política de privacidade + formulários (1–2 dias).
5. **Teste fechado** com 12+ testadores por 14 dias (🔎 confirmar números).
6. Solicitar acesso à produção, revisão do Google (alguns dias) e lançamento gradual.
