# Translation Review Notes (`com.goldsilver.livecalc`)

This file lists domain-specific jewellery, bullion (*sarafa*), tax, regulatory, plural, and spoken-TTS translations across the 7 supported locales (`en`, `hi`, `gu`, `mr`, `bn`, `pa`, `ar`) that warrant native-speaker review before Play Store production rollout.

## 1. Regional Jewellery & *Sarafa* Market Terminology

| Concept | String Key(s) | Locale | Current Translation | Review Question / Note |
| :--- | :--- | :--- | :--- | :--- |
| Making Charges | `making_charges` | `hi` | मेकिंग चार्ज (घड़ाई) | Paired modern retail + traditional *sarafa* (`घड़ाई`) for widest clarity. |
| Making Charges | `making_charges` | `gu` | ઘડામણ (મેકિંગ ચાર્જ) | Traditional Gujarati term `ઘડામણ` placed first. |
| Making Charges | `making_charges` | `mr` | मजुरी (मेकिंग चार्ज) / घडणावळ (TTS) | Retail buyers commonly say `मजुरी` or `घडणावळ`; check consistency across UI & TTS. |
| Making Charges | `making_charges` | `bn` | গয়নার মজুরি (মেকিং চার্জ) | Check whether `গড়ন মজুরি` is preferred in West Bengal vs `গয়নার মজুরি`. |
| Making Charges | `making_charges` | `pa` | ਘੜਾਈ (ਮੇਕਿੰਗ ਚਾਰਜ) | Check `ਘੜਾਈ` vs `ਮੇਕਿੰਗ ਚਾਰਜ` preference in Urban vs Tier-2 Punjab. |
| Making Charges | `making_charges` | `ar` | أجور الصياغة / مصنعية الصياغة | `مصنعية` is standard across GCC jewellery souks (Dubai/Sharjah); confirm `أجور الصياغة` vs `المصنعية`. |
| Bhari / Vori (`11.6638 g`) | `tools_unit_bhari_short` | `bn`, `hi`, `gu`, `mr`, `pa` | `ভরি`, `भरी / वोरी`, `ભારી / વોરી`, `भारी / व्होरी`, `ਭਾਰੀ` | Widely used in Bengali (`ভরি`); in Hindi/Gujarati/Marathi/Punjabi `तोला/તોલો/तोळा/ਤੋਲਾ` dominates. Confirm if Bhari needs a parenthetical note in non-Bengali locales. |
| Tola | `tools_unit_tola_short` | `ar` | تولة | Standard South Asian / Gulf souk borrowing (`تولة`); verify whether buyers in UAE expect `تولة (11.66 غ)`. |
| Silver | `metal_silver` | `bn` | রুপো | Used standard colloquial Bengali `রুপো` (`রূপা` is formal/literary). |

## 2. Tax Labels Across Currencies (`INR` vs `AED` vs `USD`)

| Currency | Concept | Key(s) | Notes for Reviewers |
| :--- | :--- | :--- | :--- |
| `INR` | GST (3%) | `gst_tax`, `tax_gst_short`, `gst_percent_label` | Kept `GST` in Latin or localized GST acronym where idiomatic (`जीएसटी`, `GST`, `ضريبة السلع والخدمات GST`). |
| `AED` | VAT (5%) | `tax_vat_label`, `tax_vat_info_message` | Kept `VAT` in `hi/gu/mr/bn/pa` for Dubai/UAE shoppers; `ar` uses `ضريبة القيمة المضافة`. Check UAE jewellery VAT exemptions / gold bullion zero-rating note phrasing. |
| `USD` | Optional Tax (0%) | `tax_optional_label`, `tax_optional_info_message` | Generic bullion/sales tax field (`Tax (Optional)`). Verify non-awkward phrasing in each script. |

## 3. India-Specific Regulatory Features (`BIS HUID`, `RBI Collateral Directions`)

- `badge_india_specific` (`India-specific` / `भारत-विशिष्ट` / `ભારત-વિશિષ્ટ` / `भारत-विशिष्ट` / `ভারত-ভিত্তিক` / `ਭਾਰਤ-ਵਿਸ਼ੇਸ਼` / `خاص بالهند`): Shown on **Loan Estimator** (RBI directions, INR ceilings), **Hallmark Guide** (BIS HUID), and **Verify My Bill** BIS HUID row when `currencyCode != "INR"`.
- Confirm RBI regulatory copy (`loan_rbi_subtitle`, `loan_bullet_max_12_mo`) in `gu`, `mr`, `bn`, `pa`, and `ar` sounds natural to Indian & NRI gold-loan borrowers.

## 4. Arabic (`ar`) CLDR 6-Form Plurals & RTL Punctuation

