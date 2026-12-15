# AI_CONTEXT.md — Полный контекст проекта MiniClicker

## 1. Суть проекта и ограничения
- **Название:** MiniClicker (Android-автокликер на Kotlin без сторонних библиотек для минимального веса APK — цель < 1–5 МБ).
- **Среда разработки:** У пользователя слабый ПК (чаты с ИИ могут падать от длинных ответов — **отвечай максимально кратко, по делу и без воды**). Сборка происходит исключительно в облаке через **GitHub Actions** (без локальной Android Studio).
- **Пакет:** `com.example.miniclicker`
- **Сборка:** AGP `8.2.2`, Kotlin `1.9.22`, Gradle `8.5`, Java `17`.

## 2. Критически важные особенности (НЕ СЛОМАТЬ!)
1. **Хак с XML в GitHub Actions:** В репозитории в `AndroidManifest.xml` и `accessibility_config.xml` прописан урезанный `xmlns:android="http://android.com"`. Во время сборки шаг `Generate XML` в `.github/workflows/build.yml` перезаписывает оба файла из `base64` с нормальным `http://android.com`. **Если меняешь манифест или конфиг accessibility — обязательно обновляй base64 в `build.yml`!**
2. **Чистый Android SDK (Zero dependencies):** Весь UI (главный экран, плавающая панель, круглые маркеры, диалоги, черный экран) создаётся программно в Kotlin через `WindowManager`, `LinearLayout`, `Button`, `TextView`, `AlertDialog` без XML-разметок и Jetpack Compose/Material, чтобы APK весил копейки.

## 3. Архитектура и структура файлов
- `settings.gradle.kts` — настройки репозиториев и модуль `:app`.
- `build.gradle.kts` — корневые плагины AGP и Kotlin.
- `app/build.gradle.kts` — конфиг модуля `:app` (нужно проверить/обновить при изменениях SDK).
- `.github/workflows/build.yml` — CI/CD пайплайн: декодирует XML из base64 -> ставит JDK 17 и Gradle 8.5 -> запускает `gradle assembleDebug` -> выгружает `app/build/outputs/apk/debug/app-debug.apk` в артефакт `MiniClicker-APK`.
- `app/src/main/AndroidManifest.xml` — разрешение `SYSTEM_ALERT_WINDOW`, `MainActivity` (Launcher) и `ClickerService` (`BIND_ACCESSIBILITY_SERVICE`).
- `app/src/main/res/xml/accessibility_config.xml` — конфиг AccessibilityService (`canPerformGestures="true"`, `canRequestFilterKeyEvents="true"`).
- `app/src/main/res/values/strings.xml` — имя приложения `MiniClicker`.
- `app/src/main/java/com/example/miniclicker/`:
 - `MainActivity.kt` — экран выдачи 2 разрешений (`SYSTEM_ALERT_WINDOW` и `ACCESSIBILITY_SETTINGS`) и кнопка `toggleFloatingPanel()`.
 - `ClickerService.kt` — ядро автокликера (`AccessibilityService`). Держит плавающую панель (`▶/⏸`, `➕` клик, `〰️` свайп, `➖` удалить, `🌙` черный экран, `✖` закрыть), крутит цикл `Handler` с джиттером задержки `±100 мс`, слушает `ACTION_SCREEN_OFF` и аппаратную кнопку `KEYCODE_VOLUME_DOWN` для экстренной остановки.
 - `ActionNode.kt` — `data class` точки действия (`isSwipe`, `delayMs` по умолчанию 2000, `swipeDurationMs` по умолчанию 300, `startView`/`startParams`, `endView`/`endParams`).
 - `NodeManager.kt` — создание/удаление круглых маркеров (`#CC00A8FF` для старта/клика, `#CCFF5500` для конца свайпа), переключение `FLAG_NOT_TOUCHABLE` во время работы кликов.
 - `OverlayHelper.kt` — фабрика кнопок панели, круглых `TextView`, `WindowManager.LayoutParams` (`TYPE_APPLICATION_OVERLAY`), логика перетаскивания (`makeViewDraggable`) и диалог настройки задержки/длительности свайпа (`showNodeConfigDialog`).
 - `GestureExecutor.kt` — выполнение жестов через `dispatchGesture` с рандомизацией координат `±4 px` и длительности свайпа `±20 мс` (или `25..55 мс` для клика).
 - `BlackScreenManager.kt` — полноэкранный черный оверлей (`screenBrightness = 0.01f`, поверх вырезов экрана `SHORT_EDGES`), скрывающий панель и маркеры во время фарминга.

## 4. Текущий статус и задачи
- Базовый рабочий прототип собран: клики, свайпы, рандомизация, плавающая панель, черный экран и стоп по кнопке громкости вниз.
- **Инструкция для ИИ:** Когда пользователь просит доработать функционал, пиши только измененные/новые файлы целиком (чтобы пользователь мог легко скопировать их в GitHub) и обновляй этот `AI_CONTEXT.md` при изменении структуры.
еще нашли14файл ща его кину
