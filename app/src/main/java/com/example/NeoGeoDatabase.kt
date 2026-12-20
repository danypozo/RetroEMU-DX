package com.example

/**
 * Base de datos integrada de juegos oficiales de Neo Geo y Neo Geo CD.
 * Proporciona los títulos canónicos y metadatos en castellano (descripción, fecha de lanzamiento,
 * desarrollador, editor, género y jugadores) para generar gamelist.xml y optimizar el scraper.
 */
data class NeoGeoMetadata(
    val title: String,
    val desc: String = "",
    val releaseDate: String = "",
    val developer: String = "",
    val publisher: String = "",
    val genre: String = "",
    val players: String = "2"
)

object NeoGeoDatabase {

    val entries: Map<String, NeoGeoMetadata> = mapOf(
        "sonicwi2" to NeoGeoMetadata(
            title = "Aero Fighters 2",
            desc = "Shoot 'em up vertical en el que pilotas cazas de combate internacionales usando disparo principal y bombas especiales devastadoras. Recoge potenciadores 'P' y 'F' al destruir estructuras y enemigos blindados para llevar tu potencia de fuego al máximo nivel.",
            releaseDate = "19940826T000000",
            developer = "Video System Co., Ltd.",
            publisher = "Video System Co., Ltd.",
            genre = "Acción, Disparos",
            players = "2"
        ),
        "sonicwi3" to NeoGeoMetadata(
            title = "Aero Fighters 3",
            desc = "Tercera entrega de la saga Aero Fighters. Elige entre 10 aviones de combate y ábrete paso a través de fases con rutas ramificadas, bombas especiales, mejoras de armamento e intensos duelos aéreos contra extravagantes jefes finales.",
            releaseDate = "19951012T000000",
            developer = "Video System Co., Ltd.",
            publisher = "Video System Co., Ltd.",
            genre = "Acción, Disparos",
            players = "2"
        ),
        "aof" to NeoGeoMetadata(
            title = "Art of Fighting",
            desc = "¡Yuri Sakazaki ha sido secuestrada! Su hermano mayor Ryo Sakazaki y su mejor amigo Robert Garcia recorren las peligrosas calles de South Town en su busca. Destaca por su cámara con zoom dinámico, daño facial visible en los luchadores y la barra de espíritu para ejecutar técnicas especiales.",
            releaseDate = "19920924T000000",
            developer = "SNK",
            publisher = "SNK of America",
            genre = "Lucha",
            players = "2"
        ),
        "aof2" to NeoGeoMetadata(
            title = "Art of Fighting 2",
            desc = "Ambientado un año antes del original, Art of Fighting 2 incorpora a Yuri Sakazaki, Takuma y Eiji Kisaragi al plantel mientras los luchadores compiten en el primer torneo King of Fighters convocado por Geese Howard.",
            releaseDate = "19940203T000000",
            developer = "SNK",
            publisher = "SNK of America",
            genre = "Lucha",
            players = "2"
        ),
        "aof3" to NeoGeoMetadata(
            title = "Art of Fighting 3: The Path of the Warrior",
            desc = "En esta tercera entrega de la saga Art of Fighting, el protagonismo pasa a Robert Garcia, quien viaja a México para ayudar a su amiga de la infancia Freia Lawrence. Cuenta con animaciones fluidas por captura de movimiento y el sistema Ultimate K.O.",
            releaseDate = "19960426T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "bangbead" to NeoGeoMetadata(
            title = "Bang Bead",
            desc = "Frenético juego arcade deportivo de Visco para Neo Geo. Elige entre 9 carismáticos personajes, despeja todas las estrellas situadas detrás de tu rival haciendo rebotar el proyectil y anota en su portería antes de que se agote el tiempo.",
            releaseDate = "20000101T000000",
            developer = "Visco Corporation",
            publisher = "Visco Corporation",
            genre = "Acción, Deportes",
            players = "2"
        ),
        "flipshot" to NeoGeoMetadata(
            title = "Battle Flip Shot",
            desc = "Duelos futuristas en arena donde los contendientes utilizan escudos reflectores para devolver esferas de energía a gran velocidad, destruir las dianas del adversario y defender su propia línea de meta.",
            releaseDate = "19980101T000000",
            developer = "Visco Corporation",
            publisher = "Visco Corporation",
            genre = "Deportes",
            players = "2"
        ),
        "blazstar" to NeoGeoMetadata(
            title = "Blazing Star",
            desc = "Los planetas Remuria y Mutras llevan siglos atrapados en una guerra interplanetaria. Cuatro pilotos se rebelan contra la supercomputadora orgánica Brawshella para recuperar su humanidad en uno de los shoot 'em ups horizontales más espectaculares de Neo Geo.",
            releaseDate = "19980219T000000",
            developer = "Yumekobo Co., Ltd.",
            publisher = "SNK",
            genre = "Disparos",
            players = "2"
        ),
        "bjourney" to NeoGeoMetadata(
            title = "Blue's Journey",
            desc = "El pacífico planeta Raguy ha sido invadido por la malvada tribu Daruma. En la piel del joven héroe Blue, utiliza hojas como arma para aturdir y lanzar enemigos, encógete para explorar pasadizos secretos y rescata a la princesa Fa en este colorido juego de plataformas.",
            releaseDate = "19910101T000000",
            developer = "ADK",
            publisher = "SNK",
            genre = "Acción, Plataformas",
            players = "2"
        ),
        "breakers" to NeoGeoMetadata(
            title = "Breakers",
            desc = "El Torneo del Instinto de Lucha (FIST) reúne en Hong Kong a los artistas marciales más letales del mundo para enfrentarse al espíritu demoníaco Bai-Hu. Destaca por su jugabilidad rápida, sistema de cancelaciones y combates muy equilibrados.",
            releaseDate = "19960321T000000",
            developer = "Visco Corporation",
            publisher = "SNK of America",
            genre = "Lucha",
            players = "2"
        ),
        "breakrev" to NeoGeoMetadata(
            title = "Breakers Revenge",
            desc = "Versión mejorada del juego de lucha 2D de Visco que añade al ninja Saizo Tobikageno como nuevo personaje jugable, reequilibra toda la plantilla e introduce nuevas cancelaciones y ajustes de velocidad.",
            releaseDate = "19980702T000000",
            developer = "Visco Corporation",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "burningf" to NeoGeoMetadata(
            title = "Burning Fight",
            desc = "Beat 'em up callejero ambientado en Osaka, Japón. Los detectives de policía de Nueva York Duke y Billy, junto al maestro de karate Ryu, se enfrentan al sindicato criminal yakuza Heiwa-Gumi a través de galerías comerciales, trenes y muelles.",
            releaseDate = "19910809T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha, Beat 'em Up",
            players = "2"
        ),
        "cyberlip" to NeoGeoMetadata(
            title = "Cyber-Lip",
            desc = "Juego de acción y disparos de desplazamiento lateral en el que los soldados cíborg Rick y Brook se infiltran en bases militares para destruir una supercomputadora rebelde que controla un ejército de androides y criaturas biomecánicas.",
            releaseDate = "19910701T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción, Disparos",
            players = "2"
        ),
        "doubledr" to NeoGeoMetadata(
            title = "Double Dragon",
            desc = "Adaptación a la lucha uno contra uno de la mítica franquicia Double Dragon para Neo Geo, protagonizada por Billy y Jimmy Lee, Abobo y Duke, con transformaciones especiales y ataques cargados.",
            releaseDate = "19950303T000000",
            developer = "Technōs Japan",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "eightman" to NeoGeoMetadata(
            title = "Eight Man",
            desc = "Beat 'em up de acción trepidante basado en el clásico manga y anime japonés. Corre a velocidad supersónica encarnando a Eight Man para derrotar hordas de robots y maquinaria militar futurista.",
            releaseDate = "19911101T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción",
            players = "2"
        ),
        "fatfury1" to NeoGeoMetadata(
            title = "Fatal Fury: King of Fighters",
            desc = "Los hermanos Terry y Andy Bogard, junto al campeón de Muay Thai Joe Higashi, participan en el torneo King of Fighters organizado en South Town por el mafioso Geese Howard para vengar la muerte de su padre adoptivo Jeff Bogard.",
            releaseDate = "19911220T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "fatfury2" to NeoGeoMetadata(
            title = "Fatal Fury 2",
            desc = "El noble alemán Wolfgang Krauser patrocina un nuevo torneo King of Fighters a escala mundial. Introduce a personajes legendarios como Mai Shiranui y Kim Kaphwan, mejorando el sistema de combate en dos planos de profundidad.",
            releaseDate = "19930305T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "fatfury3" to NeoGeoMetadata(
            title = "Fatal Fury 3: Road to the Final Victory",
            desc = "South Town vuelve a ser el escenario de la batalla por los pergaminos secretos de la inmortalidad de los hermanos Jin. Introduce el sistema Oversway de tres planos de movimiento, bloqueo aéreo y combos encadenados.",
            releaseDate = "19950421T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "fatfursp" to NeoGeoMetadata(
            title = "Fatal Fury Special",
            desc = "Edición especial de ensueño que reúne a los luchadores de Fatal Fury y Fatal Fury 2, haciendo jugables a los jefes Billy Kane, Axel Hawk, Laurence Blood, Geese Howard y Wolfgang Krauser, además de Ryo Sakazaki como invitado secreto.",
            releaseDate = "19930916T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "fbfrenzy" to NeoGeoMetadata(
            title = "Football Frenzy",
            desc = "Intenso juego arcade de fútbol americano que aprovecha el escalado de sprites de Neo Geo para ofrecer placajes contundentes, pases largos y jugadas estratégicas de alta tensión.",
            releaseDate = "19920221T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Deportes",
            players = "2"
        ),
        "galaxyfg" to NeoGeoMetadata(
            title = "Galaxy Fight: Universal Warriors",
            desc = "Torneo de lucha intergaláctico a través de ocho planetas con escenarios sin bordes de desplazamiento continuo y cámara con zoom dinámico.",
            releaseDate = "19950101T000000",
            developer = "Sunsoft",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "garou" to NeoGeoMetadata(
            title = "Garou: Mark of the Wolves",
            desc = "Obra maestra de la lucha 2D de SNK. Rock Howard, hijo de Geese Howard criado por Terry Bogard, participa en el torneo Maximum Mayhem en Second Southtown con los sistemas tácticos T.O.P. y defensa precisa Just Defend.",
            releaseDate = "19991126T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "gpilots" to NeoGeoMetadata(
            title = "Ghost Pilots",
            desc = "Shoot 'em up vertical de ambientación bélica en el que pilotas un hidroavión equipado con ametralladoras y bombas tácticas frente a una colosal armada de acorazados y fortalezas aéreas.",
            releaseDate = "19910701T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción, Disparos",
            players = "2"
        ),
        "ghostlop" to NeoGeoMetadata(
            title = "Ghostlop",
            desc = "Original juego arcade de puzles competitivo desarrollado por Data East en el que lanzas esferas para alternar colores y eliminar fantasmas en cadena.",
            releaseDate = "19960101T000000",
            developer = "Data East Corporation",
            publisher = "SNK",
            genre = "Puzle",
            players = "2"
        ),
        "kotm" to NeoGeoMetadata(
            title = "King of the Monsters",
            desc = "Colosales monstruos kaiju se enfrentan en grandes metrópolis japonesas, arrasando rascacielos, tanques del ejército y tendidos eléctricos en combates de lucha libre a escala gigante.",
            releaseDate = "19910701T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "kotm2" to NeoGeoMetadata(
            title = "King of the Monsters 2: The Next Thing",
            desc = "Los monstruos gigantes regresan como defensores de la Tierra en niveles de avance lateral y destrucción urbana para detener una invasión alienígena liderada por Famardy.",
            releaseDate = "19920619T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha, Beat 'em Up",
            players = "2"
        ),
        "lresort" to NeoGeoMetadata(
            title = "Last Resort",
            desc = "Shoot 'em up horizontal de estética cyberpunk con una cápsula satélite multidireccional que absorbe proyectiles enemigos y puede lanzarse como un devastador ariete de energía.",
            releaseDate = "19920424T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Disparos",
            players = "2"
        ),
        "lbowling" to NeoGeoMetadata(
            title = "League Bowling",
            desc = "Divertido juego arcade de bolos de SNK para hasta 4 jugadores con selección de peso de bola, control de efecto y simpáticas animaciones en cada pleno.",
            releaseDate = "19910701T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Deportes",
            players = "4"
        ),
        "magdrop2" to NeoGeoMetadata(
            title = "Magical Drop II",
            desc = "Rápido juego de puzles competitivo inspirado en las cartas del tarot donde recoges y lanzas esferas de colores para formar reacciones en cadena y enviar bloques al rival.",
            releaseDate = "19960419T000000",
            developer = "Data East Corporation",
            publisher = "SNK",
            genre = "Puzle",
            players = "2"
        ),
        "magdrop3" to NeoGeoMetadata(
            title = "Magical Drop III",
            desc = "La entrega más completa de la saga Magical Drop, con 16 personajes del tarot, modo aventura en tablero y un ritmo de combos vertiginoso.",
            releaseDate = "19970425T000000",
            developer = "Data East Corporation",
            publisher = "SNK",
            genre = "Puzle",
            players = "2"
        ),
        "maglord" to NeoGeoMetadata(
            title = "Magician Lord",
            desc = "Acompaña al mago Elta a través de ocho mundos de fantasía para recuperar los libros de la sabiduría, adoptando transformaciones elementales como dragón, ninja o samurái para derrotar a Gal Agiese.",
            releaseDate = "19910702T000000",
            developer = "ADK",
            publisher = "SNK",
            genre = "Acción, Plataformas",
            players = "2"
        ),
        "mslug" to NeoGeoMetadata(
            title = "Metal Slug",
            desc = "El legendario clásico de acción y disparos en el que Marco Rossi y Tarma Roving, del escuadrón Peregrine Falcon, se enfrentan al ejército rebelde del General Morden a bordo del tanque SV-001.",
            releaseDate = "19960524T000000",
            developer = "Nazca",
            publisher = "SNK",
            genre = "Acción, Disparos",
            players = "2"
        ),
        "mslug2" to NeoGeoMetadata(
            title = "Metal Slug 2",
            desc = "El General Morden regresa aliado con invasores marcianos en esta secuela que incorpora a Eri Kasamoto y Fiolina Germi, nuevos vehículos como el Slugoid y el Camel Slug, y transformaciones en momia.",
            releaseDate = "19980402T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción, Disparos",
            players = "2"
        ),
        "mslugx" to NeoGeoMetadata(
            title = "Metal Slug X",
            desc = "Versión rediseñada y mejorada de Metal Slug 2 que elimina las ralentizaciones, redistribuye los enemigos e introduce nuevas armas como el Iron Lizard y el Drop Shot.",
            releaseDate = "19990318T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción, Disparos",
            players = "2"
        ),
        "mslug3" to NeoGeoMetadata(
            title = "Metal Slug 3",
            desc = "Considerado la cumbre de la saga, ofrece enormes misiones con rutas alternativas, fases submarinas y espaciales, elefantes artillados, transformaciones en zombi y una épica batalla final.",
            releaseDate = "20000601T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción, Disparos",
            players = "2"
        ),
        "mslug4" to NeoGeoMetadata(
            title = "Metal Slug 4",
            desc = "Trevor Spacey y Nadia Cassel se unen a Marco y Fio para detener al sindicato ciberterrorista Amadeus, incorporando la doble ametralladora pesada y el sistema de bonificación por medallas.",
            releaseDate = "20020719T000000",
            developer = "Mega Enterprise",
            publisher = "Playmore Corporation",
            genre = "Acción, Disparos",
            players = "2"
        ),
        "mslug5" to NeoGeoMetadata(
            title = "Metal Slug 5",
            desc = "El escuadrón Peregrine Falcon se enfrenta al misterioso Ejército Ptolemaico en una entrega que añade la maniobra de deslizamiento táctico y el mecha bípedo Slug Gunner.",
            releaseDate = "20031101T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción, Disparos",
            players = "2"
        ),
        "mutnat" to NeoGeoMetadata(
            title = "Mutation Nation",
            desc = "Beat 'em up postapocalíptico en el que Johnny y Ricky combaten contra criaturas mutadas genéticamente en los suburbios utilizando ataques especiales elementales.",
            releaseDate = "19920422T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción, Lucha",
            players = "2"
        ),
        "nam1975" to NeoGeoMetadata(
            title = "NAM-1975",
            desc = "Juego de acción y disparos en perspectiva frontal lanzado junto al sistema Neo Geo, en el que dos soldados se abren paso entre fuego cruzado, tanques y helicópteros para rescatar a un científico secuestrado.",
            releaseDate = "19910701T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción, Disparos",
            players = "2"
        ),
        "neomrdo" to NeoGeoMetadata(
            title = "Neo Mr. Do!",
            desc = "Renovada adaptación arcade del clásico Mr. Do!, en la que excavas túneles por jardines, recolectas cerezas y aplastas a los monstruos perseguidores con manzanas gigantes.",
            releaseDate = "19970626T000000",
            developer = "Visco Corporation",
            publisher = "SNK",
            genre = "Acción, Puzle",
            players = "2"
        ),
        "neocup98" to NeoGeoMetadata(
            title = "Neo Geo Cup '98: The Road to the Victory",
            desc = "Edición especial de fútbol arcade ambientada en el campeonato mundial de 1998 con 73 selecciones nacionales, pases precisos, voleas y rondas clasificatorias.",
            releaseDate = "19980303T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Deportes",
            players = "2"
        ),
        "nitd" to NeoGeoMetadata(
            title = "Nightmare in the Dark",
            desc = "Juego arcade de plataformas de pantalla fija en el que el guardián de un cementerio envuelve en llamas a goblins, esqueletos y vampiros para convertirlos en bolas de fuego gigantes.",
            releaseDate = "20000101T000000",
            developer = "Eleven, Gavaking",
            publisher = "SNK",
            genre = "Plataformas",
            players = "2"
        ),
        "ncombat" to NeoGeoMetadata(
            title = "Ninja Combat",
            desc = "Los ninjas Joe y Hayabusa asaltan la fortaleza del clan Kage Ichizoku utilizando shurikens, técnicas ninjutsu y reclutando a guerreros aliados tras liberarlos.",
            releaseDate = "19910701T000000",
            developer = "ADK",
            publisher = "SNK",
            genre = "Lucha, Acción",
            players = "2"
        ),
        "ncommand" to NeoGeoMetadata(
            title = "Ninja Commando",
            desc = "Juego de acción y disparos de vista cenital donde tres comandos ninja viajan a través del tiempo, desde el Antiguo Egipto hasta la Segunda Guerra Mundial, para impedir que el villano Spider altere la historia.",
            releaseDate = "19920529T000000",
            developer = "ADK",
            publisher = "SNK",
            genre = "Acción, Disparos",
            players = "2"
        ),
        "overtop" to NeoGeoMetadata(
            title = "OverTop",
            desc = "Carreras arcade en perspectiva isométrica a través de asfalto, dunas desérticas y puertos de montaña nevados al volante de deportivos, motocicletas, todoterrenos y camiones.",
            releaseDate = "19960524T000000",
            developer = "ADK",
            publisher = "SNK",
            genre = "Carreras",
            players = "2"
        ),
        "panicbom" to NeoGeoMetadata(
            title = "Bomberman: Panic Bomber",
            desc = "Juego de puzles de bloques protagonizado por Bomberman, donde alineas cabezas de colores para acumular bombas encadenadas y provocar explosiones masivas en la pantalla del rival.",
            releaseDate = "19940101T000000",
            developer = "Hudson Soft",
            publisher = "SNK",
            genre = "Puzle",
            players = "2"
        ),
        "popbounc" to NeoGeoMetadata(
            title = "Pop 'n Bounce",
            desc = "Colorido juego arcade de habilidad y puzles estilo rompeladrillos en el que haces rebotar esferas para eliminar criaturas fantásticas en niveles llenos de bonificaciones.",
            releaseDate = "19970101T000000",
            developer = "Video System Co., Ltd.",
            publisher = "Video System Co., Ltd.",
            genre = "Puzle",
            players = "2"
        ),
        "preisle2" to NeoGeoMetadata(
            title = "Prehistoric Isle 2",
            desc = "Espectacular shoot 'em up horizontal en el que pilotas un helicóptero de asalto para rescatar supervivientes mientras abates pterodáctilos, velocirraptores y colosales tiranosaurios.",
            releaseDate = "19990926T000000",
            developer = "Yumekobo Co., Ltd.",
            publisher = "SNK",
            genre = "Disparos",
            players = "2"
        ),
        "pulstar" to NeoGeoMetadata(
            title = "Pulstar",
            desc = "Aclamado shoot 'em up horizontal con gráficos prerenderizados, cañón de plasma recargable, cápsula defensiva Voyager y desafiantes escenarios espaciales.",
            releaseDate = "19950929T000000",
            developer = "Aicom",
            publisher = "SNK",
            genre = "Disparos",
            players = "2"
        ),
        "pbobblen" to NeoGeoMetadata(
            title = "Puzzle Bobble",
            desc = "El célebre juego de puzles de Taito protagonizado por los dragones Bub y Bob, donde disparas burbujas de colores desde la base para hacerlas estallar antes de que descienda el techo.",
            releaseDate = "19941221T000000",
            developer = "Taito",
            publisher = "SNK",
            genre = "Puzle",
            players = "2"
        ),
        "pbobbl2n" to NeoGeoMetadata(
            title = "Puzzle Bobble 2",
            desc = "Secuela del clásico de Taito que introduce rutas ramificadas en el mapa, burbujas especiales como la burbuja estrella y un completo modo torneo contra peculiares rivales.",
            releaseDate = "19990801T000000",
            developer = "Taito",
            publisher = "SNK",
            genre = "Puzle",
            players = "2"
        ),
        "puzzledp" to NeoGeoMetadata(
            title = "Puzzle De Pon!",
            desc = "Adictivo puzle de burbujas de temática zodiacal en el que debes despejar los grupos de esferas que rodean el emblema central para liberarlo dentro del límite de tiempo.",
            releaseDate = "19951127T000000",
            developer = "Visco Corporation",
            publisher = "SNK",
            genre = "Puzle",
            players = "2"
        ),
        "puzzldpr" to NeoGeoMetadata(
            title = "Puzzle de Pon! R",
            desc = "Edición revisada y ampliada de Puzzle De Pon! con nuevos tableros, desafíos de mayor velocidad y emblemas astrológicos inéditos.",
            releaseDate = "19970101T000000",
            developer = "Visco Corporation",
            publisher = "SNK",
            genre = "Puzle",
            players = "2"
        ),
        "ridhero" to NeoGeoMetadata(
            title = "Riding Hero",
            desc = "Juego de motociclismo de velocidad que combina un modo campeonato mundial con un modo historia con toques de rol en el que mejoras tu moto para competir en las 8 horas de resistencia de Suzuka.",
            releaseDate = "19910701T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Carreras",
            players = "2"
        ),
        "roboarmy" to NeoGeoMetadata(
            title = "Robo Army",
            desc = "Los cíborgs militares Maxima y Rocky se abren paso a puñetazos a través de legiones de androides y bestias mecánicas para derrocar al ejército robotizado Hell Jeed.",
            releaseDate = "19911220T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción, Lucha",
            players = "2"
        ),
        "sengoku" to NeoGeoMetadata(
            title = "Sengoku",
            desc = "Beat 'em up sobrenatural en el que dos luchadores viajan entre una ciudad devastada y dimensiones espirituales del Japón feudal, invocando los espíritus de un samurái, un perro lobo y un ninja.",
            releaseDate = "19910701T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción, Lucha",
            players = "2"
        ),
        "sengoku2" to NeoGeoMetadata(
            title = "Sengoku 2",
            desc = "Los guerreros místicos empuñan su espada a través de distintas épocas históricas, desde el Japón feudal hasta la Segunda Guerra Mundial, para impedir la conquista del señor oscuro Tengu.",
            releaseDate = "19930409T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción, Lucha",
            players = "2"
        ),
        "sengoku3" to NeoGeoMetadata(
            title = "Sengoku 3",
            desc = "La entrega más técnica y espectacular de la trilogía Sengoku, con profundos combos de artes marciales y armas blancas, magia ninja elemental y jefes que se unen a tu grupo.",
            releaseDate = "20011025T000000",
            developer = "Noise Factory",
            publisher = "SNK",
            genre = "Acción, Lucha",
            players = "2"
        ),
        "shocktro" to NeoGeoMetadata(
            title = "Shock Troopers",
            desc = "Frenético juego de acción y disparos multidireccional en el que eliges a un lobo solitario o un escuadrón de 3 mercenarios intercambiables a través de rutas de jungla, montaña o valle.",
            releaseDate = "19970101T000000",
            developer = "Saurus",
            publisher = "SNK of America",
            genre = "Disparos, Acción",
            players = "2"
        ),
        "shocktr2" to NeoGeoMetadata(
            title = "Shock Troopers: 2nd Squad",
            desc = "Cuatro nuevos mercenarios combaten contra la corporación militar DIO utilizando tanques, vehículos blindados y armamento pesado en escenarios con sprites prerenderizados.",
            releaseDate = "19990624T000000",
            developer = "Saurus",
            publisher = "SNK",
            genre = "Acción, Disparos",
            players = "2"
        ),
        "svc" to NeoGeoMetadata(
            title = "SNK vs. Capcom: SVC Chaos",
            desc = "Histórico cruce de lucha 2D en el hardware de Neo Geo que enfrenta a los luchadores más icónicos de SNK y Capcom con desplazamientos Front Grand Step y ataques definitivos Exceed.",
            releaseDate = "20030724T000000",
            developer = "SNK",
            publisher = "Playmore Corporation",
            genre = "Lucha",
            players = "2"
        ),
        "socbrawl" to NeoGeoMetadata(
            title = "Soccer Brawl",
            desc = "Fútbol cibernético futurista sin faltas en el que jugadores biónicos utilizan cañones de brazo, entradas eléctricas y superdisparos con efecto dentro de un estadio cerrado con muros de rebote.",
            releaseDate = "19920313T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción, Deportes",
            players = "2"
        ),
        "stakwin" to NeoGeoMetadata(
            title = "Stakes Winner",
            desc = "Emocionante simulador arcade de carreras de caballos purasangre con gestión de resistencia, posicionamiento en pelotón y prestigiosos grandes premios.",
            releaseDate = "19951027T000000",
            developer = "Saurus",
            publisher = "SNK",
            genre = "Deportes, Carreras",
            players = "2"
        ),
        "stakwin2" to NeoGeoMetadata(
            title = "Stakes Winner 2",
            desc = "Secuela de hípica arcade que amplía los hipódromos internacionales, añade mejoras para el caballo e introduce nuevas mecánicas de sprint y control del jockey.",
            releaseDate = "19961213T000000",
            developer = "Saurus",
            publisher = "SNK",
            genre = "Deportes, Carreras",
            players = "2"
        ),
        "sdodgeb" to NeoGeoMetadata(
            title = "Super Dodge Ball",
            desc = "Kunio-kun y sus rivales compiten en intensos partidos de balón prisionero llenos de humor, transformaciones y lanzamientos especiales devastadores.",
            releaseDate = "19960101T000000",
            developer = "Technōs Japan Corp.",
            publisher = "SNK",
            genre = "Deportes",
            players = "2"
        ),
        "ssideki" to NeoGeoMetadata(
            title = "Super Sidekicks",
            desc = "El primer gran clásico de fútbol arcade de SNK, en el que 12 selecciones internacionales compiten por la Copa SNK con un ritmo ágil y espectacular.",
            releaseDate = "19930219T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Deportes",
            players = "2"
        ),
        "ssideki2" to NeoGeoMetadata(
            title = "Super Sidekicks 2: The World Championship",
            desc = "Segunda entrega que revoluciona la saga con 48 selecciones nacionales, cámara en primera persona para ocasiones de gol, tandas de penaltis y campeonatos continentales.",
            releaseDate = "19940419T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Deportes",
            players = "2"
        ),
        "ssideki3" to NeoGeoMetadata(
            title = "Super Sidekicks 3: The Next Glory",
            desc = "64 equipos compiten en torneos mundiales y regionales con animaciones más fluidas, tabla de máximos goleadores y celebraciones cinemáticas.",
            releaseDate = "19950307T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Deportes",
            players = "2"
        ),
        "ssideki4" to NeoGeoMetadata(
            title = "The Ultimate 11: SNK Football Championship",
            desc = "Cuarta y última entrega de la saga Super Sidekicks, con 80 selecciones de todo el mundo, barra de potencia de equipo y desbloqueo de rivales especiales.",
            releaseDate = "19961016T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Deportes",
            players = "2"
        ),
        "twsoc96" to NeoGeoMetadata(
            title = "Tecmo World Soccer '96",
            desc = "Fútbol arcade rápido desarrollado por Tecmo con 32 selecciones nacionales, regates dinámicos, pases al hueco y modo campeonato mundial.",
            releaseDate = "19960101T000000",
            developer = "Tecmo",
            publisher = "Tecmo",
            genre = "Deportes",
            players = "2"
        ),
        "kof94" to NeoGeoMetadata(
            title = "The King of Fighters '94",
            desc = "Rugal Bernstein convoca el primer torneo The King of Fighters, reuniendo por primera vez en combates por equipos de 3 contra 3 a las estrellas de Fatal Fury, Art of Fighting, Ikari Warriors y Psycho Soldier.",
            releaseDate = "19941001T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "kof95" to NeoGeoMetadata(
            title = "The King of Fighters '95",
            desc = "El inicio de la saga de Orochi presenta por primera vez al eterno rival de Kyo Kusanagi, Iori Yagami, e incorpora la esperada función de edición libre de equipos.",
            releaseDate = "19950725T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "kof96" to NeoGeoMetadata(
            title = "The King of Fighters '96",
            desc = "Chizuru Kagura organiza el torneo para poner a prueba a los herederos de los tres tesoros sagrados frente al despertar de Goenitz. Renueva todos los sprites e introduce la esquiva con voltereta.",
            releaseDate = "19960730T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "kof97" to NeoGeoMetadata(
            title = "The King of Fighters '97",
            desc = "El épico desenlace de la saga de Orochi permite elegir entre los estilos de combate Advanced y Extra, introduciendo al New Faces Team y las versiones poseídas por el disturbio de la sangre.",
            releaseDate = "19970728T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "kof98" to NeoGeoMetadata(
            title = "The King of Fighters '98",
            desc = "Celebrado como uno de los mejores juegos de lucha de la historia, este 'Dream Match' reúne a 38 luchadores clásicos con una jugabilidad pulida al milímetro.",
            releaseDate = "19980923T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "kof99" to NeoGeoMetadata(
            title = "The King of Fighters '99: Millennium Battle",
            desc = "Comienza la saga del cártel secreto NESTS con la llegada de K' y Maxima, introduciendo equipos de 4 integrantes con el sistema táctico de asistencia Striker y los modos Counter y Armor.",
            releaseDate = "19990923T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "kof2000" to NeoGeoMetadata(
            title = "The King of Fighters 2000",
            desc = "Segundo capítulo de la saga NESTS con el debut de Kula Diamond y Vanessa, perfeccionando el sistema Active Striker con decenas de asistentes invitados de la historia de SNK.",
            releaseDate = "20001221T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "kof2001" to NeoGeoMetadata(
            title = "The King of Fighters 2001",
            desc = "Conclusión de la trilogía NESTS con un sistema táctico que permite elegir libremente cuántos luchadores activos (de 1 a 4) y cuántos Strikers entran en cada combate.",
            releaseDate = "20020314T000000",
            developer = "Brezzasoft, Eolith",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "kof2002" to NeoGeoMetadata(
            title = "The King of Fighters 2002",
            desc = "Segundo gran 'Dream Match' de la franquicia que regresa al formato clásico 3 contra 3 e introduce el sistema de cancelaciones rápidas Free Cancel y los devastadores ataques ocultos MAX2.",
            releaseDate = "20021010T000000",
            developer = "Eolith",
            publisher = "Playmore Corporation",
            genre = "Lucha",
            players = "2"
        ),
        "kof2003" to NeoGeoMetadata(
            title = "The King of Fighters 2003",
            desc = "Ash Crimson protagoniza la última entrega de KOF para Neo Geo, renovando la fórmula con relevos en tiempo real durante el combate y la designación de un líder de equipo.",
            releaseDate = "20040318T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "superspy" to NeoGeoMetadata(
            title = "The Super Spy",
            desc = "Juego de acción en primera persona en el que el agente secreto Roy Heart se infiltra en un rascacielos tomado por terroristas combatiendo cuerpo a cuerpo, con cuchillo y armas de fuego.",
            releaseDate = "19910701T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción, Disparos",
            players = "1"
        ),
        "trally" to NeoGeoMetadata(
            title = "Thrash Rally",
            desc = "Carreras de rally de vista cenital con derrapes constantes, campeonato mundial y una exigente ruta París-Dakar a bordo de coches de rally, buggies y camiones.",
            releaseDate = "19911221T000000",
            developer = "ADK",
            publisher = "SNK",
            genre = "Carreras",
            players = "2"
        ),
        "tophuntr" to NeoGeoMetadata(
            title = "Top Hunter: Roddy & Cathy",
            desc = "Los cazarrecompensas espaciales Roddy y Cathy utilizan sus brazos extensibles, saltan entre dos planos de profundidad y pilotan mechas para derrotar a los piratas galácticos Klapton.",
            releaseDate = "19941231T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Acción, Plataformas",
            players = "2"
        ),
        "tpgolf" to NeoGeoMetadata(
            title = "Top Player's Golf",
            desc = "Clásico simulador de golf de la primera hornada de Neo Geo con varios campos, lectura del viento, selección de palos y voces digitalizadas de caddie.",
            releaseDate = "19910701T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Deportes",
            players = "2"
        ),
        "twinspri" to NeoGeoMetadata(
            title = "Twinkle Star Sprites",
            desc = "Original mezcla competitiva de shoot 'em up vertical y puzle en la que provocas explosiones en cadena de enemigos para enviar proyectiles, hechizos y jefes a la pantalla de tu rival.",
            releaseDate = "19970131T000000",
            developer = "ADK",
            publisher = "SNK",
            genre = "Disparos, Puzle",
            players = "2"
        ),
        "viewpoin" to NeoGeoMetadata(
            title = "Viewpoint",
            desc = "Shoot 'em up en perspectiva isométrica con gráficos poligonales prerenderizados, una inolvidable banda sonora funk, escudos rotatorios y desafiantes jefes mecánicos.",
            releaseDate = "19921001T000000",
            developer = "Sammy",
            publisher = "SNK",
            genre = "Disparos",
            players = "2"
        ),
        "samsho" to NeoGeoMetadata(
            title = "Samurai Shodown",
            desc = "Revolucionario juego de lucha con armas blancas ambientado en el Japón del siglo XVIII. Introduce la barra de furia (POW) que multiplica el daño de los tajos y duelos de choque de espadas.",
            releaseDate = "19930707T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "samsho2" to NeoGeoMetadata(
            title = "Samurai Shodown II",
            desc = "Aclamada secuela que incorpora a Genjuro Kibagami y Cham Cham, añadiendo paradas defensivas, rodamientos evasivos y técnicas definitivas capaces de romper el arma del oponente.",
            releaseDate = "19941028T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "samsho3" to NeoGeoMetadata(
            title = "Samurai Shodown III",
            desc = "Tercera entrega de tono más oscuro y letal que introduce las variantes de estilo Slash (Chivalry) y Bust (Treachery) para cada espadachín, además de esquivas rápidas a la espalda del rival.",
            releaseDate = "19951115T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "samsho4" to NeoGeoMetadata(
            title = "Samurai Shodown IV: Amakusa's Revenge",
            desc = "Los guerreros asaltan el castillo de Shimabara para detener a Amakusa. Incorpora el sistema de combos de 14 impactos encadenados, explosión de furia e impactantes remates finales.",
            releaseDate = "19961025T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "samsho5" to NeoGeoMetadata(
            title = "Samurai Shodown V",
            desc = "Precuela de la primera entrega con 24 personajes jugables, medidor de fuerza de espada y el estado de concentración a cámara lenta.",
            releaseDate = "20031010T000000",
            developer = "Yuki Enterprise",
            publisher = "SNK Playmore",
            genre = "Lucha",
            players = "2"
        ),
        "samsh5sp" to NeoGeoMetadata(
            title = "Samurai Shodown V Special",
            desc = "La versión competitiva definitiva de Samurai Shodown V con todos los jefes clásicos jugables, equilibrio revisado y las técnicas de ejecución definitiva Zetsumei Ougi.",
            releaseDate = "20040422T000000",
            developer = "Yuki Enterprise",
            publisher = "SNK Playmore",
            genre = "Lucha",
            players = "2"
        ),
        "lastblad" to NeoGeoMetadata(
            title = "The Last Blade",
            desc = "Juego de lucha con armas ambientado en el crepúsculo de la era Bakumatsu japonesa, con una cuidada dirección artística, desvíos de espada (Repel) y elección entre los estilos Speed y Power.",
            releaseDate = "19971205T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "lastbla2" to NeoGeoMetadata(
            title = "The Last Blade 2",
            desc = "Obra cumbre de los duelos de katanas en 2D que añade el estilo EX, desvíos en el aire y una emotiva conclusión en torno al sellado de la Puerta del Infierno.",
            releaseDate = "19981125T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "rbff1" to NeoGeoMetadata(
            title = "Real Bout Fatal Fury",
            desc = "Evolución de Fatal Fury que agiliza los combos, añade barreras destruibles en los extremos del escenario con victoria por Ring Out y culmina el enfrentamiento contra Geese Howard.",
            releaseDate = "19951221T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "rbffspec" to NeoGeoMetadata(
            title = "Real Bout Fatal Fury Special",
            desc = "Entrega especial sin ataduras argumentales que redibuja los gráficos y escenarios, recupera el combate en dos planos y presenta a Nightmare Geese como jefe secreto.",
            releaseDate = "19970128T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "rbff2" to NeoGeoMetadata(
            title = "Real Bout Fatal Fury 2: The Newcomers",
            desc = "Li Xiangfei y el boxeador Rick Strowd debutan en una entrega de acción ultrarrápida con esquivas instantáneas de plano y contundentes contraataques Break Shot.",
            releaseDate = "19980320T000000",
            developer = "SNK",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "windj" to NeoGeoMetadata(
            title = "Windjammers",
            desc = "Adictivo deporte arcade de disco volador donde lanzas tiros curvos, globos y superlanzamientos especiales a toda velocidad para anotar en las zonas de puntuación del rival.",
            releaseDate = "19940217T000000",
            developer = "Data East Corporation",
            publisher = "SNK",
            genre = "Deportes",
            players = "2"
        ),
        "wjammers" to NeoGeoMetadata(
            title = "Windjammers",
            desc = "Adictivo deporte arcade de disco volador donde lanzas tiros curvos, globos y superlanzamientos especiales a toda velocidad para anotar en las zonas de puntuación del rival.",
            releaseDate = "19940217T000000",
            developer = "Data East Corporation",
            publisher = "SNK",
            genre = "Deportes",
            players = "2"
        ),
        "turfmast" to NeoGeoMetadata(
            title = "Neo Turf Masters",
            desc = "El aclamado juego de golf arcade de Nazca con seis golfistas internacionales, física de viento e inclinación muy intuitiva y cuatro campos alrededor del mundo.",
            releaseDate = "19960129T000000",
            developer = "Nazca",
            publisher = "SNK",
            genre = "Deportes",
            players = "2"
        ),
        "wakuwak7" to NeoGeoMetadata(
            title = "Waku Waku 7",
            desc = "Colorido y desenfadado juego de lucha 2D de Sunsoft con estética anime, siete carismáticos protagonistas que buscan las esferas legendarias y espectaculares ataques especiales.",
            releaseDate = "19961121T000000",
            developer = "Sunsoft",
            publisher = "SNK",
            genre = "Lucha",
            players = "2"
        ),
        "ironclad" to NeoGeoMetadata(
            title = "Ironclad",
            desc = "Shoot 'em up horizontal de estética steampunk lanzado para Neo Geo CD en el que controlas una nave acorazada acompañada de un módulo de combate acoplable con espolón y disparos variables.",
            releaseDate = "19960920T000000",
            developer = "Saurus",
            publisher = "SNK",
            genre = "Disparos",
            players = "2"
        ),
        "crswd2bl" to NeoGeoMetadata(
            title = "Crossed Swords II",
            desc = "Secuela exclusiva de Neo Geo CD de acción con espada y escudo en perspectiva frontal en primera persona, con tres héroes seleccionables, magia y subida de nivel.",
            releaseDate = "19950502T000000",
            developer = "ADK",
            publisher = "SNK",
            genre = "Acción, Rol",
            players = "2"
        ),
        "zintrckb" to NeoGeoMetadata(
            title = "Zintrick",
            desc = "Juego de puzles exclusivo de Neo Geo CD desarrollado por ADK en el que lanzas esferas elementales horizontalmente para despejar filas y atacar a tu oponente.",
            releaseDate = "19960322T000000",
            developer = "ADK",
            publisher = "SNK",
            genre = "Puzle",
            players = "2"
        ),
        "adkworld" to NeoGeoMetadata(
            title = "ADK World",
            desc = "Disco interactivo exclusivo de Neo Geo CD que celebra la historia del estudio ADK con minijuegos, enciclopedia de personajes, charlas con Brocken y test de sonido.",
            releaseDate = "19951110T000000",
            developer = "ADK",
            publisher = "SNK",
            genre = "Varios",
            players = "1"
        ),
        // ==================== SEGA TRIFORCE ARCADE CATALOG ====================
        "mkartagp" to NeoGeoMetadata(
            title = "Mario Kart Arcade GP",
            desc = "Entrega arcade de la saga Mario Kart desarrollada por Namco para la placa Sega Triforce. Incluye a Pac-Man, Ms. Pac-Man y Blinky junto al plantel clásico de Nintendo a través de 24 circuitos arcade y objetos exclusivos.",
            releaseDate = "20051010T000000",
            developer = "Namco",
            publisher = "Nintendo / Namco",
            genre = "Carreras, Arcade",
            players = "4"
        ),
        "ggpe01" to NeoGeoMetadata(
            title = "Mario Kart Arcade GP",
            desc = "Entrega arcade de la saga Mario Kart desarrollada por Namco para la placa Sega Triforce. Incluye a Pac-Man, Ms. Pac-Man y Blinky junto al plantel clásico de Nintendo a través de 24 circuitos arcade y objetos exclusivos.",
            releaseDate = "20051010T000000",
            developer = "Namco",
            publisher = "Nintendo / Namco",
            genre = "Carreras, Arcade",
            players = "4"
        ),
        "mkartagp2" to NeoGeoMetadata(
            title = "Mario Kart Arcade GP 2",
            desc = "Secuela arcade de Mario Kart para la placa Sega Triforce desarrollada por Bandai Namco. Incorpora a Waluigi y Mametchi (Tamagotchi), nuevos circuitos como Yoshi Park y Stadium Arena, y más de 100 objetos especiales.",
            releaseDate = "20070314T000000",
            developer = "Bandai Namco",
            publisher = "Nintendo / Bandai Namco",
            genre = "Carreras, Arcade",
            players = "4"
        ),
        "ggpe02" to NeoGeoMetadata(
            title = "Mario Kart Arcade GP 2",
            desc = "Secuela arcade de Mario Kart para la placa Sega Triforce desarrollada por Bandai Namco. Incorpora a Waluigi y Mametchi (Tamagotchi), nuevos circuitos como Yoshi Park y Stadium Arena, y más de 100 objetos especiales.",
            releaseDate = "20070314T000000",
            developer = "Bandai Namco",
            publisher = "Nintendo / Bandai Namco",
            genre = "Carreras, Arcade",
            players = "4"
        ),
        "gnle82" to NeoGeoMetadata(
            title = "Mario Kart Arcade GP 2",
            desc = "Secuela arcade de Mario Kart para la placa Sega Triforce desarrollada por Bandai Namco. Incorpora a Waluigi y Mametchi (Tamagotchi), nuevos circuitos como Yoshi Park y Stadium Arena, y más de 100 objetos especiales.",
            releaseDate = "20070314T000000",
            developer = "Bandai Namco",
            publisher = "Nintendo / Bandai Namco",
            genre = "Carreras, Arcade",
            players = "4"
        ),
        "fzeroax" to NeoGeoMetadata(
            title = "F-Zero AX",
            desc = "Versión recreativa de alta velocidad de F-Zero desarrollada por Amusement Vision (Sega) y Nintendo para la placa Sega Triforce, con 6 circuitos exclusivos y 10 pilotos desbloqueables a 60 fotogramas por segundo.",
            releaseDate = "20030601T000000",
            developer = "Amusement Vision",
            publisher = "Sega / Nintendo",
            genre = "Carreras Futuristas",
            players = "4"
        ),
        "gfzj8p" to NeoGeoMetadata(
            title = "F-Zero AX",
            desc = "Versión recreativa de alta velocidad de F-Zero desarrollada por Amusement Vision (Sega) y Nintendo para la placa Sega Triforce, con 6 circuitos exclusivos y 10 pilotos desbloqueables a 60 fotogramas por segundo.",
            releaseDate = "20030601T000000",
            developer = "Amusement Vision",
            publisher = "Sega / Nintendo",
            genre = "Carreras Futuristas",
            players = "4"
        ),
        "ggge6e" to NeoGeoMetadata(
            title = "F-Zero AX",
            desc = "Versión recreativa de alta velocidad de F-Zero desarrollada por Amusement Vision (Sega) y Nintendo para la placa Sega Triforce, con 6 circuitos exclusivos y 10 pilotos desbloqueables a 60 fotogramas por segundo.",
            releaseDate = "20030601T000000",
            developer = "Amusement Vision",
            publisher = "Sega / Nintendo",
            genre = "Carreras Futuristas",
            players = "4"
        ),
        "fzeroaxm" to NeoGeoMetadata(
            title = "F-Zero AX (Monster Ride)",
            desc = "Edición especial Cycraft Monster Ride de F-Zero AX para la placa Sega Triforce, diseñada para cabinas hidráulicas de movimiento completo con carreras futuristas extremas a más de 1500 km/h.",
            releaseDate = "20031101T000000",
            developer = "Amusement Vision",
            publisher = "Sega / Nintendo",
            genre = "Carreras Futuristas",
            players = "4"
        ),
        "ghae6e" to NeoGeoMetadata(
            title = "F-Zero AX (Monster Ride)",
            desc = "Edición especial Cycraft Monster Ride de F-Zero AX para la placa Sega Triforce, diseñada para cabinas hidráulicas de movimiento completo con carreras futuristas extremas a más de 1500 km/h.",
            releaseDate = "20031101T000000",
            developer = "Amusement Vision",
            publisher = "Sega / Nintendo",
            genre = "Carreras Futuristas",
            players = "4"
        ),
        "vs2002" to NeoGeoMetadata(
            title = "Virtua Striker 2002",
            desc = "El primer videojuego lanzado para el sistema arcade Sega Triforce. Presenta 64 selecciones nacionales, estadios detallados y la clásica jugabilidad arcade directa de Amusement Vision.",
            releaseDate = "20020501T000000",
            developer = "Amusement Vision",
            publisher = "Sega",
            genre = "Deportes, Fútbol",
            players = "2"
        ),
        "geyj6e" to NeoGeoMetadata(
            title = "Virtua Striker 2002",
            desc = "El primer videojuego lanzado para el sistema arcade Sega Triforce. Presenta 64 selecciones nacionales, estadios detallados y la clásica jugabilidad arcade directa de Amusement Vision.",
            releaseDate = "20020501T000000",
            developer = "Amusement Vision",
            publisher = "Sega",
            genre = "Deportes, Fútbol",
            players = "2"
        ),
        "geyp6e" to NeoGeoMetadata(
            title = "Virtua Striker 2002 (Type 3)",
            desc = "Revisión Type 3 de Virtua Striker 2002 para la placa arcade Sega Triforce con controles refinados y selecciones internacionales.",
            releaseDate = "20021001T000000",
            developer = "Amusement Vision",
            publisher = "Sega",
            genre = "Deportes, Fútbol",
            players = "2"
        ),
        "vs4" to NeoGeoMetadata(
            title = "Virtua Striker 4",
            desc = "Cuarta entrega principal de la histórica saga de fútbol arcade de Sega para la placa Triforce, introduciendo botón de sprint, tácticas en tiempo real y un nuevo motor físico.",
            releaseDate = "20050101T000000",
            developer = "Sega AM2",
            publisher = "Sega",
            genre = "Deportes, Fútbol",
            players = "2"
        ),
        "ghzw6e" to NeoGeoMetadata(
            title = "Virtua Striker 4",
            desc = "Cuarta entrega principal de la histórica saga de fútbol arcade de Sega para la placa Triforce, introduciendo botón de sprint, tácticas en tiempo real y un nuevo motor físico.",
            releaseDate = "20050101T000000",
            developer = "Sega AM2",
            publisher = "Sega",
            genre = "Deportes, Fútbol",
            players = "2"
        ),
        "vs42006" to NeoGeoMetadata(
            title = "Virtua Striker 4 Ver. 2006",
            desc = "Edición actualizada de Virtua Striker 4 para Sega Triforce con plantillas renovadas para la temporada 2006, mejoras de inteligencia artificial y ajustes tácticos.",
            releaseDate = "20060101T000000",
            developer = "Sega",
            publisher = "Sega",
            genre = "Deportes, Fútbol",
            players = "2"
        ),
        "glkj6e" to NeoGeoMetadata(
            title = "Virtua Striker 4 Ver. 2006",
            desc = "Edición actualizada de Virtua Striker 4 para Sega Triforce con plantillas renovadas para la temporada 2006, mejoras de inteligencia artificial y ajustes tácticos.",
            releaseDate = "20060101T000000",
            developer = "Sega",
            publisher = "Sega",
            genre = "Deportes, Fútbol",
            players = "2"
        ),
        "gekitou" to NeoGeoMetadata(
            title = "Gekitou Pro Yakyuu: Mizushima Shinji All Stars vs. Pro Yakyuu",
            desc = "Simulador arcade de béisbol para la placa Sega Triforce que enfrenta a los equipos oficiales de la liga profesional japonesa NPB contra los personajes de los mangas de Shinji Mizushima.",
            releaseDate = "20030901T000000",
            developer = "Wow Entertainment",
            publisher = "Sega",
            genre = "Deportes, Béisbol",
            players = "2"
        ),
        "avalon" to NeoGeoMetadata(
            title = "The Key of Avalon: The Wizard Master",
            desc = "Juego de estrategia y cartas tácticas en fantasía medieval desarrollado por Hitmaker para el sistema arcade Sega Triforce.",
            releaseDate = "20030701T000000",
            developer = "Hitmaker",
            publisher = "Sega",
            genre = "Estrategia, Cartas",
            players = "4"
        ),
        "avalon20" to NeoGeoMetadata(
            title = "The Key of Avalon 2: Eutaxy Commandment",
            desc = "Secuela del juego táctico de cartas y fantasía The Key of Avalon para la placa arcade Sega Triforce con nuevos mazos, criaturas y hechizos.",
            releaseDate = "20041101T000000",
            developer = "Hitmaker",
            publisher = "Sega",
            genre = "Estrategia, Cartas",
            players = "4"
        )
    )

    private val neoGeoCdTitleAliases: Map<String, String> = mapOf(
        "garou densetsu 3" to "fatfury3",
        "real bout garou densetsu special" to "rbffspec",
        "real bout garou densetsu 2" to "rbff2",
        "real bout garou densetsu" to "rbff1",
        "garou densetsu special" to "fatfursp",
        "garou densetsu 2" to "fatfury2",
        "garou densetsu" to "fatfury1",
        "mark of the wolves" to "garou",
        "ryuuko no ken gaiden" to "aof3",
        "ryuuko no ken 2" to "aof2",
        "ryuuko no ken" to "aof",
        "samurai spirits zankuro musouken" to "samsho3",
        "samurai spirits amakusa kourin" to "samsho4",
        "shin samurai spirits" to "samsho2",
        "samurai spirits" to "samsho",
        "bakumatsu roman dai ni maku" to "lastbla2",
        "bakumatsu roman" to "lastblad",
        "gekka no kenshi 2" to "lastbla2",
        "gekka no kenshi" to "lastblad",
        "fuun super tag battle" to "kizuna",
        "fuun mokushiroku" to "savagere",
        "tsuukai gangan koushinkyoku" to "aodk",
        "choujin gakuen gowcaizer" to "gowcaizr",
        "dunk dream" to "hoopshot",
        "flying power disc" to "windjammers",
        "tokuten oh 3" to "ssideki3",
        "tokuten oh 2" to "ssideki2",
        "tokuten oh" to "ssideki",
        "raguy" to "bjourney",
        "sengoku denshou 2" to "sengoku2",
        "sengoku denshou" to "sengoku",
        "big tournament golf" to "turfmast",
        "tengai makyou shinden" to "kabukikl",
        "shinoken" to "ragnagrd",
        "choutetsu brikin" to "ironclad",
        "oshidashi zintrick" to "zintrckb",
        "sonic wings 3" to "sonicwi3",
        "sonic wings 2" to "sonicwi2",
        "aero fighters 3" to "sonicwi3",
        "aero fighters 2" to "sonicwi2"
    )

    private val entriesSortedByTitleLength: List<NeoGeoMetadata> by lazy {
        entries.values.sortedByDescending { it.title.length }
    }

    /**
     * Detecta si una descripción está en inglés para sustituirla por la traducción en castellano
     * o eliminarla si no existe traducción disponible.
     */
    fun isEnglishDescription(desc: String): Boolean {
        val trimmed = desc.trim()
        if (trimmed.isEmpty()) return false
        val padded = " ${trimmed.lowercase()} "
        val englishMarkers = listOf(
            " the ", " with ", " and ", " featuring ", " where ", " players ", " player ",
            " against ", " tournament ", " fighting ", " shooter ", " sequel ", " game ",
            " introduces ", " introducing ", " across ", " between ", " through ", " battle ",
            " battles ", " characters ", " exclusive ", " series ", " installment ", " teams ",
            " arcade ", " stages ", " weapons ", " world's ", " brother ", " friend "
        )
        val spanishMarkers = listOf(
            " el ", " la ", " los ", " las ", " un ", " una ", " del ", " al ", " que ",
            " en ", " por ", " para ", " como ", " más ", " entre ", " contra ", " hasta ",
            " desde ", " juego ", " jugadores ", " lucha ", " disparos ", " entrega ", " saga "
        )
        val engScore = englishMarkers.count { padded.contains(it) }
        val espScore = spanishMarkers.count { padded.contains(it) }
        return engScore >= 1 && espScore == 0
    }

    /**
     * Garantiza que la descripción devuelta esté únicamente en castellano (o vacía si estaba en inglés
     * y no hay traducción en la base de datos).
     */
    fun sanitizeDescriptionToSpanish(rawDesc: String, neoGeoMeta: NeoGeoMetadata?): String {
        val trimmed = rawDesc.trim()
        if (trimmed.isEmpty()) {
            return neoGeoMeta?.desc ?: ""
        }
        if (isEnglishDescription(trimmed)) {
            return neoGeoMeta?.desc ?: ""
        }
        return trimmed
    }

    /**
     * Traduce géneros comunes del inglés al castellano para mantener consistencia en gamelist.xml.
     */
    fun sanitizeGenreToSpanish(rawGenre: String, neoGeoMeta: NeoGeoMetadata?): String {
        val trimmed = rawGenre.trim()
        if (trimmed.isEmpty()) return neoGeoMeta?.genre ?: ""
        return trimmed
            .replace("Action", "Acción", ignoreCase = true)
            .replace("Fighting", "Lucha", ignoreCase = true)
            .replace("Shooter", "Disparos", ignoreCase = true)
            .replace("Platformer", "Plataformas", ignoreCase = true)
            .replace("Sports", "Deportes", ignoreCase = true)
            .replace("Racing", "Carreras", ignoreCase = true)
            .replace("Puzzle", "Puzle", ignoreCase = true)
            .replace("Miscellaneous", "Varios", ignoreCase = true)
    }

    fun getMetadata(romFileNameOrStem: String): NeoGeoMetadata? {
        if (romFileNameOrStem.isBlank()) return null
        val simple = java.io.File(romFileNameOrStem).name
        val stem = BoxartManager.stripFileExtension(simple).lowercase().trim()
        entries[stem]?.let { return it }

        // Strip parenthetical and bracket tags like "(1995)(SNK)(JP-US)[!]"
        val stemNoTags = stem
            .replace(Regex("\\[[^\\]]*\\]"), " ")
            .replace(Regex("\\([^)]*\\)"), " ")
            .trim()
        entries[stemNoTags]?.let { return it }

        // Strip clone or revision suffixes (e.g. "sonicwi2a", "kof98h", "fatfury3r1"), NEVER strip sequel numbers
        val stripped = stemNoTags.replace(Regex("(r[0-9]+|(?<=[0-9])[a-z]|[a-z])$"), "")
        if (stripped.isNotBlank() && stripped != stemNoTags && stemNoTags != "mslugx") {
            entries[stripped]?.let { return it }
        }

        // Match normalized alphanumeric code (only when input is a short MAME/NeoGeo code)
        val clean = stemNoTags.replace(Regex("[^a-z0-9]"), "")
        if (clean.length in 3..12 && !stemNoTags.contains(" ") && !stemNoTags.contains("_")) {
            entries[clean]?.let { return it }
            for ((key, meta) in entries) {
                if (key == clean) return meta
                if (clean.startsWith(key) && clean.length <= key.length + 2) {
                    val suffix = clean.substring(key.length)
                    // Only allow letter clone suffixes (e.g. "h", "a"), never digits (which indicate a sequel like aof2, crsword2)
                    if (suffix.none { it.isDigit() } && !(key == "mslug" && suffix.startsWith("x"))) {
                        return meta
                    }
                }
            }
        }

        // Normalize underscores, hyphens, and punctuation for full title / Neo Geo CD disc name matching
        val normalizedInput = stemNoTags
            .replace('_', ' ')
            .replace('-', ' ')
            .replace("'", "")
            .replace(":", " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        // Check Japanese / Neo Geo CD title aliases (longest first)
        for ((alias, code) in neoGeoCdTitleAliases) {
            if (normalizedInput.contains(alias)) {
                val meta = entries[code]
                if (meta != null && !BoxartManager.isSequelMismatch(stemNoTags, meta.title)) {
                    return meta
                }
            }
        }

        // Match from canonical full title in filename (sorted longest first so "Metal Slug 2" matches before "Metal Slug")
        for (meta in entriesSortedByTitleLength) {
            if (BoxartManager.isSequelMismatch(stemNoTags, meta.title)) continue
            val normTitle = meta.title.lowercase()
                .replace('_', ' ')
                .replace('-', ' ')
                .replace("'", "")
                .replace(":", " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (normTitle.isNotBlank() && normalizedInput.contains(normTitle)) {
                return meta
            }
        }

        for (meta in entriesSortedByTitleLength) {
            if (BoxartManager.isSequelMismatch(stemNoTags, meta.title)) continue
            val baseTitle = meta.title.lowercase()
                .substringBefore(" - ")
                .substringBefore(":")
                .replace('_', ' ')
                .replace('-', ' ')
                .replace("'", "")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (baseTitle.length >= 5 && normalizedInput.contains(baseTitle)) {
                return meta
            }
        }
        return null
    }
}
