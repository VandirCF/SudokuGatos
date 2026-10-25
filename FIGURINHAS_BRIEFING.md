# Briefing de arte — Figurinhas Mensais (Coleção 1: Nov/2026 a Out/2027)

Documento de referência para o ilustrador (ou ferramenta de geração aprovada). Cada mês tem **duas versões**: normal e brilhante.
Hoje os arquivos são **placeholders vetoriais** gerados por script; a arte final substitui os arquivos mantendo os nomes.

## Regras gerais

- **Arte original.** Memes de gatos entram só como *situações* desenhadas no estilo do jogo. Nunca reproduzir fotos, personagens ou imagens de memes existentes.
- **Estilo único nas 24 artes:** traço limpo, proporções do gato iguais entre os meses (cabeça grande, olhos expressivos), paleta-base quente, fundo do mês em cor própria. Formam um álbum coeso.
- **Formato final:** WebP, 1024×1024 px, cantos arredondados (raio ≈ 3%), fundo opaco. Alvo: ≤ 150 KB por arquivo (≈ 3,6 MB no total).
- **Brilhante** = mesma composição da normal, com acabamento especial: borda dourada, fundo com brilho, estrelas/partículas e, se possível, animação sutil.
- As figurinhas **não mudam com o tema do jogo**.
- Textos (nome e descrição) ficam em `res/values*/strings_cats.xml`, prontos para tradução; as imagens não contêm texto.

## Convenção de nomes (drawable)

| Mês | Normal | Brilhante |
|---|---|---|
| Nov/26 | `sticker_c1_2026_11_normal` | `sticker_c1_2026_11_brilhante` |
| Dez/26 | `sticker_c1_2026_12_normal` | `sticker_c1_2026_12_brilhante` |
| Jan/27 … Out/27 | `sticker_c1_2027_MM_normal` | `sticker_c1_2027_MM_brilhante` |

Dados em `stickers/StickerCatalog.kt`. Coleções futuras podem usar outros nomes, só com dados e assets.

## As 12 figurinhas

| Mês | Nome | Cor de destaque | Normal (composição) | Brilhante ✨ (diferença) |
|---|---|---|---|---|
| Nov/26 | Nova Casa | `#D9B58A` | Gatinho laranja espiando de dentro de uma caixa de papelão usada como caminha; olhar curioso, orelhas para cima | Caixa com laço dourado e confetes cintilantes |
| Dez/26 | Presente de Natal | `#7CC6A4` | Gato com gorro natalino numa caixa de presente aberta, árvore ao lado; verde e vermelho suaves | Luzes da árvore piscando e neve brilhante |
| Jan/27 | Férias na Praia | `#7CC8E8` | Gato de óculos escuros numa toalha de praia, bolinha ao lado; céu azul | Sol dourado e reflexos na água |
| Fev/27 | Folia Felina | `#C39BD3` | Gato com máscara de carnaval brincando com serpentina; roxo e dourado | Confetes holográficos e máscara dourada |
| Mar/27 | Gato-Coelho | `#F5B7CF` | Gato com orelhinhas de coelho abraçando um ovo de Páscoa; tons pastel | Ovo com padrão dourado e brilho |
| Abr/27 | Ops, Caiu! | `#85C1E9` | Gato na beira da mesa empurrando um copo com a patinha; olhar travesso (situação de meme, arte própria) | Copo em "câmera lenta" com gotas cintilantes |
| Mai/27 | Mamãe Gata | `#F1A9A0` | Gata com filhotes aconchegados numa caminha de lã; clima de carinho | Coração dourado e brilho suave |
| Jun/27 | Arraiá do Gatil | `#F0B27A` | Gato de chapéu de palha, bandeirinhas e fogueira de brinquedo | Bandeirinhas e fagulhas douradas |
| Jul/27 | Inverno Quentinho | `#B9A28F` | Gato enrolado em cobertor na caminha, xícara ao lado | Vapor da xícara e cobertor com bordado dourado |
| Ago/27 | Dia do Gato | `#F7DC6F` | Gato pulando atrás da varinha de pena, bolo de aniversário ao fundo | Pena dourada e balões cintilantes |
| Set/27 | Home Office | `#A9DFBF` | Gato deitado sobre o teclado do notebook, flores na janela (situação de meme, arte própria) | Tela brilhante e pétalas douradas |
| Out/27 | Noite do Pretinho | `#E59866` | Gato preto com abóbora, brincando com bolinha de lã; olhos âmbar | Olhos âmbar brilhando e abóbora iluminada |

## Status

- [x] Dados e nomes cadastrados (12)
- [x] 24 placeholders vetoriais (normal ≠ brilhante)
- [x] Arte final v1: 24 ilustrações vetoriais originais (cena + moldura; brilhante = holográfico, moldura dourada e faíscas), geradas por `tools/gerar_figurinhas.py`. Substituíveis por arte de um ilustrador mantendo os mesmos nomes de arquivo.
