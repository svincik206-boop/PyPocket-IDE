# PyPocket IDE (Android • Kotlin + Jetpack Compose + Chaquopy)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
[![Android](https://img.shields.io/badge/Android-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)

Повноцінний мобільний редактор `IDE` для **Python 3.12** на нативному Android (`com.pypocket.ide`).

## Основні можливості

- **Новітній інтерпретатор Python 3.12 (Chaquopy 17.2.0)**:
  - Потоковий вивід `stdout` / `stderr` у реальному часі.
  - Інтерактивний **`input()`** прямо у консолі.
  - Переривання нескінченних циклів через `KeyboardInterrupt` (`PyThreadState_SetAsyncExc`).
  - Автоматичне перезавантаження змінених локальних модулів проєкту у будь який `момент`.
  - Клікабельні переходи до рядка помилки прямо з traceback.
- **Інтерактивний REPL**:
  - Сесія на базі `code.InteractiveConsole` зі збереженням змінних між командами.
  - Підтримка багаторядкових блоків (`>>>` / `...`), історія команд (`↑` / `↓`), швидких сніпетів та скидання ядра.
- **Менеджер пакетів PyPI**:
  - Пошук та встановлення pure-Python wheel-пакетів (`*-none-any.whl`) з PyPI напряму на пристрій із розв'язанням залежностей.
  - Попередження та підказка для пакетів із нативним C/Rust кодом (`chaquopy.defaultConfig.pip`).
  - Перелік встановлених і системних пакетів, видалення користувацьких пакетів.
- **Мобільний редактор коду**:
  - Багато вкладок (tabs) з індикатором незбережених змін (`•`).
  - Підсвітка синтаксису `Python`, `JSON` та `Markdown`
  - Номери рядків, підсвітка поточного рядка та рядка помилки.
  - Розумні відступи після `:`, `Tab`, dedent (`⇤`), коментування рядка (`#/`).
  - **Undo / Redo** для кожної вкладки.
  - **Пошук та заміна** (чутливість до регістру, RegEx, перехід між збігами, `Replace` / `Replace All`).
  - **Автодоповнення**: ключові слова, built-ins, модулі stdlib, сніпети, символи з усіх файлів проєкту та жива інтроспекція після крапки (`math.`).
  - Мобільна панель спецсимволів (`Tab`, `:`, `()`, `[]`, `{}`, `=`, `""`, `''`, `_`, `#` тощо).
- **Файловий менеджер проєктів**:
  - Кілька проєктів, дерево файлів, створення файлів і папок, перейменування, дублювання, видалення, фільтрація.
  - Імпорт та експорт окремих файлів (Android Storage Access Framework).
  - Експорт і безпечний імпорт цілих проєктів у **ZIP** (із захистом від Zip Slip).
  - Кнопка «Поділитися кодом».
- **Теми та налаштування**:
  - 4 теми оформлення: **Catppuccin Mocha**, **One Dark**, **Dracula**, **Solarized Light**.
  - Розмір шрифту (11–24 sp) з живим прев’ю, розмір Tab (2/4), перенос рядків, автозбереження, інформація про Python runtime.

## Вимоги для збірки

- JDK **17** або **21**
- Android SDK **35** (`compileSdk = 35`, `minSdk = 24`)
- Python **3.12** на машині збірки (для Chaquopy)
- Gradle **8.8** (або Android Studio)

## Збірка

```bash
cd PyPocketIDE
gradle testDebugUnitTest
gradle assembleDebug
```

Готовий APK створюється у:
`app/build/outputs/apk/debug/app-debug.apk`

> **Примітка про нативні пакети (numpy, pandas, scipy тощо):**
> На мобільному пристрої менеджер пакетів встановлює будь-які pure-Python `.whl` пакети з PyPI. Для пакетів із C/C++/Rust розширеннями додайте їх у блок `chaquopy.defaultConfig.pip` у файлі `app/build.gradle.kts`, наприклад:
> ```kotlin
> pip {
>     install("numpy")
>     install("requests")
> }
> ```
