# Release 2.5.0 glossary

The game names, AI level names and the two-player label for every app
locale, copied from the shipped moko strings (`game/*/src/commonMain/moko-resources/<locale>/strings.xml`).
Use these exact names in screenshot captions so the store art matches the app.

- Block Blast, 2048, Fruit Merge and Falling Blocks are brand names and stay in English in every locale.
  Funfolio also stays in English everywhere.
- Chess, Checkers, Backgammon, Dominoes and Solitaire use the usual local name. Checkers is Russian draughts
  (8 × 8 board, flying kings), so the local word for that game is used (Шашки, Dame, Damas, Warcaby…).
- “AI level” is the label the new-game sheet shows above the five levels; the levels themselves are
  shared by Chess, Checkers, Backgammon and Dominoes.
- Chess move notation (SAN, for example Nf3, O-O) is never translated.
- tg, tk and uz ship in the app only; the stores do not accept them as listing languages.
- Six Play locales (az-AZ, be, hy-AM, ka-GE, kk, ky-KG) have no App Store listing.

| Locale | Store folders (Play / iOS) | Block Blast | 2048 | Fruit Merge | Falling Blocks | Chess | Checkers | Backgammon | Dominoes | AI level | Level 1 | Level 2 | Level 3 | Level 4 | Level 5 | Two players | Kept in English / notes |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| en (base) | en-US / en-US | Block Blast | 2048 | Fruit Merge | Falling Blocks | Chess | Checkers | Backgammon | Dominoes | Level | Novice | Casual | Club | Strong | Expert | Two players | Source language. |
| ar | ar / ar-SA | Block Blast | 2048 | Fruit Merge | Falling Blocks | الشطرنج | الداما | الطاولة | الدومينو | المستوى | مبتدئ | هاوٍ | متمرّس | قوي | خبير | لاعبان | “AI” in the backgammon tab is الكمبيوتر (computer). Gammon/backgammon results are مارس / مارس مضاعف (regional; native check). |
| az | az-AZ / — | Block Blast | 2048 | Fruit Merge | Falling Blocks | Şahmat | Dama | Nərd | Domino | Səviyyə | Başlanğıc | Həvəskar | Klub | Güclü | Ekspert | İki oyunçu | Sİ = süni intellekt (AI). No App Store listing; Play only. |
| be | be / — | Block Blast | 2048 | Fruit Merge | Falling Blocks | Шахматы | Шашкі | Нарды | Даміно | Узровень | Пачатковец | Аматар | Клубны | Моцны | Эксперт | Два гульцы | ШІ = штучны інтэлект (AI). No App Store listing; Play only. |
| bn | bn-BD / bn-BD | Block Blast | 2048 | Fruit Merge | Falling Blocks | দাবা | চেকার্স | ব্যাকগ্যামন | ডমিনো | স্তর | নবিশ | সাধারণ | ক্লাব | শক্তিশালী | বিশেষজ্ঞ | দুজন খেলোয়াড় | AI kept in Latin letters (common in Bangladeshi apps). |
| da | da-DK / da | Block Blast | 2048 | Fruit Merge | Falling Blocks | Skak | Dam | Backgammon | Domino | Niveau | Nybegynder | Afslappet | Klub | Stærk | Ekspert | To spillere | Backgammon and Gammon kept in English (the Danish name). AI kept as the English abbreviation. |
| de | de-DE / de-DE | Block Blast | 2048 | Fruit Merge | Falling Blocks | Schach | Dame | Backgammon | Domino | Stufe | Anfänger | Hobby | Verein | Stark | Experte | Zwei Spieler | Backgammon and Gammon kept in English (the German name). KI = AI. |
| el | el-GR / el | Block Blast | 2048 | Fruit Merge | Falling Blocks | Σκάκι | Ντάμα | Τάβλι | Ντόμινο | Επίπεδο | Αρχάριος | Χαλαρός | Συλλόγου | Δυνατός | Ειδικός | Δύο παίκτες | ΤΝ = AI abbreviation in the level text; the backgammon mode says Με υπολογιστή (vs computer). |
| es | es-ES / es-ES | Block Blast | 2048 | Fruit Merge | Falling Blocks | Ajedrez | Damas | Backgammon | Dominó | Nivel | Novato | Ocasional | Club | Fuerte | Experto | Dos jugadores | Backgammon and Gammon kept in English (the Spanish name). IA = AI. |
| fi | fi-FI / fi | Block Blast | 2048 | Fruit Merge | Falling Blocks | Shakki | Tammi | Backgammon | Domino | Taso | Aloittelija | Rento | Kerhotaso | Vahva | Mestari | Kaksi pelaajaa | Backgammon and Gammon kept in English (the Finnish name). |
| fr | fr-FR / fr-FR | Block Blast | 2048 | Fruit Merge | Falling Blocks | Échecs | Dames | Backgammon | Dominos | Niveau | Novice | Détente | Club | Fort | Expert | Deux joueurs | Backgammon and Gammon kept in English (the French name). IA = AI. |
| he | iw-IL / he | Block Blast | 2048 | Fruit Merge | Falling Blocks | שחמט | דמקה | שש־בש | דומינו | רמה | מתחיל | קליל | מתקדם | חזק | מומחה | שני שחקנים | Seat names Kip/Mo/Ada transliterated. Gammon is מארס, backgammon win טורקי (native check). |
| hi | hi-IN / hi | Block Blast | 2048 | Fruit Merge | Falling Blocks | शतरंज | चेकर्स | बैकगैमन | डोमिनोज़ | स्तर | नौसिखिया | शौक़िया | क्लब | मज़बूत | विशेषज्ञ | दो खिलाड़ी | AI kept in Latin letters. Gammon/backgammon results are transliterated (गैमन, बैकगैमन). |
| hu | hu-HU / hu | Block Blast | 2048 | Fruit Merge | Falling Blocks | Sakk | Dáma | Ostábla | Dominó | Szint | Kezdő | Hobbi | Klub | Erős | Mester | Két játékos | Gammon and Backgammon (result types) kept in English; the game itself is Ostábla. MI = AI. |
| hy | hy-AM / — | Block Blast | 2048 | Fruit Merge | Falling Blocks | Շախմատ | Շաշկի | Նարդի | Դոմինո | Մակարդակ | Սկսնակ | Սիրող | Ակումբային | Ուժեղ | Փորձագետ | Երկու խաղացող | ԱԲ = արհեստական բանականություն (AI). No App Store listing; Play only. |
| id | id / id | Block Blast | 2048 | Fruit Merge | Falling Blocks | Catur | Dam | Backgammon | Domino | Level | Pemula | Santai | Klub | Kuat | Ahli | Dua pemain | Backgammon and Gammon kept in English (no common Indonesian name). AI kept in English. |
| it | it-IT / it | Block Blast | 2048 | Fruit Merge | Falling Blocks | Scacchi | Dama | Backgammon | Domino | Livello | Principiante | Amatore | Circolo | Forte | Esperto | Due giocatori | Backgammon and Gammon kept in English (the Italian name). IA = AI. |
| ja | ja-JP / ja | Block Blast | 2048 | Fruit Merge | Falling Blocks | チェス | チェッカー | バックギャモン | ドミノ | レベル | 入門 | 初級 | 中級 | 上級 | 達人 | 2人対戦 | Katakana loan words for chess pieces and backgammon terms, as Japanese players use them. AI kept in Latin letters. |
| ka | ka-GE / — | Block Blast | 2048 | Fruit Merge | Falling Blocks | ჭადრაკი | შაში | ნარდი | დომინო | დონე | დამწყები | მოყვარული | კლუბური | ძლიერი | ექსპერტი | ორი მოთამაშე | AI kept in Latin letters. No App Store listing; Play only. |
| kk | kk / — | Block Blast | 2048 | Fruit Merge | Falling Blocks | Шахмат | Дойбы | Нарды | Домино | Деңгей | Бастауыш | Әуесқой | Клуб | Күшті | Сарапшы | Екі ойыншы | ЖИ = жасанды интеллект (AI). No App Store listing; Play only. |
| ko | ko-KR / ko | Block Blast | 2048 | Fruit Merge | Falling Blocks | 체스 | 체커 | 백개먼 | 도미노 | 레벨 | 초보 | 캐주얼 | 중급 | 상급 | 전문가 | 2인 플레이 | Hangul loan words for chess pieces and backgammon terms. AI kept in Latin letters. |
| ky | ky-KG / — | Block Blast | 2048 | Fruit Merge | Falling Blocks | Шахмат | Шашка | Нарды | Домино | Деңгээл | Башталгыч | Ышкыбоз | Клуб | Күчтүү | Эксперт | Эки оюнчу | ЖИ = жасалма интеллект (AI). No App Store listing; Play only. |
| nb | no-NO / no | Block Blast | 2048 | Fruit Merge | Falling Blocks | Sjakk | Dam | Backgammon | Domino | Nivå | Nybegynner | Uformell | Klubb | Sterk | Ekspert | To spillere | Backgammon and Gammon kept in English (the Norwegian name). KI = AI. Store folder no-NO / no. |
| nl | nl-NL / nl-NL | Block Blast | 2048 | Fruit Merge | Falling Blocks | Schaken | Dammen | Backgammon | Domino | Niveau | Beginner | Recreatief | Club | Sterk | Expert | Twee spelers | Backgammon and Gammon kept in English (the Dutch name). AI kept in English. |
| pl | pl-PL / pl | Block Blast | 2048 | Fruit Merge | Falling Blocks | Szachy | Warcaby | Backgammon | Domino | Poziom | Nowicjusz | Amator | Klubowy | Mocny | Ekspert | Dwóch graczy | Backgammon and Gammon kept in English (more common than tryktrak in apps). SI = AI. |
| pt | pt-BR / pt-BR | Block Blast | 2048 | Fruit Merge | Falling Blocks | Xadrez | Damas | Gamão | Dominó | Nível | Iniciante | Casual | Clube | Forte | Mestre | Dois jogadores | Brazilian Portuguese. Gammon and Backgammon (result types) kept in English; the game is Gamão. IA = AI. |
| ro | ro / ro | Block Blast | 2048 | Fruit Merge | Falling Blocks | Șah | Dame | Table | Domino | Nivel | Începător | Relaxat | Club | Puternic | Expert | Doi jucători | IA = AI. The backgammon result terms are Marț / Marț dublu. |
| ru | ru-RU / ru | Block Blast | 2048 | Fruit Merge | Falling Blocks | Шахматы | Шашки | Нарды | Домино | Уровень | Новичок | Любитель | Клубный | Сильный | Эксперт | Два игрока | ИИ = AI. Russian draughts terms (дамка, базар, рыба) are the usual local ones. |
| sv | sv-SE / sv | Block Blast | 2048 | Fruit Merge | Falling Blocks | Schack | Dam | Backgammon | Domino | Nivå | Nybörjare | Avslappnad | Klubb | Stark | Expert | Två spelare | Backgammon and Gammon kept in English (the Swedish name). AI kept in English. |
| tg | — (in-app only) | Block Blast | 2048 | Fruit Merge | Falling Blocks | Шоҳмот | Шашка | Нард | Домино | Сатҳ | Навкор | Ҳаваскор | Клуб | Қавӣ | Коршинос | Ду бозингар | In-app only (no store listing). ЗС = зеҳни сунъӣ (AI). |
| th | th / th | Block Blast | 2048 | Fruit Merge | Falling Blocks | หมากรุกสากล | หมากฮอส | แบ็กแกมมอน | โดมิโน | ระดับ | มือใหม่ | สบายๆ | ชมรม | เก่ง | เซียน | สองคน | AI kept in Latin letters. Backgammon terms transliterated (แกมมอน). |
| tk | — (in-app only) | Block Blast | 2048 | Fruit Merge | Falling Blocks | Küşt | Şaşka | Nard | Domino | Dereje | Başlangyç | Höwesjeň | Klub | Güýçli | Ussat | Iki oýunçy | In-app only (no store listing). EA = emeli aň (AI). |
| tr | tr-TR / tr | Block Blast | 2048 | Fruit Merge | Falling Blocks | Satranç | Dama | Tavla | Domino | Seviye | Acemi | Rahat | Kulüp | Güçlü | Uzman | İki oyuncu | YZ = yapay zekâ (AI). Gammon is Mars, backgammon win Üç mars (native check). |
| uk | uk / uk | Block Blast | 2048 | Fruit Merge | Falling Blocks | Шахи | Шашки | Нарди | Доміно | Рівень | Новачок | Аматор | Клубний | Сильний | Експерт | Два гравці | ШІ = штучний інтелект (AI). |
| uz | — (in-app only) | Block Blast | 2048 | Fruit Merge | Falling Blocks | Shaxmat | Shashka | Nard | Domino | Daraja | Boshlovchi | Havaskor | Klub | Kuchli | Ekspert | Ikki o‘yinchi | In-app only (no store listing). SI = sun’iy intellekt (AI). |
| vi | vi / vi | Block Blast | 2048 | Fruit Merge | Falling Blocks | Cờ vua | Cờ đam | Backgammon | Domino | Cấp độ | Tập sự | Thư giãn | Câu lạc bộ | Mạnh | Chuyên gia | Hai người | Backgammon, Gammon and Domino kept in English (no established Vietnamese name for backgammon). AI kept in English. |
| zh | zh-TW / zh-Hant | Block Blast | 2048 | Fruit Merge | Falling Blocks | 国际象棋 | 国际跳棋 | 双陆棋 | 多米诺 | 等级 | 新手 | 休闲 | 俱乐部 | 强手 | 专家 | 双人 | In-app text is Simplified Chinese; the zh-TW / zh-Hant store listing is Traditional and uses Taiwan names: 西洋棋, 國際跳棋, 雙陸棋, 骨牌. AI kept in Latin letters. |