All 6 Android CLDR `<plurals>` items (`emi_tenure_months_plurals`, `shagun_items_count_plurals`, `shagun_checklist_header_plurals`, `coins_count_plurals`, `deal_shop_count_plurals`, `trend_days_count_plurals`) include all 6 Arabic categories (`zero`, `one`, `two`, `few`, `many`, `other`) with accusative tanween on `many` (`11–99`, e.g., `%1$d شهراً`, `%1$d عنصراً`, `%1$d متجراً`, `%1$d يوماً`) and broken/sound plurals on `few` (`3–10`).
- **Verify:** UI badge width for dual (`شهران`) and `many` (`%1$d متجراً`) forms inside chips and headers in `ar` and `ar-XB`.
- **Digits:** Western/Latin digits (`0–9`) are enforced globally via `LocaleFormatters.FORCE_LATIN_DIGITS = true` (`-u-nu-latn`) so all jewellery weights and currency amounts remain unambiguous across Arabic & Indian locales; RTL strings isolate signed currencies using Unicode LRI/PDI (`\u2066…\u2069`).

## 5. Spoken Text-to-Speech (`Hear Rates`) Phrasing

- Templates `tts_gold_rate_fmt`, `tts_silver_rate_excl_tax_fmt`, and `tts_silver_rate_incl_tax_fmt` pair with `TtsSpan.MoneyBuilder` and `TtsSpan.MeasureBuilder`.
- **Verify:** Test spoken cadence on Google Speech Services (`com.google.android.tts`) in `hi-IN`, `gu-IN`, `mr-IN`, `bn-IN`, `pa-IN`, and `ar-AE` / `ar-SA` to ensure `TtsSpan.MoneyBuilder` reads AED (`د.إ` / `AED`) and USD (`$`) naturally alongside `INR` (`₹`).

## 6. Jeweller Schemes (added December 2026, not yet reviewed)

All `schemes_*` strings, plus `title_jeweller_schemes` and `tools_desc_jeweller_schemes`, are new in `hi`, `gu`, `mr`, `bn`, `pa` and `ar` and need native-speaker review. Please check these first:

| Concept | String Key(s) | Locale | Review Question / Note |
| :--- | :--- | :--- | :--- |
| Scheme | `title_jeweller_schemes`, `schemes_tab_schemes` | `mr`, `ar` | `mr` uses `योजना` while `hi`/`gu`/`bn`/`pa` transliterate "scheme"; `ar` uses `خطط الادخار` (savings plans). Confirm these match what jewellers call them. |
| Instalment | `schemes_instalment_fmt`, `schemes_progress_fmt` | all | `किस्त`, `હપ્તો`, `हप्ता`, `কিস্তি`, `ਕਿਸ਼ਤ`, `القسط`. |
| Maturity | `schemes_matures_on`, `schemes_expected_*` | all | Formal banking terms such as `परिपक्वता`; confirm they are familiar to retail buyers. |
| Making charge | `schemes_making_*`, `schemes_row_making` | `gu`, `mr`, `bn`, `pa` | Short forms (`ઘડામણ`, `मजुरी`, `মজুরি`, `ਘੜਾਈ`) are used without the "making charge" gloss from `making_charges`. |
| Gendered phrasing | `schemes_start_tracking_btn`, `schemes_joined_label` | `hi`, `gu`, `mr`, `pa` | Uses slash forms such as `जुड़ गया/गई`; suggest a neutral alternative if one reads better. |
| Overdue count | `schemes_overdue_plurals` | `ar` | All 6 CLDR forms are present; check the `few` and `many` forms and the badge width. |
| Save cash and buy once | `schemes_col_cash`, `schemes_option_cash`, `schemes_result_*` | all | The main comparison. Must read as keeping money in a bank, then buying the jewellery in one purchase. |
| Exchange GST | `schemes_exchange_gst_*`, `schemes_row_gst` | all | GST charged when old gold is swapped for jewellery. The hint must clearly say "only on the price difference". |
| Legal text | `schemes_disclaimer`, `schemes_assumptions` | all | "Not financial advice", the GST wording and the deposit insurance warning must keep their exact meaning. |

## 7. Amounts in words (added December 2026, not yet reviewed)

| Concept | String Key(s) | Locale | Review Question / Note |
| :--- | :--- | :--- | :--- |
| Lakh and crore | `amount_words_lakh_fmt`, `amount_words_crore_fmt` | `ar` | Never shown: Arabic uses `ألف` and `مليون` for every currency, including ₹. The strings exist only because every key needs a translation. |
| Million | `amount_words_million_fmt` | `mr` | `दशलक्ष` is used; confirm it reads better than `मिलियन`. |
| Per month | `amount_words_per_month_fmt` | all | Word order differs: `gu`, `mr`, `bn` and `pa` put "per month" first. |
| Instalment limits | `schemes_monthly_too_high`, `schemes_monthly_too_low_fmt` | all | Friendly wording, not an error code. |
| Sample item | `shagun_sample_gold_chain` | all | "Gold Chain" in the Shagun Vault sample plan. |
| Quick-add amounts | `pvd_chip_plus_10k_inr`, `pvd_chip_plus_50k_inr`, `pvd_chip_plus_1l_inr` | `ar` | Uses `ألف` (10, 50 and 100 thousand), never lakh. |
