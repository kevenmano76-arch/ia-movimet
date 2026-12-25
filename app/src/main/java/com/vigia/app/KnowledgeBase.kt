package com.vigia.app

/**
 * Base de conhecimento local do "bunker de dados" do VigIA.
 * Cada entrada descreve um objeto/animal em português brasileiro.
 */
data class KBEntry(
    val nome: String,
    val categoria: String, // "objeto" | "animal" | "humano" | "alimento"
    val oQueE: String,
    val praQueServe: String,
    val comoUsar: String,
    val perigoso: Boolean = false,
    val aviso: String = "",
    val alturaMediaM: Float = 0.3f,
    val palavras: List<String>
)

object KnowledgeBase {

    val entries: List<KBEntry> = listOf(
        KBEntry(
            nome = "Tomada", categoria = "objeto",
            oQueE = "Tomada elétrica no padrão brasileiro NBR 14136, três furos.",
            praQueServe = "Conectar aparelhos eletrônicos à rede de energia da casa.",
            comoUsar = "Encaixe o plugue firmemente, sem forçar. Não toque nos furos e evite ligar muitos aparelhos no mesmo adaptador.",
            perigoso = true,
            aviso = "Risco de choque elétrico. No Brasil a voltagem varia entre 110 e 220 volts conforme a região — no Ceará e em quase todo o Nordeste é 220 volts.",
            alturaMediaM = 0.08f,
            palavras = listOf("power plug", "socket", "outlet", "wall plug", "tomada", "electrical")
        ),
        KBEntry(
            nome = "Garrafa", categoria = "objeto",
            oQueE = "Uma garrafa, recipiente para armazenar líquidos.",
            praQueServe = "Guardar e transportar bebidas, como água, suco ou refrigerante.",
            comoUsar = "Encha com o líquido desejado, feche bem a tampa e mantenha em pé para não derramar.",
            alturaMediaM = 0.25f,
            palavras = listOf("bottle", "garrafa")
        ),
        KBEntry(
            nome = "Copo", categoria = "objeto",
            oQueE = "Um copo, recipiente usado para beber líquidos.",
            praQueServe = "Servir e consumir bebidas no dia a dia.",
            comoUsar = "Encha com cuidado e beba. Se for de vidro, manuseie com atenção para não quebrar.",
            alturaMediaM = 0.12f,
            palavras = listOf("coffee cup", "mug", "cup", "copo", "xícara", "xicara")
        ),
        KBEntry(
            nome = "Cadeira", categoria = "objeto",
            oQueE = "Uma cadeira, assento com encosto para uma pessoa.",
            praQueServe = "Sentar com conforto à mesa, no trabalho ou no descanso.",
            comoUsar = "Puxe a cadeira, sente-se com as costas apoiadas e mantenha os quatro pés no chão.",
            alturaMediaM = 0.9f,
            palavras = listOf("chair", "cadeira", "stool", "seat")
        ),
        KBEntry(
            nome = "Mesa", categoria = "objeto",
            oQueE = "Uma mesa, móvel com superfície plana apoiada em pés.",
            praQueServe = "Apoiar objetos, fazer refeições, estudar ou trabalhar.",
            comoUsar = "Distribua o peso de forma equilibrada e evite apoiar coisas quentes diretamente na superfície.",
            alturaMediaM = 0.75f,
            palavras = listOf("table", "desk", "mesa")
        ),
        KBEntry(
            nome = "Sofá", categoria = "objeto",
            oQueE = "Um sofá, assento estofado para várias pessoas.",
            praQueServe = "Descansar, assistir televisão e receber visitas.",
            comoUsar = "Sente-se ou deite-se com cuidado. Para limpar, use aspirador e pano levemente úmido.",
            alturaMediaM = 0.85f,
            palavras = listOf("sofa", "couch", "sofá", "sofa")
        ),
        KBEntry(
            nome = "Cama", categoria = "objeto",
            oQueE = "Uma cama, móvel feito para dormir.",
            praQueServe = "Dormir e descansar com conforto.",
            comoUsar = "Mantenha lençóis limpos e o colchão arejado para uma boa noite de sono.",
            alturaMediaM = 0.6f,
            palavras = listOf("bed", "cama")
        ),
        KBEntry(
            nome = "Celular", categoria = "objeto",
            oQueE = "Um telefone celular, também chamado de smartphone.",
            praQueServe = "Comunicação, internet, fotos, aplicativos como o próprio VigIA.",
            comoUsar = "Desbloqueie com sua senha ou digital e toque nos aplicativos para usar.",
            alturaMediaM = 0.15f,
            palavras = listOf("mobile phone", "cell phone", "smartphone", "telephone", "phone", "celular")
        ),
        KBEntry(
            nome = "Notebook", categoria = "objeto",
            oQueE = "Um computador portátil, notebook ou laptop.",
            praQueServe = "Trabalho, estudo, internet e entretenimento em qualquer lugar.",
            comoUsar = "Abra a tampa, ligue o botão de energia e use o teclado e o touchpad.",
            alturaMediaM = 0.25f,
            palavras = listOf("laptop", "notebook", "computer", "computador")
        ),
        KBEntry(
            nome = "Teclado", categoria = "objeto",
            oQueE = "Um teclado, periférico com teclas para digitar.",
            praQueServe = "Digitar textos e comandos no computador.",
            comoUsar = "Posicione os dedos sobre as teclas e pressione suavemente cada letra.",
            alturaMediaM = 0.03f,
            palavras = listOf("keyboard", "teclado")
        ),
        KBEntry(
            nome = "Mouse", categoria = "objeto",
            oQueE = "Um mouse de computador, periférico de apontar.",
            praQueServe = "Mover o cursor e clicar em itens na tela do computador.",
            comoUsar = "Deslize sobre a mesa ou mousepad e use os botões esquerdo e direito.",
            alturaMediaM = 0.04f,
            palavras = listOf("mouse (computer)", "computer mouse", "mouse pad")
        ),
        KBEntry(
            nome = "Televisor", categoria = "objeto",
            oQueE = "Uma televisão, tela para assistir canais e vídeos.",
            praQueServe = "Assistir programas, filmes e séries.",
            comoUsar = "Ligue com o controle remoto e escolha o canal ou aplicativo desejado.",
            alturaMediaM = 0.6f,
            palavras = listOf("television", "monitor", "screen", "televisor", "tv")
        ),
        KBEntry(
            nome = "Controle remoto", categoria = "objeto",
            oQueE = "Um controle remoto, aparelho de comando à distância.",
            praQueServe = "Controlar televisão, som e outros aparelhos sem levantar.",
            comoUsar = "Aponte para o aparelho e pressione o botão da função desejada. Troque as pilhas quando falhar.",
            alturaMediaM = 0.2f,
            palavras = listOf("remote control", "controle remoto")
        ),
        KBEntry(
            nome = "Livro", categoria = "objeto",
            oQueE = "Um livro, conjunto de páginas com texto.",
            praQueServe = "Ler, estudar e aprender sobre os mais variados assuntos.",
            comoUsar = "Abra com cuidado, leia em local iluminado e dobre a página para guardar sua marcação.",
            alturaMediaM = 0.24f,
            palavras = listOf("book", "livro")
        ),
        KBEntry(
            nome = "Caneta", categoria = "objeto",
            oQueE = "Uma caneta ou lápis, instrumento de escrita.",
            praQueServe = "Escrever, desenhar e fazer anotações.",
            comoUsar = "Segure entre os dedos e deslize a ponta sobre o papel.",
            alturaMediaM = 0.15f,
            palavras = listOf("pen", "pencil", "caneta", "lápis", "lapis")
        ),
        KBEntry(
            nome = "Relógio", categoria = "objeto",
            oQueE = "Um relógio, instrumento que marca as horas.",
            praQueServe = "Ver as horas e organizar sua rotina.",
            comoUsar = "No pulso ou na parede, basta olhar o mostrador. Ajuste a hora no botão ou coroa.",
            alturaMediaM = 0.05f,
            palavras = listOf("watch", "clock", "relógio", "relogio")
        ),
        KBEntry(
            nome = "Óculos", categoria = "objeto",
            oQueE = "Um par de óculos, lentes com armação.",
            praQueServe = "Corrigir a visão ou proteger os olhos do sol.",
            comoUsar = "Apoie no rosto sobre o nariz e as orelhas. Limpe as lentes com flanela própria.",
            alturaMediaM = 0.05f,
            palavras = listOf("glasses", "sunglasses", "óculos", "oculos")
        ),
        KBEntry(
            nome = "Sapato", categoria = "objeto",
            oQueE = "Um calçado, sapato ou tênis para os pés.",
            praQueServe = "Proteger os pés e completar o vestuário.",
            comoUsar = "Calce com o Meia adequado e amarre os cadarços para firmeza.",
            alturaMediaM = 0.12f,
            palavras = listOf("shoe", "sneaker", "boot", "footwear", "sapato", "tênis", "tenis")
        ),
        KBEntry(
            nome = "Chapéu", categoria = "objeto",
            oQueE = "Um chapéu ou boné, acessório para a cabeça.",
            praQueServe = "Proteger do sol ou compor o estilo.",
            comoUsar = "Ajuste na cabeça com conforto e retire em ambientes fechados por educação.",
            alturaMediaM = 0.15f,
            palavras = listOf("hat", "cap", "chapéu", "chapeu")
        ),
        KBEntry(
            nome = "Mochila", categoria = "objeto",
            oQueE = "Uma mochila ou bolsa, recipiente de transporte pessoal.",
            praQueServe = "Carregar objetos pessoais com praticidade.",
            comoUsar = "Ajuste as alças nos ombros e distribua o peso dos objetos.",
            alturaMediaM = 0.45f,
            palavras = listOf("backpack", "bag", "handbag", "purse", "mochila", "bolsa")
        ),
        KBEntry(
            nome = "Faca", categoria = "objeto",
            oQueE = "Uma faca, lâmina cortante com cabo.",
            praQueServe = "Cortar alimentos e materiais na cozinha e no trabalho.",
            comoUsar = "Segure pelo cabo, corte sempre afastando a lâmina do corpo e guarde em local seguro.",
            perigoso = true,
            aviso = "Objeto cortante e perigoso. Mantenha longe de crianças e manuseie com atenção.",
            alturaMediaM = 0.25f,
            palavras = listOf("knife", "faca")
        ),
        KBEntry(
            nome = "Tesoura", categoria = "objeto",
            oQueE = "Uma tesoura, instrumento de duas lâminas articuladas.",
            praQueServe = "Cortar papel, tecido e outros materiais.",
            comoUsar = "Introduza os dedos nos anéis e abra e feche as lâminas com firmeza.",
            perigoso = true,
            aviso = "Objeto cortante. Cuidado com crianças ao redor.",
            alturaMediaM = 0.2f,
            palavras = listOf("scissors", "tesoura")
        ),
        KBEntry(
            nome = "Chave", categoria = "objeto",
            oQueE = "Uma chave, peça metálica codificada para fechaduras.",
            praQueServe = "Abrir portas, cadeados e veículos.",
            comoUsar = "Insira na fechadura correta e gire com cuidado, sem forçar.",
            alturaMediaM = 0.06f,
            palavras = listOf("key", "chave")
        ),
        KBEntry(
            nome = "Talher", categoria = "objeto",
            oQueE = "Um talher, garfo, colher ou faca de mesa.",
            praQueServe = "Auxiliar a se alimentar à mesa.",
            comoUsar = "Segure pelo cabo e use conforme o alimento: garfo para furar, colher para sopas.",
            alturaMediaM = 0.18f,
            palavras = listOf("fork", "spoon", "cutlery", "talher", "garfo", "colher")
        ),
        KBEntry(
            nome = "Tigela", categoria = "objeto",
            oQueE = "Uma tigela, recipiente côncavo para alimentos.",
            praQueServe = "Servir sopas, cereais, saladas e petiscos.",
            comoUsar = "Sirva o alimento com cuidado e segure na borda para transportar.",
            alturaMediaM = 0.1f,
            palavras = listOf("bowl", "tigela")
        ),
        KBEntry(
            nome = "Panela", categoria = "objeto",
            oQueE = "Uma panela, utensílio de cozinha para cozinhar.",
            praQueServe = "Preparar alimentos no fogão.",
            comoUsar = "Use sobre a boca do fogão, com cabo voltado para dentro e cuidado com o vapor quente.",
            perigoso = true,
            aviso = "Pode estar quente. Cuidado com queimaduras ao toque.",
            alturaMediaM = 0.15f,
            palavras = listOf("pan", "pot", "cookware", "panela")
        ),
        KBEntry(
            nome = "Geladeira", categoria = "objeto",
            oQueE = "Uma geladeira, eletrodoméstico de refrigeração.",
            praQueServe = "Conservar alimentos e bebidas frios.",
            comoUsar = "Feche a porta corretamente, não guarde alimentos quentes direto e ajuste a temperatura.",
            alturaMediaM = 1.6f,
            palavras = listOf("refrigerator", "fridge", "geladeira")
        ),
        KBEntry(
            nome = "Fogão", categoria = "objeto",
            oQueE = "Um fogão, equipamento para cozinhar com fogo.",
            praQueServe = "Preparar refeições com calor.",
            comoUsar = "Acenda a boca com cuidado, nunca deixe panelas sem supervisão e feche o registro do gás após o uso.",
            perigoso = true,
            aviso = "Risco de queimadura e vazamento de gás. Atenção redobrada.",
            alturaMediaM = 0.9f,
            palavras = listOf("stove", "oven", "fogão", "fogao", "forno")
        ),
        KBEntry(
            nome = "Micro-ondas", categoria = "objeto",
            oQueE = "Um forno de micro-ondas, eletrodoméstico de aquecimento rápido.",
            praQueServe = "Aquecer e descongelar alimentos em minutos.",
            comoUsar = "Use recipientes próprios para micro-ondas, nunca metal, e cuidado ao retirar itens quentes.",
            perigoso = true,
            aviso = "Alimentos e recipientes podem ficar muito quentes.",
            alturaMediaM = 0.3f,
            palavras = listOf("microwave", "micro-ondas", "microondas")
        ),
        KBEntry(
            nome = "Lâmpada", categoria = "objeto",
            oQueE = "Uma lâmpada, fonte de luz elétrica.",
            praQueServe = "Iluminar ambientes.",
            comoUsar = "Rosqueie no bique adequado com a energia desligada e ligue no interruptor.",
            perigoso = true,
            aviso = "Risco de choque se manuseada ligada. Desligue antes de trocar.",
            alturaMediaM = 0.12f,
            palavras = listOf("lamp", "light bulb", "lâmpada", "lampada")
        ),
        KBEntry(
            nome = "Ventilador", categoria = "objeto",
            oQueE = "Um ventilador, aparelho que movimenta o ar.",
            praQueServe = "Refrescar ambientes nos dias quentes.",
            comoUsar = "Posicione em superfície firme, ajuste a velocidade e não introduza objetos nas hélices.",
            alturaMediaM = 0.5f,
            palavras = listOf("fan", "ventilador")
        ),
        KBEntry(
            nome = "Porta", categoria = "objeto",
            oQueE = "Uma porta, passagem entre ambientes.",
            praQueServe = "Entrar, sair e separar cômodos com privacidade.",
            comoUsar = "Gire a maçaneta com cuidado para não prender os dedos.",
            alturaMediaM = 2.0f,
            palavras = listOf("door", "porta")
        ),
        KBEntry(
            nome = "Janela", categoria = "objeto",
            oQueE = "Uma janela, abertura na parede para luz e ar.",
            praQueServe = "Ventilar e iluminar o ambiente.",
            comoUsar = "Abra com cuidado e instale telas de proteção se houver crianças.",
            alturaMediaM = 1.2f,
            palavras = listOf("window", "janela")
        ),
        KBEntry(
            nome = "Escada", categoria = "objeto",
            oQueE = "Uma escada, estrutura com degraus para subir ou descer.",
            praQueServe = "Acessar níveis diferentes de um ambiente.",
            comoUsar = "Use o corrimão, um degrau por vez e mantenha atenção onde pisa.",
            perigoso = true,
            aviso = "Risco de queda. Redobre a atenção com crianças e idosos.",
            alturaMediaM = 1.0f,
            palavras = listOf("stairs", "staircase", "escada", "degrau")
        ),
        KBEntry(
            nome = "Piscina", categoria = "objeto",
            oQueE = "Uma piscina, reservatório de água para lazer.",
            praQueServe = "Nadar, se refrescar e se exercitar.",
            comoUsar = "Nade sempre com supervisão, criança só com adulto e nunca após beber.",
            perigoso = true,
            aviso = "Risco de afogamento. Supervisão constante é obrigatória com crianças.",
            alturaMediaM = 1.0f,
            palavras = listOf("swimming pool", "pool", "piscina")
        ),
        KBEntry(
            nome = "Fogo", categoria = "objeto",
            oQueE = "Fogo, chama produzida pela queima de material.",
            praQueServe = "Aquecer, cozinhar e iluminar, quando controlado.",
            comoUsar = "Nunca deixe fogo sem supervisão. Em caso de incêndio, afaste-se e ligue 193, os Bombeiros.",
            perigoso = true,
            aviso = "Perigo extremo de queimadura e incêndio. Mantenha distância.",
            alturaMediaM = 0.3f,
            palavras = listOf("fire", "flame", "fogo", "chama")
        ),
        KBEntry(
            nome = "Fumaça", categoria = "objeto",
            oQueE = "Fumaça, partículas visíveis liberadas pela queima.",
            praQueServe = "Indício de que algo está queimando ou superaquecendo.",
            comoUsar = "Se a fumaça for inesperada, desligue aparelhos, areje o ambiente e investigue a origem com segurança.",
            perigoso = true,
            aviso = "A fumaça pode indicar princípio de incêndio. Verifique a origem com cuidado.",
            alturaMediaM = 0.5f,
            palavras = listOf("smoke", "fumaça", "fumaca")
        ),
        KBEntry(
            nome = "Remédio", categoria = "objeto",
            oQueE = "Um medicamento, remédio ou comprimido.",
            praQueServe = "Tratar e aliviar sintomas de doenças, com orientação médica.",
            comoUsar = "Tome apenas na dose e horário receitados. Nunca se automedique.",
            perigoso = true,
            aviso = "Uso incorreto pode fazer mal. Mantenha fora do alcance de crianças.",
            alturaMediaM = 0.02f,
            palavras = listOf("pill", "medication", "medicine", "remédio", "remedio", "comprimido")
        ),
        KBEntry(
            nome = "Produto de limpeza", categoria = "objeto",
            oQueE = "Um produto de limpeza ou substância química.",
            praQueServe = "Limpar e desinfetar superfícies da casa.",
            comoUsar = "Leia o rótulo, use luvas, misture só com água e nunca misture produtos diferentes.",
            perigoso = true,
            aviso = "Substância química. Perigosa se ingerida ou em contato com os olhos. Mantenha longe de crianças.",
            alturaMediaM = 0.25f,
            palavras = listOf("cleaning", "chemical", "detergent", "produto de limpeza", "desinfetante")
        ),
        KBEntry(
            nome = "Planta", categoria = "objeto",
            oQueE = "Uma planta, ser vivo vegetal.",
            praQueServe = "Ornamentar ambientes, purificar o ar e, em alguns casos, alimentar.",
            comoUsar = "Regue na medida certa, conforme a espécie, e mantenha com luz adequada.",
            alturaMediaM = 0.4f,
            palavras = listOf("plant", "flower", "tree", "planta", "flor", "árvore", "arvore")
        ),
        KBEntry(
            nome = "Banana", categoria = "alimento",
            oQueE = "Uma banana, fruta tropical rica em potássio.",
            praQueServe = "Alimentar com energia rápida e saciedade.",
            comoUsar = "Descasque e coma. Ótima antes de atividades físicas.",
            alturaMediaM = 0.18f,
            palavras = listOf("banana")
        ),
        KBEntry(
            nome = "Maçã", categoria = "alimento",
            oQueE = "Uma maçã, fruta crocante e doce.",
            praQueServe = "Alimentar com fibras e vitaminas.",
            comoUsar = "Lave bem em água corrente antes de comer.",
            alturaMediaM = 0.09f,
            palavras = listOf("apple", "maçã", "maca")
        ),
        KBEntry(
            nome = "Comida", categoria = "alimento",
            oQueE = "Comida, alimento preparado para consumo.",
            praQueServe = "Nutrir o corpo com energia e nutrientes.",
            comoUsar = "Coma sentado, mastigue bem e prefira alimentos frescos e variados.",
            alturaMediaM = 0.1f,
            palavras = listOf("food", "meal", "dish", "pizza", "sandwich", "cake", "bread", "comida", "alimento")
        ),
        KBEntry(
            nome = "Cachorro", categoria = "animal",
            oQueE = "Um cachorro, animal doméstico da espécie canina, o melhor amigo do homem.",
            praQueServe = "Companhia, guarda e auxílio em tarefas. Comportamento estimado: normalmente dócil e leal.",
            comoUsar = "Como agir: aproxime-se com calma, estenda a mão para ele cheirar e respeite o espaço. Se rosnar ou mostrar os dentes, afaste-se devagar.",
            alturaMediaM = 0.5f,
            palavras = listOf("dog", "puppy", "cachorro", "cão", "cao")
        ),
        KBEntry(
            nome = "Gato", categoria = "animal",
            oQueE = "Um gato, animal doméstico felino, independente e ágil.",
            praQueServe = "Companhia e controle de pragas. Comportamento estimado: calmo e curioso.",
            comoUsar = "Como agir: faça carinho com suavidade, evite puxar a cauda e respeite quando ele quiser ficar sozinho.",
            alturaMediaM = 0.3f,
            palavras = listOf("cat", "kitten", "gato")
        ),
        KBEntry(
            nome = "Pássaro", categoria = "animal",
            oQueE = "Um pássaro ou ave, animal com penas e asas.",
            praQueServe = "Parte da natureza, canta, espalha sementes e controla insetos.",
            comoUsar = "Como agir: observe sem assustar. Não toque em aves feridas sem necessidade, chame ajuda ambiental.",
            alturaMediaM = 0.2f,
            palavras = listOf("bird", "pássaro", "passaro", "ave")
        ),
        KBEntry(
            nome = "Cavalo", categoria = "animal",
            oQueE = "Um cavalo, animal grande usado para montaria e trabalho.",
            praQueServe = "Transporte, trabalho rural, esporte e lazer.",
            comoUsar = "Como agir: aproxime-se pelo lado, fala calma, nunca por trás. Use sempre equipamento de proteção ao montar.",
            alturaMediaM = 1.5f,
            palavras = listOf("horse", "cavalo")
        ),
        KBEntry(
            nome = "Vaca", categoria = "animal",
            oQueE = "Uma vaca, animal de gado que produz leite.",
            praQueServe = "Produção de leite, carne e couro.",
            comoUsar = "Como agir: mantenha distância em propriedades alheias e não se aproxime de bezerros com a mãe por perto.",
            alturaMediaM = 1.4f,
            palavras = listOf("cow", "cattle", "vaca", "gado")
        ),
        KBEntry(
            nome = "Peixe", categoria = "animal",
            oQueE = "Um peixe, animal aquático que respira por brânquias.",
            praQueServe = "Alimentação, equilíbrio da vida aquática e criação em aquários.",
            comoUsar = "Como agir: no aquário, alimente na medida. Em rios e mar, respeite a natureza e não jogue lixo.",
            alturaMediaM = 0.2f,
            palavras = listOf("fish", "peixe")
        ),
        KBEntry(
            nome = "Borboleta", categoria = "animal",
            oQueE = "Uma borboleta, inseto colorido que simboliza transformação.",
            praQueServe = "Polinização das flores e equilíbrio da natureza.",
            comoUsar = "Como agir: apenas observe e fotografe. Não capture, ela é frágil e livre.",
            alturaMediaM = 0.08f,
            palavras = listOf("butterfly", "borboleta")
        ),
        KBEntry(
            nome = "Abelha", categoria = "animal",
            oQueE = "Uma abelha, inseto que produz mel e poliniza as plantas.",
            praQueServe = "Polinização e produção de mel.",
            comoUsar = "Como agir: mantenha a calma e se afaste devagar. Não ataque, ela só ferroa em defesa.",
            perigoso = true,
            aviso = "A ferroada dói e pode causar alergia grave em algumas pessoas. Afaste-se sem agitar os braços.",
            alturaMediaM = 0.03f,
            palavras = listOf("bee", "wasp", "abelha")
        ),
        KBEntry(
            nome = "Carro", categoria = "objeto",
            oQueE = "Um automóvel, veículo de quatro rodas.",
            praQueServe = "Transporte de pessoas e cargas no dia a dia.",
            comoUsar = "Dirija apenas com habilitação, cinto de segurança e respeitando as leis de trânsito.",
            perigoso = true,
            aviso = "Veículo em movimento pode atropelar. Atenção ao trânsito.",
            alturaMediaM = 1.5f,
            palavras = listOf("car", "vehicle", "automobile", "carro", "automóvel", "automovel")
        ),
        KBEntry(
            nome = "Ônibus", categoria = "objeto",
            oQueE = "Um ônibus, veículo de transporte coletivo.",
            praQueServe = "Levar passageiros pela cidade em linhas regulares.",
            comoUsar = "Embarque no ponto, pague a passagem e segure-se nas barras durante a viagem.",
            alturaMediaM = 3.0f,
            palavras = listOf("bus", "ônibus", "onibus")
        ),
        KBEntry(
            nome = "Motocicleta", categoria = "objeto",
            oQueE = "Uma motocicleta, veículo de duas rodas.",
            praQueServe = "Transporte ágil e econômico.",
            comoUsar = "Use capacete, habilitação e dirija com prudência, ela exige equilíbrio.",
            perigoso = true,
            aviso = "Acidentes de moto são graves. Atenção redobrada no trânsito.",
            alturaMediaM = 1.1f,
            palavras = listOf("motorcycle", "motorbike", "motocicleta", "moto")
        ),
        KBEntry(
            nome = "Bicicleta", categoria = "objeto",
            oQueE = "Uma bicicleta, veículo de duas rodas movido a pedal.",
            praQueServe = "Transporte sustentável, exercício e lazer.",
            comoUsar = "Ajuste o selim, use capacete e pedale com atenção ao trânsito.",
            alturaMediaM = 1.0f,
            palavras = listOf("bicycle", "bike", "bicicleta")
        ),
        KBEntry(
            nome = "Avião", categoria = "objeto",
            oQueE = "Um avião, veículo aéreo de transporte.",
            praQueServe = "Viagens rápidas e longas entre cidades e países.",
            comoUsar = "Viaje com documentos, faça check-in e siga as instruções de segurança da tripulação.",
            alturaMediaM = 4.0f,
            palavras = listOf("airplane", "aircraft", "airliner", "avião", "aviao")
        ),
        KBEntry(
            nome = "Barco", categoria = "objeto",
            oQueE = "Um barco, embarcação que navega na água.",
            praQueServe = "Navegação, pesca e passeios.",
            comoUsar = "Use colete salva-vidas, respeite a lotação e confira o tempo antes de sair ao mar.",
            alturaMediaM = 2.0f,
            palavras = listOf("boat", "ship", "barco", "navio")
        ),
        KBEntry(
            nome = "Bola", categoria = "objeto",
            oQueE = "Uma bola, objeto esférico usado em esportes e brincadeiras.",
            praQueServe = "Praticar esportes como futebol, vôlei e brincar.",
            comoUsar = "Chute, lance ou rebata conforme o esporte escolhido.",
            alturaMediaM = 0.22f,
            palavras = listOf("ball", "football", "soccer", "bola")
        ),
        KBEntry(
            nome = "Brinquedo", categoria = "objeto",
            oQueE = "Um brinquedo ou urso de pelúcia, objeto de diversão.",
            praQueServe = "Diversão e desenvolvimento infantil.",
            comoUsar = "Brinque com cuidado e guarde após o uso para durar mais.",
            alturaMediaM = 0.25f,
            palavras = listOf("toy", "teddy", "plush", "brinquedo", "pelúcia", "pelucia")
        ),
        KBEntry(
            nome = "Pessoa", categoria = "humano",
            oQueE = "Uma pessoa, ser humano.",
            praQueServe = "O VigIA analisa o rosto para estimar emoção, idade e sexo.",
            comoUsar = "Aponte a câmera para o rosto, mantenha o celular parado e toque no rosto para identificar ou registrar.",
            alturaMediaM = 1.7f,
            palavras = listOf("person", "people", "human", "pessoa", "gente")
        )
    )

