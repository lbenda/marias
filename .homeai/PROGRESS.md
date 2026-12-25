# Autonomní pokračování Mariáše

Cíl je místně spustitelná a otestovaná hra tří hráčů od založení stolu po zobrazení výsledků, vyúčtování a další rozdání podle varianty v tomto projektu. Zachovat React, TypeScript, lokální testovací přepínání hráčů a oddělené pohledy hráčů. Bez veřejného nasazení nebo skutečných plateb.

## Výchozí stav 22. 12. 2026

- Revize 2ce523e. Na Nitro5 ověřeno 21 testů a 2 testy Chromium včetně lokálního T-055. Změny work/tasks/T-055-e2e-contract-selection.md a ui/web/tests/contract-selection.spec.ts předcházejí automatizaci. Zachovej je mimo své commity.
- R-007 až R-009 jsou prázdné. Nejprve porovnej pravidla R-001 až R-006 s enginem, projdi úkoly, Kotlin a referenční testy. Popiš existující pravidla štychů, hlášek a bodování v příslušných kapitolách. Uveď rozdíly a otevřená rozhodnutí. PDF licitovaného mariáše v původním checkoutu je jen srovnávací podklad pro odpovídající variantu.
- Pokračuj po ověřitelných krocích. Zaměř se na výběr talonu, změnu deklaranta po odmítnutí, smlouvy a fleky, hlášené i tiché závazky, betl a durch, konečné vyúčtování, nové rozdání, viditelnost karet a obnovení spojení. Pro každou mezeru nejprve ověř, zda už není vyřešena. Neregeneruj referenční data jen kvůli průchodu testů. Zdůvodněné odchylky od původního enginu otestuj samostatně.
- Dokončení vyžaduje průchod celé partie v prohlížeči až k dalšímu rozdání, testy podporovaných variant, kontrolu součtu plateb a oddělení pohledů, npm run verify, Playwright a vzdálené ověření. Udržuj stručný návod ke spuštění a seznam zbývajících omezení.
- Po každém běhu sem přidej stručné datum, rozsah, ověření, zbývající blokace a konkrétní další krok. Hotové položky neopakuj.

## 22. 12. 2026 – F-008 / T-019

- Doplněno R-007 (štychy, pořadí karet, přiznání barvy, přebíjení, sedma a uložení štychů). Zdroj ČSM – obecná pravidla a samostatná srovnávací pravidla licitovaného mariáše z roku 2014. R-001 a R-006 opraveny v otázce síly desítky a sedmy. V R-007 je tabulka odchylek TypeScriptu i Kotlinu od pravidel a příklady pro nezávislé testy.
- Kontrola R-001 až R-006 ukázala další mezery: bodové hodnoty a červená barva v R-001, rotace rozdávajícího v R-002, volba naslepo a průchod bez zvoleného trumfu v R-003, omezení odhozu a talon v R-004, převzetí role aktéra v R-005, podmínky sta a vyúčtování závazků v R-006. Podrobné bodování patří do T-020, hlášky do T-021. Pravidla voleného mariáše mají přednost pro současnou variantu hry; licitované závazky jsou samostatná varianta.
- `npm run verify` prošlo (21 testů včetně Kotlin replay, kontrola typů a build); `git diff --check` čisté. HomeAi 4B i 9B nedostupné, zadání do jejich fronty zamítl přístup k `C:\work\HomeAi\jobs`. Spuštění 9B nemá právo zapisovat log. `Test-MariasSnapshot.ps1 -E2E` selhalo při potvrzení probuzení Nitro5. První lokální Playwright pokus selhal kvůli chybějícímu binárnímu souboru Chromium v sandboxu. Opakování s existující hostitelskou instalací Chromium uvázlo ve spouštění webového serveru a bylo ukončeno.
- T-019 je dokumentačně hotový. Commit blokuje odepřený zápis `.git/worktrees/marias-ts/index.lock` při `git add`; vlastní změny zůstávají v pracovním stromu (`docs/rules/R-001-equipment.md`, `R-006-contract-commitments.md`, `R-007-playing-tricks.md`, `work/tasks/T-019-rules-trick-taking.md` a tento záznam). Cizí T-055 nebyl upravován.
- Další běh: ověř kvótu a dostupnost Git zápisu, pokus se uzavřít výše uvedený mezikrok, potom T-021 (R-008). Ověř zejména hlášku při následování barvy a její započítání při prohraném štychu. Následně T-020 (R-009) před změnou enginu.

