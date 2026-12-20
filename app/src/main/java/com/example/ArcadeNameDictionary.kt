package com.example

/**
 * Maps short Arcade/MAME/CPS/NeoGeo filenames to official human-readable title names,
 * and cleans region/dump tags for console ROMs.
 */
object ArcadeNameDictionary {

    private val arcadeMap = mapOf(
        "18wheelr" to "18 Wheeler: American Pro Trucker",
        "1941" to "1941: Counter Attack (World)",
        "1941j" to "1941: Counter Attack (Japan)",
        "1941r1" to "1941: Counter Attack (World, Rev 1)",
        "1941u" to "1941: Counter Attack (USA)",
        "1942" to "1942",
        "1943" to "1943: The Battle of Midway",
        "1943kai" to "1943 Kai: Midway Kaisen",
        "1944" to "1944: The Loop Master (Euro)",
        "1944d" to "1944: The Loop Master (Phoenix Edition)",
        "1944j" to "1944: The Loop Master (Japan)",
        "1944u" to "1944: The Loop Master (USA)",
        "19xx" to "19XX: The War Against Destiny (Euro)",
        "19xxd" to "19XX: The War Against Destiny (Phoenix Edition)",
        "19xxh" to "19XX: The War Against Destiny (Hispanic)",
        "19xxj" to "19XX: The War Against Destiny (Japan)",
        "19xxu" to "19XX: The War Against Destiny (USA)",
        "2020bb" to "2020 Super Baseball",
        "2020bba" to "2020 Super Baseball (Set 2)",
        "2020bbh" to "2020 Super Baseball (Set 3)",
        "3countb" to "3 Count Bout",
        "3wonders" to "Three Wonders (World)",
        "3wondersh" to "Three Wonders (Hack)",
        "3wondersr1" to "Three Wonders (World, Rev 1)",
        "3wondersu" to "Three Wonders (USA)",
        "Raguy" to "Blue's Journey",
        "Shinoken" to "Ragnagard",
        "adkworld" to "ADK World",
        "aerofgt" to "Aero Fighters",
        "aerofgt2" to "Aero Fighters 2",
        "aerofgt3" to "Aero Fighters 3",
        "afterbld" to "After Burner II",
        "airlinep" to "Airline Pilots",
        "akatsukibk" to "Akatsuki Blitzkampf Ausf. Achse",
        "alienfnt" to "Alien Front",
        "alienstr" to "Alien Storm",
        "alienvs" to "Alien vs. Predator",
        "alpham2" to "Alpha Mission II",
        "alpham2p" to "Alpha Mission II (Prototype)",
        "androdun" to "Andro Dunos",
        "anmlbskt" to "Animal Basket / Hustle! Tamaire Kyousou",
        "aodk" to "Aggressors of Dark Kombat",
        "aof" to "Art of Fighting",
        "aof2" to "Art of Fighting 2",
        "aof3" to "Art of Fighting 3: The Path of the Warrior",
        "area88" to "Area 88 (Japan / U.N. Squadron)",
        "area88r" to "Area 88 (Japan, Resale)",
        "arkanoid" to "Arkanoid",
        "arknoid2" to "Arkanoid - Revenge of DOH",
        "armwar" to "Armored Warriors (Euro)",
        "armward" to "Armored Warriors (Phoenix Edition)",
        "armwaru" to "Armored Warriors (USA)",
        "asiclr" to "Asian Dynamite / Dynamite Deka EX",
        "avsp" to "Alien vs. Predator (Euro)",
        "avspd" to "Alien vs. Predator (Phoenix Edition)",
        "avsph" to "Alien vs. Predator (Hispanic)",
        "avspj" to "Alien vs. Predator (Japan)",
        "avspu" to "Alien vs. Predator (USA)",
        "azumanga" to "Azumanga Daioh Puzzle Bobble",
        "b2b" to "Bang Bang Busters",
        "bakatono" to "Bakatonosama Mahjong Manyuuki",
        "bangbead" to "Bang Bead",
        "bangbedp" to "Bang Bead (Prototype)",
        "batcir" to "Battle Circuit (Euro)",
        "batcird" to "Battle Circuit (Phoenix Edition)",
        "batcirj" to "Battle Circuit (Japan)",
        "batugun" to "Batsugun",
        "bdrdown" to "Border Down",
        "beachspi" to "Beach Spikers",
        "bgaregga" to "Battle Garegga",
        "bjourney" to "Blue's Journey",
        "blazstar" to "Blazing Star",
        "bngbeadn" to "Bang Bead (Neo Geo CD Conversion)",
        "breakers" to "Breakers",
        "breakrev" to "Breakers Revenge",
        "brikinger" to "Ironclad: Choutetsu Brikin'ger",
        "bstar" to "Blazing Star",
        "bstars" to "Baseball Stars Professional",
        "bstars2" to "Baseball Stars 2",
        "bstarsh" to "Baseball Stars Professional (Set 2)",
        "bublbobl" to "Bubble Bobble",
        "bucky" to "Bucky O'Hare",
        "burningf" to "Burning Fight",
        "burningfh" to "Burning Fight (Set 2)",
        "burningfp" to "Burning Fight (Prototype)",
        "capsnk" to "Capcom vs. SNK: Millennium Fight 2000",
        "capsnka" to "Capcom vs. SNK: Millennium Fight 2000 (Rev A)",
        "captcomm" to "Captain Commando (World)",
        "captcommj" to "Captain Commando (Japan)",
        "captcommr1" to "Captain Commando (World, Rev 1)",
        "captcommu" to "Captain Commando (USA)",
        "carrier" to "Carrier Air Wing",
        "cawing" to "Carrier Air Wing (World)",
        "cawingj" to "U.S. Navy (Japan)",
        "cawingu" to "Carrier Air Wing (USA)",
        "centiped" to "Centipede",
        "cfield" to "Chaos Field",
        "chasehq" to "Chase H.Q.",
        "chikij" to "Chiki Chiki Boys (Japan)",
        "chocomk" to "Musapey's Choco Marker",
        "choko" to "Janpai Puzzle Choukou (Japan)",
        "circusc" to "Circus Charlie",
        "cleoftp" to "Cleopatra Fortune Plus",
        "columns" to "Columns",
        "columnsn" to "Columns (Homebrew)",
        "confmiss" to "Confidential Mission",
        "contra" to "Contra",
        "crossswd" to "Crossed Swords",
        "crswd2bl" to "Crossed Swords II",
        "crsword" to "Crossed Swords",
        "crsword2" to "Crossed Swords II",
        "crzytaxi" to "Crazy Taxi",
        "csclub" to "Capcom Sports Club (Euro)",
        "csclubd" to "Capcom Sports Club (Phoenix Edition)",
        "csclubh" to "Capcom Sports Club (Hispanic)",
        "csclubj" to "Capcom Sports Club (Japan)",
        "cspike" to "Cannon Spike / Gunspike",
        "cthd2003" to "Crouching Tiger Hidden Dragon 2003",
        "ctomaday" to "Captain Tomaday",
        "cvs2" to "Capcom vs. SNK 2: Millionaire Fighting 2001",
        "cvsgd" to "Capcom vs. SNK: Millennium Fight 2000 Pro",
        "cworld2j" to "Capcom World 2: Adventure Quiz (Japan)",
        "cyberlip" to "Cyber-Lip",
        "cybots" to "Cyberbots: Fullmetal Madness (Euro)",
        "cybotsd" to "Cyberbots: Fullmetal Madness (Phoenix Edition)",
        "cybotsj" to "Cyberbots: Fullmetal Madness (Japan)",
        "cybotsu" to "Cyberbots: Fullmetal Madness (USA)",
        "daimakai" to "Dai Makaimura (Japan / Ghouls'n Ghosts)",
        "daimakaimura" to "Dai Makai-Mura",
        "daimakair" to "Dai Makaimura (Japan, Resale)",
        "darius" to "Darius",
        "dariusg" to "Darius Gaiden",
        "darkscls" to "Darkstalkers: The Night Warriors",
        "daytona" to "Daytona USA",
        "ddragon" to "Double Dragon",
        "ddragon2" to "Double Dragon II: The Revenge",
        "ddragon3" to "Double Dragon 3: The Rosetta Stone",
        "ddsom" to "Dungeons & Dragons: Shadow over Mystara (Euro)",
        "ddsomd" to "Dungeons & Dragons: Shadow over Mystara (Phoenix Edition)",
        "ddsomh" to "Dungeons & Dragons: Shadow over Mystara (Hispanic)",
        "ddsomj" to "Dungeons & Dragons: Shadow over Mystara (Japan)",
        "ddsomu" to "Dungeons & Dragons: Shadow over Mystara (USA)",
        "ddtod" to "Dungeons & Dragons: Tower of Doom (Euro)",
        "ddtodd" to "Dungeons & Dragons: Tower of Doom (Phoenix Edition)",
        "ddtodh" to "Dungeons & Dragons: Tower of Doom (Hispanic)",
        "ddtodj" to "Dungeons & Dragons: Tower of Doom (Japan)",
        "ddtodu" to "Dungeons & Dragons: Tower of Doom (USA)",
        "deathcox" to "Death Crimson OX",
        "demofist" to "Demolish Fist (Atomiswave)",
        "diehard" to "Die Hard Arcade",
        "digdug" to "Dig Dug",
        "digdug2" to "Dig Dug II",
        "diggerma" to "Digger Man",
        "dimahoo" to "Dimahoo (Euro)",
        "dimahood" to "Dimahoo (Phoenix Edition)",
        "dimahoou" to "Dimahoo (USA)",
        "dino" to "Cadillacs and Dinosaurs (World)",
        "dinoj" to "Cadillacs: Kyouryuu Shinseiki (Japan)",
        "dinou" to "Cadillacs and Dinosaurs (USA)",
        "dirtypig" to "Dirty Pigskin Football (Atomiswave)",
        "dkong" to "Donkey Kong",
        "dkong3" to "Donkey Kong 3",
        "dkongjr" to "Donkey Kong Jr.",
        "doa2" to "Dead or Alive 2",
        "doa2m" to "Dead or Alive 2 Millennium",
        "dolphin" to "Dolphin Blue (Atomiswave)",
        "doubledr" to "Double Dragon",
        "dragonsh" to "Dragon's Heaven (Prototype)",
        "dstlk" to "Darkstalkers: The Night Warriors (Euro)",
        "dstlkd" to "Darkstalkers: The Night Warriors (Phoenix Edition)",
        "dstlkh" to "Darkstalkers: The Night Warriors (Hispanic)",
        "dstlku" to "Darkstalkers: The Night Warriors (USA)",
        "dunkstar" to "Dunk Star (Prototype)",
        "dybb99" to "Dynamite Baseball '99",
        "dybbnao" to "Dynamite Baseball NAOMI",
        "dygolf" to "Dynamic Golf / Virtua Golf",
        "dynwar" to "Dynasty Wars (USA)",
        "dynwara" to "Dynasty Wars",
        "dynwarj" to "Tenchi wo Kurau (Japan)",
        "ecofghtr" to "Eco Fighters (World)",
        "ecofghtrd" to "Eco Fighters (Phoenix Edition)",
        "ecofghtrh" to "Eco Fighters (Hispanic)",
        "ecofghtru" to "Eco Fighters (USA)",
        "eightman" to "Eight Man",
        "elevatob" to "Elevator Action",
        "elvactr" to "Elevator Action Returns",
        "eswat" to "ESWAT",
        "f355" to "Ferrari F355 Challenge",
        "f355twin" to "Ferrari F355 Challenge (Twin)",
        "fantzn" to "Fantasy Zone",
        "fatfursp" to "Fatal Fury Special",
        "fatfury1" to "Fatal Fury: King of Fighters",
        "fatfury2" to "Fatal Fury 2",
        "fatfury3" to "Fatal Fury 3: Road to the Final Victory",
        "fatfury3a" to "Fatal Fury 3: Road to the Final Victory (Set 2)",
        "fbfrenzy" to "Football Frenzy",
        "ffight" to "Final Fight (World)",
        "ffightj" to "Final Fight (Japan)",
        "ffightu" to "Final Fight (USA)",
        "ffightua" to "Final Fight (USA, Set 2)",
        "ffspecial" to "Fatal Fury Special",
        "fightfev" to "Fight Fever",
        "fightfeva" to "Fight Fever (Set 2)",
        "flipshot" to "Battle Flip Shot",
        "forgottn" to "Forgotten Worlds (World)",
        "forgottnu" to "Forgotten Worlds (USA)",
        "fotns" to "Fist of the North Star / Hokuto no Ken (Atomiswave)",
        "fr2ch" to "Idol Mahjong Final Romance 2",
        "frogger" to "Frogger",
        "fswords" to "Fighter's Swords / Samurai Shodown III",
        "ftspeed" to "Faster Than Speed (Atomiswave)",
        "futsball" to "Futsal: 5 on 5 Mini Soccer",
        "gaiapols" to "Gaiapolis",
        "galaga" to "Galaga",
        "galaxian" to "Galaxian",
        "galaxyfg" to "Galaxy Fight: Universal Warriors",
        "ganbare" to "Ganbare! Marine Kun (Japan)",
        "ganryu" to "Ganryu",
        "garou" to "Garou: Mark of the Wolves",
        "garoubl" to "Garou: Mark of the Wolves (Bootleg)",
        "garouh" to "Garou: Mark of the Wolves (Set 2)",
        "garoup" to "Garou: Mark of the Wolves (Prototype)",
        "gaunt2" to "Gauntlet II",
        "gauntlet" to "Gauntlet",
        "gaxe2" to "Golden Axe: The Revenge of Death Adder",
        "ggram2" to "Giant Gram 2: All Japan Pro Wrestling",
        "ggx" to "Guilty Gear X",
        "ggxx" to "Guilty Gear XX",
        "ggxxac" to "Guilty Gear XX Accent Core",
        "ggxxrl" to "Guilty Gear XX #Reload",
        "ggxxsla" to "Guilty Gear XX Slash",
        "ghostlop" to "Ghostlop",
        "ghouls" to "Ghouls'n Ghosts (World)",
        "ghoulsu" to "Ghouls'n Ghosts (USA)",
        "gigawing" to "Giga Wing (USA)",
        "gigawingd" to "Giga Wing (Phoenix Edition)",
        "gigawingj" to "Giga Wing (Japan)",
        "gmahoo" to "Great Mahou Daisakusen (Japan / Dimahoo)",
        "gng" to "Ghosts'n Goblins",
        "goalx3" to "Goal! Goal! Goal!",
        "goldnaxe" to "Golden Axe",
        "gowcaizr" to "Voltage Fighter Gowcaizer",
        "gpilots" to "Ghost Pilots",
        "gpilotsh" to "Ghost Pilots (Set 2)",
        "greenber" to "Rush'n Attack / Green Beret",
        "guiltyis" to "Guilty Gear Isuka (Atomiswave)",
        "gulunpa" to "Gulun.Pa! (Japan, Prototype)",
        "gundmct" to "Mobile Suit Gundam: Federation vs. Zeon",
        "gundmgd" to "Mobile Suit Gundam: Federation vs. Zeon DX",
        "gunforc2" to "Gunforce II",
        "gunforce" to "Gunforce",
        "gunsur2" to "Gun Survivor 2: Biohazard Code: Veronica",
        "gururin" to "Gururin",
        "gyruss" to "Gyruss",
        "hangon" to "Hang-On",
        "heavyme" to "Heavy Metal: Geomatrix",
        "hellfire" to "Hellfire",
        "hmgeo" to "Heavy Metal: Geomatrix",
        "hod2" to "The House of the Dead 2",
        "hook" to "Hook",
        "hotd" to "The House of the Dead",
        "hsf2" to "Hyper Street Fighter II: The Anniversary Edition (USA)",
        "hsf2d" to "Hyper Street Fighter II: The Anniversary Edition (Phoenix)",
        "hsf2j" to "Hyper Street Fighter II: The Anniversary Edition (Japan)",
        "ikaruga" to "Ikaruga",
        "illvelo" to "Illmatic Envelope / Illvelo",
        "initd" to "Initial D: Arcade Stage",
        "initdv2" to "Initial D: Arcade Stage Ver. 2",
        "initdv3" to "Initial D: Arcade Stage Ver. 3",
        "intherun" to "In The Hunt",
        "invaders" to "Space Invaders",
        "ironclad" to "Ironclad",
        "irrmaze" to "The Irritating Maze",
        "jambo" to "Jambo! Safari",
        "janshin" to "Jyanshin Densetsu: Quest of Jongmaster",
        "jingystm" to "Jingi Storm: The Arcade",
        "jockeygp" to "Jockey Grand Prix",
        "jockeygpa" to "Jockey Grand Prix (Set 2)",
        "jojo" to "JoJo's Venture (USA)",
        "jojoba" to "JoJo's Bizarre Adventure (Euro)",
        "jojobaj" to "JoJo no Kimyou na Bouken: Mirai e no Isan (Japan)",
        "jojoban" to "JoJo's Bizarre Adventure (Japan, No-CD)",
        "jojobane" to "JoJo's Bizarre Adventure (Euro, No-CD)",
        "jojoj" to "JoJo no Kimyou na Bouken (Japan)",
        "jojon" to "JoJo's Venture (Asia, No-CD)",
        "joyjoy" to "Puzzled / Joy Joy Kid",
        "jyangoku" to "Jyangokushi: Haoh no Saihai (Japan)",
        "kabukikl" to "Far East of Eden: Kabuki Klash",
        "karnovr" to "Karnov's Revenge / Fighter's History Dynamite",
        "karous" to "Karous",
        "kf2k3bl" to "The King of Fighters 2003 (Bootleg)",
        "kf2k3pcb" to "The King of Fighters 2003 (JAMMA PCB)",
        "kf2k3upl" to "The King of Fighters 2004 Ultra Plus",
        "kizuna" to "Kizuna Encounter: Super Tag Battle",
        "klax" to "Klax",
        "knights" to "Knights of the Round (World)",
        "knightsj" to "Knights of the Round (Japan)",
        "knightsu" to "Knights of the Round (USA)",
        "kod" to "The King of Dragons (World)",
        "kodj" to "The King of Dragons (Japan)",
        "kodu" to "The King of Dragons (USA)",
        "kof10th" to "The King of Fighters 10th Anniversary",
        "kof2000" to "The King of Fighters 2000",
        "kof2000n" to "The King of Fighters 2000 (Decrypted)",
        "kof2001" to "The King of Fighters 2001",
        "kof2001h" to "The King of Fighters 2001 (Set 2)",
        "kof2002" to "The King of Fighters 2002",
        "kof2002b" to "The King of Fighters 2002 (Bootleg)",
        "kof2003" to "The King of Fighters 2003",
        "kof2k4se" to "The King of Fighters Special Edition 2004",
        "kof94" to "The King of Fighters '94",
        "kof95" to "The King of Fighters '95",
        "kof95h" to "The King of Fighters '95 (Set 2)",
        "kof96" to "The King of Fighters '96",
        "kof96ae" to "The King of Fighters '96 Anniversary Edition",
        "kof96h" to "The King of Fighters '96 (Set 2)",
        "kof97" to "The King of Fighters '97",
        "kof97h" to "The King of Fighters '97 (Set 2)",
        "kof97oro" to "The King of Fighters '97 Orochi Plus",
        "kof97pls" to "The King of Fighters '97 Plus",
        "kof98" to "The King of Fighters '98",
        "kof98ae" to "The King of Fighters '98 Anniversary Edition",
        "kof98c" to "The King of Fighters '98 Combo",
        "kof98k" to "The King of Fighters '98 (Korean)",
        "kof98n" to "The King of Fighters '98 (Decrypted)",
        "kof99" to "The King of Fighters '99: Millennium Battle",
        "kof99e" to "The King of Fighters '99: Millennium Battle (Earlier)",
        "kof99h" to "The King of Fighters '99: Millennium Battle (Set 2)",
        "kof99n" to "The King of Fighters '99: Millennium Battle (Decrypted)",
        "kof99p" to "The King of Fighters '99: Millennium Battle (Prototype)",
        "kofnw" to "The King of Fighters Neowave (Atomiswave)",
        "kofxi" to "The King of Fighters XI (Atomiswave)",
        "kog" to "King of Gladiator",
        "kotm" to "King of the Monsters",
        "kotm2" to "King of the Monsters 2: The Next Thing",
        "kotm2p" to "King of the Monsters 2: The Next Thing (Prototype)",
        "kotmh" to "King of the Monsters (Set 2)",
        "kov7sprt" to "Knights of Valour: The Seven Spirits (Atomiswave)",
        "kovsh" to "Knights of Valour: Seven Spirits",
        "lans2004" to "Lansquenet 2004",
        "lastbla2" to "The Last Blade 2",
        "lastblad" to "The Last Blade",
        "lastbladh" to "The Last Blade (Set 2)",
        "lasthope" to "Last Hope",
        "lasthopeb" to "Last Hope: Pink Bullets",
        "lastsold" to "The Last Soldier",
        "lbowling" to "League Bowling",
        "legendos" to "Legend of Success Joe / Ashita no Joe Densetsu",
        "lostwrld" to "Lost Worlds (Japan / Forgotten Worlds)",
        "lresort" to "Last Resort",
        "lresortp" to "Last Resort (Prototype)",
        "lupinsho" to "Lupin The Third: The Shooting",
        "lupintyp" to "Lupin The Third: The Typing",
        "magdrop2" to "Magical Drop II",
        "magdrop3" to "Magical Drop III",
        "maglord" to "Magician Lord",
        "maglordh" to "Magician Lord (Set 2)",
        "mahretsu" to "Mahjong Kyoretsuden",
        "makaimur" to "Makai-Mura / Ghosts'n Goblins",
        "mamoru" to "Mamoru-kun wa Norowarete Shimatta!",
        "marble" to "Marble Madness",
        "mario" to "Mario Bros.",
        "marukodq" to "Chibi Maruko-chan: Maruko Deluxe Quiz",
        "marukon" to "Maruko Deluxe Quiz",
        "matrim" to "Matrimelee / Power Instinct Matrimelee",
        "matrimbl" to "Matrimelee (Bootleg)",
        "maxspeed" to "Maximum Speed (Atomiswave)",
        "mbaa" to "Melty Blood: Actress Again",
        "mbomberj" to "Muscle Bomber: The Body Explosion (Japan)",
        "mbombrd" to "Muscle Bomber Duo: Ultimate Team Battle (World)",
        "mbombrdj" to "Muscle Bomber Duo: Heat Up Warriors (Japan)",
        "megaman" to "Mega Man: The Power Battle (CPS1, Asia)",
        "megaman2" to "Mega Man 2: The Power Fighters (USA)",
        "megaman2d" to "Mega Man 2: The Power Fighters (Phoenix Edition)",
        "megaman2h" to "Mega Man 2: The Power Fighters (Hispanic)",
        "meltyb" to "Melty Blood: Act Cadenza",
        "meltyba" to "Melty Blood: Act Cadenza Ver. A",
        "meltybb" to "Melty Blood: Act Cadenza Ver. B",
        "mercs" to "Mercs (World)",
        "mercsj" to "Senjou no Ookami II (Japan)",
        "mercsu" to "Mercs (USA)",
        "metamrq" to "Metamorphic Force",
        "miexchng" to "Money Idol Exchanger / Money Puzzle Exchanger",
        "minasan" to "Minnasanno Okagesamadesu! Dai Sugoroku Taikai",
        "mk" to "Mortal Kombat",
        "mk2" to "Mortal Kombat II",
        "mk3" to "Mortal Kombat 3",
        "mmancp2u" to "Mega Man: The Power Battle (CPS2, USA)",
        "mmatrix" to "Mars Matrix: Hyper Solid Shooting (USA)",
        "mmatrixd" to "Mars Matrix: Hyper Solid Shooting (Phoenix Edition)",
        "mmatrixj" to "Mars Matrix: Hyper Solid Shooting (Japan)",
        "monkeyba" to "Monkey Ball",
        "moomesa" to "Wild West C.O.W.-Boys of Moo Mesa",
        "mosyougi" to "Syougi No Tatsujin: Master of Syougi",
        "mpang" to "Mighty! Pang (Euro)",
        "mpangj" to "Mighty! Pang (Japan)",
        "mpangu" to "Mighty! Pang (USA)",
        "ms5pcb" to "Metal Slug 5 (JAMMA PCB)",
        "ms5plus" to "Metal Slug 5 Plus",
        "msh" to "Marvel Super Heroes (Euro)",
        "mshd" to "Marvel Super Heroes (Phoenix Edition)",
        "mshh" to "Marvel Super Heroes (Hispanic)",
        "mshj" to "Marvel Super Heroes (Japan)",
        "mshu" to "Marvel Super Heroes (USA)",
        "mshvsf" to "Marvel Super Heroes vs. Street Fighter (Euro)",
        "mshvsfd" to "Marvel Super Heroes vs. Street Fighter (Phoenix Edition)",
        "mshvsfh" to "Marvel Super Heroes vs. Street Fighter (Hispanic)",
        "mshvsfj" to "Marvel Super Heroes vs. Street Fighter (Japan)",
        "mshvsfu" to "Marvel Super Heroes vs. Street Fighter (USA)",
        "mslug" to "Metal Slug",
        "mslug2" to "Metal Slug 2",
        "mslug2t" to "Metal Slug 2 Turbo",
        "mslug3" to "Metal Slug 3",
        "mslug3h" to "Metal Slug 3 (Set 2)",
        "mslug3n" to "Metal Slug 3 (Decrypted)",
        "mslug4" to "Metal Slug 4",
        "mslug4h" to "Metal Slug 4 (Set 2)",
        "mslug5" to "Metal Slug 5",
        "mslug5h" to "Metal Slug 5 (Set 2)",
        "mslug6" to "Metal Slug 6 (Atomiswave)",
        "mslugx" to "Metal Slug X",
        "mspacman" to "Ms. Pac-Man",
        "msword" to "Magic Sword: Heroic Fantasy (World)",
        "mswordj" to "Magic Sword: Heroic Fantasy (Japan)",
        "mswordr1" to "Magic Sword: Heroic Fantasy (World, Rev 1)",
        "mswordu" to "Magic Sword: Heroic Fantasy (USA)",
        "mtwins" to "Mega Twins (World)",
        "mutnat" to "Mutation Nation",
        "mvsc" to "Marvel vs. Capcom: Clash of Super Heroes (Euro)",
        "mvsc2" to "Marvel vs. Capcom 2: New Age of Heroes",
        "mvscd" to "Marvel vs. Capcom: Clash of Super Heroes (Phoenix Edition)",
        "mvsch" to "Marvel vs. Capcom: Clash of Super Heroes (Hispanic)",
        "mvscj" to "Marvel vs. Capcom: Clash of Super Heroes (Japan)",
        "mvscu" to "Marvel vs. Capcom: Clash of Super Heroes (USA)",
        "mystwand" to "Mystic Wand (Prototype)",
        "mystwarr" to "Mystic Warriors",
        "nam1975" to "NAM-1975",
        "nbajam" to "NBA Jam",
        "nbajamt" to "NBA Jam TE",
        "ncombat" to "Ninja Combat",
        "ncombath" to "Ninja Combat (Set 2)",
        "ncommand" to "Ninja Commando",
        "nemo" to "Nemo (World)",
        "nemoj" to "Nemo (Japan)",
        "neobombe" to "Neo Bomberman",
        "neocdz" to "Neo Geo CDZ System BIOS",
        "neocup98" to "Neo Geo Cup '98: The Road to the Victory",
        "neodrift" to "Neo Drift Out: New Technology",
        "neogeo" to "Neo Geo BIOS System",
        "neomrdo" to "Neo Mr. Do!",
        "neonoir" to "Neo No Panepon",
        "neoponga" to "Neo Pong",
        "neothund" to "Neo Thunder",
        "ngbc" to "NeoGeo Battle Coliseum (Atomiswave)",
        "nightm" to "Nightmare in the Dark",
        "ninjacomb" to "Ninja Combat",
        "ninjamas" to "Ninja Master's: Haou Ninpou Chou",
        "ninjaslt" to "Ninja Assault",
        "nitd" to "Nightmare in the Dark",
        "nitdbl" to "Nightmare in the Dark (Bootleg)",
        "nmaster" to "Oni - The Ninja Master (Prototype)",
        "nwarr" to "Night Warriors: Darkstalkers' Revenge (Euro)",
        "nwarrd" to "Night Warriors: Darkstalkers' Revenge (Phoenix Edition)",
        "nwarrh" to "Night Warriors: Darkstalkers' Revenge (Hispanic)",
        "nwarru" to "Night Warriors: Darkstalkers' Revenge (USA)",
        "outrun" to "Out Run",
        "outtrigg" to "OutTrigger",
        "outzone" to "Out Zone",
        "overtop" to "OverTop",
        "pacman" to "Pac-Man",
        "pairlove" to "Pair Pair Love (Prototype)",
        "pang" to "Pang",
        "pang3" to "Pang! 3 (Euro)",
        "pang3j" to "Pang! 3: Kaitou Tachi no Karei na Gogo (Japan)",
        "pang3n" to "Pang! 3 (Euro, Not Encrypted)",
        "panicbom" to "Bomberman: Panic Bomber",
        "paperboy" to "Paperboy",
        "pbobbl2n" to "Puzzle Bobble 2 / Bust-A-Move Again",
        "pbobblen" to "Puzzle Bobble / Bust-A-Move",
        "pbobblena" to "Puzzle Bobble / Bust-A-Move (Set 2)",
        "pfghtj" to "Pocket Fighter (Japan / Super Gem Fighter)",
        "pgoal" to "Pleasure Goal: 5 on 5 Mini Soccer",
        "pjustic" to "Project Justice / Moero! Justice Gakuen",
        "pnickj" to "Pnickies (Japan)",
        "pnyaa" to "Pochi and Nyaa",
        "pnyaaa" to "Pochi and Nyaa (Set 2)",
        "pointb" to "Point Blank",
        "pokonyan" to "Pokonyan! Balloon (Japan)",
        "pooyan" to "Pooyan",
        "popbounc" to "Pop 'n Bounce / Gapporin",
        "popeye" to "Popeye",
        "powersto" to "Power Stone",
        "preisle2" to "Prehistoric Isle 2",
        "progear" to "Progear (USA)",
        "progeard" to "Progear (Phoenix Edition)",
        "progearj" to "Progear no Arashi (Japan)",
        "pspikes2" to "Power Spikes II",
        "pstone2" to "Power Stone 2",
        "psyvar2" to "Psyvariar 2: The Will To Fabricate",
        "pulstar" to "Pulstar",
        "punisher" to "The Punisher (World)",
        "punisherh" to "The Punisher (Hispanic)",
        "punisherj" to "The Punisher (Japan)",
        "punisheru" to "The Punisher (USA)",
        "puyoda" to "Puyo Puyo Da!",
        "puyofev" to "Puyo Pop Fever",
        "puzzldpr" to "Puzzle de Pon! R!",
        "puzzledp" to "Puzzle De Pon!",
        "pzloop2" to "Puzz Loop 2 (Euro)",
        "pzloop2d" to "Puzz Loop 2 (Phoenix Edition)",
        "pzloop2j" to "Puzz Loop 2 (Japan)",
        "qad" to "Quiz & Dragons: Capcom Quiz Game (USA)",
        "qadj" to "Quiz & Dragons: Capcom Quiz Game (Japan)",
        "qndream" to "Quiz Nanairo Dreams: Nijiirochou no Kiseki (Japan)",
        "qp" to "QP (Prototype)",
        "qtono2j" to "Quiz Tonosama no Yabou 2: Zenkoku-ban (Japan)",
        "quizdai2" to "Quiz Meitantei Neo & Geo: Quiz Daisousasen Part 2",
        "quizdais" to "Quiz Daisousasen: The Last Count Down",
        "quizdaisk" to "Quiz Daisousasen: The Last Count Down (Korean)",
        "quizkof" to "Quiz King of Fighters",
        "quizkofk" to "Quiz King of Fighters (Korean)",
        "quizqgd" to "Quiz Aa! Megami-sama",
        "radirgy" to "Radirgy",
        "radirgyn" to "Radirgy Noa",
        "ragnagrd" to "Ragnagard / Shin-Oh-Ken",
        "rainbow" to "Rainbow Islands",
        "rallyx" to "Rally-X",
        "rampart" to "Rampart",
        "rangrmsn" to "Ranger Mission (Atomiswave)",
        "rastan" to "Rastan Saga",
        "rayforce" to "RayForce",
        "raystorm" to "RayStorm",
        "rbff1" to "Real Bout Fatal Fury",
        "rbff1a" to "Real Bout Fatal Fury (Bug Fix Revision)",
        "rbff2" to "Real Bout Fatal Fury 2: The Newcomers",
        "rbff2h" to "Real Bout Fatal Fury 2: The Newcomers (Set 2)",
        "rbff2k" to "Real Bout Fatal Fury 2: The Newcomers (Korean)",
        "rbffspec" to "Real Bout Fatal Fury Special",
        "rbffspeck" to "Real Bout Fatal Fury Special (Korean)",
        "redearth" to "Red Earth (Euro)",
        "redearthn" to "Red Earth (Asia, No-CD)",
        "ridgerac" to "Ridge Racer",
        "ridhero" to "Riding Hero",
        "ridheroh" to "Riding Hero (Set 2)",
        "ringdest" to "Ring of Destruction: Slam Masters II (Euro)",
        "ringdestd" to "Ring of Destruction: Slam Masters II (Phoenix Edition)",
        "ringdesth" to "Ring of Destruction: Slam Masters II (Hispanic)",
        "rmancp2j" to "Rockman: The Power Battle (CPS2, Japan)",
        "roboarmy" to "Robo Army",
        "robomstr" to "Robo Army",
        "rockman2j" to "Rockman 2: The Power Fighters (Japan)",
        "rockmanj" to "Rockman: The Power Battle (CPS1, Japan)",
        "rotd" to "Rage of the Dragons",
        "rumblef" to "The Rumble Fish (Atomiswave)",
        "rumblef2" to "The Rumble Fish 2 (Atomiswave)",
        "s1945p" to "Strikers 1945 Plus",
        "salmankt" to "Salaryman Kintaro (Atomiswave)",
        "samba" to "Samba De Amigo",
        "samsh5pf" to "Samurai Shodown V Perfect",
        "samsh5sp" to "Samurai Shodown V Special",
        "samsh5sph" to "Samurai Shodown V Special (Set 2)",
        "samsh5spn" to "Samurai Shodown V Special (Less Censored)",
        "samsho" to "Samurai Shodown",
        "samsho2" to "Samurai Shodown II",
        "samsho2k" to "Saulabi Spirits (Korean Samurai Shodown II)",
        "samsho2ka" to "Saulabi Spirits (Set 2)",
        "samsho3" to "Samurai Shodown III",
        "samsho3h" to "Samurai Shodown III (Set 2)",
        "samsho4" to "Samurai Shodown IV: Amakusa's Revenge",
        "samsho4k" to "Legend of a Warrior (Korean Samurai Shodown IV)",
        "samsho5" to "Samurai Shodown V",
        "samsho5b" to "Samurai Shodown V (Bootleg)",
        "samsho5h" to "Samurai Shodown V (Set 2)",
        "samsho5x" to "Samurai Shodown V (Xbox Port Hack)",
        "samshoh" to "Samurai Shodown (Set 2)",
        "samsptk" to "Samurai Shodown VI / Samurai Spirits Tenkaichi Kenkakuden (Atomiswave)",
        "savagere" to "Savage Reign",
        "sbp" to "Super Bubble Pop",
        "sci" to "S.C.I. - Special Criminal Investigation",
        "scontra" to "Super Contra",
        "scramble" to "Scramble",
        "sdodgeb" to "Super Dodge Ball",
        "segallr" to "Sega Rally Championship",
        "sengoku" to "Sengoku",
        "sengoku2" to "Sengoku 2",
        "sengoku3" to "Sengoku 3",
        "sengoku3a" to "Sengoku 3 (Set 2)",
        "sengokuh" to "Sengoku (Set 2)",
        "senko" to "Senko no Ronde",
        "senkosp" to "Senko no Ronde Special",
        "sf2" to "Street Fighter II: The World Warrior (World)",
        "sf2ce" to "Street Fighter II': Champion Edition (World)",
        "sf2ceea" to "Street Fighter II': Champion Edition (World, Set 2)",
        "sf2cej" to "Street Fighter II': Champion Edition (Japan)",
        "sf2ceu" to "Street Fighter II': Champion Edition (USA)",
        "sf2hf" to "Street Fighter II': Hyper Fighting (World)",
        "sf2hfj" to "Street Fighter II' Turbo: Hyper Fighting (Japan)",
        "sf2hfu" to "Street Fighter II' Turbo: Hyper Fighting (USA)",
        "sf2j" to "Street Fighter II: The World Warrior (Japan)",
        "sf2koryu" to "Street Fighter II': Champion Edition (Koryu / Rainbow Hack)",
        "sf2rb" to "Street Fighter II': Champion Edition (Rainbow Edition)",
        "sf2u" to "Street Fighter II: The World Warrior (USA)",
        "sfa" to "Street Fighter Alpha: Warriors' Dreams (Euro)",
        "sfa2" to "Street Fighter Alpha 2 (Euro)",
        "sfa2u" to "Street Fighter Alpha 2 (USA)",
        "sfa3" to "Street Fighter Alpha 3 (Euro)",
        "sfa3d" to "Street Fighter Alpha 3 (Phoenix Edition)",
        "sfa3h" to "Street Fighter Alpha 3 (Hispanic)",
        "sfa3u" to "Street Fighter Alpha 3 (USA)",
        "sfad" to "Street Fighter Alpha: Warriors' Dreams (Phoenix Edition)",
        "sfau" to "Street Fighter Alpha: Warriors' Dreams (USA)",
        "sfiii" to "Street Fighter III: New Generation (Euro)",
        "sfiii2" to "Street Fighter III 2nd Impact: Giant Attack (USA)",
        "sfiii2j" to "Street Fighter III 2nd Impact: Giant Attack (Japan)",
        "sfiii2n" to "Street Fighter III 2nd Impact: Giant Attack (Asia, No-CD)",
        "sfiii3" to "Street Fighter III 3rd Strike: Fight for the Future (Euro)",
        "sfiii3j" to "Street Fighter III 3rd Strike: Fight for the Future (Japan)",
        "sfiii3n" to "Street Fighter III 3rd Strike: Fight for the Future (Japan, No-CD)",
        "sfiii3nr1" to "Street Fighter III 3rd Strike: Fight for the Future (No-CD, Rev 1)",
        "sfiii3u" to "Street Fighter III 3rd Strike: Fight for the Future (USA)",
        "sfiiia" to "Street Fighter III: New Generation (Asia)",
        "sfiiih" to "Street Fighter III: New Generation (Hispanic)",
        "sfiiij" to "Street Fighter III: New Generation (Japan)",
        "sfiiin" to "Street Fighter III: New Generation (Asia, No-CD)",
        "sfiiiu" to "Street Fighter III: New Generation (USA)",
        "sfz2al" to "Street Fighter Zero 2 Alpha (Asia)",
        "sfz2ald" to "Street Fighter Zero 2 Alpha (Phoenix Edition)",
        "sfz2alj" to "Street Fighter Zero 2 Alpha (Japan)",
        "sfz2j" to "Street Fighter Zero 2 (Japan)",
        "sfz3j" to "Street Fighter Zero 3 (Japan)",
        "sfzch" to "Street Fighter Zero (CPS Changer, Japan)",
        "sfzj" to "Street Fighter Zero (Japan)",
        "sgemf" to "Super Gem Fighter: Mini Mix (USA)",
        "sgemfd" to "Super Gem Fighter: Mini Mix (Phoenix Edition)",
        "sgemfh" to "Super Gem Fighter: Mini Mix (Hispanic)",
        "shadoww" to "Shadow Dancer",
        "shangon" to "Super Hang-On",
        "shangril" to "Dengen Tenshi Taisen Janshi Shangri-La",
        "shikigam" to "Shikigami no Shiro II / The Castle of Shikigami II",
        "shinobi" to "Shinobi",
        "shocktr2" to "Shock Troopers: 2nd Squad",
        "shocktro" to "Shock Troopers",
        "shocktroa" to "Shock Troopers (Set 2)",
        "shogimts" to "Syougi No Tatsujin: Master of Syougi",
        "silentd" to "The Silent Dragon",
        "simpsons" to "The Simpsons",
        "slammas" to "Saturday Night Slam Masters",
        "slammast" to "Saturday Night Slam Masters (World)",
        "slammastu" to "Saturday Night Slam Masters (USA)",
        "slapfigh" to "Slap Fight",
        "slashout" to "Slashout",
        "smarinef" to "Sega Marine Fishing",
        "smashtv" to "Smash TV",
        "smbomb" to "Super Muscle Bomber: The International Blowout (Japan)",
        "socbrawl" to "Soccer Brawl",
        "socbrawlh" to "Soccer Brawl (Set 2)",
        "sonicwi" to "Sonic Wings",
        "sonicwi2" to "Aero Fighters 2 / Sonic Wings 2",
        "sonicwi3" to "Aero Fighters 3 / Sonic Wings 3",
        "sotsugyo" to "Sotsugyo Shousho",
        "soulclbr" to "Soulcalibur",
        "spacehar" to "Space Harrier",
        "spang" to "Super Pang",
        "spawn" to "Spawn: In the Demon's Hand",
        "spf2t" to "Super Puzzle Fighter II Turbo (Euro)",
        "spf2td" to "Super Puzzle Fighter II Turbo (Phoenix Edition)",
        "spf2th" to "Super Puzzle Fighter II Turbo (Hispanic)",
        "spf2tu" to "Super Puzzle Fighter II Turbo (USA)",
        "spf2xj" to "Super Puzzle Fighter II X (Japan)",
        "spinmast" to "Spin Master / Miracle Adventure",
        "spkrbtl" to "Spikers Battle",
        "sportsj" to "Sports Jam",
        "ss2005" to "Super Shanghai 2005",
        "ssf2" to "Super Street Fighter II: The New Challengers (World)",
        "ssf2d" to "Super Street Fighter II: The New Challengers (Phoenix)",
        "ssf2h" to "Super Street Fighter II: The New Challengers (Hispanic)",
        "ssf2j" to "Super Street Fighter II: The New Challengers (Japan)",
        "ssf2t" to "Super Street Fighter II Turbo (World)",
        "ssf2tb" to "Super Street Fighter II: The Tournament Battle (World)",
        "ssf2td" to "Super Street Fighter II Turbo (Phoenix Edition)",
        "ssf2tu" to "Super Street Fighter II Turbo (USA)",
        "ssf2u" to "Super Street Fighter II: The New Challengers (USA)",
        "ssf2xj" to "Super Street Fighter II X: Grand Master Challenge (Japan)",
        "ssideki" to "Super Sidekicks",
        "ssideki2" to "Super Sidekicks 2: The World Championship",
        "ssideki3" to "Super Sidekicks 3: The Next Glory",
        "ssideki4" to "The Ultimate 11: SNK Football Championship",
        "stakwin" to "Stakes Winner",
        "stakwin2" to "Stakes Winner 2",
        "starseek" to "Dokidoki Idol Star Seeker",
        "strhoop" to "Street Hoop / Street Slam / Dunk Dream",
        "strhooph" to "Street Hoop / Street Slam / Dunk Dream (Set 2)",
        "strider" to "Strider (USA)",
        "striderj" to "Strider Hiryu (Japan)",
        "striderjr" to "Strider Hiryu (Japan, Resale)",
        "strkfgtr" to "Strike Fighter",
        "sunsetbl" to "Sunset Riders",
        "superspx" to "Super Sidekicks",
        "superspy" to "The Super Spy",
        "sushi" to "Sushi Bar (Atomiswave)",
        "svc" to "SNK vs. Capcom: SVC Chaos",
        "svcpcb" to "SNK vs. Capcom: SVC Chaos (JAMMA PCB)",
        "svcplus" to "SNK vs. Capcom: SVC Chaos Plus",
        "svcsplus" to "SNK vs. Capcom: SVC Chaos Super Plus",
        "tekken" to "Tekken",
        "tekken2" to "Tekken 2",
        "tekken3" to "Tekken 3",
        "term2" to "Terminator 2: Judgment Day",
        "tetkiwam" to "Tetris Kiwamemichi",
        "tetris" to "Tetris",
        "thrashr" to "Thrash Rally",
        "timecris" to "Time Crisis",
        "timeplt" to "Time Pilot",
        "tmnt" to "Teenage Mutant Ninja Turtles",
        "tmnt2" to "T.M.N.T. - Turtles in Time",
        "tophunt" to "Top Hunter: Roddy & Cathy",
        "tophuntr" to "Top Hunter: Roddy & Cathy",
        "totcarib" to "Treasure of the Caribbean",
        "totcarn" to "Total Carnage",
        "toyfight" to "Toy Fighter",
        "tpgolf" to "Top Player's Golf",
        "trackfld" to "Track & Field",
        "trally" to "Thrash Rally",
        "trizeal" to "Trizeal",
        "truxton" to "Truxton",
        "truxton2" to "Truxton II",
        "turbo" to "Turbo OutRun",
        "turfmast" to "Neo Turf Masters / Big Tournament Golf",
        "twinkle" to "Twinkle Star Sprites",
        "twinspri" to "Twinkle Star Sprites",
        "twsoc96" to "Tecmo World Soccer '96",
        "uecology" to "Ultimate Ecology (Japan / Eco Fighters)",
        "umk3" to "Ultimate Mortal Kombat 3",
        "undefeat" to "Under Defeat",
        "undercover" to "Undercover Cops",
        "unsquad" to "U.N. Squadron (USA)",
        "usagui" to "Usagi: Yasei no Touhai",
        "vampj" to "Vampire: The Night Warriors (Japan)",
        "varth" to "Varth: Operation Thunderstorm (World)",
        "varthj" to "Varth: Operation Thunderstorm (Japan)",
        "varthu" to "Varth: Operation Thunderstorm (USA)",
        "vendetta" to "Vendetta",
        "vf2" to "Virtua Fighter 2",
        "vf4" to "Virtua Fighter 4",
        "vf4evo" to "Virtua Fighter 4: Evolution",
        "vf4ft" to "Virtua Fighter 4: Final Tuned",
        "vhunt2" to "Vampire Hunter 2: Darkstalkers Revenge (Japan)",
        "vhuntj" to "Vampire Hunter: Darkstalkers' Revenge (Japan)",
        "viewpoin" to "Viewpoint",
        "viostorm" to "Violent Storm",
        "virtuaf" to "Virtua Fighter",
        "vliner" to "V-Liner",
        "vlinero" to "V-Liner (Set 2)",
        "vsav" to "Vampire Savior: The Lord of Vampire (Euro)",
        "vsav2" to "Vampire Savior 2: The Lord of Vampire (Japan)",
        "vsavd" to "Vampire Savior: The Lord of Vampire (Phoenix Edition)",
        "vsavh" to "Vampire Savior: The Lord of Vampire (Hispanic)",
        "vsavj" to "Vampire Savior: The Lord of Vampire (Japan)",
        "vsavu" to "Vampire Savior: The Lord of Vampire (USA)",
        "vstrik3" to "Virtua Striker 3",
        "vstriker" to "Virtua Striker 2 Ver. 2000",
        "vtennis" to "Virtua Tennis / Power Smash",
        "vtennis2" to "Virtua Tennis 2 / Power Smash 2",
        "wakuwak7" to "Waku Waku 7",
        "warzard" to "Warzard (Japan / Red Earth)",
        "warzardn" to "Warzard (Japan, No-CD)",
        "watrsim" to "Extreme Hunting (Atomiswave)",
        "wh1" to "World Heroes",
        "wh1h" to "World Heroes (Set 2)",
        "wh1ha" to "World Heroes (Set 3)",
        "wh2" to "World Heroes 2",
        "wh2j" to "World Heroes 2 Jet",
        "wh2ja" to "World Heroes 2 Jet (Set 2)",
        "whp" to "World Heroes Perfect",
        "willow" to "Willow (World)",
        "willowj" to "Willow (Japan)",
        "willowu" to "Willow (USA)",
        "windj" to "Windjammers",
        "wjammers" to "Windjammers / Flying Power Disc",
        "wof" to "Warriors of Fate (World)",
        "wofch" to "Sangokushi II: Warriors of Fate (CPS Changer)",
        "wofj" to "Tenchi wo Kurau II: Sekiheki no Tatakai (Japan)",
        "wofu" to "Warriors of Fate (USA)",
        "wonder3" to "Wonder 3 (Japan / Three Wonders)",
        "wrungp" to "Wave Runner GP",
        "wwf_wrest" to "WWF WrestleFest",
        "wwfroyal" to "WWF Royal Rumble",
        "xenocrisis" to "Xeno Crisis",
        "xmcota" to "X-Men: Children of the Atom (Euro)",
        "xmcotad" to "X-Men: Children of the Atom (Phoenix Edition)",
        "xmcotah" to "X-Men: Children of the Atom (Hispanic)",
        "xmcotaj" to "X-Men: Children of the Atom (Japan)",
        "xmcotau" to "X-Men: Children of the Atom (USA)",
        "xmen" to "X-Men",
        "xmvsf" to "X-Men vs. Street Fighter (Euro)",
        "xmvsfd" to "X-Men vs. Street Fighter (Phoenix Edition)",
        "xmvsfh" to "X-Men vs. Street Fighter (Hispanic)",
        "xmvsfj" to "X-Men vs. Street Fighter (Japan)",
        "xmvsfu" to "X-Men vs. Street Fighter (USA)",
        "xtrmhnt2" to "Extreme Hunting 2 (Atomiswave)",
        "xtrmhunt" to "Extreme Hunting (Atomiswave)",
        "yiear" to "Yie Ar Kung-Fu",
        "zedblade" to "Zed Blade / Operation Ragnarok",
        "zeroigar" to "Zero Gunner 2",
        "zerowing" to "Zero Wing",
        "zintrckb" to "Zintrick (Bootleg)",
        "zintrick" to "Zintrick / Oshidashi Zentrix",
        "zombrvn" to "Zombie Revenge",
        "zupapa" to "Zupapa!",

        // Sega NAOMI & NAOMI 2
        "18wheelr" to "18 Wheeler: American Pro Trucker",
        "18wheels" to "18 Wheeler: American Pro Trucker (Standard)",
        "18wheelt" to "18 Wheeler: American Pro Trucker (Twin)",
        "airlinep" to "Airline Pilots",
        "alpilota" to "Airline Pilots (Rev A)",
        "alpiltdx" to "Airline Pilots (Deluxe)",
        "akatsuki" to "Akatsuki Blitzkampf Ausf. Achse",
        "akatsukibk" to "Akatsuki Blitzkampf Ausf. Achse",
        "alienfnt" to "Alien Front",
        "alienfnta" to "Alien Front (Rev A)",
        "alienfntt" to "Alien Front (Rev T)",
        "anmlbskt" to "Animal Basket",
        "asiclr" to "Asian Dynamite / Dynamite Deka EX",
        "azumanga" to "Azumanga Daioh Puzzle Bobble",
        "bdrdown" to "Border Down",
        "beachspi" to "Beach Spikers",
        "capsnk" to "Capcom vs. SNK: Millennium Fight 2000",
        "capsnka" to "Capcom vs. SNK: Millennium Fight 2000 (Rev A)",
        "capsnkb" to "Capcom vs. SNK: Millennium Fight 2000 (Rev B)",
        "cfield" to "Chaos Field",
        "chocomk" to "Musapey's Choco Marker",
        "cleoftp" to "Cleopatra Fortune Plus",
        "clubkart" to "Club Kart: European Session",
        "confmiss" to "Confidential Mission",
        "crackndj" to "Crackin' DJ",
        "crackdj2" to "Crackin' DJ Part 2",
        "crzytaxi" to "Crazy Taxi",
        "csmash" to "Cosmic Smash",
        "cspike" to "Cannon Spike / Gun Spike",
        "cvs2" to "Capcom vs. SNK 2: Mark of the Millennium 2001",
        "cvs2gd" to "Capcom vs. SNK 2: Mark of the Millennium 2001",
        "cvsgd" to "Capcom vs. SNK: Millennium Fight 2000 Pro",
        "deathcox" to "Death Crimson OX",
        "deathcoxa" to "Death Crimson OX (USA)",
        "derbyoc" to "Derby Owners Club",
        "derbyoc2" to "Derby Owners Club II",
        "derbyocw" to "Derby Owners Club World Edition EX",
        "doa2" to "Dead or Alive 2",
        "doa2m" to "Dead or Alive 2 Millennium",
        "dogwalk" to "Inu no Osanpo / Dog Walking",
        "dybb99" to "World Series 99 / Super Major League 99",
        "dybbnao" to "World Series Baseball / Super Major League",
        "dygolf" to "Virtua Golf / Dynamic Golf",
        "exelica" to "Trigger Heart Exelica",
        "exzeus" to "ExZeus",
        "f355" to "Ferrari F355 Challenge",
        "f355twin" to "Ferrari F355 Challenge (Twin)",
        "f355twn2" to "Ferrari F355 Challenge 2",
        "ggram2" to "Giant Gram: All Japan Pro Wrestling 2",
        "ggx" to "Guilty Gear X",
        "ggxx" to "Guilty Gear XX",
        "ggxxac" to "Guilty Gear XX Accent Core",
        "ggxxrl" to "Guilty Gear XX #Reload",
        "ggxxsla" to "Guilty Gear XX Slash",
        "gram2000" to "Giant Gram 2000",
        "gundmct" to "Mobile Suit Gundam: Federation vs. Zeon",
        "gundmgd" to "Mobile Suit Gundam: Federation vs. Zeon DX",
        "gunsur2" to "Gun Survivor 2: Biohazard Code: Veronica",
        "gunsur2j" to "Gun Survivor 2: Biohazard Code: Veronica (Japan)",
        "gwing2" to "Giga Wing 2",
        "heavyme" to "Heavy Metal: Geomatrix",
        "hmgeo" to "Heavy Metal: Geomatrix",
        "hod2" to "The House of the Dead 2",
        "hod2o" to "The House of the Dead 2 (Original)",
        "hod2p" to "The House of the Dead 2 (Prototype)",
        "ikaruga" to "Ikaruga",
        "illvelo" to "Illvelo",
        "initd" to "Initial D Arcade Stage",
        "initdv2" to "Initial D Arcade Stage Ver. 2",
        "initdv3" to "Initial D Arcade Stage Ver. 3",
        "inuyasha" to "InuYasha: Feudal Fairy Tale",
        "jambo" to "Jambo! Safari",
        "jingystm" to "Jingi Storm: The Arcade",
        "karous" to "Karous",
        "kick4csh" to "Kick '4' Cash",
        "kingrt66" to "The King of Route 66",
        "kurucham" to "Kurukuru Chameleon",
        "lakeybrd" to "La Keyboardxyu",
        "lupinsho" to "Lupin The Third - The Shooting",
        "lupintyp" to "Lupin The Third - The Typing",
        "mamoru" to "Mamoru-kun wa Norowarete Shimatta!",
        "marstv" to "Mars TV",
        "mazan" to "Mazan: Flash of the Blade",
        "mazekings" to "The Maze of the Kings",
        "mbaa" to "Melty Blood Actress Again Version A",
        "mbaaa" to "Melty Blood Actress Again Version A",
        "meltyb" to "Melty Blood Act Cadenza Ver. A",
        "meltyba" to "Melty Blood Act Cadenza Ver. A",
        "meltybb" to "Melty Blood Act Cadenza Version B2",
        "meltyb2" to "Melty Blood Act Cadenza Version B2",
        "moeru" to "Moeru Casinyo",
        "monkeyba" to "Monkey Ball",
        "mushik2e" to "Mushiking The King Of Beetles",
        "mvsc2" to "Marvel vs. Capcom 2: New Age of Heroes",
        "mvsc2u" to "Marvel vs. Capcom 2: New Age of Heroes (USA)",
        "ninjaslt" to "Ninja Assault",
        "ninjaslta" to "Ninja Assault (Asia)",
        "ninjasltj" to "Ninja Assault (Japan)",
        "ninjasltu" to "Ninja Assault (USA)",
        "noukone" to "Noukone Puzzle Takoron",
        "outtrigg" to "OutTrigger",
        "pjustic" to "Project Justice / Moero! Justice Gakuen",
        "pokasuka" to "Pokasuka Ghost!",
        "powersto" to "Power Stone",
        "pstone2" to "Power Stone 2",
        "psyvar2" to "Psyvariar 2 - The Will To Fabricate",
        "puyoda" to "Puyo Puyo Da!",
        "puyofev" to "Puyo Pop Fever",
        "puyofevp" to "Puyo Pop Fever (Prototype)",
        "quizqgd" to "Quiz Aa! Megami-sama",
        "radirgy" to "Radirgy",
        "radirgyn" to "Radirgy Noa",
        "rhythmng" to "Rhythm Tengoku",
        "ringout" to "Ring Out 4x4",
        "samba" to "Samba de Amigo",
        "samba2k" to "Samba de Amigo ver. 2000",
        "senko" to "Senko no Ronde",
        "senkoo" to "Senko no Ronde (Original)",
        "senkosp" to "Senko no Ronde Special",
        "sfz3ugd" to "Street Fighter Zero 3 Upper",
        "shaktamb" to "Shakatto Tambourine Cho Powerup Chu",
        "shangril" to "Dengen Tenshi Taisen Janshi Shangri-La",
        "shikgam2" to "Shikigami no Shiro II / The Castle of Shikigami II",
        "shikigam" to "Shikigami no Shiro II / The Castle of Shikigami II",
        "shootopl" to "Shootout Pool",
        "shootplm" to "Shootout Pool Prize / Shootout Pool The Medal",
        "sl2007" to "Shooting Love 2007: Exzeal",
        "slashout" to "Slashout",
        "smarinef" to "Sega Marine Fishing",
        "sotsugyo" to "Sotsugyo Shousho",
        "soulsurf" to "Soul Surfer",
        "spawn" to "Spawn: In the Demon's Hand",
        "spkrbtl" to "Spikers Battle",
        "sportsj" to "Sports Jam",
        "ss2005" to "Super Shanghai 2005",
        "sstrkfgt" to "Sega Strike Fighter",
        "starseek" to "Dokidoki Idol Star Seeker",
        "strkfgtr" to "Sega Strike Fighter",
        "suchie3" to "Idol Janshi Suchie-Pai 3",
        "suprgolf" to "World Series Baseball / Super Major League",
        "tetkiwam" to "Tetris Kiwamemichi",
        "tetrist" to "Sega Tetris",
        "tokyobus" to "Tokyo Bus Guide",
        "totd" to "The Typing of the Dead",
        "touchde" to "Touch de Uno!",
        "touchde2" to "Touch de Uno! 2",
        "touchzun" to "Touch de Zunou",
        "toukon4" to "Shin Nihon Pro Wrestling Toukon Retsuden 4 Arcade Edition",
        "toyfight" to "Toy Fighter",
        "trizeal" to "Trizeal",
        "undefeat" to "Under Defeat",
        "usagui" to "Usagi - Yamashiro Mahjong Hen",
        "vathlete" to "Virtua Athletics / Virtua Athlete",
        "vf4" to "Virtua Fighter 4",
        "vf4evo" to "Virtua Fighter 4: Evolution",
        "vf4ft" to "Virtua Fighter 4: Final Tuned",
        "virnba" to "Virtua NBA",
        "virnbaa" to "Virtua NBA (USA)",
        "virnbap" to "Virtua NBA (Prototype)",
        "vonot" to "Cyber Troopers Virtual-On: Oratorio Tangram",
        "vstrik2" to "Virtua Striker 2 Ver. 2000",
        "vstrik3" to "Virtua Striker 3",
        "vstriker" to "Virtua Striker 2 Ver. 2000",
        "vtenis2c" to "Virtua Tennis 2 / Power Smash 2",
        "vtennis" to "Virtua Tennis / Power Smash",
        "vtennisa" to "Virtua Tennis / Power Smash",
        "vtennisg" to "Virtua Tennis / Power Smash",
        "vtennis2" to "Virtua Tennis 2 / Power Smash 2",
        "wldrider" to "Wild Riders",
        "wldkicks" to "World Kicks",
        "wldser99" to "World Series 99 / Super Major League 99",
        "wrungp" to "Wave Runner GP",
        "wsbbgd" to "World Series Baseball / Super Major League",
        "wwfroyal" to "WWF Royal Rumble",
        "zeroigar" to "Zero Gunner 2",
        "zombrvne" to "Zombie Revenge",
        "zombrvno" to "Zombie Revenge",

        // Sammy Atomiswave
        "basschal" to "Sega Bass Fishing Challenge",
        "basschala" to "Sega Bass Fishing Challenge Version A",
        "blokpong" to "Block Pong-Pong",
        "claychal" to "Sega Clay Challenge",
        "demofist" to "Demolish Fist",
        "dirtypig" to "Dirty Pigskin Football",
        "dolphin" to "Dolphin Blue",
        "fotns" to "Fist Of The North Star / Hokuto no Ken",
        "ftspeed" to "Faster Than Speed",
        "ggisuka" to "Guilty Gear Isuka",
        "ggx15" to "Guilty Gear X ver. 1.5",
        "guiltyis" to "Guilty Gear Isuka",
        "hokuto" to "Fist Of The North Star / Hokuto no Ken",
        "kofnw" to "The King of Fighters Neowave",
        "kofnwj" to "The King of Fighters Neowave (Japan)",
        "kofxi" to "The King of Fighters XI",
        "kov7sprt" to "Knights of Valour - The Seven Spirits",
        "maxspeed" to "Maximum Speed",
        "mslug6" to "Metal Slug 6",
        "ngbc" to "NeoGeo Battle Coliseum",
        "ngbcj" to "NeoGeo Battle Coliseum (Japan)",
        "rangrmsn" to "Ranger Mission",
        "rumblef" to "The Rumble Fish",
        "rumblef2" to "The Rumble Fish 2",
        "rumblefp" to "The Rumble Fish (prototype)",
        "salmankt" to "Net@Select: Salaryman Kintaro",
        "samsptk" to "Samurai Spirits Tenkaichi Kenkakuden / Samurai Shodown VI",
        "sprtshot" to "Sports Shooting USA",
        "sushi" to "Sushi Bar",
        "sushibar" to "Sushi Bar",
        "vfurlong" to "Net@Select: Horse Racing - Victory Furlong",
        "waiwaidr" to "WaiWai Drive",
        "watrsim" to "Extreme Hunting",
        "xtrmhnt2" to "Extreme Hunting 2",
        "xtrmhunt" to "Extreme Hunting",

        // Sega / Namco / Nintendo Triforce Arcade
        "mkartagp" to "Mario Kart Arcade GP",
        "mkartagpa" to "Mario Kart Arcade GP (Japan, MKA1 Ver.A)",
        "mkartagp2" to "Mario Kart Arcade GP 2",
        "mkartag2" to "Mario Kart Arcade GP 2",
        "mkartag2a" to "Mario Kart Arcade GP 2 (Japan, MK21 Ver.A)",
        "ggpe01" to "Mario Kart Arcade GP",
        "ggpj01" to "Mario Kart Arcade GP",
        "ggpp01" to "Mario Kart Arcade GP",
        "ggpe02" to "Mario Kart Arcade GP 2",
        "ggpj02" to "Mario Kart Arcade GP 2",
        "gnle82" to "Mario Kart Arcade GP 2",
        "gnlj82" to "Mario Kart Arcade GP 2",
        "fzeroax" to "F-Zero AX",
        "fzeroaxm" to "F-Zero AX Monster Ride",
        "gfzj8p" to "F-Zero AX",
        "ggge6e" to "F-Zero AX",
        "ghae6e" to "F-Zero AX Monster Ride",
        "vs2002" to "Virtua Striker 2002",
        "vs2002ex" to "Virtua Striker 2002 (Export)",
        "vs2002j" to "Virtua Striker 2002 (Japan)",
        "vstrik3c" to "Virtua Striker 3 Ver. 2002",
        "geyj6e" to "Virtua Striker 2002",
        "geyp6e" to "Virtua Striker 2002",
        "gvsj8p" to "Virtua Striker 2002",
        "vs4" to "Virtua Striker 4",
        "vs4j" to "Virtua Striker 4 (Japan)",
        "vs4ex" to "Virtua Striker 4 (Export)",
        "ghzw6e" to "Virtua Striker 4",
        "gjap6e" to "Virtua Striker 4",
        "vs42006" to "Virtua Striker 4 Ver. 2006",
        "vs42006j" to "Virtua Striker 4 Ver. 2006 (Japan)",
        "vs42006ex" to "Virtua Striker 4 Ver. 2006 (Export)",
        "glkj6e" to "Virtua Striker 4 Ver. 2006",
        "gllp6e" to "Virtua Striker 4 Ver. 2006",
        "gekitou" to "Gekitou Pro Yakyuu: Mizushima Shinji All Stars vs. Pro Yakyuu",
        "gkpj8p" to "Gekitou Pro Yakyuu: Mizushima Shinji All Stars vs. Pro Yakyuu",
        "avalon" to "The Key of Avalon: The Wizard Master",
        "avalon13" to "The Key of Avalon: The Wizard Master (Ver. 1.3)",
        "avalon20" to "The Key of Avalon 2: Eutaxy & Commandment",
        "avalon25" to "The Key of Avalon 2.5: War of the Key",
        "tfupdate" to "Triforce Firmware Update"
    )

