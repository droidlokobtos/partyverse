package com.example.data

data class DrawWordPrompt(
    val word: String,
    val category: String,
    val hint: String,
    val botStrokes: List<List<Pair<Float, Float>>> = emptyList()
)

data class SpyWordPair(
    val citizenWord: String,
    val spyWord: String,
    val category: String,
    val citizenClues: List<String>,
    val spyClues: List<String>
)

data class QuizQuestion(
    val category: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int
)

data class BotPlayer(
    val id: String,
    val name: String,
    val avatar: AvatarConfig,
    val personality: String
)

object PartyGameContent {

    val partyBots: List<BotPlayer> = listOf(
        BotPlayer("bot_luna", "LunaNeon", AvatarConfig(1, 3, 5, 1, 2, 1, 1), "Criativa"),
        BotPlayer("bot_kaio", "KaioBeats", AvatarConfig(3, 1, 0, 2, 1, 2, 0), "Rápido"),
        BotPlayer("bot_maya", "MayaStar", AvatarConfig(2, 4, 4, 3, 3, 3, 2), "Detetive"),
        BotPlayer("bot_theo", "TheoPixel", AvatarConfig(0, 2, 2, 0, 4, 4, 3), "Estrategista"),
        BotPlayer("bot_zoe", "ZoeVibe", AvatarConfig(4, 5, 6, 4, 0, 5, 4), "Animada")
    )

    // Words with normalized procedural stroke paths so bots can actually sketch live on canvas!
    val drawPrompts: List<DrawWordPrompt> = listOf(
        DrawWordPrompt(
            word = "CASA",
            category = "Lugares",
            hint = "Tem telhado, porta e janela",
            botStrokes = listOf(
                listOf(0.25f to 0.50f, 0.50f to 0.22f, 0.75f to 0.50f),
                listOf(0.30f to 0.50f, 0.30f to 0.80f, 0.70f to 0.80f, 0.70f to 0.50f),
                listOf(0.45f to 0.80f, 0.45f to 0.62f, 0.55f to 0.62f, 0.55f to 0.80f)
            )
        ),
        DrawWordPrompt(
            word = "SOL",
            category = "Natureza",
            hint = "Brilha forte no céu de dia",
            botStrokes = listOf(
                listOf(0.50f to 0.35f, 0.62f to 0.40f, 0.65f to 0.52f, 0.58f to 0.63f, 0.44f to 0.63f, 0.35f to 0.52f, 0.38f to 0.40f, 0.50f to 0.35f),
                listOf(0.50f to 0.28f, 0.50f to 0.16f),
                listOf(0.50f to 0.70f, 0.50f to 0.82f),
                listOf(0.28f to 0.50f, 0.16f to 0.50f),
                listOf(0.72f to 0.50f, 0.84f to 0.50f),
                listOf(0.34f to 0.34f, 0.25f to 0.25f),
                listOf(0.66f to 0.34f, 0.75f to 0.25f)
            )
        ),
        DrawWordPrompt(
            word = "CORACAO",
            category = "Símbolos",
            hint = "Símbolo universal do amor",
            botStrokes = listOf(
                listOf(0.50f to 0.38f, 0.38f to 0.25f, 0.24f to 0.34f, 0.26f to 0.52f, 0.50f to 0.78f),
                listOf(0.50f to 0.38f, 0.62f to 0.25f, 0.76f to 0.34f, 0.74f to 0.52f, 0.50f to 0.78f)
            )
        ),
        DrawWordPrompt(
            word = "ARVORE",
            category = "Natureza",
            hint = "Tem tronco e muitas folhas",
            botStrokes = listOf(
                listOf(0.46f to 0.82f, 0.46f to 0.52f),
                listOf(0.54f to 0.82f, 0.54f to 0.52f),
                listOf(0.30f to 0.52f, 0.25f to 0.36f, 0.38f to 0.24f, 0.52f to 0.20f, 0.66f to 0.26f, 0.75f to 0.40f, 0.68f to 0.52f, 0.30f to 0.52f)
            )
        ),
        DrawWordPrompt(
            word = "PEIXE",
            category = "Animais",
            hint = "Nada no mar e tem nadadeiras",
            botStrokes = listOf(
                listOf(0.24f to 0.50f, 0.42f to 0.34f, 0.64f to 0.42f, 0.78f to 0.32f, 0.78f to 0.68f, 0.64f to 0.58f, 0.42f to 0.66f, 0.24f to 0.50f),
                listOf(0.36f to 0.46f, 0.38f to 0.46f)
            )
        ),
        DrawWordPrompt(
            word = "ESTRELA",
            category = "Espaço",
            hint = "Brilha à noite no universo",
            botStrokes = listOf(
                listOf(0.50f to 0.18f, 0.60f to 0.78f, 0.22f to 0.40f, 0.78f to 0.40f, 0.40f to 0.78f, 0.50f to 0.18f)
            )
        ),
        DrawWordPrompt(
            word = "FOGUETE",
            category = "Espaço",
            hint = "Viaja para a lua e planetas",
            botStrokes = listOf(
                listOf(0.50f to 0.16f, 0.62f to 0.38f, 0.62f to 0.70f, 0.38f to 0.70f, 0.38f to 0.38f, 0.50f to 0.16f),
                listOf(0.38f to 0.60f, 0.25f to 0.75f, 0.38f to 0.70f),
                listOf(0.62f to 0.60f, 0.75f to 0.75f, 0.62f to 0.70f),
                listOf(0.45f to 0.72f, 0.50f to 0.86f, 0.55f to 0.72f)
            )
        ),
        DrawWordPrompt(
            word = "PIZZA",
            category = "Comida",
            hint = "Fatia triangular com queijo",
            botStrokes = listOf(
                listOf(0.50f to 0.20f, 0.26f to 0.74f, 0.74f to 0.74f, 0.50f to 0.20f),
                listOf(0.24f to 0.76f, 0.50f to 0.82f, 0.76f to 0.76f),
                listOf(0.48f to 0.46f, 0.52f to 0.46f),
                listOf(0.42f to 0.62f, 0.45f to 0.62f),
                listOf(0.58f to 0.60f, 0.61f to 0.60f)
            )
        ),
        DrawWordPrompt("GATO", "Animais", "Faz miau e adora dormir"),
        DrawWordPrompt("VIOLAO", "Música", "Instrumento acústico de 6 cordas"),
        DrawWordPrompt("MICROFONE", "Música", "Usado para cantar no palco"),
        DrawWordPrompt("COROA", "Objetos", "Fica na cabeça de reis e campeões"),
        DrawWordPrompt("SORVETE", "Comida", "Sobremesa gelada na casquinha"),
        DrawWordPrompt("BICICLETA", "Transporte", "Tem duas rodas e pedais"),
        DrawWordPrompt("OCULOS", "Acessórios", "Usado no rosto para enxergar ou estilo"),
        DrawWordPrompt("PRAIA", "Lugares", "Areia, ondas e guarda-sol"),
        DrawWordPrompt("DIAMANTE", "Objetos", "Pedra preciosa super brilhante"),
        DrawWordPrompt("BOLO", "Comida", "Sempre tem em festa de aniversário")
    )

