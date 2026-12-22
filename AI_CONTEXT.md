# AI_CONTEXT.md — Полный контекст проекта MiniClicker

## 1. Суть проекта и ограничения
- **Название:** MiniClicker (Android-автокликер на Kotlin без сторонних библиотек для минимального веса APK — цель < 1–5 МБ).
- **Среда разработки:** У пользователя слабый ПК (чаты с ИИ могут падать от длинных ответов — **отвечай максимально кратко, по делу и без воды**). Сборка происходит исключительно в облаке через **GitHub Actions** (без локальной Android Studio).
- **Пакет:** `com.example.miniclicker`
- **Сборка:** AGP `8.2.2`, Kotlin `1.9.22`, Gradle `8.5`, Java `17`, `compileSdk = 34`, `minSdk = 26`, R8 (`isMinifyEnabled = true`, `isShrinkResources = true`).

## 2. Критически важные особенности (НЕ СЛОМАТЬ!)
1. **Хак с XML в GitHub Actions:** В репозитории в `AndroidManifest.xml` и `accessibility_config.xml` прописан урезанный `xmlns:android="http://android.com"`. Во время сборки шаг `Generate XML` в `.github/workflows/build.yml` перезаписывает оба файла из `base64` с нормальным `http://android.com`. **Если меняешь манифест или конфиг accessibility — обязательно обновляй base64 в `build.yml`!**
2. **Чистый Android SDK (Zero dependencies):** Весь UI (главный экран, плавающая панель, круглые маркеры, диалоги, затемнение экрана) создаётся программно в Kotlin через `WindowManager`, `LinearLayout`, `Button`, `TextView`, `SeekBar`, `AlertDialog` без XML-разметок и Jetpack Compose/Material.
3. **Тип оверлея (`TYPE_ACCESSIBILITY_OVERLAY`):** Все плавающие окна (панель, кружки, диалоги, слой яркости) используют `TYPE_ACCESSIBILITY_OVERLAY` + `FLAG_LAYOUT_IN_SCREEN` + `FLAG_LAYOUT_NO_LIMITS`. Это не даёт системе (MIUI, OneUI, ColorOS и др.) скрывать панель в меню недавних приложений («Закрыть все») и убирает прилипание кружков к диагоналям и вырезам экрана.

## 3. Архитектура и структура файлов
- `settings.gradle.kts` — настройки репозиториев и модуль `:app`.
- `build.gradle.kts` — корневые плагины AGP и Kotlin.
- `app/build.gradle.kts` — конфиг модуля `:app` (пустой `dependencies {}`, R8 включён в release: `isMinifyEnabled = true`, `isShrinkResources = true`, `proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))`).
- `.github/workflows/build.yml` — CI/CD пайплайн: декодирует XML из base64 -> ставит JDK 17 и Gradle 8.5 -> запускает `gradle assembleDebug` -> выгружает `app/build/outputs/apk/debug/app-debug.apk` в артефакт `MiniClicker-APK`.
- `app/src/main/AndroidManifest.xml` — разрешение `SYSTEM_ALERT_WINDOW`, `MainActivity` (Launcher) и `ClickerService` (`BIND_ACCESSIBILITY_SERVICE`).
- `app/src/main/res/xml/accessibility_config.xml` — конфиг AccessibilityService (`canPerformGestures="true"`, `canRequestFilterKeyEvents="true"`).
- `app/src/main/res/values/strings.xml` — имя приложения `MiniClicker`.
- `app/src/main/java/com/example/miniclicker/`:
  - `MainActivity.kt` — стартовый экран на темном фоне с 3 раздельными кнопками-карточками (`1. Разрешение поверх окон`, `2. Специальные возможности`, `3. Открыть / Скрыть панель`). Кнопка 3 требует только запущенный `ClickerService` (не проверяет `canDrawOverlays` — для `TYPE_ACCESSIBILITY_OVERLAY` не обязательно).
  - `ClickerService.kt` — ядро автокликера (`AccessibilityService`). Плавающая панель сверху вниз: `≡` (перетаскивание), `☀️` + `SeekBar` (яркость 0–100%), `▶/⏸` (старт/пауза), `➕` (+клик), `〰️` (+свайп), `➖` (удалить последнюю точку), `✖` (закрыть). Обрабатывает `ACTION_SCREEN_OFF` и кнопку `KEYCODE_VOLUME_DOWN` для экстренного стопа. `onInterrupt()` не сбрасывает цикл. **`savedDarkLevel` инициализирован в 100** (соответствует реальной яркости 100% — иначе ☀ на старте мгновенно гасит экран). **Цикл `loop` пере-постится каждые 200мс при пустом `nm.nodes`** — не «умирает» при удалении всех нод. **`removePanel()` проверяет `::nm.isInitialized`** перед `clearAll()`.
  - `ActionNode.kt` — `data class` точки действия: `isSwipe`, `delayMs` (по умолчанию 2000), `swipeDurationMs` (по умолчанию 300), `useJitter` (по умолчанию `true`), `radiusPx` (по умолчанию 23), `startView`/`startParams`, `endView`/`endParams`.
  - `NodeManager.kt` — создание/удаление круглых маркеров (`#CC00A8FF` для старта/клика, `#CCFF5500` для конца свайпа), переключение `FLAG_NOT_TOUCHABLE` с сохранением базовых флагов (`OverlayHelper.baseFlags`). **Начальный X конца свайпа ограничен `coerceAtLeast(defRad)`** — не уезжает за левый край на узких/повёрнутых экранах.
  - `OverlayHelper.kt` — фабрика кнопок панели, круглых `TextView` с динамическим радиусом, `WindowManager.LayoutParams` (`TYPE_ACCESSIBILITY_OVERLAY`), перетаскивание (`makeViewDraggable`) и контрастный темный диалог настройки цели (`showNodeConfigDialog`: задержка, чекбокс погрешности `±100 мс`, радиус зоны клика в px, длительность свайпа).
  - `GestureExecutor.kt` — выполнение жестов через `dispatchGesture` с равномерным распределением случайной точки внутри круга заданного `radiusPx`. Координаты берутся напрямую из `startParams.x/y` (не зависят от видимости `View`). **Длительность клика 55–75мс (или 60мс без джиттера)** — надёжнее чем 35мс на части прошивок.
  - `BlackScreenManager.kt` — регулятор яркости поверх экрана (`setBrightnessLevel(0..100)`): комбинирует системную яркость `screenBrightness` и полноэкранный прозрачный черный слой (`FLAG_NOT_TOUCHABLE`, поверх вырезов `SHORT_EDGES`), позволяя увести экран в абсолютный ноль без скрытия панели и остановки кликов.
  - `SwipeLineOverlay.kt` — слой стрелок между стартом и финишем свайпа (полупрозрачная линия + наконечник).

## 4. Текущий статус и правила для ИИ
- Стабильная сборка с поддержкой всех версий Android (8–15+) и кастомных оболочек.
- Исправлены: рассинхрон `savedDarkLevel` (init 100), «умирание» цикла при пустом списке нод, R8-конфиг (приведён в соответствие), `removePanel` guard, `MainActivity` без `canDrawOverlays`, длительность клика 60мс, `NodeManager` границы для endView.
- **Инструкция для ИИ:** Отвечай максимально кратко. Когда пользователь просит доработать функционал, пиши только измененные/новые файлы целиком и обновляй этот `AI_CONTEXT.md` при изменении структуры.
