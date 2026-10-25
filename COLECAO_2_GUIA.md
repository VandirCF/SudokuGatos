# Guia: como cadastrar a Coleção 2 de figurinhas (Nov/2027 a Out/2028)

Este guia explica, passo a passo, como cadastrar uma nova coleção de figurinhas **sem lançar uma nova versão do app**. Vale para a Coleção 2 e para qualquer coleção futura.

> ⏰ **Prazo:** a Coleção 1 termina em **Out/2027**. O app avisa (log e analytics `collection_calendar_alert`) quando faltam **60 dias ou menos** para o fim da última coleção cadastrada, ou seja, **a partir de 1º/Set/2027**. Cadastre a Coleção 2 **antes de Nov/2027**. Sem ela o app não quebra: as patinhas continuam, o mês aparece como "figurinha em breve" e os 60% concedem Sachês, mas ninguém ganha figurinha.

## 1. Como funciona

1. Você cria as **24 imagens** (12 figurinhas × normal e brilhante) e as publica em um endereço **https**.
2. Você publica um **arquivo JSON** de configuração com os dados das 12 figurinhas (nome e descrição em pt, es e en).
3. O app baixa o JSON (no máximo a cada 12 horas), **valida tudo** e, se estiver correto, mostra a nova coleção no Álbum. As imagens são baixadas **sob demanda**, na primeira vez que aparecem.
4. Se algo estiver errado, o JSON inteiro é **recusado** e o app continua com a configuração anterior (nada fica pela metade).

## 2. Padrão de nomes

| Item | Padrão | Exemplo |
|---|---|---|
| Id da coleção | `colecao_N_AAAA_MM_a_AAAA_MM` (só minúsculas, números e `_`) | `colecao_2_2027_11_a_2028_10` |
| Id da figurinha | `AAAA-MM` (o mês em que pode ser conquistada) | `2027-11` |
| Imagem normal | `sticker_c2_AAAA_MM_normal.png` | `sticker_c2_2027_11_normal.png` |
| Imagem brilhante | `sticker_c2_AAAA_MM_brilhante.png` | `sticker_c2_2027_11_brilhante.png` |

Cada mês só pode ter **uma** figurinha e não pode repetir um mês da Coleção 1.

## 3. As imagens (24 arquivos)

- **Formato:** PNG, **1024 × 1024 px**, fundo opaco, cores sRGB.
- **Peso:** até **500 KB** cada (o app recusa arquivos acima de 2 MB).
- **Estilo:** o **mesmo** da Coleção 1 (traço, proporções do gato e paleta-base), para o Álbum ficar coeso. Veja `FIGURINHAS_BRIEFING.md` para o padrão de composição.
- **Versão brilhante:** mesma ilustração com borda dourada, fundo diferenciado e brilho (o app ainda acrescenta um efeito de faíscas na cerimônia).
- **Arte original obrigatória:** memes de gatos aparecem só como **situações** desenhadas no estilo do jogo. **Nunca** reproduza fotos, personagens ou imagens de memes existentes.
- **Hospedagem:** qualquer endereço **https** (Firebase Hosting, Google Cloud Storage, GitHub Pages...). Todas as imagens ficam na mesma pasta, indicada em `assetBaseUrl`.

## 4. Textos nos 3 idiomas (obrigatório)

Todo `name` e `description` precisa de **pt, es e en**. Faltando qualquer um, a configuração é recusada.

- Nome: até ~30 caracteres. Descrição: até ~90 caracteres, uma frase.
- Use os termos do `GLOSSARIO_I18N.md` (ex.: "Figurinha" / "Cromo" / "Sticker").
- Datas comemorativas seguem o calendário brasileiro.

## 5. O arquivo JSON

Salve como `config.json` (UTF-8) e publique em um endereço https. Só os campos que você quer mudar são necessários; o resto segue os valores padrão do app.

```json
{
  "collections": [
    {
      "id": "colecao_2_2027_11_a_2028_10",
      "assetBaseUrl": "https://seu-endereco.example/figurinhas/c2",
      "stickers": [
        {
          "id": "2027-11",
          "name": { "pt": "Nome em português", "es": "Nombre en español", "en": "Name in English" },
          "description": {
            "pt": "Descrição curta em português.",
            "es": "Descripción corta en español.",
            "en": "Short description in English."
          },
          "assetNormal": "sticker_c2_2027_11_normal",
          "assetShiny": "sticker_c2_2027_11_brilhante",
          "accent": "#D9B58A"
        }
      ]
    }
  ]
}
```

