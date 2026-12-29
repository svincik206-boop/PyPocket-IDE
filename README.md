# PyPocket IDE (Android • Kotlin + Jetpack Compose + Chaquopy)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
[![Android](https://img.shields.io/badge/Android-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)

Повноцінний мобільний редактор `IDE` для **Python 3.10–3.15** на нативному Android (`com.pypocket.ide`).

## Що нового у v1.1.0

- **16 тем оформлення** (12 темних + 4 світлі) із фільтром у налаштуваннях:
  - *Темні:* Catppuccin Mocha, Catppuccin Macchiato, One Dark, Dracula, Tokyo Night, Nord, Gruvbox Dark, Monokai Pro, GitHub Dark, Solarized Dark, Rosé Pine, Ayu Dark.
  - *Світлі:* Catppuccin Latte, Gruvbox Light, GitHub Light, Solarized Light.
- **Розумний Backspace для відступів:** після авто-відступу (наприклад, після `:`) натискання Backspace стирає весь рівень відступу (2 або 4 пробіли до попередньої межі табуляції), а не по одному пробілу.
- **Менеджер версій інтерпретатора Python (3.10–3.15):**
  - Окремі Chaquopy flavor-збірки (`py310`, `py311`, `py312`, `py313`, `py314`, `py315`) зі спільним `applicationId` — перемикання версії оновлює додаток **поверх зі збереженням усіх проєктів і налаштувань**.
  - Встановлення прямо з **Налаштувань** (із GitHub Releases, прямого URL або локального APK-файлу).
  - У **GitHub Actions** можна вручну зібрати будь-яку версію Python (`workflow_dispatch`) або створити тег `v*`, щоб автоматично опублікувати APK для всіх стабільних версій у **Releases**.

## Основні можливості

- **Інтерпретатор Python 3.10–3.15 (Chaquopy 17.2.0)**:
  - Потоковий вивід `stdout` / `stderr` у реальному часі.
  - Інтерактивний **`input()`** прямо у консолі.
  - Переривання нескінченних циклів через `KeyboardInterrupt` (`PyThreadState_SetAsyncExc`).
  - Автоматичне перезавантаження змінених локальних модулів проєкту у будь-який момент.
  - Клікабельні переходи до рядка помилки прямо з traceback.
- **Інтерактивний REPL**:
  - Сесія на базі `code.InteractiveConsole` зі збереженням змінних між командами.
  - Підтримка багаторядкових блоків (`>>>` / `...`), історія команд (`↑` / `↓`), швидкі сніпети та скидання ядра.
- **Менеджер пакетів PyPI**:
  - Пошук та встановлення pure-Python wheel-пакетів (`*-none-any.whl`) з PyPI напряму на пристрій із розв'язанням залежностей.
  - Попередження та підказка для пакетів із нативним C/Rust кодом (`chaquopy.defaultConfig.pip`).
  - Перелік встановлених і системних пакетів, видалення користувацьких пакетів.
- **Мобільний редактор коду**:
  - Багато вкладок (tabs) з індикатором незбережених змін (`•`).
  - Підсвітка синтаксису `Python`, `JSON` та `Markdown`.
  - Номери рядків, підсвітка поточного рядка та рядка помилки.
  - Розумні відступи після `:`, розумний Backspace по рівню відступу, `Tab`, dedent (`⇤`), коментування рядка (`#/`).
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
  - 16 тем оформлення (12 темних і 4 світлі) із фільтром за категоріями.
  - Розмір шрифту (11–24 sp) з живим прев’ю, розмір Tab (2/4), перенос рядків, автозбереження, інформація про Python runtime.

## Вимоги для збірки

- JDK **17** або **21**
- Android SDK **35** (`compileSdk = 35`, `minSdk = 24`)
- Python потрібної версії на машині збірки (наприклад, Python **3.12** для `py312`, **3.13** для `py313`)
- Gradle **8.8** (або Android Studio)

## Збірка

```bash
cd PyPocketIDE
gradle testPy312DebugUnitTest assemblePy312Debug
```

Інші версії Python (за наявності відповідного `python3.xx` у системі):
```bash
gradle assemblePy311Debug
gradle assemblePy313Debug
gradle assemblePy314Debug
```

Готовий APK створюється у:
`app/build/outputs/apk/py312/debug/app-py312-debug.apk`

> **Примітка про нативні пакети (numpy, pandas, scipy тощо):**
> На мобільному пристрої менеджер пакетів встановлює будь-які pure-Python `.whl` пакети з PyPI. Для пакетів із C/C++/Rust розширеннями додайте їх у блок `chaquopy.defaultConfig.pip` у файлі `app/build.gradle.kts`, наприклад:
> ```kotlin
> pip {
>     install("numpy")
>     install("requests")
> }
> ```

## Подяки

Проєкт створено за допомогою **Gemini** (Google Antigravity).