    // Bilingual Japanese <-> Western franchise markers commonly concatenated in Neo Geo CD / Saturn / PCE / NAOMI / Atomiswave dumps
    private val bilingualSeriesMarkers = listOf(
        "Garou Densetsu Special" to "Fatal Fury Special",
        "Garou Densetsu 3" to "Fatal Fury 3 - Road to the Final Victory",
        "Garou Densetsu 2" to "Fatal Fury 2",
        "Garou Densetsu" to "Fatal Fury",
        "Real Bout Garou Densetsu Special" to "Real Bout Fatal Fury Special",
        "Real Bout Garou Densetsu 2" to "Real Bout Fatal Fury 2 - The Newcomers",
        "Real Bout Garou Densetsu" to "Real Bout Fatal Fury",
        "Ryuuko no Ken Gaiden" to "Art of Fighting 3 - The Path of the Warrior",
        "Ryuuko no Ken 2" to "Art of Fighting 2",
        "Ryuuko no Ken" to "Art of Fighting",
        "Art of Fighting - Ryuuko no Ken Gaiden" to "Art of Fighting 3 - The Path of the Warrior",
        "Samurai Spirits - Zankurou Musouken" to "Samurai Shodown III",
        "Samurai Spirits - Amakusa Kourin" to "Samurai Shodown IV - Amakusa's Revenge",
        "Samurai Spirits Tenkaichi Kenkakuden" to "Samurai Spirits Tenkaichi Kenkakuden",
        "Shin Samurai Spirits" to "Samurai Shodown II",
        "Samurai Spirits" to "Samurai Shodown",
        "Bakumatsu Roman Daini Maku - Gekka no Kenshi" to "The Last Blade 2",
        "Bakumatsu Roman - Gekka no Kenshi" to "The Last Blade",
        "Gekka no Kenshi 2" to "The Last Blade 2",
        "Gekka no Kenshi" to "The Last Blade",
        "Fuun Super Tag Battle" to "Kizuna Encounter - Super Tag Battle",
        "Fuun Mokushiroku" to "Savage Reign",
        "Tsuukai Gangan Koushinkyoku" to "Aggressors of Dark Kombat",
        "Choujin Gakuen Gowcaizer" to "Voltage Fighter Gowcaizer",
        "Dunk Dream" to "Street Hoop",
        "Flying Power Disc" to "Windjammers",
        "Tokuten Oh 3" to "Super Sidekicks 3 - The Next Glory",
        "Tokuten Oh 2" to "Super Sidekicks 2 - The World Championship",
        "Tokuten Oh - Honoo no Libero" to "The Ultimate 11 - SNK Football Championship",
        "Tokuten Oh" to "Super Sidekicks",
        "Sonic Wings 3" to "Aero Fighters 3",
        "Sonic Wings 2" to "Aero Fighters 2",
        "Sonic Wings" to "Aero Fighters",
        "Raguy" to "Blue's Journey",
        "Sengoku Denshou 2" to "Sengoku 2",
        "Sengoku Denshou" to "Sengoku",
        "Big Tournament Golf" to "Neo Turf Masters",
        "Tengai Makyou Shinden" to "Far East of Eden - Kabuki Klash",
        "Shinoken" to "Ragnagard",
        "Choutetsu Brikin'ger" to "Ironclad",
        "Oshidashi Zintrick" to "Zintrick",
        "joyjoy kid" to "Puzzled",
        "Hokuto no Ken" to "Fist Of The North Star",
        "Shikigami no Shiro II" to "The Castle of Shikigami II",
        "Moero! Justice Gakuen" to "Project Justice",
        "Power Smash 2" to "Virtua Tennis 2",
        "Power Smash" to "Virtua Tennis",
        "Dynamic Golf" to "Virtua Golf",
        "Dynamite Deka EX" to "Asian Dynamite",
        "Inu no Osanpo" to "Dog Walking",
        "Hustle Tamaire Kyousou" to "Animal Basket",
        "Super Major League 99" to "World Series 99",
        "Super Major League" to "World Series Baseball"
    )

