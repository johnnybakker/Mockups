# ATAK Form Review Plugin (Java + XML Resources)

Uitpakken in je Android/ATAK-pluginmodule (`app/` of `plugin/`), zodat `src/main/java/...` en `src/main/res/...` op de juiste plek landen.

## Inhoud
- `src/main/java/com/voorbeeld/atakplugin/ui/SignatureView.java`
- `src/main/java/com/voorbeeld/atakplugin/ui/FormReviewDropDownReceiver.java`
- `src/main/res/values/colors.xml`
- `src/main/res/values/strings.xml`
- `src/main/res/drawable/*.xml` (kaarten, invoervelden, selectors)
- `src/main/res/layout/form_review_dropdown.xml`
- `src/main/res/layout/item_spinner_dark.xml`

## Aandachtspunten
- Pas eventueel het package-naamwoord `com.voorbeeld.atakplugin` aan naar je eigen plugin-package.
- Registreer `FormReviewDropDownReceiver` met een `DocumentedIntentFilter(FormReviewDropDownReceiver.SHOW_FORM_REVIEW)`.
