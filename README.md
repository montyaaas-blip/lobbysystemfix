# LobbySystem – kompletní lobby v jednom pluginu

Jeden samostatný plugin, který se stará o všechno, co má v lobby fungovat:
**postranní scoreboard, double jump (dvojitý skok mezerníkem) a sadu neztratitelných
itemů v inventáři** – plus uvítání titulkem a v chatu. Všechno je nastavitelné v
`config.yml`, včetně toho, **ve kterých světech** to má platit.

Cílová verze: **Paper 26.2**, Java 25.

## Jak to funguje

Všechno je zapnuté/vypnuté podle toho, jestli hráč stojí v jednom ze světů uvedených
v `worlds` v `config.yml` (prázdný seznam = všude). Kontroluje se při přihlášení,
přechodu mezi světy a respawnu – takže stačí nastavit světy a nic dalšího se
nemusí spouštět ručně.

### Scoreboard

Postranní tabulka složená z `scoreboard.title` a `scoreboard.lines` v configu.
Podporuje placeholdery `{player}`, `{online}`, `{max}`, `{world}`, `{date}`, `{time}`
a sama se podle `scoreboard.refresh-ticks` pravidelně překresluje (výchozí 1×/s) –
takže se třeba počet online hráčů nebo čas aktualizují samy.

### Double jump

Hráč ve SURVIVAL/ADVENTURE módu ve vybraném světě se umí dvojitým zmáčknutím
mezerníku odrazit (jako krátký skok navíc), bez fall damage z toho doskoku.
Síla, cooldown, zvuk/částice a hláška po skoku se nastavují v `doublejump.*`.

### Itemy v inventáři (kit)

Seznam itemů v `items` v configu – každý má slot, materiál, název, lore a akci
při kliknutí pravým tlačítkem:
- `command` – spustí příkaz jako hráč (např. otevře tvoje herní menu)
- `console` – spustí příkaz jako konzole (`%player%` se nahradí jménem)
- `message` – jen pošle hráči zprávu

Tyhle itemy nejdou zahodit, přesunout ani vyměnit do druhé ruky, a při odchodu
z nastaveného světa (nebo odpojení) automaticky zmizí.

### Uvítání

Titulek + pár řádků v chatu při vstupu do nastaveného světa (`welcome.*` v configu).

## Příkazy

| Příkaz | Kdo | Co dělá |
|---|---|---|
| `/lobbysystem reload` | admin (`lobbysystem.admin`, výchozí OP) | znovu načte `config.yml` a aplikuje ho na všechny online hráče |
| `/lobbysystem apply` | kdokoliv | znovu na sebe sama "spustí" scoreboard/double jump/kit podle aktuálního configu |

Aliasy: `/lobby`, `/ls`.

## Sestavení

```
gradle build
```

Výsledek: `build/libs/LobbySystem-1.0.0.jar`. Doporučuju nahrát na GitHub a nechat
sestavit přes Actions (workflow je v `.github/workflows/build.yml`, stejně jako u
ostatních pluginů).

## Nastavení

Všechno je v `config.yml` – hlavně `worlds:` (seznam světů, kde má systém fungovat).
Po úpravě configu stačí `/lobbysystem reload`, restart serveru není potřeba.

## Co vědět předem

Plugin jsem v tomhle prostředí nemohl zkompilovat ani odzkoušet na skutečném serveru
(chybí tu stažené Paper API) – ověřil jsem jen, že je syntaxe v pořádku. Při prvním
testu ve hře se tak může objevit drobná chyba – pošli mi ji a opravím to.
