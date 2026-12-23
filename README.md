# Sudoku para Gatos

Jogo de Sudoku para Android com temas de gatos, Desafio Diário, missões, figurinhas colecionáveis e uma loja de itens cosméticos (Gatil). Idiomas: português do Brasil, espanhol e inglês.

- Jetpack Compose + Material 3, Hilt, Room, DataStore, WorkManager
- Anúncios (Google AdMob com consentimento UMP), compras e assinatura (Google Play Billing)
- Sem backend próprio: o progresso fica no aparelho

## Compilar

Requer JDK 17 e Android SDK (compileSdk 35).

```bash
./gradlew assembleDebug
./gradlew :app:testDebugUnitTest
```

Para gerar o release, veja [CHECKLIST_PUBLICACAO.md](CHECKLIST_PUBLICACAO.md).

## Documentação do projeto

- [Novo_Modelo_Sudoku para gatos.md](Novo_Modelo_Sudoku%20para%20gatos.md): plano mestre
- [PROGRESSO.md](PROGRESSO.md): relatório de cada fase
- [FIGURINHAS_BRIEFING.md](FIGURINHAS_BRIEFING.md) e [COLECAO_2_GUIA.md](COLECAO_2_GUIA.md): figurinhas
- [POLITICA_PRIVACIDADE_RASCUNHO.md](POLITICA_PRIVACIDADE_RASCUNHO.md)

## Licença e créditos

Este projeto é distribuído sob a **GNU GPL v3** (veja [LICENSE](LICENSE)). Ele é uma obra derivada do [LibreSudoku](https://github.com/kaajjo/Libre-Sudoku), de kaajjo e colaboradores, também sob GPL-3.0; o histórico do Git preserva a autoria original. O código-fonte completo deve permanecer disponível a quem receber o aplicativo, e os avisos de licença e autoria do projeto de origem não podem ser removidos.

O **nome, o ícone, as ilustrações dos gatos e as figurinhas** não fazem parte da GPL: são obras próprias, com todos os direitos reservados. Veja [ASSETS_LICENSE.md](ASSETS_LICENSE.md) antes de redistribuir uma versão modificada.