## 23. 12. 2026 – F-008 / T-021

- R-008 doplněno podle obecných pravidel ČSM, pravidel licitovaného mariáše z roku 2014 a příkladu automatického hlášení v digitální hře. Hlášku lze oznámit kteroukoli legální hrou první karty dvojice; body 20/40 získá hlásící hráč i při prohraném štychu. Upřesněny talon, betl/durch, tiché a hlášené sto, zákaz závazků proti v licitované variantě a odlišnost pravidel licitace bez odpovídajících karet.
- R-006 nyní odkazuje na jedinou započitatelnou hlášku při hlášeném stu. Základní automatické hlášení již funguje v TypeScriptu i Kotlinu. Přidán samostatný test v `src/engine.test.ts` (hláška při následování barvy v prohraném štychu, veřejná značka, skrytá druhá karta, jediné označení i po dohrání všech deseti štychů). Referenční data se neměnila. T-021 je Done.
- `npm run verify` prošlo (22/22 testů, typy a build), `git diff --check` čisté. Lokální Playwright s hostitelskou cestou `PLAYWRIGHT_BROWSERS_PATH=C:/Users/lukbe/AppData/Local/ms-playwright` a `--workers=1` vykázal oba testy zeleně; po úspěšných testech se zaseklo ukončení webového serveru, bylo přerušeno a obnoven původní sledovaný soubor výsledků. `Test-MariasSnapshot.ps1 -E2E` opět zablokovalo nepotvrzené probuzení Nitro5. Oba modely nedostupné, lokální zadání odmítnutá kvůli zápisu do HomeAi fronty; start 9B odmítnut kvůli logu.
- Vlastní změny T-019 a T-021 zůstávají v pracovním stromu kvůli odepřenému zápisu do Git indexu. Cizí T-055 nebyl upravován.
- Další běh: po ověření kvóty a dostupnosti Git zápisu navázat T-020 (R-009), zejména samostatné vyhodnocení závazků, přesné skóre jedné hlášky pro hlášené sto, pomocné hlášky, tichou sedmu a platby. Do té doby není implementace stávajícího vyúčtování pravidlově úplná.

## 23. 12. 2026 – F-008 / T-020

- R-009 je doplněno podle obecných pravidel ČSM, pravidel voleného mariáše z roku 2007, licitovaného z roku 2014 a srovnávací literatury. Obsahuje 90 základních bodů, hodnocení všech závazků, tabulku sazeb, červené (jen Hearts), samostatné fleky a čisté platby, hlášené i tiché sto, pomocné hlášky, zabitou sedmu, limity 500/750 jednotek a odlišnosti turnajových pravidel. Vzorce sčítaného i násobeného mariáše jsou uvedeny samostatně; sčítaná varianta odpovídá obecným pravidlům. Přesná alokace kombinovaných limitů a výjimek zůstává k ověření pro turnajové režimy. Sjednoceny R-001, R-004 a R-006. T-020 je Done.
- Audit obou enginů a Kotlin testů ukázal chybu hranice tichého sta (100 bodů), heuristiku posledních tří karet pro sedmu, absenci ocenění hlášených závazků a samostatného fleku sedmy, limitů a TypeScript vyúčtování her bez trumfu. R-009 obsahuje konkrétní pravidlové příklady pro nezávislé testy. Engine ani referenční data se v tomto dokumentačním kroku neměnily.
- `npm run verify` prošlo (22/22, typy a build); oba scénáře Playwright s hostitelským Chromium a jedním workerem prošly. Ukončení webserveru opět uvázlo a bylo přerušeno. `git diff --check` čisté. HomeAi 4B/9B a jejich fronta zůstávají nedostupné (Permission denied při zápisu fronty i logu 9B). `Test-MariasSnapshot.ps1 -E2E` selhalo, probuzení Nitro5 nepotvrzeno. Odepření zápisu Git indexu brání stagingu a commitu vlastních T-019, T-021 a T-020. Cizí T-055 ponechán.
- Další běh: po kontrole kvóty a Git zápisu začít F-013/T-040, konkrétně audit přechodů volby druhu hry a převzetí talonu v `src/engine.ts`. Ověřit přenos role aktéra, opakovaný odhoz, přednost Betla/Durcha a první výnos. Poté navázat nezávislými testy a opravou settlementu podle R-009.

## 23. 12. 2026 – F-013 / T-040