    fun getAllShortNames(): Set<String> = arcadeMap.keys + NeoGeoDatabase.entries.keys

    fun getGameMetadata(fileNameOrPath: String): NeoGeoMetadata? {
        return NeoGeoDatabase.getMetadata(fileNameOrPath)
    }

    /**
     * Cleans region/clone/dump parentheticals and dual-language slash suffixes from mapped Arcade titles
     * so the returned Original Game Name is pure (e.g. "Street Fighter II: The World Warrior" instead of
     * "Street Fighter II: The World Warrior (World)", and "Aero Fighters 2" instead of "Aero Fighters 2 / Sonic Wings 2").
     */
    fun cleanArcadeDisplayTitle(rawMappedTitle: String): String {
        var clean = rawMappedTitle.trim()
        // If parenthetical contains an alternate title after '/', keep the primary title outside parentheses
        clean = clean.replace(Regex("(?i)\\s*\\([^)]*\\)"), "")
        clean = clean.replace(Regex("(?i)\\s*\\[[^\\]]*\\]"), "")
        if (clean.contains(" / ")) {
            val primary = clean.substringBefore(" / ").trim()
            if (primary.length >= 2) clean = primary
        }
        clean = clean.replace(Regex("\\s+"), " ").trim()
        return if (clean.isNotBlank()) clean else rawMappedTitle.trim()
    }

