# Release 2.5.0 glossary

The game names, AI level names and the two-player label for every app
locale, copied from the shipped moko strings (`game/*/src/commonMain/moko-resources/<locale>/strings.xml`).
Use these exact names in screenshot captions so the store art matches the app.

- Block Blast, 2048, Fruit Merge and Falling Blocks are brand names and stay in English in every locale.
  Funfolio also stays in English everywhere.
- Chess, Checkers, Backgammon and Dominoes use the usual local name. Checkers is Russian draughts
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

## Locales that need a native speaker

A second reviewer pass covered 23 locales (ar, az, bn, el, fi, he, hi, hu, hy, id, ja, ka, kk, ko, ky, ro, th, tg, tk, tr, uz, vi, zh).
The other locales were translated without a second reviewer. These still need a native speaker before release,
mostly for regional game vocabulary: ar, he, ka, hy, el, ko, vi, kk, ky, tk, tg, be.
See the 2.5.0 localization report for the open terms in each.
