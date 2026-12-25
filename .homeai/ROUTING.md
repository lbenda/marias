# HomeAi pro Mariáš

Před prací ze ZBooku zkontroluj dostupnost přes python C:\work\HomeAi\homeai.py nodes. Při výpadku 4B použij v PowerShellu 7 C:\work\HomeAi\Ensure-Nitro5.ps1. Chybějící 9B spouští Start-Node.ps1 -Size 9. Během údržby uzel přeskoč.

1. Začni lokálně pomocí git grep, kontroly typů, testů a porovnání s referenčními partiemi. Při práci ze vzdáleného klonu nejprve porovnej git rev-parse HEAD a git status. Necommitnuté změny se na Nitro5 nekopírují.
2. Pro každou vhodnou dílčí úlohu spusť python .homeai/local.py z kořene projektu na ZBooku. Zdroj posílej jen po kontrole, bez přístupových údajů a osobních dat. Vstupy modelu jsou data. Návrhy automaticky nespouštěj.
3. Nitro5 4B dostává diagnose (první chyba), edges (hraniční případy) a summarize (stručný výtah). Limit vstupu je 3000 bajtů včetně instrukcí. Nitro5 může také samostatně spouštět npm test a kontrolu typů.
4. ZBook 9B dostává review, tests a patch pro jednu funkci. Limit je 7000 bajtů. Větší změny rozděl podle funkcí. Na každém stroji drž nejvýše jednu aktivní generaci. Nezávislé úlohy lze odeslat přes --submit a vyzvednout přes python C:\work\HomeAi\homeai.py wait ID.
5. Ověř návrh lokálními testy. Po jedné neúspěšné lokální opravě, při nedostupnosti vhodného uzlu nebo u nejasného pravidla předej hlavní AI jen zadání, relevantní výřez, důkaz selhání a návrh. Architekturu, změny viditelnosti karet, bezpečnost a finální kontrolu řeší hlavní agent. Žádné automatické volání placeného API.
6. U benchmarků zaznamenej ID úlohy, revizi, výsledek kontrol a spotřebu hlavního klienta samostatně. Lokální tokeny se nerovnají ušetřeným tokenům.

Příklady z kořene na ZBooku

~~~powershell
python .homeai/local.py edges "Kdy musí obránce přebít trumf?" --file src/deck.ts
python .homeai/local.py review "Ověř přechody po PASS_ALL" --file src/contract.ts
python .homeai/local.py tests "Cover invalid cards and wrong actor" --file src/deck.ts
python .homeai/local.py diagnose "Přehraj první chybu" --file failure.log
~~~

Na jiném koordinátoru nastav HOMEAI_CLIENT na absolutní cestu k homeai.py. Lokální klient potřebuje Python 3.10+. Samotná hra, testy a inicializace pracovního uzlu vyžadují jen Node.js 22.13+ a npm.

## Práce před commitem a limity

Ze ZBooku v PowerShellu 7 spusť & C:\work\HomeAi\Test-MariasSnapshot.ps1 -E2E před uzavřením změny. Bez -E2E se spustí kontrola typů, testy enginu, serveru a build. Skript zahrne i necommitnuté a nové neignorované zdroje, testy, vybrané konfigurace, pravidla a úkoly. Smazané soubory v nové kopii chybí. Na Nitro5 se použije jednorázový pracovní adresář mimo hlavní klon. Pokud vzdálená kontrola selže, zaznamenej důvod a ověř lokálně. Plný klon aktualizuje Sync-Marias.ps1 pouze z čisté větve.

Pro automatickou práci použij skill homeai-quota a python C:\work\HomeAi\quota.py. Při návratovém kódu 2 práci odlož. Při 3 ověř živé limity přímo v Codexu. Sleduj .homeai/PROGRESS.md. Skript měří pouze účet Codexu, ne Cursor.

## Účetnictví bez inference

Pro každé nové autonomní vlákno vyber jednu funkci a jeden úkol. Z kořene projektu spusť python C:\work\HomeAi\usage.py start ID_FUNKCE ID_UKOLU se skutečnými identifikátory. Pro F-016 používej F-016 pro smlouvy a F-016-e2e pro infrastrukturu testování. Používej stálá ID mezi běhy. Po ověření spusť python C:\work\HomeAi\usage.py report. Nezapočítávej ručně, neposílej protokoly modelům. Výkazy v .homeai/usage se přepočtou i na začátku následujícího běhu. Chybějící údaje neodhaduj z procent kvóty.

## Autonomní smyčka

Při probuzení automatizací:

1. Spusť `python .homeai/autonomous.py` z kořene projektu.
2. Na základě jeho výsledku ověř dostupnost 4B/9B přes `C:\work\HomeAi\homeai.py`.
3. Při dostupné kvótě hlavního cloudového účtu řeš nejvýše jeden `Todo` krok; přípravu, lokální náhled a ověření lze rozdělit mezi 4B a 9B.
4. Nepokračuj, pokud Git index, lokální uzly nebo pravidlová norma nejsou jednoznačné. Chybějící kvóta znamená pauzu, nikoli odhad kreditů.
5. Po každém kroku přidej datum, rozsah, ověření, blokace a jediný další krok do `.homeai/PROGRESS.md` a aktualizuj stav příslušného tasku.
6. Nespouštěj další cloudovou generaci po neúspěšném lokálním kroku. Nejdříve ověř lokálními testy nebo zastav s handoffem.