    /**
     * Direct lookup of MAME/NeoGeo short ROM code without invoking BoxartManager.isSequelMismatch (safe to call from extractSequelNumbers).
     */
    fun getDirectShortCodeTitle(rawStem: String): String? {
        val stem = rawStem.lowercase().trim()
        if (stem.isBlank() || stem.contains(' ')) return null
        NeoGeoDatabase.entries[stem]?.title?.let { return cleanArcadeDisplayTitle(it) }
        arcadeMap[stem]?.let { return cleanArcadeDisplayTitle(it) }

        // Only strip trailing clone letter or revision suffix (r1, a, h), NEVER strip sequel numbers!
        val stripped = stem.replace(Regex("(r[0-9]+|(?<=[0-9])[a-z]|[a-z])$"), "")
        if (stripped.isNotBlank() && stripped != stem && stripped.length >= 3) {
            // Do not allow stripping 'x' from 'mslugx'
            if (stem != "mslugx") {
                NeoGeoDatabase.entries[stripped]?.title?.let { return cleanArcadeDisplayTitle(it) }
                arcadeMap[stripped]?.let { return cleanArcadeDisplayTitle(it) }
            }
        }
        return null
    }

    private val canonicalTitleCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val NON_ALNUM_REGEX = Regex("[^a-z0-9]")
    private val CLONE_REV_SUFFIX_1 = Regex("(r[0-9]+|(?<=[0-9])[a-z])$")
    private val CLONE_REV_SUFFIX_2 = Regex("(r[0-9]+|[a-z])$")

