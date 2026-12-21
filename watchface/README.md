# JugglucoNG ciferník pre Wear OS (testovacia verzia)

Nový ciferník vo formáte Watch Face Format (WFF), pretože starý
programovaný ciferník Juggluco sa na Wear OS 6 (napr. Xiaomi Watch 5)
v zozname ciferníkov neukáže.

## Čo ukazuje

- hore čas a dátum,
- v strede veľkú glykémiu so šípkou trendu,
- pod ňou graf glykémie,
- dole batériu hodiniek a kroky,
- v úspornom režime (always-on) len čas a glykémiu.

Glykémia aj graf sa berú z komplikácií, ktoré hodinková aplikácia
JugglucoNG už poskytuje (`ArrowValueDataSourceService` a
`ChartDataSourceService`). Sú prednastavené ako predvolení
poskytovatelia, takže po inštalácii netreba nič ručne vyberať.
Ťuknutie na glykémiu otvorí JugglucoNG v hodinkách (akcia komplikácie).

## Inštalácia testovacej verzie

1. Stiahni `JugglucoNG-cifernik-test.apk` (artefakt
   `jugglucong-cifernik-apk` z GitHub Actions) do telefónu.
2. Nainštaluj ho do hodiniek cez Wear Installer 2 rovnako ako
   hodinkovú verziu JugglucoNG (`Custom APK`).
   Je to samostatný balík `tk.glucodata.ng.watchface` bez kódu —
   neprepíše JugglucoNG v telefóne ani v hodinkách a bežiaceho
   senzora sa nedotkne.
3. V hodinkách podrž prst na súčasnom ciferníku, posuň sa na koniec
   a cez `+ / Pridať nový` vyber **JugglucoNG ciferník**.

Poznámka k výberu ciferníkov: dlhé stlačenie ukazuje len obľúbené
ciferníky. Ostatné ciferníky nie sú zmazané — sú na konci zoznamu
pod `+ / Pridať nový`, prípadne v **Nastavenia → Displej → Ciferník**.
Ak by zoznam ukazoval naozaj len tento ciferník, reštartuj hodinky;
krajná možnosť je odinštalovať balík ciferníka v
**Nastavenia → Aplikácie** (verzia `0.x-test`, veľkosť pár kB — nie
samotnú aplikáciu JugglucoNG) a nainštalovať ho znova. Každý testovací
build je podpísaný novým testovacím kľúčom, takže nová verzia sa
nedá nainštalovať cez starú — starú treba najprv odinštalovať.

## Build

Resource-only balík, stavia sa len cez `aapt2` (bez Gradle):

```sh
bash watchface/build.sh
```

Výsledok: `watchface/build/JugglucoNG-cifernik-test.apk`,
podpísaný testovacím kľúčom vygenerovaným pri builde.

## Poznámky

- WFF verzia 2, minSdk 34 (Wear OS 5+), overiť na Xiaomi Watch 5
  (Wear OS 6).
- Hodnota sa obnovuje podľa komplikácií, zhruba raz za minútu.
- Farba hodnoty podľa rozsahu a vek hodnoty zatiaľ nie sú —
  závisia od toho, čo komplikácia posiela v texte/titule;
  doplníme po prvom teste na hodinkách.
