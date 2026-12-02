# NOTES — Naqshai Hisobho (Fehrist)

## Что это за проект
- Офлайн-справочник планов счетов Таджикистана для Android: кредитные организации (НБТ), исламские
  кредитные организации (НБТ), предприятия (Минфин, распоряжение №41), бюджетные учреждения (Минфин, приказ №173).
  Интерфейс и данные на трех языках: таджикский (по умолчанию), русский, английский. Без интернета, без аккаунтов, без рекламы.
- Название в Play: **Naqshai Hisobho**, applicationId `tj.fehrist.hisobho`, namespace/пакет кода `com.note.fehrist`.
- Стек: Kotlin 2.3.21, Jetpack Compose (BOM 2026.11.01, Material3), Navigation Compose, DataStore Preferences,
  org.json. AGP 9.5.3 (встроенный Kotlin), Gradle 9.6.0, compileSdk 37.2, targetSdk 36, minSdk 24.
  БД нет: данные — `app/src/main/assets/accounts.json`. Скрипты подготовки данных — Python 3 (`tools/`).

## Как запустить
```sh
export JAVA_HOME=$(ls -d /var/lib/flatpak/app/com.google.AndroidStudio/x86_64/stable/*/files/extra/jbr | head -1)
./gradlew :app:testDebugUnitTest          # unit-тесты + проверки качества данных (32 шт., все зеленые)
./gradlew :app:assembleDebug              # debug APK
./gradlew :app:assembleDebugAndroidTest   # только сборка UI-тестов
./gradlew :app:bundleRelease              # app/build/outputs/bundle/release/app-release.aab
./gradlew :app:lintRelease
python3 tools/check_data.py               # быстрая проверка accounts.json
```
- UI-тесты (`app/src/androidTest`) запускать **только из Android Studio** — CLI-эмулятор на этой машине падает (segfault).
- Переменных окружения нет, кроме `JAVA_HOME` (системный JDK 25 слишком новый; нужен JBR из Android Studio).
- Подпись release: файл `keystore.properties` (ключи `storeFile`, `storePassword`, `keyAlias`, `keyPassword`) +
  `keystore/fehrist-upload.jks`. Оба в `.gitignore`, пароли — у владельца проекта. Без файла собирается неподписанный бандл.

## Структура
- `app/src/main/java/com/note/fehrist/`
  - `MainActivity.kt` — **точка входа**: тема, язык (`LocalStrings`), размер шрифта.
  - `MainViewModel.kt` — состояние списка: поиск (debounce), избранное, раздел, недавние.
  - `AppSharer.kt` — «Поделиться приложением»: копирует установленный APK в cache, отдает через FileProvider (`${applicationId}.share`).
  - `data/Account.kt` — модели: `AppLanguage`, `AccountDomain` (CREDIT, ISLAMIC, BUSINESS, BUDGET), `Localized`, `Account`.
  - `data/AccountCatalog.kt` — парсинг JSON, иерархия, разделы, поиск с нормализацией (ё, ҳ, ҷ, қ, ғ, ӣ, ӯ).
  - `data/SettingsRepository.kt` — DataStore: язык, тема, размер текста, план, избранное, недавние, онбординг.
  - `ui/FehristApp.kt` — навигация (`list`, `account/{key}`, `settings`); на ширине ≥720dp — две панели (список + счет).
  - `ui/Strings.kt` — **все строки интерфейса** на TJ/RU/EN (не strings.xml); `APP_BRAND`.
  - `ui/list`, `ui/detail`, `ui/settings`, `ui/welcome` — экраны; `ui/theme/Theme.kt` — цвета (зеленый/золотой), масштаб шрифта.
  - `ui/AppIcons.kt` — 2 иконки вместо тяжелого material-icons-extended.
- `app/src/main/assets/accounts.json` — данные, одна запись на строку: `number`, `domain`, `name{tj,ru,en}`, `desc{tj,ru,en}`, `parent`.
- `app/src/test` — `AccountCatalogTest`, `StringsTest`, `DataQualityTest` (форматы номеров, переводы, опечатки, смешанные алфавиты, полнота планов).
- `app/src/androidTest` — `AppFlowTest`, `WelcomeTest`, `ScreenSizesTest` (320×568 + шрифт ×2, планшет 1280×800, альбомная).
- `tools/` — импорт/чистка данных: `import_nbt.py`, `import_islamic.py`, `import_minfin.py`, `import_business.py`,
  `import_business_guidance.py`, `fix_text.py`, `normalize_names.py`, `accounts_io.py` (общий load/save, порядок записей), `check_data.py`.
- `tools/source/nbt`, `tools/source/moliya` — скачанные первоисточники (PDF + txt) и парсеры к ним.
- `docs/PUBLISHING.md` — пошаговая публикация в Google Play; `docs/play-store/` — тексты листинга (ru/en/tg), privacy policy, баннер.
- `README.md` — источники данных и формат.