    /**
     * Precomputed O(1) reverse index mapping normalized alphanumeric titles and base titles
     * to MAME/NeoGeo short ROM codes. Eliminates O(N) regex loops during library scanning.
     */
    private val precomputedReverseShortMap: Map<String, List<String>> by lazy {
        val map = HashMap<String, MutableSet<String>>(2048)
        for ((shortCode, fullName) in arcadeMap) {
            val cleanFull = cleanArcadeDisplayTitle(fullName)
            val fAlnum = cleanFull.lowercase().replace(NON_ALNUM_REGEX, "")
            val fBase = cleanFull.substringBefore(":").substringBefore(" - ").substringBefore("/").trim().lowercase().replace(NON_ALNUM_REGEX, "")
            if (fAlnum.length >= 3) {
                map.getOrPut(fAlnum) { LinkedHashSet() }.add(shortCode)
            }
            if (fBase.length >= 4) {
                map.getOrPut(fBase) { LinkedHashSet() }.add(shortCode)
            }
        }
        for ((shortCode, meta) in NeoGeoDatabase.entries) {
            val cleanFull = cleanArcadeDisplayTitle(meta.title)
            val fAlnum = cleanFull.lowercase().replace(NON_ALNUM_REGEX, "")
            val fBase = cleanFull.substringBefore(":").substringBefore(" - ").substringBefore("/").trim().lowercase().replace(NON_ALNUM_REGEX, "")
            if (fAlnum.length >= 3) {
                map.getOrPut(fAlnum) { LinkedHashSet() }.add(shortCode)
            }
            if (fBase.length >= 4) {
                map.getOrPut(fBase) { LinkedHashSet() }.add(shortCode)
            }
        }
        map.mapValues { it.value.toList() }
    }