- Opraveno převzetí talonu v TypeScriptu. Po volbě vyšší hry odpovídají oba soupeři po směru hry od nového aktéra. Betla lze zvýšit pouze na Durcha, Durcha již nelze přebrat; hráč nesmí talon převzít podruhé. Při převzetí se původní trumf vrátí forhontovi, dvě karty talonu vidí jen příjemce a po odhozu jsou opět skryté. Flekování a první výnos respektují konečného aktéra. Zachována veřejná fáze Binding a ID akcí.
- R-004 a R-005 upřesňují volený mariáš dle ČSM (čl. II, VI, VII), výnos aktéra u Betla/Durcha a odlišnou licitovanou variantu. Kotlin chybně nabídne DECLINE i po Durchu a po převzetí přiřadí roli původnímu forhontovi; referenční JSON nezměněn, seed 10 ověřen do okamžiku odchylky, zbývající replaye s průkazně omezenou nabídkou po Durchu. Pět nezávislých testů pokrývá obě pozice obrany, převzetí Betla/Durcha, zvýšení Betla, odmítnutí nižší či stejné hry, počet a viditelnost karet, flekování a celý průchod deseti štychy Betla. T-040 Done.
- npm run verify prošlo (27/27, typy a build), oba Playwright scénáře Chromium zelené; ukončení webserveru opět uvázlo a bylo přerušeno. Výsledkové soubory testů obnoveny. HomeAi 4B/9B nedostupné, fronta/log odmítají zápis. Test-MariasSnapshot.ps1 -E2E selhal na nepotvrzeném probuzení Nitro5. Git index.lock stále Permission denied i při pokusu přidat výhradně vlastní soubory všech dosavadních kroků. Cizí T-055 ponechán mimo staging a beze změny. usage.py start a report proběhly.
- Další běh: F-010/T-027 – ověř a doplň ochranu odhozu esa/desítky ve hře s trumfy, protože stav Merged historického úkolu neodpovídá aktivnímu TypeScriptu. Poté T-036, správné pořadí desítky u her bez trumfů a vyúčtování podle R-009. Před každým krokem ověř kvótu a možnost Git zápisu.

## 23. 12. 2026 – F-010 / T-027

- V trumfové hře nabízí TypeScript pro talon pouze karty bez bodové hodnoty. Stávající validace ChooseCards odmítá výběr obsahující eso nebo desítku před změnou stavu a verze. Po vrácení trumfu nebo převzetí talonu pro Betla/Durcha jsou povoleny libovolné dvě karty z vlastní ruky. Web zobrazuje důvod omezení a postup pro netrumfovou hru. HTTP 400 zachovává stávající obecnou chybovou odpověď.
- R-004 doplněno podle obecných pravidel ČSM, Mariáše od A do Z a pravidel licitovaného míchaného mariáše 2023; aktivní Kotlin TalonSelectionDeckRule neověřuje hodnotu karet. Sedm Kotlin replayů s nelegálním odhozem se porovnává až k odmítnutí, fixture beze změny. Tři nové engine testy pokrývají nabídku, odmítnutí bez mutace, platný odhoz, oba netrumfové kontrakty i převzetí talonu. T-027 Done v aktivní migraci.
- npm run verify prošlo (30/30, typy i build). Chromium vykázalo všechny tři testy zeleně; po jejich průchodu opět uvázlo ukončení webserveru a bylo přerušeno. Nový talon-discard.spec.ts ověřuje neaktivní esa/desítky a platný odhoz. Rozpracovaný T-055 dostal pouze úpravu selektoru pro dvě legální karty, jeho původní scénář a work item jsou zachovány a zůstávají mimo staging. Vedlejší testovací výsledky byly obnoveny.
- Oba HomeAi modely nedostupné, zápis fronty a logu zamítnut; Test-MariasSnapshot.ps1 -E2E selhalo při nepotvrzeném probuzení Nitro5. Git add výhradně vlastních změn opět Permission denied pro index.lock, žádný commit ani staging. usage.py start a report proběhly.
- Další běh: F-010/T-036, zamezit vyhlášení sedmy po odhozu trumfové sedmy. Poté prověřit pořadí desítky v betlu a durchu a settlement dle R-009. Před další prací ověřit kvótu a možnost Git zápisu.

## 23. 12. 2026 – F-010 / T-036