    fun find(label: String): KBEntry? {
        val l = label.lowercase()
        return entries.firstOrNull { e -> e.palavras.any { p -> l.contains(p) } }
    }

    /** Cria uma entrada genérica para rótulos que ainda não estão no bunker. */
    fun entradaGenerica(label: String): KBEntry {
        val nome = label.trim().replaceFirstChar { it.uppercase() }
        return KBEntry(
            nome = nome,
            categoria = "objeto",
            oQueE = "Identificado como $nome pelo meu bunker de dados.",
            praQueServe = "Ainda estou aprendendo sobre este item. Nas próximas versões saberei mais.",
            comoUsar = "Por enquanto, posso informar a distância estimada e avisar se parecer perigoso.",
            alturaMediaM = 0.3f,
            palavras = listOf(label.lowercase())
        )
    }

    fun resumoCurto(e: KBEntry): String = "${e.nome} — ${e.oQueE}"

    fun descricaoLonga(e: KBEntry, distanciaM: Float?): String {
        val sb = StringBuilder()
        sb.append("Isso é: ${e.nome}. ")
        sb.append(e.oQueE).append(" ")
        sb.append(e.praQueServe).append(" ")
        sb.append(e.comoUsar)
        if (distanciaM != null) {
            sb.append(" Distância estimada: ${formatarDistancia(distanciaM)}.")
        }
        if (e.perigoso) {
            sb.append(" Atenção: ").append(e.aviso)
        } else {
            sb.append(" Não parece ser perigoso.")
        }
        return sb.toString()
    }

    fun formatarDistancia(d: Float): String =
        if (d < 1f) "${(d * 100).toInt()} centímetros" else String.format(java.util.Locale("pt", "BR"), "%.1f metros", d)
}