    /**
     * Returns canonical human-readable game title for Neo Geo, CPS1, CPS2, CPS3, and Arcade ROMs.
     * Returns null if not recognized in database.
     */
    fun getCanonicalTitle(fileName: String): String? {
        if (fileName.isBlank()) return null
        val simpleName = java.io.File(fileName).name
        val stem = BoxartManager.stripFileExtension(simpleName).lowercase().trim()
        if (stem.isBlank()) return null

        canonicalTitleCache[stem]?.let { cached ->
            return if (cached.isEmpty()) null else cached
        }

        // Fast O(1) lookup for short arcade/NeoGeo codes (<= 16 chars, no spaces)
        if (!stem.contains(' ') && stem.length <= 16) {
            getDirectShortCodeTitle(stem)?.let {
                canonicalTitleCache[stem] = it
                return it
            }
            NeoGeoDatabase.getMetadata(simpleName)?.title?.let {
                val res = cleanArcadeDisplayTitle(it)
                canonicalTitleCache[stem] = res
                return res
            }
            arcadeMap[stem]?.let {
                val res = cleanArcadeDisplayTitle(it)
                canonicalTitleCache[stem] = res
                return res
            }

            val cand1 = stem.replace(CLONE_REV_SUFFIX_1, "")
            if (cand1.isNotBlank() && cand1 != stem && stem != "mslugx") {
                (NeoGeoDatabase.entries[cand1]?.title ?: arcadeMap[cand1])?.let {
                    val res = cleanArcadeDisplayTitle(it)
                    canonicalTitleCache[stem] = res
                    return res
                }
            }
            val cand2 = stem.replace(CLONE_REV_SUFFIX_2, "")
            if (cand2.isNotBlank() && cand2 != stem && stem != "mslugx") {
                (NeoGeoDatabase.entries[cand2]?.title ?: arcadeMap[cand2])?.let {
                    val res = cleanArcadeDisplayTitle(it)
                    canonicalTitleCache[stem] = res
                    return res
                }
            }
        } else {
            NeoGeoDatabase.getMetadata(simpleName)?.title?.let {
                val res = cleanArcadeDisplayTitle(it)
                canonicalTitleCache[stem] = res
                return res
            }
        }

        if (simpleName.length > 24 && (simpleName.contains('_') || simpleName.contains('/'))) {
            val bilingual = extractBilingualSubtitles(simpleName)
            if (bilingual.isNotEmpty()) {
                val res = bilingual.first()
                canonicalTitleCache[stem] = res
                return res
            }
        }

        canonicalTitleCache[stem] = ""
        return null
    }

