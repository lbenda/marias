# Autonomní pokračování Mariáše

Cíl je místně spustitelná a otestovaná hra tří hráčů od založení stolu po zobrazení výsledků, vyúčtování a další rozdání podle varianty v tomto projektu. Zachovat React, TypeScript, lokální testovací přepínání hráčů a oddělené pohledy hráčů. Bez veřejného nasazení nebo skutečných plateb.

## Výchozí stav 22. 12. 2026

- Revize 2ce523e. Na Nitro5 ověřeno 21 testů a 2 testy Chromium včetně lokálního T-055. Změny work/tasks/T-055-e2e-contract-selection.md a ui/web/tests/contract-selection.spec.ts předcházejí automatizaci. Zachovej je mimo své commity.
- R-007 až R-009 jsou prázdné. Nejprve porovnej pravidla R-001 až R-006 s enginem, projdi úkoly, Kotlin a referenční testy. Popiš existující pravidla štychů, hlášek a bodování v příslušných kapitolách. Uveď rozdíly a otevřená rozhodnutí. PDF licitovaného mariáše v původním checkoutu je jen srovnávací podklad pro odpovídající variantu.
- Pokračuj po ověřitelných krocích. Zaměř se na výběr talonu, změnu deklaranta po odmítnutí, smlouvy a fleky, hlášené i tiché závazky, betl a durch, konečné vyúčtování, nové rozdání, viditelnost karet a obnovení spojení. Pro každou mezeru nejprve ověř, zda už není vyřešena. Neregeneruj referenční data jen kvůli průchodu testů. Zdůvodněné odchylky od původního enginu otestuj samostatně.
- Dokončení vyžaduje průchod celé partie v prohlížeči až k dalšímu rozdání, testy podporovaných variant, kontrolu součtu plateb a oddělení pohledů, npm run verify, Playwright a vzdálené ověření. Udržuj stručný návod ke spuštění a seznam zbývajících omezení.
- Po každém běhu sem přidej stručné datum, rozsah, ověření, zbývající blokace a konkrétní další krok. Hotové položky neopakuj.