- V režimu voleného mariáše vyžaduje hlášení sedmy (i sto a sedma) držení trumfové sedmy. Po jejím odhození lze hlásit hru nebo sto, při ponechání sedmy i oba sedmové závazky. Zvolená trumfová karta se započítává aktérovi. Obránce má vlastní nabídku podle své ruky, flek na již hlášenou sedmu tím není omezen. Neplatný požadavek nemění stav ani verzi; HTTP 400 vysvětlí aktivnímu hráči podmínku držení, web ji zobrazuje u nabídky. R-004 a R-006 doplněny se zdroji ČSM pro volený a obě licitované varianty. Aktivní Kotlin toto omezení v TrumpGameDeclarationRule neověřuje; fixture beze změny, replay porovnává nabízené varianty podle viditelných karet jednajícího hráče. T-036 Done.
- Pět nových samostatných engine testů, jeden HTTP test a jeden Chromium scénář. npm run verify prošlo (36/36, typy i build). První paralelní Playwright pokus zachytil závod v načtení výběru talonu; po doplnění čekání všechny čtyři scénáře s jedním workerem zelené. Teardown opět uvázl a byl přerušen. Vedlejší testovací výsledek obnoven. git diff --check čisté.
- HomeAi 4B/9B nedostupné, zápis fronty/logu odmítnut. Izolovaný Test-MariasSnapshot.ps1 -E2E zablokovalo nepotvrzené probuzení Nitro5. Git add výhradně vlastních změn opět Permission denied pro index.lock, žádný commit ani staging. Cizí T-055 ponechán. usage.py start a report proběhly.
- Další běh: po ověření kvóty a možnosti Git zápisu prověřit a opravit pořadí desítky v betlu a durchu, poté vyúčtování podle R-009. Nabídka protizávazků druhému obránci stále vyžaduje samostatný krok při auditu flekování; dvě sedmy patří do licitované varianty.

## 23. 12. 2026 – F-014 / T-044

- Opraveno pořadí desítky v betlu a durchu pro nabídku karet i vítěze štychu. V trumfové hře zůstává desítka nad králem. R-007 potvrzuje pravidlo s odkazem na Mariáš od A do Z, platí pro volenou i licitovanou variantu. Kotlin GameTrickPlayRule a TrickResolutionRule používají trumfové pořadí i bez trumfu. Fixture nezměněna: replay 8 a 11 dokládají změnu výnosu po prohře desítky proti králi, replay 9 odmítnutí desítky, když musí následovat eso. Přidán samostatný test obou pořadí, nabídky a vítěze. Historický T-044 doplněn záznamem aktivní migrace.
- npm run verify prošlo (37/37, typy i build), čtyři Chromium scénáře zelené, teardown přerušen. Vedlejší testovací výsledek obnoven. Git diff --check čisté. HomeAi 4B/9B nedostupné, zápis fronty/logu odmítnut; izolovaný Test-MariasSnapshot.ps1 -E2E selhal při nepotvrzeném probuzení Nitro5. Git add opět Permission denied pro index.lock, žádný commit ani staging. Cizí T-055 ponechán. usage.py start i report proběhly.
- Další běh: po kontrole kvóty a možnosti Git zápisu dokončit samostatný případ R-007/T-044 přiznání barvy za již přebitého štychu (libovolná karta v barvě výnosu, když ji nelze vyhrát). Následně vyúčtování podle R-009 a protizávazky druhého obránce.

## 24. 12. 2026 – převzetí Copilotem po pauze Codexu

- Stav: pokračuje se k dokončení T-044. Codex kvóta hlavního účtu byla `pause`, 5hodinové okno ukázalo 94 % zbylé, týdenní 1 %; lokální 9B uzel je dostupný, 4B uzel nikoli.
- Opraveno TypeScript pravidlo `legal()`: když už má štych trumf a hráč drží barvu výnosu, všechna legální karta této barvy zůstávají povolena. Přidán samostatný test i aktualizace R-007.
- Dřívější Kotlin replay se porovnává přes totální pravidlovou funkci, aby prázdný starý výsledek nepřepisoval závazné pořadí. Zbývá dokončit ověření celého `npm test` a poté `npm run verify`.
- Codex při návratu musí převzít tuto kontextovou strategii: nezesílit celé vlákno, vytvořit krátký handoff a navázat samostatným mělkým kontextem. Sdílený protokol úloh a skillů doplnit do HomeAi.
- Doplněn HomeAi sdílený registr skilli `agent_skills.py`; exportovány `nitro5-wake` a `homeai-quota`, import explicitně a bez přepisu existujícího skillu.
- Ověření: `npm run verify` prošlo, 38/38 engine a HTTP testů, TypeScript a Vite build. Další nezávislý krok je pokračovat F-014/T-044 (settlement R-009) nebo T-055, přičemž se zachovají cizí změny.