    val spyPairs: List<SpyWordPair> = listOf(
        SpyWordPair(
            citizenWord = "Café",
            spyWord = "Chá",
            category = "Bebidas",
            citizenClues = listOf("Tomo quase toda manhã pra acordar", "Fica ótimo quentinho na xícara", "Tem um cheiro inconfundível", "Muita gente toma depois do almoço"),
            spyClues = listOf("Pode ser bebido quente ou gelado", "Ótimo pra relaxar no fim da tarde", "Vem em vários sabores e ervas", "Sempre cai bem numa pausa")
        ),
        SpyWordPair(
            citizenWord = "Praia",
            spyWord = "Piscina",
            category = "Lazer",
            citizenClues = listOf("Combina com protetor solar e sol", "Adoro ir no verão com amigos", "Tem água e dá pra mergulhar", "Barulho relaxante ao redor"),
            spyClues = listOf("Dá pra nadar o dia inteiro", "Fica cheio nos dias quentes", "Precisa de roupa de banho", "Ótimo pra se refrescar no calor")
        ),
        SpyWordPair(
            citizenWord = "Pizza",
            spyWord = "Hambúrguer",
            category = "Comida",
            citizenClues = listOf("Clássico de sexta à noite", "Todo mundo tem seu sabor favorito", "Chega quentinho no delivery", "Melhor comer com a mão"),
            spyClues = listOf("Muito famoso em lanchonetes", "Tem queijo derretido delicioso", "Dá pra montar com vários ingredientes", "Combina demais com refrigerante")
        ),
        SpyWordPair(
            citizenWord = "Cinema",
            spyWord = "Teatro",
            category = "Cultura",
            citizenClues = listOf("A sala fica escura quando começa", "Precisa comprar ingresso antes", "Muita gente vai no fim de semana", "Tem poltronas enfileiradas"),
            spyClues = listOf("A plateia aplaude no final", "Ótimo programa cultural à noite", "Tem histórias emocionantes", "Pede silêncio durante a apresentação")
        ),
        SpyWordPair(
            citizenWord = "Violão",
            spyWord = "Guitarra",
            category = "Música",
            citizenClues = listOf("Instrumento com cordas bem popular", "Anima qualquer roda de amigos", "Dá pra tocar vários estilos", "Precisa afinar antes de tocar"),
            spyClues = listOf("Brilha muito em shows ao vivo", "Famoso por solos marcantes", "Tem seis cordas e braço comprido", "Usado por bandas famosas")
        ),
        SpyWordPair(
            citizenWord = "Avião",
            spyWord = "Helicóptero",
            category = "Transporte",
            citizenClues = listOf("Voa bem alto acima das nuvens", "Leva passageiros pra longe", "Precisa de piloto experiente", "Faz barulho forte ao decolar"),
            spyClues = listOf("Consegue pairar no ar", "Decola sem precisar de pista longa", "Tem hélices girando rápido", "Voa sobre cidades inteiras")
        ),
        SpyWordPair(
            citizenWord = "Futebol",
            spyWord = "Vôlei",
            category = "Esportes",
            citizenClues = listOf("Esporte coletivo jogado com bola", "O Brasil é apaixonado por isso", "Tem torcida vibrando na arquibancada", "Requer muito trabalho em equipe"),
            spyClues = listOf("Os times ficam separados no meio", "Exige reflexo rápido e salto", "Tem partidas muito disputadas", "Famoso nas Olimpíadas")
        ),
        SpyWordPair(
            citizenWord = "Cachorro",
            spyWord = "Gato",
            category = "Animais",
            citizenClues = listOf("Melhor companhia dentro de casa", "Adora carinho e atenção", "Tem pelos macios e quatro patas", "Faz parte da família"),
            spyClues = listOf("Muito ágil e adora cochilar", "Animal de estimação super fofo", "Tem olhos bem expressivos", "Gosta de ficar em lugares quentinhos")
        )
    )

