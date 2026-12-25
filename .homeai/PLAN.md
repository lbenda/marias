# Mariáš – plán segmentů pro lokální modely

## Fáze 1 – Stabilní základ

Cíl: odstranit chybějící integritu před většími UI změnami.

1. T-047 audit a komponenta `GenericActionRenderer`.
2. 4B: pro jednu komponentu vypsat hraniční stavy `actions=[]`, jednoho `ChooseVariant`, jednoho `ChooseCards` a jednoho `ExecuteOnly`.
3. 9B: review pouze `GenericActionRenderer.tsx` a návrh jednoho testu pro prázdný stav.
4. Cloudový agent implementuje komponentu a integruje ji do oddělené debug stránky.
5. Ověření: web typecheck, build a existující testy.

## Fáze 2 – Dynamické ovládání

Cíl: T-047 rozšířit na server dodané typy.

1. T-048 rozdělí mapping podle `interaction`, nikoli podle názvu hry.
2. 4B navrhne testovací dvojice vstupního action/typu.
3. 9B kontroluje jeden mapper soubor.
4. Cloudový agent vytváří mapování a dispatch.
5. Ověření: komponentové a integrační testy.

## Fáze 3 – API integrace

Cíl: T-049 propojí renderer s existující API smyčku.

1. 9B zkontroluje `useTransport` nebo API klient bez širokého diffu.
2. 4B najde první chyba aktualizace stavu.
3. Cloudový agent implementuje aktualizaci a opakované načtení.
4. Ověření: test WebSocket/polling, HTTP rejection a refresh.

## Fáze 4 – Závěr Mariáše

Cíl: hotový čtyřstupňový herní průchod.

1. T-055 E2E řeší celý průchod.
2. T-056 nebo ekvivalentní TypeScript rozhodnutí implementuje kontrakty.
3. 4B pouze hledá první selhávající assertion.
4. 9B review jednoho souboru před finální integrací.
5. Cloudový agent řeší opravy, testování, commit/push a Nitro5 snapshot.

## Stavová pravidla

- Jeden segment má jeden výstup, jeden soubor hlavního kódu a jeden ověřovací příkaz.
- Bez průchodu testem se segment nepovažuje za hotový.
- Zablokovaný task se přesune na nejbližší splnitelný úkol, nikoli opakovaně bez rozhodnutí.
- Lokální model nesmí měnit stav tasku sám. Handoff zapisuje cloudový koordinátor.
