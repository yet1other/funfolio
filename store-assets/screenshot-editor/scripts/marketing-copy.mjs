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
    choose: "ثماني ألعاب بلا إنترنت", growing: "مصنوعة من الورق",
    duoOpen: "افتحه.\nمساحة أكبر للعب.",
    duoPair: "في الجيب.\nافتحه لتلعب.",
    foldBook: "اللوحة في جهة.\nوالأدوات في الأخرى.",
    foldTable: "نصف مفتوح.\nواللوحة في الأعلى.",
    headlines: ["ثماني ألعاب هادئة.\nتطبيق واحد بلا إنترنت.", "الشطرنج وغيره.\nخمسة مستويات صعوبة.", "العب مع صديق\nعلى جهاز واحد.", "الطاولة،\nمطويّة من الورق.", "الدومينو،\nطرفًا بطرف.", "الألغاز\nالتي تعرفها.", "فاتح أو داكن.\nورق دائمًا."],
    games: { chess: "الشطرنج", backgammon: "الطاولة", dominoes: "الدومينو", twoPlayers: "لاعبان" },
  },
  az: {
    choose: "SƏKKİZ OFLAYN OYUN", growing: "KAĞIZDAN",
    duoOpen: "Aç.\nDaha çox yer.",
    duoPair: "Daşımaq üçün kiçik.\nOynamaq üçün aç.",
    foldBook: "Lövhə bir tərəfdə.\nİdarə digər tərəfdə.",
    foldTable: "Yarıaçıq.\nLövhə yuxarıda.",
    headlines: ["Səkkiz sakit oyun.\nBir tətbiq, oflayn.", "Şahmat və digərləri.\nBeş Sİ səviyyəsi.", "Dostunla oyna,\nbir cihazda.", "Nərd,\nkağızdan qatlanmış.", "Domino,\nuc-uca.", "Tanıdığın\ntapmacalar.", "İşıqlı və ya qaranlıq.\nHər zaman kağız."],
    games: { chess: "Şahmat", backgammon: "Nərd", dominoes: "Domino", twoPlayers: "İki oyunçu" },
  },
  be: {
    choose: "ВОСЕМ ГУЛЬНЯЎ АФЛАЙН", growing: "З ПАПЕРЫ",
    duoOpen: "Адкрый.\nБольш месца для гульні.",
    duoPair: "Зручны ў кішэні.\nАдкрый — і гуляй.",
    foldBook: "Дошка з аднаго боку.\nКіраванне — з другога.",
    foldTable: "Напалову адкрыты.\nДошка зверху.",
    headlines: ["Восем спакойных гульняў.\nАдна праграма, афлайн.", "Шахматы і не толькі.\nПяць узроўняў ШІ.", "Гуляй з сябрам\nна адной прыладзе.", "Нарды,\nскладзеныя з паперы.", "Даміно,\nканцом да канца.", "Галаваломкі,\nякія ты ведаеш.", "Светлая ці цёмная.\nЗаўсёды папера."],
    games: { chess: "Шахматы", backgammon: "Нарды", dominoes: "Даміно", twoPlayers: "Два гульцы" },
  },
  bn: {
    choose: "আটটি অফলাইন গেম", growing: "কাগজে গড়া",
    duoOpen: "খুলে ফেলুন।\nখেলার জায়গা আরও।",
    duoPair: "বহনের মতো ছোট।\nখেলতে খুলুন।",
    foldBook: "এক পাশে বোর্ড।\nঅন্য পাশে কন্ট্রোল।",
    foldTable: "অর্ধেক খোলা।\nবোর্ড ওপরে।",
    headlines: ["আটটি শান্ত গেম।\nএক অ্যাপ, অফলাইন।", "দাবা আর আরও।\nAI-এর পাঁচ স্তর।", "বন্ধুর সাথে খেলুন\nএক ডিভাইসে।", "ব্যাকগ্যামন,\nকাগজে ভাঁজ করা।", "ডমিনো,\nপ্রান্তে প্রান্তে।", "চেনা সব\nধাঁধা।", "আলো বা অন্ধকার।\nসবসময় কাগজ।"],
    games: { chess: "দাবা", backgammon: "ব্যাকগ্যামন", dominoes: "ডমিনো", twoPlayers: "দুজন খেলোয়াড়" },
  },
  da: {
    choose: "OTTE OFFLINE-SPIL", growing: "LAVET AF PAPIR",
    duoOpen: "Fold den ud.\nMere plads til spil.",
    duoPair: "Lille nok til lommen.\nFold ud og spil.",
    foldBook: "Brættet på den ene side.\nKnapperne på den anden.",
    foldTable: "Halvt åben.\nBrættet øverst.",
    headlines: ["Otte rolige spil.\nÉn app, offline.", "Skak og mere.\nFem AI-niveauer.", "Spil mod en ven\npå én enhed.", "Backgammon,\nfoldet af papir.", "Domino,\nende mod ende.", "De puslespil,\ndu kender.", "Lyst eller mørkt.\nAltid papir."],
    games: { chess: "Skak", backgammon: "Backgammon", dominoes: "Domino", twoPlayers: "To spillere" },
  },
  de: {
    choose: "ACHT OFFLINE-SPIELE", growing: "AUS PAPIER",
    duoOpen: "Aufklappen.\nMehr Platz zum Spielen.",
    duoPair: "Klein genug zum Mitnehmen.\nAufklappen und spielen.",
    foldBook: "Brett auf der einen Seite.\nSteuerung auf der anderen.",
    foldTable: "Halb geöffnet.\nBrett oben.",
    headlines: ["Acht ruhige Spiele.\nEine App, offline.", "Schach und mehr.\nFünf KI-Stufen.", "Spiel zu zweit\nan einem Gerät.", "Backgammon,\naus Papier gefaltet.", "Domino,\nStein an Stein.", "Die Rätsel,\ndie du kennst.", "Hell oder dunkel.\nImmer Papier."],
    games: { chess: "Schach", backgammon: "Backgammon", dominoes: "Domino", twoPlayers: "Zwei Spieler" },
  },
  el: {
    choose: "ΟΚΤΩ ΠΑΙΧΝΙΔΙΑ ΧΩΡΙΣ ΣΥΝΔΕΣΗ", growing: "ΑΠΟ ΧΑΡΤΙ",
    duoOpen: "Άνοιξέ το.\nΠερισσότερος χώρος.",
    duoPair: "Μικρό για την τσέπη.\nΆνοιξέ το και παίξε.",
    foldBook: "Το ταμπλό στη μία πλευρά.\nΤα χειριστήρια στην άλλη.",
    foldTable: "Μισάνοιχτο.\nΤο ταμπλό από πάνω.",
    headlines: ["Οκτώ ήρεμα παιχνίδια.\nΜία εφαρμογή, χωρίς σύνδεση.", "Σκάκι και άλλα.\nΠέντε επίπεδα ΤΝ.", "Παίξε με φίλο\nστην ίδια συσκευή.", "Τάβλι,\nδιπλωμένο από χαρτί.", "Ντόμινο,\nάκρη με άκρη.", "Οι γρίφοι\nπου ξέρεις.", "Φωτεινό ή σκούρο.\nΠάντα χαρτί."],
    games: { chess: "Σκάκι", backgammon: "Τάβλι", dominoes: "Ντόμινο", twoPlayers: "Δύο παίκτες" },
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
    choose: "OCHO JUEGOS SIN CONEXIÓN", growing: "HECHO DE PAPEL",
    duoOpen: "Ábrelo.\nMás espacio para jugar.",
    duoPair: "Cabe en tu bolsillo.\nÁbrelo y juega.",
    foldBook: "El tablero a un lado.\nLos controles al otro.",
    foldTable: "Medio abierto.\nEl tablero arriba.",
    headlines: ["Ocho juegos tranquilos.\nUna app, sin conexión.", "Ajedrez y más.\nCinco niveles de IA.", "Juega con un amigo\nen un solo dispositivo.", "Backgammon,\nplegado en papel.", "Dominó,\nficha a ficha.", "Los puzles\nque ya conoces.", "Claro u oscuro.\nSiempre papel."],
    games: { chess: "Ajedrez", backgammon: "Backgammon", dominoes: "Dominó", twoPlayers: "Dos jugadores" },
  },
  fi: {
    choose: "KAHDEKSAN OFFLINE-PELIÄ", growing: "PAPERISTA TEHTY",
    duoOpen: "Avaa se.\nEnemmän tilaa pelata.",
    duoPair: "Mahtuu taskuun.\nAvaa ja pelaa.",
    foldBook: "Lauta toisella puolella.\nOhjaimet toisella.",
    foldTable: "Puoliksi auki.\nLauta ylhäällä.",
    headlines: ["Kahdeksan rauhallista peliä.\nYksi sovellus, offline.", "Shakki ja muut.\nViisi tekoälytasoa.", "Pelaa kaverin kanssa\nsamalla laitteella.", "Backgammon,\npaperista taiteltu.", "Domino,\npää päätä vasten.", "Tutut\npulmapelit.", "Vaalea tai tumma.\nAina paperia."],
    games: { chess: "Shakki", backgammon: "Backgammon", dominoes: "Domino", twoPlayers: "Kaksi pelaajaa" },
  },
  fr: {
    choose: "HUIT JEUX HORS LIGNE", growing: "FAIT DE PAPIER",
    duoOpen: "Déplie-le.\nDavantage d’espace.",
    duoPair: "Il tient dans la poche.\nDéplie et joue.",
    foldBook: "Le plateau d’un côté.\nLes commandes de l’autre.",
    foldTable: "À moitié ouvert.\nLe plateau en haut.",
    headlines: ["Huit jeux paisibles.\nUne app, hors ligne.", "Échecs et plus.\nCinq niveaux d’IA.", "Jouez à deux\nsur un seul appareil.", "Backgammon,\nplié dans le papier.", "Dominos,\nbout à bout.", "Les casse-têtes\nque vous connaissez.", "Clair ou sombre.\nToujours du papier."],
    games: { chess: "Échecs", backgammon: "Backgammon", dominoes: "Dominos", twoPlayers: "Deux joueurs" },
  },
  he: {
    choose: "שמונה משחקים אופליין", growing: "עשוי מנייר",
    duoOpen: "פתחו אותו.\nיותר מקום למשחק.",
    duoPair: "קטן מספיק לנשיאה.\nפתחו ושחקו.",
    foldBook: "הלוח בצד אחד.\nהפקדים בצד השני.",
    foldTable: "פתוח למחצה.\nהלוח למעלה.",
    headlines: ["שמונה משחקים רגועים.\nאפליקציה אחת, אופליין.", "שחמט ועוד.\nחמש רמות קושי.", "שחקו עם חבר\nבמכשיר אחד.", "שש־בש,\nמקופל מנייר.", "דומינו,\nקצה אל קצה.", "החידות\nשאתם מכירים.", "בהיר או כהה.\nתמיד נייר."],
    games: { chess: "שחמט", backgammon: "שש־בש", dominoes: "דומינו", twoPlayers: "שני שחקנים" },
  },
  hi: {
    choose: "आठ ऑफ़लाइन गेम", growing: "काग़ज़ से बना",
    duoOpen: "खोलें।\nखेलने के लिए और जगह।",
    duoPair: "जेब में समा जाता है।\nखोलें और खेलें।",
    foldBook: "एक तरफ़ बोर्ड।\nदूसरी तरफ़ कंट्रोल।",
    foldTable: "आधा खुला।\nऊपर बोर्ड।",
    headlines: ["आठ सुकून भरे गेम।\nएक ऐप, ऑफ़लाइन।", "शतरंज और भी बहुत।\nAI के पाँच स्तर।", "दोस्त के साथ खेलें\nएक ही डिवाइस पर।", "बैकगैमन,\nकाग़ज़ से मुड़ा।", "डोमिनोज़,\nसिरे से सिरा।", "जानी-पहचानी\nपहेलियाँ।", "हल्का या गहरा।\nहमेशा काग़ज़।"],
    games: { chess: "शतरंज", backgammon: "बैकगैमन", dominoes: "डोमिनोज़", twoPlayers: "दो खिलाड़ी" },
  },
  hu: {
    choose: "NYOLC OFFLINE JÁTÉK", growing: "PAPÍRBÓL",
    duoOpen: "Nyisd ki.\nTöbb hely a játékhoz.",
    duoPair: "Belefér a zsebedbe.\nNyisd ki és játsz.",
    foldBook: "Tábla az egyik oldalon.\nVezérlők a másikon.",
    foldTable: "Félig nyitva.\nTábla felül.",
    headlines: ["Nyolc nyugodt játék.\nEgy app, offline.", "Sakk és még több.\nÖt MI-szint.", "Játssz egy baráttal\negy eszközön.", "Ostábla,\npapírból hajtva.", "Dominó,\nvégtől végig.", "Az ismert\nfejtörők.", "Világos vagy sötét.\nMindig papír."],
    games: { chess: "Sakk", backgammon: "Ostábla", dominoes: "Dominó", twoPlayers: "Két játékos" },
  },
  hy: {
    choose: "ՈՒԹ ԽԱՂ ԱՌԱՆՑ ՑԱՆՑԻ", growing: "ԹՂԹԻՑ",
    duoOpen: "Բացիր։\nԱվելի շատ տարածք։",
    duoPair: "Մտնում է գրպան։\nԲացիր ու խաղա։",
    foldBook: "Տախտակը մի կողմում։\nԿառավարումը՝ մյուսում։",
    foldTable: "Կիսաբաց։\nՏախտակը վերևում։",
    headlines: ["Ութ հանգիստ խաղ։\nՄեկ հավելված, առանց ցանցի։", "Շախմատ և ավելին։\nԱԲ-ի հինգ մակարդակ։", "Խաղա ընկերոջ հետ\nմեկ սարքում։", "Նարդի՝\nթղթից ծալված։", "Դոմինո՝\nծայրից ծայր։", "Ծանոթ\nգլուխկոտրուկներ։", "Բաց կամ մուգ։\nՄիշտ թուղթ։"],
    games: { chess: "Շախմատ", backgammon: "Նարդի", dominoes: "Դոմինո", twoPlayers: "Երկու խաղացող" },
  },
  id: {
    choose: "DELAPAN GAME OFFLINE", growing: "DARI KERTAS",
    duoOpen: "Buka.\nRuang lebih luas.",
    duoPair: "Muat di saku.\nBuka dan mainkan.",
    foldBook: "Papan di satu sisi.\nKontrol di sisi lain.",
    foldTable: "Setengah terbuka.\nPapan di atas.",
    headlines: ["Delapan game tenang.\nSatu aplikasi, offline.", "Catur dan lainnya.\nLima level AI.", "Main bareng teman\ndi satu perangkat.", "Backgammon,\ndilipat dari kertas.", "Domino,\nujung ke ujung.", "Puzzle yang\nkamu kenal.", "Terang atau gelap.\nSelalu kertas."],
    games: { chess: "Catur", backgammon: "Backgammon", dominoes: "Domino", twoPlayers: "Dua pemain" },
  },
  it: {
    choose: "OTTO GIOCHI OFFLINE", growing: "FATTO DI CARTA",
    duoOpen: "Aprilo.\nPiù spazio per giocare.",
    duoPair: "Sta in tasca.\nAprilo e gioca.",
    foldBook: "Il tavoliere da un lato.\nI comandi dall’altro.",
    foldTable: "Mezzo aperto.\nIl tavoliere in alto.",
    headlines: ["Otto giochi tranquilli.\nUn’app, offline.", "Scacchi e altro.\nCinque livelli di IA.", "Gioca con un amico\nsullo stesso dispositivo.", "Backgammon,\npiegato nella carta.", "Domino,\ntessera dopo tessera.", "I rompicapi\nche conosci.", "Chiaro o scuro.\nSempre carta."],
    games: { chess: "Scacchi", backgammon: "Backgammon", dominoes: "Domino", twoPlayers: "Due giocatori" },
  },
  ja: {
    choose: "8つのオフラインゲーム", growing: "紙でできた",
    duoOpen: "開いて、\nもっと広く遊ぶ。",
    duoPair: "ポケットに\n入る大きさ。開いて遊ぼう。",
    foldBook: "盤面は片側に。\n操作はもう片側に。",
    foldTable: "半分ひらいて。\n盤面は上に。",
    headlines: ["穏やかな8つのゲーム。\nひとつのアプリでオフライン。", "チェスなど。\nAIは5段階。", "友だちと対戦。\n1台の端末で。", "バックギャモン、\n紙を折って。", "ドミノを\n端から端へ。", "おなじみの\nパズル。", "ライトでもダークでも。\nいつも紙。"],
    games: { chess: "チェス", backgammon: "バックギャモン", dominoes: "ドミノ", twoPlayers: "2人対戦" },
  },
  ka: {
    choose: "რვა ოფლაინ თამაში", growing: "ქაღალდისგან",
    duoOpen: "გახსენი.\nმეტი ადგილი თამაშისთვის.",
    duoPair: "ჯიბეში ჩაეტევა.\nგახსენი და ითამაშე.",
    foldBook: "დაფა ერთ მხარეს.\nმართვა — მეორეზე.",
    foldTable: "ნახევრად ღია.\nდაფა ზემოთ.",
    headlines: ["რვა მშვიდი თამაში.\nერთი აპი, ოფლაინ.", "ჭადრაკი და სხვა.\nAI-ის ხუთი დონე.", "ითამაშე მეგობართან\nერთ მოწყობილობაზე.", "ნარდი,\nქაღალდისგან დაკეცილი.", "დომინო,\nბოლოდან ბოლომდე.", "ნაცნობი\nთავსატეხები.", "ნათელი თუ მუქი.\nყოველთვის ქაღალდი."],
    games: { chess: "ჭადრაკი", backgammon: "ნარდი", dominoes: "დომინო", twoPlayers: "ორი მოთამაშე" },
  },
  kk: {
    choose: "СЕГІЗ ОФЛАЙН ОЙЫН", growing: "ҚАҒАЗДАН",
    duoOpen: "Аш.\nОйнауға көп орын.",
    duoPair: "Қалтаға сыяды.\nАшып ойна.",
    foldBook: "Тақта бір жақта.\nБасқару екінші жақта.",
    foldTable: "Жартылай ашық.\nТақта жоғарыда.",
    headlines: ["Сегіз тыныш ойын.\nБір қолданба, офлайн.", "Шахмат және басқалар.\nЖИ-дің бес деңгейі.", "Досыңмен ойна\nбір құрылғыда.", "Нарды,\nқағаздан бүктелген.", "Домино,\nұшынан ұшына.", "Таныс\nжұмбақтар.", "Ашық не күңгірт.\nӘрқашан қағаз."],
    games: { chess: "Шахмат", backgammon: "Нарды", dominoes: "Домино", twoPlayers: "Екі ойыншы" },
  },
  ko: {
    choose: "8가지 오프라인 게임", growing: "종이로 만든",
    duoOpen: "펼치면\n더 넓게 즐겨요.",
    duoPair: "주머니에 쏙.\n펼쳐서 플레이.",
    foldBook: "한쪽에는 보드.\n다른 쪽에는 조작.",
    foldTable: "반쯤 펼치면.\n보드는 위에.",
    headlines: ["차분한 게임 8가지.\n하나의 앱, 오프라인.", "체스와 그 밖에.\nAI 레벨 5단계.", "친구와 함께\n한 기기로.", "백개먼,\n종이로 접은.", "도미노,\n끝과 끝을 이어.", "익숙한\n퍼즐들.", "라이트 또는 다크.\n언제나 종이."],
    games: { chess: "체스", backgammon: "백개먼", dominoes: "도미노", twoPlayers: "2인 플레이" },
  },
  ky: {
    choose: "СЕГИЗ ОФЛАЙН ОЮН", growing: "КАГАЗДАН",
    duoOpen: "Ач.\nОйноого көп орун.",
    duoPair: "Кичине гана.\nАчып ойно.",
    foldBook: "Тактай бир тарапта.\nБашкаруу экинчисинде.",
    foldTable: "Жарым ачык.\nТактай үстүндө.",
    headlines: ["Сегиз тынч оюн.\nБир колдонмо, офлайн.", "Шахмат жана башкалар.\nЖИнин беш деңгээли.", "Досуң менен ойно\nбир түзмөктө.", "Нарды,\nкагаздан бүктөлгөн.", "Домино,\nучтан учка.", "Тааныш\nтабышмактар.", "Ачык же күңүрт.\nАр дайым кагаз."],
    games: { chess: "Шахмат", backgammon: "Нарды", dominoes: "Домино", twoPlayers: "Эки оюнчу" },
  },
  nb: {
    choose: "ÅTTE OFFLINE-SPILL", growing: "LAGET AV PAPIR",
    duoOpen: "Fold ut.\nMer plass å spille.",
    duoPair: "Får plass i lomma.\nFold ut og spill.",
    foldBook: "Brettet på den ene siden.\nKontrollene på den andre.",
    foldTable: "Halvåpen.\nBrettet øverst.",
    headlines: ["Åtte rolige spill.\nÉn app, offline.", "Sjakk og mer.\nFem KI-nivåer.", "Spill mot en venn\npå én enhet.", "Backgammon,\nbrettet av papir.", "Domino,\nende mot ende.", "Puslespillene\ndu kjenner.", "Lyst eller mørkt.\nAlltid papir."],
    games: { chess: "Sjakk", backgammon: "Backgammon", dominoes: "Domino", twoPlayers: "To spillere" },
  },
  nl: {
    choose: "ACHT OFFLINE SPELLEN", growing: "VAN PAPIER",
    duoOpen: "Klap hem open.\nMeer ruimte om te spelen.",
    duoPair: "Past in je zak.\nOpen en speel.",
    foldBook: "Het bord aan de ene kant.\nDe knoppen aan de andere.",
    foldTable: "Half open.\nHet bord bovenaan.",
    headlines: ["Acht rustige spellen.\nEén app, offline.", "Schaken en meer.\nVijf AI-niveaus.", "Speel met een vriend\nop één apparaat.", "Backgammon,\nuit papier gevouwen.", "Domino,\nkop aan kop.", "De puzzels\ndie je kent.", "Licht of donker.\nAltijd papier."],
    games: { chess: "Schaken", backgammon: "Backgammon", dominoes: "Domino", twoPlayers: "Twee spelers" },
  },
  pl: {
    choose: "OSIEM GIER OFFLINE", growing: "Z PAPIERU",
    duoOpen: "Rozwiń.\nWięcej miejsca do gry.",
    duoPair: "Zmieści się w kieszeni.\nRozwiń i graj.",
    foldBook: "Plansza po jednej stronie.\nSterowanie po drugiej.",
    foldTable: "Na wpół otwarty.\nPlansza na górze.",
    headlines: ["Osiem spokojnych gier.\nJedna aplikacja, offline.", "Szachy i nie tylko.\nPięć poziomów SI.", "Graj ze znajomym\nna jednym urządzeniu.", "Backgammon,\nzłożony z papieru.", "Domino,\nkoniec do końca.", "Łamigłówki,\nktóre znasz.", "Jasny czy ciemny.\nZawsze papier."],
    games: { chess: "Szachy", backgammon: "Backgammon", dominoes: "Domino", twoPlayers: "Dwóch graczy" },
  },
  pt: {
    choose: "OITO JOGOS OFFLINE", growing: "FEITO DE PAPEL",
    duoOpen: "Abra.\nMais espaço para jogar.",
    duoPair: "Cabe no bolso.\nAbra e jogue.",
    foldBook: "Tabuleiro de um lado.\nControles do outro.",
    foldTable: "Meio aberto.\nTabuleiro em cima.",
    headlines: ["Oito jogos tranquilos.\nUm app, offline.", "Xadrez e mais.\nCinco níveis de IA.", "Jogue com um amigo\nno mesmo aparelho.", "Gamão,\ndobrado em papel.", "Dominó,\nponta com ponta.", "Os quebra-cabeças\nque você conhece.", "Claro ou escuro.\nSempre papel."],
    games: { chess: "Xadrez", backgammon: "Gamão", dominoes: "Dominó", twoPlayers: "Dois jogadores" },
  },
  ro: {
    choose: "OPT JOCURI OFFLINE", growing: "DIN HÂRTIE",
    duoOpen: "Deschide-l.\nMai mult spațiu de joc.",
    duoPair: "Încape în buzunar.\nDeschide și joacă.",
    foldBook: "Tabla într-o parte.\nComenzile în cealaltă.",
    foldTable: "Pe jumătate deschis.\nTabla sus.",
    headlines: ["Opt jocuri liniștite.\nO aplicație, offline.", "Șah și altele.\nCinci niveluri de IA.", "Joacă cu un prieten\npe același dispozitiv.", "Table,\npliate din hârtie.", "Domino,\ncap la cap.", "Puzzle-urile\npe care le știi.", "Luminos sau întunecat.\nMereu hârtie."],
    games: { chess: "Șah", backgammon: "Table", dominoes: "Domino", twoPlayers: "Doi jucători" },
  },
  ru: {
    choose: "ВОСЕМЬ ИГР ОФЛАЙН", growing: "ИЗ БУМАГИ",
    duoOpen: "Раскройте.\nМесто для игры больше.",
    duoPair: "Помещается в кармане.\nРаскройте и играйте.",
    foldBook: "Доска с одной стороны.\nУправление — с другой.",
    foldTable: "Наполовину открыт.\nДоска сверху.",
    headlines: ["Восемь спокойных игр.\nОдно приложение, офлайн.", "Шахматы и не только.\nПять уровней ИИ.", "Играйте с другом\nна одном устройстве.", "Нарды,\nсложенные из бумаги.", "Домино,\nконец к концу.", "Головоломки,\nкоторые вы знаете.", "Светлая или тёмная.\nВсегда бумага."],
    games: { chess: "Шахматы", backgammon: "Нарды", dominoes: "Домино", twoPlayers: "Два игрока" },
  },
  sv: {
    choose: "ÅTTA OFFLINESPEL", growing: "GJORT AV PAPPER",
    duoOpen: "Vik ut.\nMer plats att leka.",
    duoPair: "Får plats i fickan.\nVik ut och spela.",
    foldBook: "Brädet på ena sidan.\nKontrollerna på den andra.",
    foldTable: "Halvöppen.\nBrädet överst.",
    headlines: ["Åtta lugna spel.\nEn app, offline.", "Schack och mer.\nFem AI-nivåer.", "Spela mot en vän\npå en enhet.", "Backgammon,\nvikt av papper.", "Domino,\nände mot ände.", "Pusslen\ndu känner.", "Ljust eller mörkt.\nAlltid papper."],
    games: { chess: "Schack", backgammon: "Backgammon", dominoes: "Domino", twoPlayers: "Två spelare" },
  },
  th: {
    choose: "8 เกมออฟไลน์", growing: "ทำจากกระดาษ",
    duoOpen: "กางออก\nเพลินยิ่งขึ้น",
    duoPair: "ใส่กระเป๋าได้พอดี\nกางออกแล้วเล่น",
    foldBook: "กระดานอยู่ด้านหนึ่ง\nปุ่มควบคุมอีกด้าน",
    foldTable: "เปิดครึ่งหนึ่ง\nกระดานอยู่ด้านบน",
    headlines: ["8 เกมสบายๆ\nแอปเดียว เล่นออฟไลน์", "หมากรุกสากลและอีกมาก\nAI 5 ระดับ", "เล่นกับเพื่อน\nบนเครื่องเดียว", "แบ็กแกมมอน\nพับจากกระดาษ", "โดมิโน\nต่อปลายชนปลาย", "เกมปริศนา\nที่คุณคุ้นเคย", "สว่างหรือมืด\nกระดาษเสมอ"],
    games: { chess: "หมากรุกสากล", backgammon: "แบ็กแกมมอน", dominoes: "โดมิโน", twoPlayers: "สองคน" },
  },
  tr: {
    choose: "SEKİZ ÇEVRİMDIŞI OYUN", growing: "KÂĞITTAN",
    duoOpen: "Aç.\nDaha geniş alan.",
    duoPair: "Cebine sığar.\nAç ve oyna.",
    foldBook: "Tahta bir yanda.\nKontroller öbür yanda.",
    foldTable: "Yarı açık.\nTahta üstte.",
    headlines: ["Sekiz sakin oyun.\nTek uygulama, çevrimdışı.", "Satranç ve dahası.\nBeş YZ seviyesi.", "Bir arkadaşınla oyna\ntek cihazda.", "Tavla,\nkâğıttan katlanmış.", "Domino,\nuç uca.", "Bildiğin\nbulmacalar.", "Açık ya da koyu.\nHep kâğıt."],
    games: { chess: "Satranç", backgammon: "Tavla", dominoes: "Domino", twoPlayers: "İki oyuncu" },
  },
  uk: {
    choose: "ВІСІМ ІГОР ОФЛАЙН", growing: "З ПАПЕРУ",
    duoOpen: "Розкрийте.\nБільше простору для гри.",
    duoPair: "Малий, щоб носити.\nРозкрийте й грайте.",
    foldBook: "Дошка з одного боку.\nКерування — з іншого.",
    foldTable: "Напіввідкритий.\nДошка вгорі.",
    headlines: ["Вісім спокійних ігор.\nОдин застосунок, офлайн.", "Шахи й не тільки.\nП’ять рівнів ШІ.", "Грайте з другом\nна одному пристрої.", "Нарди,\nскладені з паперу.", "Доміно,\nкінець до кінця.", "Головоломки,\nякі ви знаєте.", "Світла чи темна.\nЗавжди папір."],
    games: { chess: "Шахи", backgammon: "Нарди", dominoes: "Доміно", twoPlayers: "Два гравці" },
  },
  vi: {
    choose: "TÁM TRÒ CHƠI NGOẠI TUYẾN", growing: "LÀM TỪ GIẤY",
    duoOpen: "Mở ra.\nChơi rộng hơn.",
    duoPair: "Nhỏ để bỏ túi.\nMở ra và chơi.",
    foldBook: "Bàn cờ một bên.\nNút điều khiển bên kia.",
    foldTable: "Mở một nửa.\nBàn cờ ở trên.",
    headlines: ["Tám trò chơi thư thái.\nMột ứng dụng, ngoại tuyến.", "Cờ vua và hơn thế.\nNăm cấp độ AI.", "Chơi cùng bạn bè\ntrên một thiết bị.", "Backgammon,\ngấp từ giấy.", "Domino,\nnối đầu nối đuôi.", "Những câu đố\nbạn đã biết.", "Sáng hay tối.\nLuôn là giấy."],
    games: { chess: "Cờ vua", backgammon: "Backgammon", dominoes: "Domino", twoPlayers: "Hai người" },
  },
  zh: {
    choose: "八款離線遊戲", growing: "紙做的",
    duoOpen: "展開，\n玩得更開闊。",
    duoPair: "小到隨身帶著走。\n展開就玩。",
    foldBook: "棋盤在一側。\n操作在另一側。",
    foldTable: "半開。\n棋盤在上。",
    headlines: ["八款安靜的遊戲。\n一個 App，離線玩。", "西洋棋等等。\nAI 分五級。", "和朋友對戰，\n一台裝置就夠。", "雙陸棋，\n以紙摺成。", "骨牌，\n首尾相接。", "你熟悉的\n益智遊戲。", "淺色或深色。\n始終是紙。"],
    games: { chess: "西洋棋", backgammon: "雙陸棋", dominoes: "骨牌", twoPlayers: "雙人" },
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