    val quizQuestions: List<QuizQuestion> = listOf(
        QuizQuestion("Música", "Qual instrumento tem 88 teclas na versão padrão?", listOf("Acordeão", "Piano", "Sintetizador", "Harpa"), 1),
        QuizQuestion("Games", "Em qual jogo os jogadores constroem blocos em um mundo infinito?", listOf("Terraria", "Roblox", "Minecraft", "Fortnite"), 2),
        QuizQuestion("Brasil", "Qual cidade brasileira é conhecida como a Cidade Maravilhosa?", listOf("Salvador", "Florianópolis", "Rio de Janeiro", "Recife"), 2),
        QuizQuestion("Cinema", "Qual estúdio criou os filmes Toy Story e Divertida Mente?", listOf("DreamWorks", "Pixar", "Illumination", "Ghibli"), 1),
        QuizQuestion("Espaço", "Qual é o planeta mais próximo do Sol?", listOf("Vênus", "Marte", "Mercúrio", "Júpiter"), 2),
        QuizQuestion("Música", "Quantas cordas tem um violão clássico tradicional?", listOf("4 cordas", "5 cordas", "6 cordas", "8 cordas"), 2),
        QuizQuestion("Cultura Pop", "Qual personagem de videogame é um ouriço azul super veloz?", listOf("Crash", "Sonic", "Tails", "Mega Man"), 1),
        QuizQuestion("Ciência", "Qual gás as plantas absorvem para fazer fotossíntese?", listOf("Oxigênio", "Nitrogênio", "Gás Carbônico", "Hélio"), 2),
        QuizQuestion("Esportes", "Quantos jogadores de cada time entram em campo no futebol?", listOf("9", "10", "11", "12"), 2),
        QuizQuestion("Games", "Qual encanador famoso resgata a Princesa Peach?", listOf("Luigi", "Mario", "Wario", "Link"), 1),
        QuizQuestion("Geografia", "Qual é o maior oceano do planeta Terra?", listOf("Atlântico", "Índico", "Pacífico", "Ártico"), 2),
        QuizQuestion("Música", "Qual gênero musical brasileiro nasceu no Rio e é famoso no Carnaval?", listOf("Samba", "Forró", "Bossa Nova", "Frevo"), 0),
        QuizQuestion("Curiosidades", "Quantos minutos existem em 2 horas e meia?", listOf("120", "140", "150", "160"), 2),
        QuizQuestion("Cinema", "Qual herói usa um escudo feito de Vibranium?", listOf("Homem de Ferro", "Thor", "Capitão América", "Pantera Negra"), 2),
        QuizQuestion("Espaço", "Qual planeta é famoso pelos seus grandes anéis visíveis?", listOf("Urano", "Saturno", "Netuno", "Júpiter"), 1),
        QuizQuestion("Cultura Pop", "Qual cor você obtém misturando azul e amarelo?", listOf("Roxo", "Laranja", "Verde", "Ciano"), 2)
    )

    val spaceRooms = listOf("Cafeteria", "Reator", "Ponte", "Escudos", "Motores")
    val quickEmojis = listOf("🔥", "🎉", "😂", "👑", "🚀", "💎", "🎤", "❤️")

