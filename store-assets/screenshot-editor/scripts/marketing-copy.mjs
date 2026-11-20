// Store screenshot copy for every store-supported locale. Release 2.5.0 story:
// eight offline games in the Pressed Paper design. Game names follow
// docs/design/release-2.5.0/glossary.md (Block Blast, 2048, Fruit Merge,
// Falling Blocks and Funfolio stay in English everywhere).
export const LOCALES = [
  "ar", "az", "be", "bn", "da", "de", "el", "en", "es", "fi",
  "fr", "he", "hi", "hu", "hy", "id", "it", "ja", "ka", "kk",
  "ko", "ky", "nb", "nl", "pl", "pt", "ro", "ru", "sv", "th",
  "tr", "uk", "vi", "zh",
];

export const COPY = {
  ar: {
    choose: "اختر لعبتك", growing: "مجموعة تتوسع",
    duoOpen: "افتحه.\nمساحة أكبر للعب.",
    duoPair: "في الجيب.\nافتحه لتلعب.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["عالم متنامٍ\nمن الألغاز.", "اختر تحديك\nالتالي.", "امسح الصفوف.\nواعثر على إيقاعك.", "ادمج الأرقام.\nوفكّر مسبقًا.", "أسقط الفاكهة.\nواجعلها أكبر.", "ألعاب متنوعة.\nفي مكان واحد.", "لغزك التالي\nبانتظارك."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  az: {
    choose: "OYUNUNU SEÇ", growing: "BÖYÜYƏN KOLLEKSİYA",
    duoOpen: "Aç.\nDaha çox yer.",
    duoPair: "Daşımaq üçün kiçik.\nOynamaq üçün aç.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Böyüyən tapmaca\ndünyası.", "Növbəti sınağını\nseç.", "Sətirləri təmizlə.\nRitmini tap.", "Rəqəmləri birləşdir.\nÖncədən düşün.", "Meyvəni at.\nDaha da böyüt.", "Fərqli oyunlar.\nBir düşünülmüş məkan.", "Növbəti tapmacan\nsəni gözləyir."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  be: {
    choose: "АБЯРЫ ГУЛЬНЮ", growing: "КАЛЕКЦЫЯ РАСЦЕ",
    duoOpen: "Адкрый.\nБольш месца для гульні.",
    duoPair: "Зручны ў кішэні.\nАдкрый — і гуляй.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Свет галаваломак,\nякі расце.", "Абяры свой\nнаступны выклік.", "Ачышчай лініі.\nЗнайдзі свой рытм.", "Аб’ядноўвай лікі.\nДумай наперад.", "Кідай садавіну.\nВырошчвай большую.", "Розныя гульні.\nАдна ўтульная прастора.", "Наступная галаваломка\nўжо чакае."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  bn: {
    choose: "আপনার গেম বেছে নিন", growing: "বাড়তে থাকা সংগ্রহ",
    duoOpen: "খুলে ফেলুন।\nখেলার জায়গা আরও।",
    duoPair: "বহনের মতো ছোট।\nখেলতে খুলুন।",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["ধাঁধার এক\nবাড়তে থাকা জগৎ।", "বেছে নিন আপনার\nপরের চ্যালেঞ্জ।", "লাইন পরিষ্কার করুন।\nনিজের ছন্দ খুঁজুন।", "সংখ্যা মেলান।\nআগে থেকে ভাবুন।", "ফল ফেলুন।\nআরও বড় করুন।", "নানান গেম।\nএক সুন্দর ঠিকানা।", "আপনার পরের ধাঁধা\nঅপেক্ষায় আছে।"],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  da: {
    choose: "VÆLG DIT SPIL", growing: "VOKSENDE SAMLING",
    duoOpen: "Fold den ud.\nMere plads til spil.",
    duoPair: "Lille nok til lommen.\nFold ud og spil.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["En voksende verden\naf puslespil.", "Vælg din\nnæste udfordring.", "Ryd linjer.\nFind dit flow.", "Flet tal.\nTænk fremad.", "Slip frugten.\nGør den større.", "Forskellige spil.\nÉt gennemtænkt hjem.", "Dit næste puslespil\nventer."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  de: {
    choose: "WÄHLE DEIN SPIEL", growing: "WACHSENDE SAMMLUNG",
    duoOpen: "Aufklappen.\nMehr Platz zum Spielen.",
    duoPair: "Klein genug zum Mitnehmen.\nAufklappen und spielen.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Eine wachsende Welt\nvoller Rätsel.", "Wähle deine\nnächste Herausforderung.", "Räume Reihen ab.\nFinde deinen Flow.", "Verbinde Zahlen.\nDenke voraus.", "Lass Früchte fallen.\nLass sie wachsen.", "Verschiedene Spiele.\nEin durchdachtes Zuhause.", "Dein nächstes Rätsel\nwartet schon."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  el: {
    choose: "ΔΙΑΛΕΞΕ ΠΑΙΧΝΙΔΙ", growing: "ΣΥΛΛΟΓΗ ΠΟΥ ΜΕΓΑΛΩΝΕΙ",
    duoOpen: "Άνοιξέ το.\nΠερισσότερος χώρος.",
    duoPair: "Μικρό για την τσέπη.\nΆνοιξέ το και παίξε.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Ένας κόσμος γρίφων\nπου μεγαλώνει.", "Διάλεξε την επόμενη\nπρόκλησή σου.", "Καθάρισε γραμμές.\nΒρες τον ρυθμό σου.", "Ένωσε αριθμούς.\nΣκέψου μπροστά.", "Ρίξε φρούτα.\nΚάν’ τα μεγαλύτερα.", "Διαφορετικά παιχνίδια.\nΈνας όμορφος χώρος.", "Ο επόμενος γρίφος\nσε περιμένει."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  en: {
    choose: "EIGHT OFFLINE GAMES", growing: "MADE OF PAPER",
    duoOpen: "Open it.\nMore room to play.",
    duoPair: "Small enough to carry.\nOpen to play.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Eight calm games.\nOne app, offline.", "Chess and more.\nFive AI levels.", "Play a friend\non one device.", "Backgammon,\nfolded from paper.", "Dominoes,\nend to end.", "The puzzles\nyou know.", "Light or dark.\nAlways paper."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  es: {
    choose: "ELIGE TU JUEGO", growing: "COLECCIÓN EN CRECIMIENTO",
    duoOpen: "Ábrelo.\nMás espacio para jugar.",
    duoPair: "Cabe en tu bolsillo.\nÁbrelo y juega.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Un mundo creciente\nde puzles.", "Elige tu\npróximo reto.", "Limpia líneas.\nEncuentra tu ritmo.", "Combina números.\nPiensa a futuro.", "Suelta frutas.\nHazlas crecer.", "Juegos diferentes.\nUn hogar bien pensado.", "Tu próximo puzle\nte espera."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  fi: {
    choose: "VALITSE PELISI", growing: "KASVAVA KOKOELMA",
    duoOpen: "Avaa se.\nEnemmän tilaa pelata.",
    duoPair: "Mahtuu taskuun.\nAvaa ja pelaa.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Kasvava maailma\ntäynnä pulmia.", "Valitse seuraava\nhaasteesi.", "Tyhjennä rivejä.\nLöydä rytmisi.", "Yhdistä numeroita.\nAjattele eteenpäin.", "Pudota hedelmiä.\nKasvata suuremmiksi.", "Erilaisia pelejä.\nYksi harkittu koti.", "Seuraava pulmasi\nodottaa."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  fr: {
    choose: "CHOISIS TON JEU", growing: "COLLECTION GRANDISSANTE",
    duoOpen: "Déplie-le.\nDavantage d’espace.",
    duoPair: "Il tient dans la poche.\nDéplie et joue.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Un monde d’énigmes\nqui s’agrandit.", "Choisis ton\nprochain défi.", "Efface les lignes.\nTrouve ton rythme.", "Fusionne les nombres.\nAnticipe.", "Lâche les fruits.\nFais-les grandir.", "Des jeux variés.\nUn même écrin soigné.", "Ton prochain puzzle\nt’attend."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  he: {
    choose: "בחרו משחק", growing: "אוסף שגדל",
    duoOpen: "פתחו אותו.\nיותר מקום למשחק.",
    duoPair: "קטן מספיק לנשיאה.\nפתחו ושחקו.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["עולם הולך וגדל\nשל חידות.", "בחרו את האתגר\nהבא שלכם.", "נקו שורות.\nמצאו את הקצב.", "מזגו מספרים.\nחשבו קדימה.", "הפילו פירות.\nגדלו בגדול.", "משחקים שונים.\nבית אחד מוקפד.", "החידה הבאה שלכם\nכבר מחכה."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  hi: {
    choose: "अपना गेम चुनें", growing: "बढ़ता संग्रह",
    duoOpen: "खोलें।\nखेलने के लिए और जगह।",
    duoPair: "जेब में समा जाता है।\nखोलें और खेलें।",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["पहेलियों की\nबढ़ती दुनिया।", "अपनी अगली\nचुनौती चुनें।", "लाइनें साफ़ करें।\nअपनी लय पाएँ।", "नंबर मिलाएँ।\nआगे की सोचें।", "फल गिराएँ।\nऔर बड़ा बनाएँ।", "अलग-अलग गेम।\nएक सुंदर ठिकाना।", "आपकी अगली पहेली\nइंतज़ार में है।"],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  hu: {
    choose: "VÁLASSZ JÁTÉKOT", growing: "BŐVÜLŐ GYŰJTEMÉNY",
    duoOpen: "Nyisd ki.\nTöbb hely a játékhoz.",
    duoPair: "Belefér a zsebedbe.\nNyisd ki és játsz.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["A fejtörők\negyre bővülő világa.", "Válaszd ki a\nkövetkező kihívást.", "Tisztíts sorokat.\nTaláld meg a ritmust.", "Egyesíts számokat.\nGondolkodj előre.", "Ejts le gyümölcsöt.\nNöveszd nagyobbra.", "Különféle játékok.\nEgy átgondolt otthon.", "A következő fejtörő\nmár vár rád."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  hy: {
    choose: "ԸՆՏՐԻՐ ԽԱՂԸ", growing: "ԱՃՈՂ ՀԱՎԱՔԱԾՈՒ",
    duoOpen: "Բացիր։\nԱվելի շատ տարածք։",
    duoPair: "Մտնում է գրպան։\nԲացիր ու խաղա։",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Գլուխկոտրուկների\nաճող աշխարհ։", "Ընտրիր հաջորդ\nմարտահրավերդ։", "Մաքրիր գծերը։\nԳտիր քո ռիթմը։", "Միացրու թվերը։\nՄտածիր առաջ։", "Գցիր մրգերը։\nԱճեցրու ավելի մեծ։", "Տարբեր խաղեր։\nՄեկ խնամված վայր։", "Քո հաջորդ հանելուկը\nսպասում է։"],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  id: {
    choose: "PILIH GAME-MU", growing: "KOLEKSI YANG BERTUMBUH",
    duoOpen: "Buka.\nRuang lebih luas.",
    duoPair: "Muat di saku.\nBuka dan mainkan.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Dunia puzzle\nyang terus bertumbuh.", "Pilih tantanganmu\nberikutnya.", "Bersihkan baris.\nTemukan ritmemu.", "Gabungkan angka.\nPikirkan ke depan.", "Jatuhkan buah.\nBuat makin besar.", "Beragam game.\nSatu rumah yang apik.", "Puzzle berikutnya\nmenantimu."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  it: {
    choose: "SCEGLI IL TUO GIOCO", growing: "COLLEZIONE IN CRESCITA",
    duoOpen: "Aprilo.\nPiù spazio per giocare.",
    duoPair: "Sta in tasca.\nAprilo e gioca.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Un mondo di rompicapi\nin continua crescita.", "Scegli la tua\nprossima sfida.", "Libera le righe.\nTrova il tuo ritmo.", "Unisci i numeri.\nPensa in anticipo.", "Lascia cadere i frutti.\nFalli crescere.", "Giochi diversi.\nUn’unica casa curata.", "Il prossimo rompicapo\nti aspetta."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  ja: {
    choose: "ゲームを選ぶ", growing: "広がるコレクション",
    duoOpen: "開いて、\nもっと広く遊ぶ。",
    duoPair: "ポケットに\n入る大きさ。開いて遊ぼう。",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["パズルの世界が\nもっと広がる。", "次のチャレンジを\n選ぼう。", "ラインを消して、\nリズムに乗ろう。", "数字を重ねて、\n先を読もう。", "フルーツを落として、\nもっと大きく。", "いろんなゲームを、\nひとつの場所で。", "次のパズルが\n待っている。"],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  ka: {
    choose: "აირჩიე თამაში", growing: "მზარდი კოლექცია",
    duoOpen: "გახსენი.\nმეტი ადგილი თამაშისთვის.",
    duoPair: "ჯიბეში ჩაეტევა.\nგახსენი და ითამაშე.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["თავსატეხების\nმზარდი სამყარო.", "აირჩიე შენი\nშემდეგი გამოწვევა.", "გაასუფთავე ხაზები.\nიპოვე შენი რიტმი.", "შეაერთე რიცხვები.\nიფიქრე წინასწარ.", "ჩამოყარე ხილი.\nგაზარდე უფრო დიდი.", "სხვადასხვა თამაში.\nერთი საერთო სივრცე.", "შენი შემდეგი\nთავსატეხი გელოდება."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  kk: {
    choose: "ОЙЫНДЫ ТАҢДА", growing: "ӨСІП КЕЛЕ ЖАТҚАН ЖИНАҚ",
    duoOpen: "Аш.\nОйнауға көп орын.",
    duoPair: "Қалтаға сыяды.\nАшып ойна.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Басқатырғыштардың\nөсіп келе жатқан әлемі.", "Келесі сынағыңды\nтаңда.", "Қатарларды тазарт.\nӨз ырғағыңды тап.", "Сандарды біріктір.\nАлдын ала ойла.", "Жемісті түсір.\nҮлкейте бер.", "Әртүрлі ойындар.\nБір жайлы орта.", "Келесі басқатырғышың\nсені күтеді."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  ko: {
    choose: "게임 선택", growing: "계속 늘어나는 컬렉션",
    duoOpen: "펼치면\n더 넓게 즐겨요.",
    duoPair: "주머니에 쏙.\n펼쳐서 플레이.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["퍼즐의 세계가\n계속 넓어져요.", "다음 도전을\n선택하세요.", "라인을 지우고\n리듬을 찾아보세요.", "숫자를 합치고\n앞을 내다보세요.", "과일을 떨어뜨려\n더 크게 키워보세요.", "서로 다른 게임을\n하나의 공간에서.", "다음 퍼즐이\n기다리고 있어요."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  ky: {
    choose: "ОЮНДУ ТАНДА", growing: "ӨСҮП ЖАТКАН ЖЫЙНАК",
    duoOpen: "Ач.\nОйноого көп орун.",
    duoPair: "Кичине гана.\nАчып ойно.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Баш катырмалардын\nөсүп жаткан дүйнөсү.", "Кийинки сынооңду\nтанда.", "Катарларды тазала.\nӨз ыргагыңды тап.", "Сандарды бириктир.\nАлдын ала ойлон.", "Мөмөнү түшүр.\nЧоңойто бер.", "Ар түрдүү оюндар.\nБир ыңгайлуу жай.", "Кийинки баш катырмаң\nсени күтөт."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  nb: {
    choose: "VELG SPILLET DITT", growing: "VOKSENDE SAMLING",
    duoOpen: "Fold ut.\nMer plass å spille.",
    duoPair: "Får plass i lomma.\nFold ut og spill.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["En voksende verden\nav puslespill.", "Velg din\nneste utfordring.", "Fjern linjer.\nFinn flyten.", "Slå sammen tall.\nTenk fremover.", "Slipp frukt.\nLa den vokse.", "Ulike spill.\nEtt gjennomtenkt hjem.", "Ditt neste puslespill\nventer."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  nl: {
    choose: "KIES JE SPEL", growing: "GROEIENDE COLLECTIE",
    duoOpen: "Klap hem open.\nMeer ruimte om te spelen.",
    duoPair: "Past in je zak.\nOpen en speel.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Een groeiende wereld\nvol puzzels.", "Kies je\nvolgende uitdaging.", "Wis lijnen.\nVind je flow.", "Voeg getallen samen.\nDenk vooruit.", "Laat fruit vallen.\nLaat het groeien.", "Verschillende games.\nEén doordacht thuis.", "Je volgende puzzel\nwacht op je."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  pl: {
    choose: "WYBIERZ GRĘ", growing: "ROSNĄCA KOLEKCJA",
    duoOpen: "Rozwiń.\nWięcej miejsca do gry.",
    duoPair: "Zmieści się w kieszeni.\nRozwiń i graj.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Rosnący świat\nłamigłówek.", "Wybierz swoje\nkolejne wyzwanie.", "Czyść linie.\nZnajdź swój rytm.", "Łącz liczby.\nMyśl naprzód.", "Zrzucaj owoce.\nTwórz coraz większe.", "Różne gry.\nJedno dopracowane miejsce.", "Następna łamigłówka\njuż czeka."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  pt: {
    choose: "ESCOLHA SEU JOGO", growing: "COLEÇÃO EM CRESCIMENTO",
    duoOpen: "Abra.\nMais espaço para jogar.",
    duoPair: "Cabe no bolso.\nAbra e jogue.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Um mundo crescente\nde quebra-cabeças.", "Escolha seu\npróximo desafio.", "Limpe as linhas.\nEncontre seu ritmo.", "Combine números.\nPense à frente.", "Solte as frutas.\nFaça crescer.", "Jogos diferentes.\nUm só lugar bem pensado.", "Seu próximo desafio\nestá esperando."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  ro: {
    choose: "ALEGE JOCUL", growing: "COLECȚIE ÎN CREȘTERE",
    duoOpen: "Deschide-l.\nMai mult spațiu de joc.",
    duoPair: "Încape în buzunar.\nDeschide și joacă.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["O lume în creștere\nde puzzle-uri.", "Alege următoarea\nprovocare.", "Curăță liniile.\nGăsește-ți ritmul.", "Unește numere.\nGândește înainte.", "Lasă fructele.\nFă-le mai mari.", "Jocuri diferite.\nUn singur loc atent creat.", "Următorul puzzle\nte așteaptă."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  ru: {
    choose: "ВЫБЕРИ ИГРУ", growing: "КОЛЛЕКЦИЯ РАСТЁТ",
    duoOpen: "Раскройте.\nМесто для игры больше.",
    duoPair: "Помещается в кармане.\nРаскройте и играйте.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Растущий мир\nголоволомок.", "Выбери новое\nиспытание.", "Очищай линии.\nЛови свой ритм.", "Соединяй числа.\nДумай наперёд.", "Бросай фрукты.\nВырасти больше.", "Разные игры.\nОдно продуманное место.", "Новая головоломка\nуже ждёт."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  sv: {
    choose: "VÄLJ DITT SPEL", growing: "VÄXANDE SAMLING",
    duoOpen: "Vik ut.\nMer plats att leka.",
    duoPair: "Får plats i fickan.\nVik ut och spela.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["En växande värld\nav pussel.", "Välj din\nnästa utmaning.", "Rensa rader.\nHitta ditt flyt.", "Slå ihop tal.\nTänk framåt.", "Släpp frukt.\nLåt den växa.", "Olika spel.\nEtt genomtänkt hem.", "Ditt nästa pussel\nväntar."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  th: {
    choose: "เลือกเกมของคุณ", growing: "คอลเลกชันที่เติบโต",
    duoOpen: "กางออก\nเพลินยิ่งขึ้น",
    duoPair: "ใส่กระเป๋าได้พอดี\nกางออกแล้วเล่น",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["โลกแห่งพัซเซิล\nที่เติบโตไม่หยุด", "เลือกความท้าทาย\nครั้งต่อไป", "เคลียร์แถว\nแล้วหาจังหวะของคุณ", "รวมตัวเลข\nคิดล่วงหน้า", "ปล่อยผลไม้\nให้เติบโตยิ่งขึ้น", "หลากหลายเกม\nในที่เดียวที่ลงตัว", "พัซเซิลถัดไป\nกำลังรอคุณอยู่"],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  tr: {
    choose: "OYUNUNU SEÇ", growing: "BÜYÜYEN KOLEKSİYON",
    duoOpen: "Aç.\nDaha geniş alan.",
    duoPair: "Cebine sığar.\nAç ve oyna.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Büyüyen bir\nbulmaca dünyası.", "Sıradaki mücadeleni\nseç.", "Satırları temizle.\nRitmini bul.", "Sayıları birleştir.\nİleriyi düşün.", "Meyveleri bırak.\nDaha da büyüt.", "Farklı oyunlar.\nÖzenli tek bir yuva.", "Sıradaki bulmacan\nseni bekliyor."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  uk: {
    choose: "ОБЕРИ ГРУ", growing: "КОЛЕКЦІЯ ЗРОСТАЄ",
    duoOpen: "Розкрийте.\nБільше простору для гри.",
    duoPair: "Малий, щоб носити.\nРозкрийте й грайте.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Світ головоломок,\nщо постійно зростає.", "Обери своє\nнаступне випробування.", "Очищуй лінії.\nЗнайди свій ритм.", "Об’єднуй числа.\nДумай наперед.", "Кидай фрукти.\nВирощуй більші.", "Різні ігри.\nОдин продуманий простір.", "Наступна головоломка\nвже чекає."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  vi: {
    choose: "CHỌN TRÒ CHƠI", growing: "BỘ SƯU TẬP ĐANG LỚN",
    duoOpen: "Mở ra.\nChơi rộng hơn.",
    duoPair: "Nhỏ để bỏ túi.\nMở ra và chơi.",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["Một thế giới câu đố\nkhông ngừng mở rộng.", "Chọn thử thách\ntiếp theo.", "Xóa các hàng.\nTìm nhịp của bạn.", "Ghép các con số.\nTính trước một bước.", "Thả trái cây.\nLớn hơn nữa.", "Nhiều trò chơi.\nMột không gian tinh tế.", "Câu đố tiếp theo\nđang chờ bạn."],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
  zh: {
    choose: "選擇你的遊戲", growing: "持續擴充的收藏",
    duoOpen: "展開，\n玩得更開闊。",
    duoPair: "小到隨身帶著走。\n展開就玩。",
    foldBook: "Board on one side.\nControls on the other.",
    foldTable: "Half open.\nBoard on top.",
    headlines: ["不斷擴展的\n益智世界。", "選擇你的\n下一場挑戰。", "消除整排，\n找到你的節奏。", "合併數字，\n提前思考。", "放下水果，\n合成更大。", "不同遊戲，\n一個用心空間。", "下一個益智挑戰\n正等著你。"],
    games: { chess: "Chess", backgammon: "Backgammon", dominoes: "Dominoes", twoPlayers: "Two players" },
  },
};

for (const locale of LOCALES) {
  const entry = COPY[locale];
  if (!entry || entry.headlines.length !== 7 || !entry.games) {
    throw new Error(`Invalid marketing copy for ${locale}`);
  }
}

// Small uppercase label above each phone headline, slot by slot.
export function localizedLabels() {
  const labels = Array.from({ length: 7 }, () => ({}));
  for (const locale of LOCALES) {
    const { growing, games } = COPY[locale];
    [
      "FUNFOLIO",
      games.chess,
      games.twoPlayers,
      games.backgammon,
      games.dominoes,
      "BLOCK BLAST · 2048 · FRUIT MERGE",
      growing,
    ].forEach((value, index) => { labels[index][locale] = value; });
  }
  return labels;
}

export function localizedHeadlines() {
  const headlines = Array.from({ length: 7 }, () => ({}));
  for (const locale of LOCALES) {
    COPY[locale].headlines.forEach((value, index) => { headlines[index][locale] = value; });
  }
  return headlines;
}

/** One copy field for every locale, for example localizedField("duoOpen"). */
export function localizedField(field) {
  return Object.fromEntries(LOCALES.map((locale) => [locale, COPY[locale][field]]));
}
