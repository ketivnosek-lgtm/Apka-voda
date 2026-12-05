# Apka voda — závazné zadání Android APK

## Účel
Automatický sběrač veřejných webových informací, nikoli analytický nástroj. Vyhledávat na internetu, otevírat výsledky, kopírovat originální texty, tabulky a čísla a zobrazovat je na jediné posuvné stránce. Bez AI kromě offline překladu Google ML Kit, bez Firebase, vlastního serveru, registrace, předplatného, placených služeb a API klíčů. Nepodmiňovat funkčnost pevným seznamem URL jednotlivých stránek; použít vyhledávací dotazy a veřejné stránky, dokumenty či tabulky. Žádné vlastní výpočty, interpretace ani hodnocení. Povolen český překlad vedle nezměněného originálu.

## 1. Plavební hlášení
Europoort, Mississippihaven, Dintelhaven, celý Hartelkanaal, celá Oude Maas, Dordrecht, celá Beneden Merwede, celá Boven Merwede, celá Nieuwe Merwede, Hollandsch Diep včetně Moerdijkbrug až po Volkeraksluizen, celý Waal, celý Bijlandsch Kanaal, Boven-Rijn, Lobith, celý německý Rýn od hranice až po Duisburg včetně přístavů Duisburg a Schwelgern.
Všechna platná i plánovaná hlášení všech druhů pro celé uvedené vodní cesty, nikoli jen vybrané mosty. Originální úplný text, číslo hlášení, platnost, zdroj, pokud zveřejněny. Procházet i další stránky výsledků a dlouhodobá hlášení. Oficiální zdroje zejména Rijkswaterstaat/Vaarweginformatie, Port of Rotterdam BAS/PIN, EuRIS, ELWIS. Nevyřazovat hlášení podle subjektivní důležitosti.

## 2. Vodní stavy a MGD
Duisburg-Ruhrort (cm místního pegelu), Lobith a Nijmegen (cm NAP): aktuální hodnoty, čas měření, zveřejněná změna za 24 h, tendence a dostupná předpověď 24/48/72 h. MGD (Minst Gepeilde Diepte) pro celý Waal, všechny zveřejněné úseky, říční kilometry, hloubka, datum/čas. MGD není garantovaná hloubka. Nic nedopočítávat.

## 3. Počasí
Rotterdam, Europoort, Rozenburg a Hoek van Holland. Aktuální počasí a předpověď na dnes a zítra, po šestihodinových intervalech od 06:00, pokud zveřejněno. Teplota, směr větru, síla Bft a km/h, nárazy, srážky, dohlednost, mlha, bouřky, námraza, výstrahy. Primárně KNMI Marifoon (https://www.knmi.nl/nederland-nu/maritiem/mari-foon), NOS Teletekst (ověřit aktuální čísla stránek), Open-Meteo pouze při vyhovujících licenčních podmínkách pro pracovní využití, případně Rijkswaterstaat. Rozlišovat regionální předpověď, místní model a skutečné měření. Zachovat originál interně, zobrazit přehledné hodnoty a čas, bez surového JSON. MGD Waal dokončit podle sekce 2, ověřit NOS Teletekst a oficiální Rijkswaterstaat, zachovat všechny publikované úseky a jednotky. Ostatní požadavky a fungující funkce neměnit.

## 4. Příliv a odliv
Hoek van Holland, Europoort, Dintelhaven, Rotterdam, Oude Maas u Spijkenisserbrug, Dordrecht, Gorinchem, Moerdijk. Všechny HW/LW daného dne, časy místní, výšky cm NAP, zveřejněná skutečná předpověď hladiny s meteorologickým vlivem. Rozlišit astronomické údaje a předpověď, označit případný náhradní vodočet. Nezaměňovat HW/LW za obrat proudu.

## 5. Provoz
Pouze ruční aktualizace tlačítkem Vyhledat informace, bez automatického plánování, jedna posuvná stránka, čas aktualizace a odkazy u zdrojů, lokální uložení posledních dat. Nedostupné, neověřené a zastaralé údaje jasně označit; chyba načtení nikdy neznamená volnou plavbu. Žádná vymyšlená data. Nepřepisovat platné uložené údaje prázdným výsledkem.

## 6. Akceptační testy před vydáním
- Ověřit každou vodní cestu samostatně, úplnost platných a plánovaných hlášení včetně stránkování proti oficiálním registrům.
- Ověřit všechny tři vodočty, všechny úseky MGD, všechna místa počasí a přílivu proti originálům.
- Ověřit originální text, čas, jednotky a odkazy; chybějící údaje označit.
- Ověřit ruční aktualizaci, offline stav a blokování webového přístupu.
- Sestavit APK pomocí GitHub Actions a otestovat na Androidu. Nevydávat prototyp nebo neověřenou úplnost za hotový produkt.

## Upřesnění zdroje
Uživatelem určený primární zdroj nizozemských plavebních hlášení: https://www.vaarweginformatie.nl/frp/home . Ověřit načítání dynamického obsahu prostřednictvím Android WebView a čtení vykresleného HTML; nepovažovat prázdné HTML za absenci hlášení. Zachovat ostatní zdroje a ruční aktualizaci.

## Schválené změny 1.12.2026
Pro každý zdroj použít individuální metodu podle skutečné struktury webu. Android WebView pro dynamické stránky; přednostně číst vykreslené HTML, nikoli vyžadovat PDF/XML. Google ML Kit on-device translation NL/DE → CS, bez klíče a předplatného, modely stáhnout při použití. Zachovat originál, označit strojový překlad a atribuci Google; selhání překladu nesmí odstranit originál. AI pouze pro překlad. Ověřit funkčnost na Androidu.