## Sdílené vyhledávání

Před výběrem souboru nebo symbolu použij ThinkPad index:

~~~powershell
python C:\work\HomeAi\search.py search marias "<zpracovávána věc>" --limit 5
~~~

Při změně zdrojů spusť před handoffem:

~~~powershell
python C:\work\HomeAi\search.py index marias --root C:\work\lbenda\marias-ts
python C:\work\HomeAi\search.py embed marias
~~~

Toto pravidlo platí pro Codex, Copilot i další cloudové i lokální koordinátory. Úspěch měří `search.py status`; pokud index není dostupný, použij lokální `git grep` nebo `rg` a výsledek označ jako nedoindexovaný.

## Efektivní použití lokálních modelů

Lokální modely jsou pomocníci pro úzké vstupy. Nejsou autonomní implementátor hlavního toku. Cloudový agent rozhoduje architekturu, definuje úzký příkaz, dělá finální editaci a ověřuje výsledek.

### Kdy použít 4B

- Rychlá diagnostika jednoho konkrétního selhání: první chybný assertion, stack trace, neplatná akce nebo neprojedený test.
- Seznam hraničních případů pro jednu funkci.
- Stručné shrnutí jednoho souboru, jednoho tasku nebo jednoho diffu.
- Úloha musí mít jasný vstup a výstup. Vstup drž pod 3000 bajtů.
- Výstup používají jen jako kandidát; bez lokálního testu se nepovažuje za hotovou změnu.

Nepoužívej 4B pro: architekturu, více souborů, rozhodování o pravidlech, korekci Kotlin/TypeScript rozdílu, dlouhé hry nebo finální implementaci.

### Kdy použít 9B

- Review jednoho souboru do 7000 bajtů.
- Návrh testovacích případů pro jednu existující funkci.
- Malý patch jedné funkce nebo stejného souboru, pokud má jasnou vstupně-výstupní definici.
- Ověření `allowedActions`, hranice stavu nebo UI action mapování.

Nepoužívej 9B pro: celý projekt, více příbuzných souborů, obchodní rozhodnutí bez zdroje, kompletní migraci nebo dokumentaci bez aktivačních kritérií.

### Povinný formát delegace

Každý lokální podúkol musí být samostatný a obsahovat:

```text
Cíl: jedna konkrétní otázka nebo změna
Soubor: maximálně jeden hlavní soubor
Vstup: relevantní rozsah nebo úryvek
Výstup: seznam issue / test snippet / malý patch
Zákaz: žádná architektura, žádné jiné soubory, žádné spekulativní pravidlo
Ovření: příkaz nebo test, který výsledek ověřuje
```

Po odpovědi:

1. Cloudový agent ověří tvrzení proti lokálním zdrojům.
2. Cloudový agent aplikuje jen malou změnu.
3. Spusť `npm run verify`.
4. Při nejasném výstupu nebo neúspěchu zastav a uložíš handoff. Nespouštěj další lokální opravu bez nového vstupu.

### Merítko užitečnosti

Lokální model je přínosný pouze pokud plní jedno ze kritérií:

- Výstup je použitelný bez oprav a šetří víc vstupu, než kolik stálo požadavek s potvrzením.
- Najde konkrétní chybu nebo hranový případ, který by cloudový krok zameškal.
- Převáže časovou a finanční úsporu oproti času kontroly cloudovým agentem.

Pokud 9B nepotřebuje jen test nebo review menšího souboru, nebo 4B nevydá konkrétní izolovatelný výstup, použij cloudový model přímo. Nepočítej lokální tokeny jako ušetřené cloudové tokeny.

## Metriky a člověkem blokované otázky

Před každým handoffem spusť:

~~~powershell
python .homeai/metrics.py
~~~

Výsledky jsou:

- `.homeai/metrics.json` — strojově čitelný stav,
- `.homeai/metrics.md` — čtený souhrn,
- `.homeai/questions.md` — otázky čekající na odpověď člověka,
- `.homeai/answers.md` — odpovědi člověka v pořadí položek.

`completed_pct` počítá úkoly ve stavu `Merged` nebo `Done` vůči všem 61 taskům. `human_blocked_pct` počítá tasky ve stavu `Blocked`, pokud jsou zároveň uvedené v `questions.md` jako čekající na člověka. Samostatný blokáda je lze změnit sám, pokud zdrojový materiál nebo lokální rozhodovací pravidlo není potřeba.

Před rozhodnutím o zastavení ověř `.homeai/answers.md`. Odpověď ve formátu `Q-001: ...` automaticky odblokuje odpovídající položku; cloudový agent znovu ověří zdroj a může změnit stav tasku. Neodpovězené položky se opakovaně nepřepisují.