    fun resolveName(fileName: String, isArcadeSystem: Boolean = false): String {
        if (isArcadeSystem) {
            getCanonicalTitle(fileName)?.let { return it }
        }
        return cleanConsoleRomTitle(fileName)
    }

    private val reverseShortNamesCache = java.util.concurrent.ConcurrentHashMap<String, List<String>>()

    /**
     * Given a long ROM title or filename, returns any matching MAME/NeoGeo short names in O(1).
     */
    fun resolveReverseShortNames(rawTitleOrFileName: String): List<String> {
        val stem = BoxartManager.stripFileExtension(rawTitleOrFileName).lowercase().trim()
        if (stem.isBlank()) return emptyList()

        if (arcadeMap.containsKey(stem) || NeoGeoDatabase.entries.containsKey(stem)) {
            return listOf(stem)
        }

        reverseShortNamesCache[stem]?.let { return it }

        val results = LinkedHashSet<String>()
        val clean = cleanConsoleRomTitle(rawTitleOrFileName)
        val vAlnum = clean.lowercase().replace(NON_ALNUM_REGEX, "")
        val vBase = clean.substringBefore(":").substringBefore(" - ").trim().lowercase().replace(NON_ALNUM_REGEX, "")

        if (vAlnum.length >= 3) {
            precomputedReverseShortMap[vAlnum]?.forEach { shortCode ->
                val full = arcadeMap[shortCode] ?: NeoGeoDatabase.entries[shortCode]?.title ?: ""
                if (full.isNotEmpty() && !BoxartManager.isSequelMismatch(clean, full)) {
                    results.add(shortCode)
                }
            }
        }
        if (vBase.length >= 4 && vBase != vAlnum) {
            precomputedReverseShortMap[vBase]?.forEach { shortCode ->
                val full = arcadeMap[shortCode] ?: NeoGeoDatabase.entries[shortCode]?.title ?: ""
                if (full.isNotEmpty() && !BoxartManager.isSequelMismatch(clean, full)) {
                    results.add(shortCode)
                }
            }
        }

        val list = results.toList()
        reverseShortNamesCache[stem] = list
        return list
    }