- Repita o bloco da figurinha para os **12 meses** (`2027-11` a `2028-10`).
- `assetNormal` e `assetShiny` são o nome do arquivo **sem** `.png` (o app acrescenta).
- `accent` é a cor de destaque `#RRGGBB`.
- O mesmo arquivo pode ajustar outros parâmetros sem nova versão, por exemplo: `stickerThreshold` (padrão 0.60), `mission2Pool`, `milestone25Sachets`, `milestone50Sachets`, `milestone60Sachets`, `milestone100Sachets`, `missionSachetReward`, `streakRewards`, `streakProtectionCostSachets`, `stickerNotificationsMaxPerWeek`, `premiumComparisonFrequency` e o bloco `starterPack`.

## 6. Como o app lê o arquivo

- **Fonte padrão (HTTP):** informe o endereço ao gerar o app: `./gradlew assembleRelease -PremoteConfigUrl=https://seu-endereco.example/config.json`. Sem esse endereço o app usa só os valores locais.
- **Firebase Remote Config (opcional):** implemente a interface `RemoteConfigSource` (`fetch(): String?`) devolvendo o mesmo JSON guardado em um parâmetro do Remote Config e troque a fonte em `RemoteConfigManager`. Nada mais muda.
- O app guarda a **última configuração válida** no aparelho, então funciona offline.

## 7. O que o app valida (e recusa)

| Problema | Motivo da recusa |
|---|---|
| Faltou nome ou descrição em pt, es ou en | "falta o nome/descricao em ..." |
| Id da figurinha fora do formato `AAAA-MM` | "id deve ser AAAA-MM" |
| Mês repetido ou já usado pela Coleção 1 | "mes ja ocupado" |
| Id de coleção repetido ou inválido | "id invalido ou repetido" |
| `assetBaseUrl` sem https | "assetBaseUrl precisa ser https" |
| Nome de arquivo ou cor inválidos | "nome de asset invalido" / "cor invalida" |
| Valores fora do intervalo (limiar, recompensas...) | mensagem do campo |

O motivo aparece no log (`RemoteConfig`) e no evento `remote_config_applied` (resultado `rejected`).

## 8. Como testar

1. **Testes automatizados:** `RemoteConfigTest` já cobre coleção válida, recusas, Álbum e conquista de figurinha de coleção cadastrada por configuração. Rode `./gradlew :app:testDebugUnitTest`.
2. **No app (build de debug):** Mais → Configurações → Debug → **Config remota** → "Coleção de teste" (aplica uma coleção de exemplo com 2 figurinhas de Nov e Dez/2027) → abra o **Álbum** e veja a nova seção. "Config inválida" mostra a recusa e "Config local" volta ao padrão.
3. **Com a sua coleção:** troque temporariamente o texto de `RemoteConfigManager.DEBUG_TEST_COLLECTION_JSON` pelo seu JSON (ou publique o `config.json` e use `-PremoteConfigUrl`). Para ver as figurinhas: Debug → "+30 dias" até o mês da figurinha e "Patinhas até 60%" / "Patinhas até 100%" (cerimônia da figurinha normal e da brilhante).
4. **Conferir no analytics:** Debug → "Eventos de analytics" (`sticker_earned`, `monthly_milestone_reached`, `album_viewed`...).

## 9. Checklist antes de publicar

- [ ] 24 PNGs 1024×1024, ≤ 500 KB, nomes no padrão, mesmo estilo da Coleção 1.
- [ ] Arte original (nenhuma imagem de meme existente).
- [ ] 12 figurinhas, `2027-11` a `2028-10`, nome e descrição em pt, es e en.
- [ ] Imagens acessíveis por https e `assetBaseUrl` correto.
- [ ] Testado no debug: Álbum, cerimônia normal e brilhante, compartilhar.
- [ ] Publicado o `config.json`; evento `remote_config_applied` com `result=applied`.
- [ ] Recompensas do Álbum da Coleção 2 (6 figurinhas, 12 figurinhas, 12 brilhantes) **definidas por você**: hoje só a Coleção 1 tem recompensas.