## Solitaire

Solitaire (Klondike) is a classic game, so it uses the name that players search for. The terms are copied
from `game/solitaire/src/commonMain/moko-resources/<locale>/`. The card column shows the 7 of spades,
hearts, diamonds and clubs; “Foundation” shows the spades foundation and “Column” shows column 5.

| Locale | Solitaire | Cards | Ace · Jack · Queen · King | Stock | Waste | Foundation | Column | Notes |
|---|---|---|---|---|---|---|---|---|
| en (base) | Solitaire | 7 of spades · 7 of hearts · 7 of diamonds · 7 of clubs | Ace · Jack · Queen · King | Stock | Waste | Spades foundation | Column 5 | Source language. |
| ar | سوليتير | 7 بستوني · 7 كبة · 7 ديناري · 7 سباتي | آس · ولد · بنت · شايب | رزمة السحب | الأوراق المكشوفة | قاعدة البستوني | العمود 5 | Regional card names (شايب, بنت, كبة): native check. |
| az | Kosinka | Pika 7 · Ürək 7 · Kərpic 7 · Xaç 7 | tuzu · valeti · daması · kralı | Dəst | Açılmış kartlar | Pika bazası | Sütun 5 | The rank strings carry the possessive suffix. Suit names: native check. |
| be | Касынка | 7 пікаў · 7 чырваў · 7 звонкаў · 7 трэфаў | Туз · Валет · Дама · Кароль | Калода | Скід | База пікаў | Слупок 5 | Dictionary suit names; diamonds are Звонкі: native check. |
| bn | সলিটায়ার | ইস্কাপনের 7 · হরতনের 7 · রুইতনের 7 · চিড়িতনের 7 | টেক্কা · গোলাম · বিবি · সাহেব | তাসের গাদা | খোলা তাস | ইস্কাপনের ভিত্তি | কলাম 5 | Native check. |
| da | Kabale | Spar 7 · Hjerter 7 · Ruder 7 · Klør 7 | es · knægt · dame · konge | Trækbunke | Vendte kort | Grundbunke spar | Kolonne 5 |  |
| de | Solitär | Pik-7 · Herz-7 · Karo-7 · Kreuz-7 | Ass · Bube · Dame · König | Ziehstapel | Ablage | Zielstapel Pik | Spalte 5 |  |
| el | Πασιέντζα | 7 μπαστούνι · 7 κούπα · 7 καρό · 7 σπαθί | Άσος · Βαλές · Ντάμα · Ρήγας | Τράπουλα | Ανοιχτά φύλλα | Βάση μπαστούνι | Στήλη 5 | Pile names: native check. |
| es | Solitario | 7 de picas · 7 de corazones · 7 de diamantes · 7 de tréboles | As · Jota · Reina · Rey | Mazo | Descarte | Base de picas | Columna 5 |  |
| fi | Pasianssi | Pata 7 · Hertta 7 · Ruutu 7 · Risti 7 | ässä · jätkä · rouva · kuningas | Nostopakka | Avopakka | Peruspino, pata | Sarake 5 | Pile names: native check. |
| fr | Solitaire | 7 de pique · 7 de cœur · 7 de carreau · 7 de trèfle | As · Valet · Dame · Roi | Pioche | Défausse | Base de pique | Colonne 5 |  |
| he | סוליטר | 7 עלה · 7 לב · 7 יהלום · 7 תלתן | אס · נסיך · מלכת · מלך | קופה | קלפים פתוחים | בסיס עלה | טור 5 | מלכת is the construct form that stands before a suit. |
| hi | सॉलिटेयर | हुकुम 7 · पान 7 · ईंट 7 · चिड़ी 7 | का इक्का · का गुलाम · की बेगम · का बादशाह | गड्डी | खुले पत्ते | हुकुम की नींव | कॉलम 5 | The rank strings carry their particle (की बेगम); native check. |
| hu | Pasziánsz | Pikk 7 · Kőr 7 · Káró 7 · Treff 7 | ász · bubi · dáma · király | Húzópakli | Dobópakli | Gyűjtőpakli, pikk | 5. oszlop | Pile names: native check. |
| hy | Կոսինկա | Ղառ 7 · Սիրտ 7 · Քյափ 7 · Խաչ 7 | տուզ · վալետ · աղջիկ · թագավոր | Կապուկ | Բացված քարտեր | Ղառ՝ հիմք | Սյունակ 5 | Title and suit names: native check. |
| id | Solitaire | 7 sekop · 7 hati · 7 wajik · 7 keriting | As · Jack · Ratu · Raja | Tumpukan kartu | Kartu terbuka | Fondasi sekop | Kolom 5 |  |
| it | Solitario | 7 di picche · 7 di cuori · 7 di quadri · 7 di fiori | Asso · Fante · Donna · Re | Mazzo | Scarti | Base di picche | Colonna 5 |  |
| ja | ソリティア | スペードの7 · ハートの7 · ダイヤの7 · クラブの7 | エース · ジャック · クイーン · キング | 山札 | めくり札 | スペードの組札 | 5列目 |  |
| ka | კოსინკა | ყვავის 7 · გულის 7 · აგურის 7 · ჯვრის 7 | ტუზი · ვალეტი · ქალი · მეფე | დასტა | გახსნილი კარტი | ყვავის საფუძველი | სვეტი 5 | Title: native check. |
| kk | Косынка | Қарға 7 · Жүрек 7 · Кірпіш 7 · Шытыр 7 | тұз · валет · дама · король | Колода | Ашылған карталар | Қарға негізі | 5-баған | Suit names: native check. |
| ko | 솔리테어 | 스페이드 7 · 하트 7 · 다이아몬드 7 · 클로버 7 | 에이스 · 잭 · 퀸 · 킹 | 카드 더미 | 펼친 카드 | 스페이드 완성 더미 | 5열 | Pile names: native check. |
| ky | Косынка | Карга 7 · Жүрөк 7 · Кирпич 7 · Чырым 7 | туз · валет · дама · король | Колода | Ачылган карталар | Карга негизи | 5-мамыча | Suit names: native check. |
| nb | Kabal | Spar 7 · Hjerter 7 · Ruter 7 · Kløver 7 | ess · knekt · dame · konge | Trekkbunke | Snudde kort | Grunnbunke spar | Kolonne 5 |  |
| nl | Patience | Schoppen 7 · Harten 7 · Ruiten 7 · Klaveren 7 | aas · boer · vrouw · heer | Trekstapel | Aflegstapel | Eindstapel schoppen | Kolom 5 |  |
| pl | Pasjans | 7 pik · 7 kier · 7 karo · 7 trefl | As · Walet · Dama · Król | Talia | Karty odkryte | Stos bazowy pik | Kolumna 5 |  |
| pt | Paciência | 7 de espadas · 7 de copas · 7 de ouros · 7 de paus | Ás · Valete · Dama · Rei | Monte | Descarte | Base de espadas | Coluna 5 |  |
| ro | Solitaire | 7 de pică · 7 de cupă · 7 de caro · 7 de treflă | As · Valet · Damă · Popă | Pachet | Cărți întoarse | Bază de pică | Coloana 5 | Pile names: native check. |
| ru | Косынка | 7 пик · 7 червей · 7 бубен · 7 треф | Туз · Валет · Дама · Король | Колода | Сброс | База пик | Столбец 5 |  |
| sv | Harpan | Spader 7 · Hjärter 7 · Ruter 7 · Klöver 7 | ess · knekt · dam · kung | Talong | Vända kort | Målhög spader | Kolumn 5 | Harpan is the Swedish name of Klondike; Patiens is the whole family. |
| tg | Косинка | 7 қарға · 7 дил · 7 хишт · 7 чиллик | Тузи · Валети · Дамаи · Шоҳи | Даста | Кортҳои кушода | Асоси қарға | Сутуни 5 | The rank strings carry the izafet ending. Suit names: native check. |
| th | โซลิแทร์ | 7 โพดำ · 7 โพแดง · 7 ข้าวหลามตัด · 7 ดอกจิก | เอซ · แจ็ค · แหม่ม · คิง | กองจั่ว | กองไพ่หงาย | กองฐานโพดำ | คอลัมน์ 5 | Pile names: native check. |
| tk | Kosynka | Garga 7 · Ýürek 7 · Kerpiç 7 · Haç 7 | tuzy · walety · damasy · koroly | Toplum | Açylan kartlar | Garga esasy | 5-nji sütün | The rank strings carry the possessive suffix. Suit names: native check. |
| tr | Solitaire | Maça 7 · Kupa 7 · Karo 7 · Sinek 7 | ası · valesi · kızı · papazı | Deste | Açılan kartlar | Maça temeli | 5. sütun | The rank strings carry the possessive suffix (Kupa kızı). |
| uk | Косинка | 7 пік · 7 чирв · 7 бубн · 7 треф | Туз · Валет · Дама · Король | Колода | Скид | База пік | Стовпець 5 | Genitive forms (пік, чирв, бубн, треф) follow the dictionary; “бубн” sounds rare: native check. |
| uz | Kosinka | Qarg‘a 7 · Toppon 7 · G‘isht 7 · Chillak 7 | tuzi · valeti · damasi · qiroli | Dasta | Ochilgan kartalar | Qarg‘a asosi | 5-ustun | The rank strings carry the possessive suffix. Suit names: native check. |
| vi | Solitaire | 7 bích · 7 cơ · 7 rô · 7 chuồn | Át · Bồi · Đầm · Già | Chồng bài rút | Bài đã lật | Ô đích bích | Cột 5 | Pile names: native check. |
| zh | 纸牌接龙 | 黑桃7 · 红桃7 · 方块7 · 梅花7 | A · J · Q · K | 牌库 | 翻开的牌 | 黑桃基础堆 | 第5列 | Simplified Chinese; a traditional store listing says 接龍. |

