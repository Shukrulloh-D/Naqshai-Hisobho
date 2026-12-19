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
./gradlew :app:testDebugUnitTest          # unit-тесты + проверки качества данных (32 шт., все зеленые)
./gradlew :app:assembleDebug              # debug APK
./gradlew :app:assembleDebugAndroidTest   # только сборка UI-тестов
./gradlew :app:bundleRelease              # app/build/outputs/bundle/release/app-release.aab
./gradlew :app:lintRelease
python3 tools/check_data.py               # быстрая проверка accounts.json
```
- UI-тесты (`app/src/androidTest`) запускать **только из Android Studio** — CLI-эмулятор на этой машине падает (segfault).
- Переменных окружения нет. Gradle 9.6 работает на системном JDK 25 (проверено 2026-12-16); JBR Android Studio
  (`~/.local/share/android-studio/jbr`) — тоже Java 25.
- Подпись release: файл `keystore.properties` (ключи `storeFile`, `storePassword`, `keyAlias`, `keyPassword`) +
  `keystore/fehrist-upload.jks`. Оба в `.gitignore`, пароли — у владельца проекта. Без файла собирается неподписанный бандл.

## Структура
- `app/src/main/java/com/note/fehrist/`
  - `MainActivity.kt` — **точка входа**: тема, язык (`LocalStrings`), размер шрифта.
  - `MainViewModel.kt` — состояние списка: поиск (debounce), избранное, раздел, недавние.
  - `quiz/` — тест (порт `src/features/quiz` из веб-версии, те же правила): `Quiz.kt` — генерация вопросов, уровни,
    50/50, рекорды; `QuizViewModel.kt` — ход теста (настройка → вопросы → итог); `QuizScreen.kt` — экраны.
    Рекорды и последние настройки — в DataStore (`quiz_best`, `quiz_last`, ключ рекорда как на вебе).
    - `data/Account.kt` — модели: `AppLanguage`, `AccountDomain` (CREDIT, ISLAMIC, BUSINESS, BUDGET), `Localized`, `Account`.
  - `data/AccountCatalog.kt` — парсинг JSON, иерархия, разделы, поиск с нормализацией (ё, ҳ, ҷ, қ, ғ, ӣ, ӯ).
  - `data/SettingsRepository.kt` — DataStore: язык, тема, размер текста, план, избранное, недавние, онбординг, рекорды теста.
  - `ui/FehristApp.kt` — навигация (`list`, `account/{key}`, `settings`, `quiz`); на ширине ≥720dp — две панели (список + счет).
  - `ui/Strings.kt` — **все строки интерфейса** на TJ/RU/EN (не strings.xml); `APP_BRAND`.
  - `ui/list`, `ui/detail`, `ui/settings`, `ui/welcome` — экраны; `ui/theme/Theme.kt` — цвета (зеленый/золотой), масштаб шрифта.
  - `ui/AppIcons.kt` — 2 иконки вместо тяжелого material-icons-extended.
- `app/src/main/assets/accounts.json` — данные, одна запись на строку: `number`, `domain`, `name{tj,ru,en}`, `desc{tj,ru,en}`, `parent`.
- `app/src/test` — `AccountCatalogTest`, `StringsTest`, `DataQualityTest` (форматы номеров, переводы, опечатки, смешанные алфавиты, полнота планов), `QuizTest`.
- `app/src/androidTest` — `AppFlowTest` (в т.ч. прохождение теста), `WelcomeTest`, `ScreenSizesTest` (320×568 + шрифт ×2, планшет 1280×800, альбомная).
- `tools/` — импорт/чистка данных: `import_nbt.py`, `import_islamic.py`, `import_minfin.py`, `import_business.py`,
  `import_business_guidance.py`, `fix_text.py`, `normalize_names.py`, `accounts_io.py` (общий load/save, порядок записей), `check_data.py`.
- `tools/source/nbt`, `tools/source/moliya` — скачанные первоисточники (PDF + txt) и парсеры к ним.
- `docs/PUBLISHING.md` — пошаговая публикация в Google Play; `docs/play-store/` — тексты листинга (ru/en/tg), privacy policy, баннер.
- `README.md` — источники данных и формат.

## Текущее состояние
Обновлено 2026-12-19.

Шапка списка (2026-12-19, ветка `claude/header-quiz`): кнопка «Тест» — тональная «таблетка» с иконкой шапочки
(`AppIcons.School`), как на вебе. [НЕ ПРОВЕРЕНО] сборка. versionCode не менялся (12): если 12 уже загружен в Play — поднять до 13.

Версия 7.2 (2026-12-19, ветка `claude/v7.1`, не слита; versionCode 12 — 11 уже загружен в Play):
- Тест «Проверка знаний» как в веб-версии: кнопка «Тест» в верхней панели списка → 4 шага настройки (план и раздел,
  вид вопроса, сложность, количество), вопросы с 4 вариантами, подсказка 50/50, объяснение после ответа, «Открыть счет»,
  итог с процентом и временем, разбор, «Повторить ошибки», рекорды по настройкам.
- «Поделиться приложением» убрано полностью (кнопки, `AppSharer.kt`, FileProvider, `share_paths.xml`, строки).
- В настройках — ссылка «Политика конфиденциальности». versionCode 12 / 7.2.
- `docs/play-store/privacy-policy.html`: добавлено «результаты теста хранятся на устройстве», дата 19.12.2026.
  [НЕ СДЕЛАНО] скопировать в репозиторий `Shukrulloh-D/fehrist-privacy` (index.html) — из сессии Claude push туда запрещен.
- `StringsTest` теперь проверяет и строки-функции с enum/двумя аргументами (раньше `sourceName` из PR #3 ронял тест).
- [НЕ ПРОВЕРЕНО] Ничего не собиралось: в сессии Claude нет доступа к Google Maven/Gradle. Нужно собрать и прогнать
  unit- и UI-тесты в Android Studio.

Слияние (2026-12-16): ветка `claude/project-thread-326kr8` (PR #3) слита в main локально — в настройках добавлены
ссылки на официальные источники (nbt.tj, moliya.tj) и отказ от гос. статуса (Google Play: Misleading Claims);
версия поднята до 11 (7.1). [НЕ ПРОВЕРЕНО] сборка и тесты после слияния не запускались; main еще не запушен.

Веб-версия (2026-12-16): отдельный репозиторий `Shukrulloh-D/naqshai-hisobho-web` (`~/naqshai-hisobho-web`), Next.js.
- Данные не копирует в git: при сборке скачивает `app/src/main/assets/accounts.json` из этого репозитория (ветка main).
- Публикуется на Vercel: https://naqshai-hisobho-web.vercel.app (пересборка при push в веб-репозиторий).
  После push изменений `accounts.json` здесь `.github/workflows/redeploy-web.yml` дергает Vercel Deploy Hook
  (секрет `VERCEL_DEPLOY_HOOK` в этом репозитории). [НЕ ПРОВЕРЕНО] — пока секрет не задан, workflow падает.
- В веб-версии есть режим «Тест» (`/quiz`); в Android-приложении его нет.

Данные (2026-12-16): исправлено 189 опечаток в таджикских текстах (68 счетов, из них 19 названий), в т.ч.
credit 90000 «Ҳисобҳои ғайритавозунӣ». Классы: «к»/«й» вместо «ӣ» (старый шрифт), х/к/г/ч вместо ҳ/қ/ғ/ҷ, лишние/
переставленные буквы; «беъэтимод» → «беэътимод» (29 мест в описаниях №41). Проверено: check_data.py, 32 unit-теста.
Не тронуто: «тағйир…» (верно), «нахи пахта», «ХХХ»/«х» в проводках, «тарх карда» (business:11500, смысл не ясен).
RU/EN тексты на опечатки подробно не проверялись.

Публикация (аккаунт разработчика — владелец Shukrulloh, fehristi.dev@gmail.com, developer name «Fehristi hisobho»):
- Аккаунт Play Console создан, личность и устройство подтверждены, trader status — non-trader.
- Приложение создано в Play Console: Naqshai Hisobho, `tj.fehrist.hisobho`. Все анкеты App content заполнены
  (без рекламы, без входа, Data safety — данные не собираются, 18+, IARC — Reference/Educational, финансовых функций нет).
- Store listing только на русском (таджикского в Play нет; English можно добавить из `docs/play-store/listing-en.md`).
  Скриншоты (телефон + планшет 7"/10") загружены, ассеты помечены как отредактированные ИИ.
- Privacy policy опубликована: https://shukrulloh-d.github.io/fehrist-privacy/ (репо `Shukrulloh-D/fehrist-privacy`),
  копия — `docs/play-store/privacy-policy.html`.
- Новый upload key создан 2026-12-12 (CN=Shukrulloh Andalibzoda, SHA1 D8:AE:81:35:...:C5:B0), Play App Signing включен.
  Старый ключ (CN=magadan, O=WGrimmer) утерян; бандл с ним переименован в `app/release/OLD-KEY-do-not-upload.aab`.
- Версия 10 (7.0) загружена в Closed testing (Alpha) 2026-12-12, затем версия 11 (7.1, ссылки на источники из PR #3).
  Тестеры — Google-группа `testimgoogleplay@googlegroups.com` (взаимное тестирование через Telegram), все страны.
- Automatic protection включена. «Поделиться APK» убрано в 7.1.
- Код перенесен в репозиторий `Shukrulloh-D/Naqshai-Hisobho`.

Приложение (проверено сборкой и unit-тестами 2026-12-01):
- Полный редизайн на Compose, онбординг с выбором языка, поиск, избранное, недавние, разделы, крупный шрифт, темная тема.
- Данные: credit 858 (названия и описания TJ/RU — официальные НБТ), islamic 2647 (только названия), business 255
  (официальные названия TJ/RU; описания TJ/RU у 92 счетов из методических указаний №41), budget 1274 (TJ — официальные №173).
- Счета для самого НБТ не добавлены (по требованию владельца).
- Адаптив для планшетов, подписанный AAB, R8 включен (minify + shrinkResources).

Не проверено / недоделано:
- [НЕ ПРОВЕРЕНО] UI-тесты (`ScreenSizesTest`, `AppFlowTest`, `WelcomeTest`) и экран теста на маленьком экране — не запускались.
- [НЕ ПРОВЕРЕНО] Внешний вид двухпанельного режима и длинных описаний предприятий на реальном устройстве.
- Скриншоты для Play лежат у владельца, в репозиторий (`docs/play-store/screenshots/`) не добавлены.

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
- **Бандл без split-APK** (`bundle { density/language/abi enableSplit = false }`) — было нужно для отправки APK; после 7.1
  APK не отправляется, splits можно включить (меньше размер загрузки), но пока не меняли.
- **«Поделиться приложением» убрано** (7.1): с Automatic protection копия APK не из Play может не запуститься; владелец решил убрать.
- **Тест — порт веб-версии**: те же правила генерации и ключи рекордов. Приложение и веб могут отличаться в мелочах
  (в вебе есть экспорт в Excel/CSV и горячие клавиши, в приложении — нет).
- **Строки в `Strings.kt`, а не в ресурсах** — язык переключается внутри приложения независимо от системы.
- В русском тексте №41 счет итогов назван 77000 — заменено на 70000, как в самом плане.
- Отказались: `curl -k` для moliya.tj (запрещено) → используется официальный промежуточный сертификат GlobalSign;
  CLI-эмулятор (падает) → UI-тесты только в Android Studio; material-icons-extended (слишком тяжелый) → `AppIcons.kt`.

## Подводные камни
- Репозиторий: `Shukrulloh-D/Naqshai-Hisobho`. Ключ подписи и `keystore.properties` в git не хранятся — копии у владельца.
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
0. Собрать ветку `claude/v7.1` (`testDebugUnitTest`, `assembleDebug`), исправить ошибки компиляции, если будут; прогнать
   UI-тесты в Android Studio; проверить на телефоне тест и ссылку на privacy policy. Слить в main, `bundleRelease`,
   загрузить AAB 12 (7.2) в Closed testing. Скопировать `docs/play-store/privacy-policy.html` в `fehrist-privacy`.
1. Дождаться одобрения закрытого теста → пост в Telegram-ветке взаимного тестирования, ссылка друзьям; набрать 12+ тестеров на 14 дней.
2. Версия 7.3 (versionCode 13): правки по отзывам тестеров. Каждая новая загрузка в Play — versionCode +1.
   Желательно 1–2 обновления за время теста.
3. Запустить в Android Studio `ScreenSizesTest`, `AppFlowTest`, `WelcomeTest`.
4. После 14 дней — Apply for production (только владелец аккаунта), затем Production release.
5. Идеи: после выхода теста — тег Test preparation в Play; экспорт плана в Excel/CSV (как в вебе).
   Уточнить у владельца «тарх карда» (business:11500); проверить опечатки в RU/EN текстах.
6. По желанию: описания для исламского плана (если НБТ опубликует), EN-перевод описаний предприятий, English store listing.