    /**
     * Extracts clean individual English and Japanese titles when a ROM filename concatenates both
     * (e.g. "Garou_Densetsu_3_Road_to_the_Final_Victory_Fatal_Fury_3_Road_to" ->
     * ["Fatal Fury 3 - Road to the Final Victory", "Fatal Fury 3", "Garou Densetsu 3 - Road to the Final Victory", "Garou Densetsu 3"]).
     */
    fun extractBilingualSubtitles(rawTitle: String): List<String> {
        val simpleName = java.io.File(rawTitle).name
        val rawStem = BoxartManager.stripFileExtension(simpleName).lowercase().trim()
        val extracted = LinkedHashSet<String>()

        // If rawTitle is a short arcade code mapped to a slash-separated bilingual entry (e.g. "Aero Fighters 2 / Sonic Wings 2"),
        // include all clean slash-separated titles!
        val mappedRaw = arcadeMap[rawStem] ?: NeoGeoDatabase.entries[rawStem]?.title
        if (!mappedRaw.isNullOrBlank()) {
            val noParen = mappedRaw.replace(Regex("(?i)\\s*\\([^)]*\\)"), "").trim()
            if (noParen.contains(" / ")) {
                noParen.split(" / ").map { it.trim() }.filter { it.length >= 2 }.forEach { part ->
                    extracted.add(part)
                }
            }
        }

        var base = BoxartManager.stripFileExtension(rawTitle)
        base = base.replace(Regex("(?i)\\([^)]*\\)"), " ")
        base = base.replace(Regex("(?i)\\[[^\\]]*\\]"), " ")
        if (base.contains(" / ") || base.contains(" ~ ") || base.contains(" _ ")) {
            base.split(Regex("\\s*(?:/|~|_)\\s*")).map { it.trim() }.filter { it.length >= 3 }.forEach { part ->
                if (!BoxartManager.isSequelMismatch(base, part)) {
                    extracted.add(part)
                }
            }
        }
        base = base.replace(Regex("_+"), " ")
        base = base.replace(Regex("\\s+"), " ").trim()
        if (base.isBlank()) return extracted.filter { it.isNotBlank() }

        val lower = base.lowercase()

        for ((jpMarker, enCanonical) in bilingualSeriesMarkers) {
            val jpLower = jpMarker.lowercase()
            val enBase = enCanonical.substringBefore(" - ").substringBefore(":").trim()
            val enLower = enBase.lowercase()

            if (lower.contains(jpLower)) {
                // Reject if base has different sequel numbers than this marker (e.g. "Art of Fighting 2" must NOT match "Art of Fighting")
                if (BoxartManager.isSequelMismatch(base, enCanonical) && BoxartManager.isSequelMismatch(base, jpMarker)) {
                    continue
                }
                extracted.add(enCanonical)
                extracted.add(enBase)
                extracted.add(jpMarker)
                // If the filename also contains the English title concatenated at the end (possibly truncated), split before it
                val enIdx = lower.indexOf(enLower)
                val jpIdx = lower.indexOf(jpLower)
                if (enIdx > jpIdx && jpIdx >= 0) {
                    val firstPart = base.substring(0, enIdx).trim().trimEnd('-', '_', ':', ' ')
                    if (firstPart.length >= 4 && !BoxartManager.isSequelMismatch(base, firstPart)) {
                        extracted.add(firstPart)
                        if (firstPart.startsWith(jpMarker, ignoreCase = true) && firstPart.length > jpMarker.length + 2) {
                            val sub = firstPart.substring(jpMarker.length).trim().trimStart('-', ':', ' ')
                            if (sub.isNotBlank()) {
                                extracted.add("$jpMarker - $sub")
                                extracted.add("$enBase - $sub")
                            }
                        }
                    }
                }
            } else if (lower.contains(enLower)) {
                // Reject if base has different sequel numbers than this marker (e.g. "Aero Fighters 3" must NOT match "Aero Fighters")
                if (BoxartManager.isSequelMismatch(base, enCanonical)) {
                    continue
                }
                extracted.add(enCanonical)
                extracted.add(enBase)
                extracted.add(jpMarker)
            }
        }

        // Also detect repeated phrase truncation (e.g. "... Road to the Final Victory ... Road to")
        val words = base.split(" ").filter { it.isNotBlank() }
        if (words.size >= 8) {
            for (splitIdx in 3..(words.size - 3)) {
                val headWords = words.subList(0, splitIdx)
                val tailWords = words.subList(splitIdx, words.size)
                // If the last 2 words of tail appear consecutively inside headWords, tail is a concatenated duplicate title
                val tailEnd2 = tailWords.takeLast(2).joinToString(" ").lowercase()
                val headJoined = headWords.joinToString(" ").lowercase()
                if (tailEnd2.length >= 5 && headJoined.contains(tailEnd2)) {
                    val candidateHead = headWords.joinToString(" ")
                    if (!BoxartManager.isSequelMismatch(base, candidateHead)) {
                        extracted.add(candidateHead)
                    }
                }
            }
        }

        return extracted.filter { it.isNotBlank() }
    }

    fun cleanConsoleRomTitle(rawTitle: String): String {
        var clean = BoxartManager.stripFileExtension(rawTitle)
        clean = clean.replace(Regex("\\([^)]*\\)"), "") // (USA), (Europe), etc.
        clean = clean.replace(Regex("\\[[^\\]]*\\]"), "") // [!], [b1], etc.
        clean = clean.replace(Regex("_+"), " ")
        clean = clean.replace(BoxartManager.MSU_TAG_STRIP_REGEX, " ")
        clean = clean.replace(Regex("\\s+"), " ")
        clean = clean.replace(Regex("\\s+[-–—:]\\s*$"), "").trim()

        // If it's a concatenated bilingual Neo Geo CD title (e.g. Garou Densetsu 3 ... Fatal Fury 3 ...),
        // prefer the canonical title so scraping for Covers/Wheels/Bezels/Videos/Synopsis works cleanly.
        val bilingual = extractBilingualSubtitles(clean)
        if (bilingual.isNotEmpty() && clean.length > 36) {
            return bilingual.first()
        }

        return if (clean.isNotBlank()) clean else rawTitle
    }
}