## 24. 12. 2026 – autonomní koordinace

- Zaveden vlastní wakeup runner `.homeai/autonomous.py`. V každém průchodu ověřuje dostupnost lokálních uzlů, kvótu cloudového koordinátora, Git/hand-off a vybere jeden nejbližší dokumentační či implementační krok.
- Výchozí pořadí je T-022 (porušení), T-023 (dvě sedmy), T-038 (výběr smlouvy), T-039 (nabídkový žebříček), T-018 (flekování). Toto pořadí se může rozšířit, nikoli měnit hotovou část.
- Směrování dává Nitro5 krátké úlohy do 3000 bajtů a ZBooku review/test/patch jedné funkce do 7000 bajtů. Výsledný návrh se vždy ověří lokálně, než se zapíše.
- Pausy hlavního cloudového účtu nebo neznámý stav kvóty znamenají zastavení, nikoli odhad. Když se obnoví, nový běh musí znovu načíst tento handoff.
- Nastaveno session scheduling každých 30 minut (`a446d8e6-61df-4830-b937-444d7e90aec1`). Probíhá relace koordinátora; běh načte routing, handoff a `.homeai/autonomous.py`, ověřuje lokální uzly a provede nejvýše jednu omezenou úlohu.

## 24. 12. 2026 – viditelnost a indexace

- Mariáš index na ThinkPadu byl znovu indexován a embedding dokončen: 222 souborů, 1038 textových částí a 1073 embedding částí, 100 %. Embed služba je aktivní.
- `Get-HomeAiStatus.ps1` nyní ukazuje CPU ZBooku, RAM a počet llama procesů, počet čekajících a hotových úloh.
- `.homeai/autonomous.py` zapisuje `.homeai/autonomous-status.json` při každém průchodu. Aktuálně nevybírá další úlohu, protože všechna dostupná priority jsou hotová nebo Blocked.

## 24. 12. 2026 – automatický průchod 14:44

- 4B i 9B byly probuzeny a ověřeny jako dostupné.
- T-022 byl před krokem odeslán 9B pro lokalizovaný review. 9B označil zadání za interně rozporné: duplikovaná závažnost, rozdílné časy objevení špatného talonu, rozporné zveřejnění karet a nestabilní důsledky.
- T-022 změněn na `Blocked`, bez inventování neověřených pravidel. Nejbližší krok: zdrojová nebo vlastnická rozhodnutí o kategoriích, načasování, nárocích a důsledcích, poté doplnit konkrétní R soubor a explicitně označit turnajové pravidlo.

## 24. 12. 2026 – automatický průchod 15:14

- 4B i 9B byly dostupné.
- T-023 byl odeslán 9B k porovnání s R-005 a R-006.
- 9B našel neověřená nebo rozporná tvrzení o pomocných sedmách, povinném ukázání, zachycení obou sedem a propojení se Stovkou.
- T-023 změněn na `Blocked`; žádná pravidlová dokumentace nebyla vymyšlená ani změněna.
- Nejbližší krok je ověřit článek III zdroje nebo rozhodnutí vlastníka. Potom aktualizovat buď R-005, nebo R-006 ve shodě s prověřenou aukční variantou.

## 24. 12. 2026 – automatický průchod 15:45

- Nitro5 bylo probuzeno; 4B i 9B následně dostupné.
- T-038 byl posouzen lokálním 9B proti R-005/R-006. Požaduje aukční výběr smlouvy, ale současný R-006 výslovně drží aukční pravidla a Two-Sevens mimo aktivní volený tok.
- Task navíc odkazuje na neexistující `R-006-contracts.md`; aktuální dokument je `R-006-contract-commitments.md`.
- T-038 změněn na `Blocked`; žádné pravidlové dokumenty nebyly změněny. Další rozhodnutí: přepsat scope pro volený mariáš, nebo přesunout aukční výběr smlouvy do budoucí samostatné varianty s ověřeným zdrojem.

## 24. 12. 2026 – automatický průchod 18:14

- 4B byl probuzen a oba lokální uzly ověřeny.
- T-039 posouzen 9B. Task odkazuje na neexistující `R-007-bidding-and-scoring.md`, i když R-007 je štychy a R-009 je vyúčtování. Zároveň uvádí R-005/R-006 jako závislosti a současně jejich obsah vyřazuje z rozsahu.
- T-039 změněn na `Blocked`; R-007 ani R-009 nebyly změněny. Další krok je přepsat task na konkrétní variantu a správné existující R soubory, a rozhodnout aukční/volený žebříček, silent výsledky, Omyl a číslovaný výsledek.

