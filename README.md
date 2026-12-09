# Enka Visuals

Клиентский Fabric-мод для **Minecraft 1.21.11**: минималистичные косметические визуалы с анимированным меню.
Стиль Apple: фон `#1D1D1F`, текст `#FFFFFF`, серый текст `#F5F5F7`, акцент `#E5989B`. Шрифт: Subkultur.

## Управление
- **Right Shift** - открыть меню (клавишу можно сменить в Utilities -> Menu Key).
- ЛКМ по карточке - включить/выключить модуль; ПКМ или "..." - настройки модуля.
- Кнопка Edit HUD (последняя в доке) - перетаскивание виджетов мышью.
- Настройки: `config/enkavisuals.json`.

## Модули
Visuals: Crosshair, Hit Flash, Low HP Vignette, Hit Particles, Jump Rings, Ambient Particles, Target Marker, Hit Effects, Hand Animations, Custom Fog, Particle Bloom, Aspect Ratio, Hit Color, Hitbox Customizer, China Hat, Nimbus, Trails, Full Bright, Time Changer, Render Tweaks, Hit Sound. HUD: + Cooldowns. Частицы, кольца и маркер рисуются текстурами из Enka Assets (`assets/enkavisuals/textures/fx/`), окрашиваются акцентным цветом; ванильные частицы не используются.
HUD: Watermark, Keystrokes (CPS), Armor HUD, Potions, Coordinates, Target HUD, Death Marker, Combo, Reach Display.
Utilities: цвет акцента (5 пресетов), клавиша меню, масштаб HUD и меню, скорость анимаций, UI-звуки, свечение меню.

Всё чисто клиентское и косметическое: мод ничего не отправляет на сервер, не меняет ввод
и не показывает скрытую информацию (нет fullbright, хитбоксов, x-ray и т.п.).

## Рендер без пикселей (RenderUtil)
Пакет `dev.enka.visuals.render`:
- `RenderUtil` - скруглённые прямоугольники, градиенты под любым углом, контуры, линии, свечение, тени, размытые формы, размытие фона. Всё считается в шейдере как поле расстояний (SDF), края гладкие при любом масштабе и дробных координатах.
- `SdfFont` - любой TTF/OTF как SDF-шрифт (stb_truetype), несколько файлов = цепочка запасных шрифтов.
- `Pipelines`, `ShapeElement` - внутренности (пайплайны и шейдеры в `assets/enkavisuals/shaders/core/`).

Свой шрифт: положите `config/enkavisuals/font.ttf`, он станет основным (Subkultur и DejaVu останутся запасными).

```java
RenderUtil.glow(ctx, x, y, w, h, 12, 24f, 0x80EBCCB2);          // под фигурой
RenderUtil.gradient(ctx, x, y, w, h, 12, 0xFFEBCCB2, 0xFFF9F3E8, 45f);
RenderUtil.outline(ctx, x, y, w, h, 12, 1f, 0x30F9F3E8);
```
Голова игрока остаётся скином (пиксель-арт самого скина).

## Сборка
Нужен JDK 21 или новее (Java 25 тоже работает, Gradle 9.1).
```
./gradlew build        # Windows: gradlew.bat build
```
Готовый файл: `build/libs/enka-visuals-1.7.0.jar` (не `-sources`). Положить в `mods/` вместе с Fabric API 0.141.3+1.21.11.

Без установки Java: залить папку в репозиторий GitHub - Actions соберёт jar (вкладка Actions -> build -> Artifacts).

## Если при сборке есть ошибка компиляции
Версии Minecraft меняют API. Все "рискованные" вызовы собраны в `util/Compat.java` и `ui/Draw.java`.
Пришлите текст ошибки - исправлю.

## Миксины (1.6.0)

Мод использует небольшие клиентские миксины (`enkavisuals.mixins.json`, все с `require = 0`, поэтому при несовпадении имён в другой версии игра не вылетает, просто функция не работает):

- `HeldItemRendererMixin` - Hand Animations: выключает ванильный замах и применяет свой (9 стилей, длительность, XYZ, масштаб).
- `FogModifierMixin` - Custom Fog: сгущает воздушный туман (только ближе, никогда не дальше ванильного).
- `FogRendererMixin` - Custom Fog: подкрашивает цвет тумана.
- `OverlayTextureMixin` - Hit Color: цвет вспышки урона на сущностях.
- `GameRendererMixin` - Aspect Ratio (растяжение проекции), Render Tweaks (тряска от урона, анимация тотема).
- `OverlayRendererMixin` - Render Tweaks: огонь на экране.
- `WorldPropertiesMixin` - Time Changer: время суток только для отрисовки.

Что из Pulse Visuals сознательно не добавлено: Tracer Lines (линии к игрокам сквозь стены = ESP, нечестное преимущество) и всё из автоматизации (AutoEat, AutoPotion, Key Mouse и т.п.) - это уже не визуалы.