    data class MicGrabChallenge(
        val genre: String,
        val lyricStart: String,
        val options: List<String>,
        val correctIndex: Int,
        val melodyHz: List<Double>
    )

    val micGrabChallenges: List<MicGrabChallenge> = listOf(
        MicGrabChallenge(
            genre = "Pop Neon",
            lyricStart = "Na pista iluminada a gente vai...",
            options = listOf("brilhar até o amanhecer", "dormir antes das nove", "desligar o som agora"),
            correctIndex = 0,
            melodyHz = listOf(523.25, 587.33, 659.25, 783.99)
        ),
        MicGrabChallenge(
            genre = "Samba Party",
            lyricStart = "Quando o tamborim toca forte meu coração...",
            options = listOf("fica em silêncio", "entra no compasso da festa", "pede café com pão"),
            correctIndex = 1,
            melodyHz = listOf(440.0, 523.25, 659.25, 587.33)
        ),
        MicGrabChallenge(
            genre = "Funk Beat",
            lyricStart = "Sobe o grave no palco que hoje o bonde...",
            options = listOf("perdeu o controle", "vai dominar o salão", "esqueceu o microfone"),
            correctIndex = 1,
            melodyHz = listOf(392.0, 493.88, 587.33, 783.99)
        ),
        MicGrabChallenge(
            genre = "Rock Arena",
            lyricStart = "Com a guitarra no máximo e a galera gritando...",
            options = listOf("ninguém segura esse show", "hora de fechar as cortinas", "vamos estudar matemática"),
            correctIndex = 0,
            melodyHz = listOf(329.63, 440.0, 554.37, 659.25)
        ),
        MicGrabChallenge(
            genre = "Synthwave",
            lyricStart = "Sob as luzes de néon viajando entre...",
            options = listOf("as estrelas da galáxia", "os engarrafamentos", "as prateleiras vazias"),
            correctIndex = 0,
            melodyHz = listOf(587.33, 659.25, 783.99, 880.0)
        ),
        MicGrabChallenge(
            genre = "MPB Acústico",
            lyricStart = "Fim de tarde na praia com violão e...",
            options = listOf("muita chuva gelada", "amigos cantando em coro", "bateria descarregada"),
            correctIndex = 1,
            melodyHz = listOf(440.0, 493.88, 523.25, 659.25)
        )
    )

    val botChatReplies: List<String> = listOf(
        "Bora puxar uma rodada de Desenhe & Adivinhe! 🎨",
        "Quem topa um Pegue o Mic agora? 🎤",
        "Essa sala tá animada demais! 🔥",
        "Confesso que no Espião ninguém me descobre 👀",
        "Manda o código PV pros amigos entrarem!",
        "Tô pronto pro Duelo Relâmpago ⚡",
        "Adorei esse avatar neon, muito estiloso! ✨"
    )

    data class PartyAchievement(
        val id: String,
        val title: String,
        val description: String,
        val unlocked: Boolean
    )

    fun computeAchievements(
        profile: UserProfile,
        matchHistory: List<MatchRecord>
    ): List<PartyAchievement> {
        val drawWin = matchHistory.any { it.parsedGameType == GameType.DRAW_GUESS && it.won }
        val deductionWin = matchHistory.any {
            (it.parsedGameType == GameType.WHO_SPY || it.parsedGameType == GameType.SPACE_WEREWOLF) && it.won
        }
        val micWin = matchHistory.any { it.parsedGameType == GameType.MIC_GRAB && it.won }
        return listOf(
            PartyAchievement(
                id = "first_party",
                title = "Primeira Festa",
                description = "Conclua sua primeira partida no PartyVerse",
                unlocked = profile.gamesPlayed >= 1L || matchHistory.isNotEmpty()
            ),
            PartyAchievement(
                id = "win_streak",
                title = "Rei da Sequência",
                description = "Alcance 3 vitórias seguidas",
                unlocked = profile.streak >= 3L
            ),
            PartyAchievement(
                id = "neon_artist",
                title = "Artista Neon",
                description = "Vença uma partida de Desenhe & Adivinhe",
                unlocked = drawWin
            ),
            PartyAchievement(
                id = "master_detective",
                title = "Detetive Nato",
                description = "Vença no Quem é o Espião? ou Lobo Espacial",
                unlocked = deductionWin
            ),
            PartyAchievement(
                id = "stage_star",
                title = "Estrela do Palco",
                description = "Vença uma rodada de Pegue o Mic",
                unlocked = micWin
            ),
            PartyAchievement(
                id = "party_legend",
                title = "Lenda do PartyVerse",
                description = "Alcance o Nível 3 na plataforma",
                unlocked = profile.level >= 3L
            )
        )
    }
}