## 24. 12. 2026 – automatický průchod 20:07

- 4B byl probuzen a oba lokální uzly ověřeny.
- T-018 posouzen 9B proti R-003, R-005, R-006 a R-009. Pravost trumfové, flekovací a open-hand části je duplikována nebo neúplně definovaná.
- T-018 změněn na `Blocked`; R soubory nebyly upraveny. Příští krok: zjednodušit task, oddělit volený Mariáš od aukce a sjednotit otevřenou ruku s ověřenými prahovými pravidly a R-009.

## 24. 12. 2026 – lokální úlohy T-025 a T-026

- Lokální 9B dostal review úkolů a návrh testů; finální implementaci ověřil hlavní koordinátor lokálním během.
- T-025 dokončeno: aktivní TypeScript exportuje `SuitColor`, černé/červené barvy a sdílený `isRedSuit()`; CardView nepoužívá duplicitní výčet barev.
- T-026 dokončeno: red trumf Hearts i Diamonds násobí základ hlavního i sedmového vyúčtování 2×; Misère/Slam a černé trumfy mají násobitel 1.
- `npm run verify` prošlo: 40/40 testů, TypeScript engine/web typecheck a Vite build.

## 24. 12. 2026 – lokální úloha T-041

- 9B obdržel T-041 a auditoval `src/api.ts`.
- Task označen Blocked: popisuje nový dedicated server endpoint, ale aktivní API už používá generické engine actions přes `/engine/games/:id/players/:player/actions`.
- Další lokální úloha T-042 musí kontrolovat UI rendering existujících Binding variant, nikoli vytvářet druhý samostatný API protokol.

## 24. 12. 2026 – lokální úloha T-042

- UI GamePage používá existující `allowedActions` a nepřidává vlastní ranking.
- Přidány čitelné Binding/BindingResponse varianty: Trump Game, Misère, Slam, Good/Accept a Take talon/Override.
- T-042 dokončeno jako malá UI úprava bez samostatného serverového routing.

## 25. 12. 2026 – zpracování Q-005 a Q-006

- Q-005 odblokovalo T-018: open-hand má vlastní konfigurovatelný limit, defaultně standardní limit ostatních závazků, red-trump násobitel zůstává stejný.
- Q-006 odblokovalo T-041: game-type selection a Binding/BindingResponse zůstávají na generickém `/actions` endpointu.
- Metrika znovu počítá 4 Blocked úkoly člověka: Q-001 až Q-004. Aktuální stav je určen z `.homeai/answers.md`.
- T-047 má In Progress komponentu `GenericActionRenderer`; její integrace do dedikovavé debug stránky i nový React test jsou další krok.

## 25. 12. 2026 – metrika a člověkem blokované otázky

- Přidán `.homeai/metrics.py`; vypočítá procento dokončených tasků, procento tasků Blocked čekajících na člověka a stavové počty.
- Přidány `.homeai/questions.md` a `.homeai/answers.md`.
- Aktuální stav je určen z tasků: dokončení je Merged nebo Done; blokovanost člověkem je odpovídající task ve stavu Blocked.

## 25. 12. 2026 – efektivní plán lokálních modelů

- Napsán návod pro 4B/9B do `.homeai/ROUTING.md`: 4B pouze diagnostika a hraniční případy do 3000 bajtů, 9B jeden soubor/review/test do 7000 bajtů.
- Přidal se měřitelný test přínosu: výstup musí být použitelný bez oprav a šetřit víc času, než stojí kontrola.
- Vytvořen `.homeai/PLAN.md` rozdělený na Fáze 1–4. První lokální segment je T-047, poté T-048, T-049 a finální Mariáš průchod.
- `autonomous.py` nyní preferuje T-047–T-049 před starými nebo blokovanými pravidlovými úkoly.

## 25. 12. 2026 – automatický průchod 08:22

- 4B byl probuzen, ověřen a zastaven; 9B je dostupný.
- T-047 byl předložen 4B i rozhraní GamePage. 4B přidal neplatný požadavek na klientské ověřování prázdného variant seznamu; server je autoritou a UI nesmí generovat vlastní chybu.
- 9B audit vstup překročil lokální vstupní limit. T-047 zůstává `Todo`; další krok je vytvořit čistý komponentový návrh bez 4B mylné znalosti a ověřit ho existujícími React/test nástroji.