Checked without a native speaker, no open terms: da, de, es, fr, he, id, it, ja, nb, nl, pl, pt, ru, sv, tr, zh.
Solitaire terms that need a native speaker: ar, az, be, bn, el, fi, hi, hu, hy, ka, kk, ko, ky, ro, tg, th, tk, uk, uz, vi.

## Poker

Poker (No-Limit Hold'em) is a classic game, so it uses the name players search for. The terms are copied
from `game/poker/src/commonMain/moko-resources/<locale>/`. The game is simulated gambling: no locale uses a currency
word or symbol, and chips are the game's own tokens. Pot keeps the usual poker word; ru, uk, be, kk, ky, tg, uz and tk use Банк/Bank,
which is the standard pot word there. SB/BB and the dealer “D” stay in Latin letters except in zh (小盲 / 大盲).

| Locale | Poker | Fold · Check · Call · Raise · All-in | Pot · Side pot · Blinds | Flop · Turn · River | Loose · Steady · Sharp | Status |
|---|---|---|---|---|---|---|
| en (base) | Poker | Fold · Check · Call · Raise · All-in | Pot · Side pot · Blinds | Flop · Turn · River | Loose · Steady · Sharp | Source language. |
| ar | بوكر | انسحاب · تمرير · مجاراة · رفع · الكل | الوعاء · وعاء جانبي · البلايند | الفلوب · التيرن · الريفر | متساهل · ثابت · حاذق | needs a native speaker |
| az | Poker | Çəkil · Keç · Dəstəklə · Artır · All-in | Pot · Yan pot · Blayndlar | Flop · Turn · River | Sərbəst · Təmkinli · İti | needs a native speaker |
| be | Покер | Фолд · Чэк · Кол · Рэйз · Ол-ін | Банк · Пабочны банк · Блайнды | Флоп · Тэрн · Рывер | Рызыкоўны · Роўны · Хітры | needs a native speaker |
| bn | পোকার | ফোল্ড · চেক · কল · রেইজ · অল-ইন | পট · সাইড পট · ব্লাইন্ড | ফ্লপ · টার্ন · রিভার | ঢিলেঢালা · স্থির · চৌকস | needs a native speaker |
| da | Poker | Fold · Check · Call · Raise · All-in | Pot · Sidepot · Blinds | Flop · Turn · River | Løs · Stabil · Skarp | checked |
| de | Poker | Fold · Check · Call · Raise · All-in | Pot · Nebenpot · Blinds | Flop · Turn · River | Locker · Solide · Gewieft | checked |
| el | Πόκερ | Πάσο · Τσεκ · Κολ · Ρέιζ · All-in | Ποτ · Πλαϊνό ποτ · Μπλάιντς | Φλοπ · Τερν · Ρίβερ | Χαλαρός · Σταθερός · Ξύπνιος | needs a native speaker |
| es | Póker | No ir · Pasar · Igualar · Subir · All-in | Bote · Bote secundario · Ciegas | Flop · Turn · River | Suelto · Sólido · Afilado | needs a native speaker |
| fi | Pokeri | Kippaa · Sökkää · Maksa · Korota · All-in | Potti · Sivupotti · Blindit | Flop · Turn · River | Löysä · Tasainen · Terävä | needs a native speaker |
| fr | Poker | Passer · Parole · Suivre · Relancer · Tapis | Pot · Pot secondaire · Blindes | Flop · Turn · River | Large · Solide · Affûté | checked |
| he | פוקר | פולד · צ׳ק · קול · רייז · אול־אין | פוט · פוט צדדי · בליינדים | פלופ · טרן · ריבר | משוחרר · יציב · חד | needs a native speaker |
| hi | पोकर | फ़ोल्ड · चेक · कॉल · रेज़ · ऑल-इन | पॉट · साइड पॉट · ब्लाइंड्स | फ़्लॉप · टर्न · रिवर | लूज़ · स्थिर · माहिर | needs a native speaker |
| hu | Póker | Dob · Passz · Megad · Emel · All-in | Pot · Mellékpot · Vakok | Flop · Turn · River | Laza · Stabil · Éles | needs a native speaker |
| hy | Պոկեր | Պաս · Չեկ · Կոլ · Ռեյզ · Ալ-ին | Պոտ · Կողմնային պոտ · Բլայնդներ | Ֆլոպ · Թերն · Ռիվեր | Ազատ · Կայուն · Սուր | needs a native speaker |
| id | Poker | Fold · Check · Call · Raise · All-in | Pot · Pot samping · Blind | Flop · Turn · River | Longgar · Stabil · Tajam | checked |
| it | Poker | Passa · Check · Chiama · Rilancia · All-in | Piatto · Piatto secondario · Bui | Flop · Turn · River | Largo · Solido · Affilato | needs a native speaker |
| ja | ポーカー | フォールド · チェック · コール · レイズ · オールイン | ポット · サイドポット · ブラインド | フロップ · ターン · リバー | ルーズ · 堅実 · シャープ | checked |
| ka | პოკერი | პასი · ჩეკი · ქოლი · რეიზი · ოლ-ინი | პოტი · გვერდითი პოტი · ბლაინდები | ფლოპი · თერნი · რივერი | თავისუფალი · მყარი · მახვილი | needs a native speaker |
| kk | Покер | Фолд · Чек · Колл · Рейз · Олл-ин | Банк · Қосымша банк · Блайндтар | Флоп · Терн · Ривер | Тәуекелшіл · Ұстамды · Айлакер | needs a native speaker |
| ko | 포커 | 폴드 · 체크 · 콜 · 레이즈 · 올인 | 팟 · 사이드 팟 · 블라인드 | 플랍 · 턴 · 리버 | 루즈 · 안정 · 노련 | needs a native speaker |
| ky | Покер | Фолд · Чек · Колл · Рейз · Олл-ин | Банк · Кошумча банк · Блайнддар | Флоп · Терн · Ривер | Тобокелчил · Токтоолуу · Амалкөй | needs a native speaker |
| nb | Poker | Fold · Sjekk · Call · Raise · All-in | Pott · Sidepott · Blinds | Flop · Turn · River | Løs · Stødig · Skarp | needs a native speaker |
| nl | Poker | Fold · Check · Call · Raise · All-in | Pot · Zijpot · Blinds | Flop · Turn · River | Los · Stabiel · Scherp | checked |
| pl | Poker | Pas · Czekaj · Sprawdź · Podbij · All-in | Pula · Pula boczna · Blindy | Flop · Turn · River | Luźny · Solidny · Sprytny | checked |
| pt | Pôquer | Desistir · Passar · Pagar · Aumentar · All-in | Pote · Pote paralelo · Blinds | Flop · Turn · River | Solto · Firme · Afiado | needs a native speaker |
| ro | Poker | Fold · Check · Call · Raise · All-in | Pot · Pot secundar · Blinduri | Flop · Turn · River | Lejer · Constant · Ager | needs a native speaker |
| ru | Покер | Фолд · Чек · Колл · Рейз · Олл-ин | Банк · Побочный банк · Блайнды | Флоп · Тёрн · Ривер | Рисковый · Ровный · Хитрый | checked |
| sv | Poker | Lägg · Checka · Syna · Höj · All-in | Pott · Sidopott · Mörkar | Flop · Turn · River | Lös · Stadig · Skarp | checked |
| tg | Покер | Фолд · Чек · Колл · Рейз · Олл-ин | Банк · Банки иловагӣ · Блайндҳо | Флоп · Терн · Ривер | Ҷасур · Устувор · Зирак | needs a native speaker |
| th | โป๊กเกอร์ | หมอบ · เช็ค · คอล · เรส · ออลอิน | กองกลาง · กองข้าง · บลายด์ | ฟล็อป · เทิร์น · ริเวอร์ | เล่นหลวม · มั่นคง · เฉียบคม | needs a native speaker |
| tk | Poker | Fold · Çek · Koll · Reýz · All-in | Bank · Goşmaça bank · Blaýndlar | Flop · Tern · Riwer | Töwekgeç · Durnukly · Hilegär | needs a native speaker |
| tr | Poker | Çekil · Pas · Gör · Artır · All-in | Pot · Yan pot · Körler | Flop · Turn · River | Gevşek · Dengeli · Keskin | needs a native speaker |
| uk | Покер | Фолд · Чек · Колл · Рейз · Олл-ін | Банк · Побічний банк · Блайнди | Флоп · Терн · Рівер | Ризиковий · Рівний · Хитрий | needs a native speaker |
| uz | Poker | Fold · Chek · Koll · Reyz · All-in | Bank · Qo‘shimcha bank · Blayndlar | Flop · Tern · River | Tavakkalchi · Bosiq · Ayyor | needs a native speaker |
| vi | Poker | Bỏ · Xem · Theo · Tố · Tất tay | Pot · Pot phụ · Mù | Flop · Turn · River | Lỏng · Vững vàng · Sắc bén | needs a native speaker |
| zh | 德州扑克 | 弃牌 · 过牌 · 跟注 · 加注 · 全下 | 底池 · 边池 · 盲注 | 翻牌 · 转牌 · 河牌 | 松散 · 稳健 · 犀利 | checked |

Poker checked without a native speaker: da, de, fr, id, ja, nl, pl, ru, sv, zh.
Poker terms that need a native speaker: ar, az, be, bn, el, es, fi, he, hi, hu, hy, it, ka, kk, ko, ky, nb, pt, ro, tg, th, tk, tr, uk, uz, vi.

## Locales that need a native speaker

A second reviewer pass covered 23 locales (ar, az, bn, el, fi, he, hi, hu, hy, id, ja, ka, kk, ko, ky, ro, th, tg, tk, tr, uz, vi, zh).
The other locales were translated without a second reviewer. These still need a native speaker before release,
mostly for regional game vocabulary: ar, he, ka, hy, el, ko, vi, kk, ky, tk, tg, be.
See the 2.5.0 localization report for the open terms in each.
