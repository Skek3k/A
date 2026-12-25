
- **`NodeManager.kt`** — создание/удаление маркеров:
- `addNode(isSwipe: Boolean, isHold: Boolean = false, running: () -> Boolean)`.
- Цвета: клик — `#E60288D1` (синий), свайп — из `SWIPE_PALETTE` (8 цветов), **зажатие — `#E6FF9800` (оранжевый)**.
- Метки: клик — номер (`"$idx"`), свайп — `"1"` (старт) и `"2"` (финиш), **зажатие — `"H"`**.
- Для свайпа создаётся `endView`/`endParams` со смещением +150px по X (клампится `coerceAtMost(width - defRad*2).coerceAtLeast(defRad)`).
- `applyProportionalLayout()` — при повороте экрана пересчитывает позиции по `startRelX/Y`, `endRelX/Y`.
- `removeLast()` — при удалении свайпа уменьшает `swipeColorIndex` если > 0.
- `setTouchable(touch)` — переключает `FLAG_NOT_TOUCHABLE` через `baseFlags(touch)`.

- **`OverlayHelper.kt`** — фабрика UI:
- `SWIPE_PALETTE` — 8 цветов для свайпов.
- `overlayType() = TYPE_ACCESSIBILITY_OVERLAY`.
- `baseFlags(touchable)` — `FLAG_NOT_FOCUSABLE | FLAG_LAYOUT_IN_SCREEN | FLAG_LAYOUT_NO_LIMITS` + `FLAG_NOT_TOUCHABLE` если `!touchable`.
- `getViewSize`, `calcRelative`, `applyRelative`, `clampToScreen` — работа с относительными координатами.
- **`makePanelButton(ctx, label, marginH: Int = 0, onClick)`** — 46dp квадрат, `#3E3E46` фон, `#8A8A98` обводка, `marginH` для отступов между кнопками в ряду.
- `createCircleView`, `updateCircleRadius` — круглые маркеры с белой обводкой.
- `createOverlayParams(ix, iy)` — `WRAP_CONTENT`, `TYPE_ACCESSIBILITY_OVERLAY`.
- `makeViewDraggable(wm, touch, move, p, onMoved, click)` — драг + клик (порог сдвига 6px).
- `showNodeConfigDialog(ctx, wm, node, idx, onUpdated)` — диалог настройки узла:
  - Задержка (1–1 000 000 мс) — `delayMs`
  - Чекбокс «Погрешность задержки (±100 мс)» — `useJitter`
  - Радиус (10–300 px) — `radiusPx`
  - Если `isSwipe`: «Длительность свайпа (мс)» — `swipeDurationMs`
  - Если `isHold`: «Длительность зажатия (мс)» — `holdDurationMs`
  - Заголовок: «Настройка клика/свайпа/зажатия #idx»
- **`showCycleConfigDialog(ctx, currentInterval, currentUseGlobal, onSave: (Long, Boolean) -> Unit)`** — диалог настроек цикла:
  - «Интервал цикла (1 - 1000000 мс)» — `EditText`
  - Чекбокс «Общий интервал для всех действий» — `CheckBox`
  - Заголовок «Настройки цикла»
  - `onSave(interval, useGlobal)` вызывает `ClickerService.savePrefs()`

- **`GestureExecutor.kt`** — выполнение жестов:
- Точка старта: `startParams.x + startView.width/2 + rx` где `rx, ry` — случайное смещение в круге радиуса `radiusPx` (равномерно по диску через `sqrt(Random.nextDouble())`).
- **Три режима `dur`:**
  - `isHold` → `path.lineTo(sx + 1f, sy + 1f)`, `dur = holdDurationMs + (±100 мс)` (мин 50 мс)
  - `isSwipe` → `path.lineTo(ex, ey)`, `dur = swipeDurationMs + (±20 мс)` (мин 15 мс)
  - клик → `55–75 мс` с джиттером или `60 мс` без (надёжнее 35 мс на части прошивок)
- `dispatchGesture(stroke, null, null)` — коллбэки не используются.

- **`BlackScreenManager.kt`** — регулятор яркости:
- `level` (100 = выкл, 0 = максимум затемнения).
- `setBrightnessLevel(newLevel)` — комбинирует `screenBrightness` (0.01–1.0) + чёрный `View` с альфой `(100-level)*255/100`.
- Флаги: `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCHABLE | FLAG_LAYOUT_IN_SCREEN | FLAG_LAYOUT_NO_LIMITS`.
- `hide(panel, nodes)` — снимает View, `level = 100`, возвращает видимость (если аргументы не null).

- **`SwipeLineOverlay.kt`** — слой стрелок между старт/финиш свайпов:
- `onDraw`: для каждого свайпа с видимыми `startView`/`endView` рисует полупрозрачную линию (alpha 115) + наконечник (2 линии под ±30°).
- `createParams()` — MATCH_PARENT, `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCHABLE`, `SHORT_EDGES` на API 28+.

## 4. UX плавающей панели (как пользоваться)
- **Добавить действие:** `+` клик / `⇄` свайп / `✊` зажатие. Появляется круг в центре (клик/зажатие) или два круга (свайп).
- **Настроить:** тап по кругу (только при `!isRunning`) → диалог.
- **Перетащить:** зажать круг и тянуть.
- **Удалить последнюю:** `−` (только при `!isRunning`).
- **Цикл:** `🔁` → «Интервал цикла» + галочка «Общий интервал». Галочка ✓ → все действия ждут `cycleIntervalMs`. Галочка ✗ → у каждого своя `delayMs`.
- **Запуск/пауза:** `▶/⏸`.
- **Яркость/стелс:** `☀` → затемняет экран + прячет панель/кружки. Возврат — `KEYCODE_VOLUME_DOWN`.
- **Закрыть панель:** `✕` (очищает все ноды).

## 5. Текущий статус и правила для ИИ
- Стабильная сборка, APK ~600 KB, `classes.dex` внутри, `isMinifyEnabled = false`.
- Реализованы: клик, свайп, **зажатие** (`isHold` + `holdDurationMs`), **цикл с общим интервалом** (`cycleIntervalMs` + `useGlobalInterval`), сохранение настроек цикла в SharedPreferences.
- **Правило общения:** Пользователь просит выдавать **готовый файл целиком** с точным путём — копируй и вставляй. Никаких «добавь строку X». Если меняется несколько файлов — каждый отдельным блоком. `AI_CONTEXT.md` обновляй в конце и **выдавай полностью, не обрезай**.
- **Правило для правок:** Не включать R8 без keep-правил. Не трогать base64 в `build.yml` без причины (если менял манифест/accessibility_config — обнови base64). Не возвращать `savedDarkLevel = 0`.
