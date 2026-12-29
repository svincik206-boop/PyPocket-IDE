# PyPocket IDE (Android • Kotlin + Jetpack Compose + Chaquopy)

Повноцінна мобільна IDE для **Python 3.10–3.15** на нативному Android (`com.pypocket.ide`).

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

- **Реальний інтерпретатор Python (Chaquopy 17.2.0)**: потоковий вивід `stdout`/`stderr`, інтерактивний `input()`, зупинка через `KeyboardInterrupt`, клікабельні переходи з traceback.
- **Інтерактивний REPL**: `code.InteractiveConsole` зі збереженням змінних, історією (`↑`/`↓`), багаторядковими блоками та скиданням сесії.
- **Менеджер пакетів PyPI**: встановлення та видалення pure-Python `.whl` пакетів із розв’язанням залежностей.
- **Мобільний редактор коду**: вкладки, підсвітка Python/JSON/Markdown, номери рядків, розумні відступи, розумний Backspace, Undo/Redo, пошук/заміна (RegEx), автодоповнення та панель спецсимволів.
- **Файловий менеджер**: кілька проєктів, CRUD, фільтр, SAF імпорт/експорт, безпечний ZIP експорт/імпорт (захист від Zip Slip), поділитися кодом.

## Вимоги для збірки

- JDK **17** або **21**
- Android SDK **35** (`compileSdk = 35`, `minSdk = 24`)
- Python потрібної версії на машині збірки (наприклад, Python **3.12** для `py312`, **3.13** для `py313`)
- Gradle **8.8**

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

APK створюється у:
`app/build/outputs/apk/py312/debug/app-py312-debug.apk`