## Текущее состояние
Сделано и работает (проверено сборкой и unit-тестами 2026-12-01):
- Полный редизайн на Compose, онбординг с выбором языка, поиск, избранное, недавние, разделы, крупный шрифт, темная тема.
- Данные: credit 858 (названия и описания TJ/RU — официальные НБТ), islamic 2647 (только названия), business 255
  (официальные названия TJ/RU; описания TJ/RU у 92 счетов из методических указаний №41), budget 1274 (TJ — официальные №173).
- Счета для самого НБТ не добавлены (по требованию владельца).
- Поделиться APK офлайн (Bluetooth/Quick Share), адаптив для планшетов, подписанный AAB ~4.4 МБ, lint — только OldTargetApi/NewerVersionAvailable.

Не проверено / недоделано:
- [НЕ ПРОВЕРЕНО] UI-тесты (`ScreenSizesTest`, `AppFlowTest`, `WelcomeTest`) после последних изменений — не запускались.
- [НЕ ПРОВЕРЕНО] Внешний вид двухпанельного режима, длинных описаний предприятий и отправки APK на реальном устройстве.
- Нет скриншотов для Play: папка `docs/play-store/screenshots/`, упомянутая в PUBLISHING.md, не создана.
- Приложение еще не загружено в Play Console.

Известные ограничения:
- Бюджетный план: Минфин публикует только TJ, поэтому RU/EN — переводы. Исламский план — только названия, без описаний.
- Описания предприятий: таблицы проводок не перенесены (в PDF колонки съехали); английского официального текста нет —
  в EN-режиме показывается русский с пометкой; TJ и RU версии у Минфина местами различаются по содержанию.
- EN-тексты — переводы; [НЕ ПРОВЕРЕНО] насколько EN кредитного плана совпадает с английским PDF НБТ (`tools/source/nbt/plan_sch_en.pdf`).

## Принятые решения
- **Новый applicationId `tj.fehrist.hisobho`**: старый аккаунт Play с `com.note.fehrist` утерян, перенос невозможен без владельца.
  Менять id после первой загрузки нельзя.
- **Только официальные тексты**: владелец явно потребовал сверку с nbt.tj / moliya.tj, а не сгенерированный текст.
  Мои стилистические переформулировки откатывались. Правятся лишь опечатки, старая кодировка шрифта и смешанные алфавиты.
- **Исламский и бизнес-планы — отдельные домены** с явным `parent` и порядком как в документе (не смешиваются с обычными счетами).
  Разделы без номера хранятся как диапазон (`10100–10930`, `109289–109577`).
- **Бандл без split-APK** (`bundle { density/language/abi enableSplit = false }`) — иначе отправленный другу APK будет неполным.
- **Строки в `Strings.kt`, а не в ресурсах** — язык переключается внутри приложения независимо от системы.
- В русском тексте №41 счет итогов назван 77000 — заменено на 70000, как в самом плане.
- Отказались: `curl -k` для moliya.tj (запрещено) → используется официальный промежуточный сертификат GlobalSign;
  CLI-эмулятор (падает) → UI-тесты только в Android Studio; material-icons-extended (слишком тяжелый) → `AppIcons.kt`.

## Подводные камни
- Проект **не git-репозиторий** — истории изменений нет, бэкап делать вручную.
- Gradle нужен JBR из Android Studio (flatpak), иначе ошибки с Java 25.
- compileSdk задан как `release(37) { minorApiLevel = 2 }` — этого требуют зависимости.
- Unit-тесты читают `accounts.json`; он объявлен входом задачи `Test`, чтобы не брался кэш.
- Записывать `accounts.json` только через `tools/accounts_io.py` (сортировка: credit, budget, islamic, business; islamic/business — в порядке документа).
- Ключ описания в JSON — `desc`, а не `description`.
- moliya.tj не отдает промежуточный сертификат: скачать http://secure.globalsign.com/cacert/gsgccr46alphasslca2025.crt,
  склеить с системным бандлом и использовать `curl --cacert`. Не использовать `-k`.
- `fix_text.fix('tj', ...)` заменяет ц→ҳ и т.п. (для старой кодировки) — **не применять к уже правильному Unicode-тексту** Минфина.
- В таджикском тексте тест запрещает буквы щ/ы/ь/ц (кроме русских терминов в скобках).
- `tools/source/temp_script.py`, `temp_accounts.txt` — [НЕ ПРОВЕРЕНО] похоже, остатки старых версий, не используются.

## Следующие шаги
1. Запустить в Android Studio `ScreenSizesTest`, `AppFlowTest`, `WelcomeTest`; проверить вручную планшет и отправку APK по Bluetooth.
2. Сделать скриншоты (телефон, при желании планшет) в `docs/play-store/screenshots/`.
3. Опубликовать privacy policy, создать аккаунт разработчика, закрытое тестирование 12 человек × 14 дней (см. `docs/PUBLISHING.md`).
4. Перед каждой загрузкой увеличивать `versionCode` (сейчас 10) и `versionName` (сейчас 7.0).
5. По желанию: описания для исламского плана (если НБТ опубликует), EN-перевод описаний предприятий, обновление targetSdk при новых требованиях Play.
