# App spellings

Use these exact display spellings across screens, widgets, tiles and notifications. See [language rules](LANGUAGE_RULES.md) and the [EN/HE glossary](TERMINOLOGY.md). Update this inventory when adding or changing terminology.

## Features and religious terms

Halachic times; All halachic times; Torah reading; Torah readings; Parashat <name>; Shabbat; Yahrzeit; Havdalah; Sefirat haomer; Omer.

## Halachic times

Alot hashachar; Misheyakir; Netz hachama (compact: Netz); Sof zman Shema (GRA/MGA); Sof zman tefillah (GRA/MGA); Chatzot hayom; Mincha gedolah; Mincha ketanah; Plag hamincha; Candle lighting; Shkia; Tzeit hakochavim (compact: Tzeit); Havdalah; Chatzot halaylah.

## Hebrew months in English

Tishrei; Cheshvan; Kislev; Tevet; Shevat; Adar; Adar I; Adar II; Nisan; Iyar; Sivan; Tammuz; Av; Elul.

## Holidays and observances

Ta'anit Bechorot; Erev Pesach; Pesach; Chol HaMoed Pesach; Pesach Sheni; Erev Shavuot; Shavuot; 17 of Tammuz; Tisha B'Av; Tu B'Av; Erev Rosh Hashanah; Rosh Hashanah; Tzom Gedaliah; Erev Yom Kippur; Yom Kippur; Erev Sukkot; Sukkot; Chol HaMoed Sukkot; Hoshana Rabba; Shemini Atzeret; Simchat Torah; Chanukah; 10 of Tevet; Tu B'Shevat; Ta'anit Esther; Purim; Shushan Purim; Purim Katan; Rosh Chodesh; Yom HaShoah; Yom HaZikaron; Yom HaAtzmaut; Yom Yerushalayim; Lag B'Omer.

## Torah readings

Bereshit; Noach; Lech Lecha; Vayera; Chayei Sarah; Toldot; Vayetzei; Vayishlach; Vayeshev; Miketz; Vayigash; Vayechi; Shemot; Vaera; Bo; Beshalach; Yitro; Mishpatim; Terumah; Tetzaveh; Ki Tisa; Vayakhel; Pekudei; Vayikra; Tzav; Shemini; Tazria; Metzora; Achrei Mot; Kedoshim; Emor; Behar; Bechukotai; Bamidbar; Nasso; Beha'alotcha; Shelach; Korach; Chukat; Balak; Pinchas; Matot; Masei; Devarim; Vaetchanan; Eikev; Re'eh; Shoftim; Ki Tetzei; Ki Tavo; Nitzavim; Vayelech; Haazinu; Vezot Haberacha; Vayakhel Pekudei; Tazria Metzora; Achrei Mot Kedoshim; Behar Bechukotai; Chukat Balak; Matot Masei; Nitzavim Vayelech; Shekalim; Zachor; Parah; Hachodesh; Shuva; Shirah; Hagadol; Chazon; Nachamu.

## Place names

City names come from GeoNames (`app/src/main/assets/geonames/`, built by `scripts/geonames/build_city_data.py`): the English name is GeoNames' preferred English name, the Hebrew name its best Hebrew alternate name without niqqud. A wrong or missing Hebrew name is corrected in [the Hebrew override table](../scripts/geonames/hebrew_overrides.tsv), a clearly wrong English name (another place's name, broken capitalization) in [the English override table](../scripts/geonames/english_overrides.tsv), both keyed by GeoNames id, and the data rebuilt. Region names of Israel are fixed in [the region table](../scripts/geonames/region_overrides.tsv): Israeli communities in Judea and Samaria read "Judea and Samaria, Israel" / "יהודה ושומרון, ישראל" ([the list](../scripts/geonames/judea_samaria.tsv)), and places inside Jerusalem's municipal boundary "Jerusalem, Israel" / "מחוז ירושלים, ישראל" ([the list](../scripts/geonames/jerusalem.tsv)). Country names come from the platform (`Locale.getDisplayCountry`). Preserve geocoder names.
