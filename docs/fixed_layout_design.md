# Fixed Layout EPUB: архитектура

## Текущее состояние

- Детекция `rendition:layout` и per-item `pre-paginated` — есть.
- Viewport из `<meta name="viewport">` — читается, сохраняется в свойствах документа.
- CSS `position/top/right/bottom/left` — парсятся в стили.
- Absolute-узлы для fixed-layout документов позиционируются от viewport и не участвуют в потоке.
- Обычный reflow не затронут (всё под условием `rendition:layout=pre-paginated`).

Проблема: общий `LVRendPageContext` строит страницы по строкам потока, а absolute-контент
строк не добавляет. Поэтому все fragment'ы попадают на одну страницу и перекрываются.

## Целевая модель

1. **Одна страница = один spine-элемент.**
   В `LVDocView::Render()` при `m_doc->getProps()["crengine.epub.rendition.layout"] == "pre-paginated"`:
   - не запускать обычный поток по всему документу;
   - для каждого `DocFragment` создавать собственный `LVRendPageContext` с высотой
     `viewportHeight`, шириной `viewportWidth` (в экранных px после масштаба);
   - рендерить fragment в этот контекст;
   - добавлять ровно одну страницу в `LVRendPageList` (даже если контента нет);
   - сохранять соответствие page → fragment для навигации.

2. **Масштабирование.**
   `scale = min(screenWidth / viewportWidth, screenHeight / viewportHeight)`;
   страница рендерится в координатах viewport, затем при отрисовке масштабируется
   (или рендерится сразу в масштабированных координатах, с масштабированием шрифтов и отступов).
   Обрезка — по прямоугольнику страницы (эквивалент `overflow: hidden`).

3. **Абсолютное позиционирование.**
   Для fixed-страницы containing block — страница (`0,0,viewportW,viewportH`).
   `left/top/right/bottom` считать от неё, с учётом margins родителя.
   `bottom/right` — от противоположного края (нужно для cover-страниц).

4. **Spreads (этап позже).**
   `rendition:spread` (auto/none/landscape/both) и `page-spread-left/right/center`:
   две страницы в ряд при альбомной ориентации; центр — одна по центру.
   Пока не реализуем, но page → fragment mapping уже даёт основу.

5. **Взаимодействие.**
   - Закладки/позиция: хранить `(fragmentIndex, 0, 0)`; восстанавливать по индексу.
   - Выделение/словарь: координаты абсолютные внутри страницы, маппинг в экран — масштаб+смещение.
   - TTS: текст fragment'а доступен через DOM.

## Этапы реализации

1. `LVDocView::RenderFixedLayout()` — отдельный путь рендера; feature-flag по свойству документа.
2. Fixed page context: страница на fragment, высота viewport, без разбиения.
3. Масштабирование и клиппинг при отрисовке.
4. Проверка: `fxl-*` тесты W3C + обычная книга (регресс) + комикс.
5. Spreads и центрирование.
6. Полировка: фон страницы, page-spread, cover, поля.

## Тестовый план

- После каждого шага: открыть обычную книгу (Crime), проверить рендер и отсутствие FATAL.
- FXL: `fxl-page-spread-center`, `fxl-layout-duplication` (невалидный — не должен ломать),
  `fxl-spine-overrides_*`.
- Полный набор `fxl-*` из W3C epub-tests — после появления spreads.
- Проверить кэш: bump `CACHE_FILE_FORMAT_VERSION` при изменении сериализации/стилей.

## Риски

- `LVRendPageContext` рассчитан на поток; создание отдельного контекста на fragment требует
  аккуратной работы с footnotes/links (их можно отключить для fixed-layout).
- Масштабирование шрифтов/отступов должно быть согласовано, иначе absolute-координаты «поплывут».
- Обычный reflow не должен проходить через новый код ни при каких условиях — гейт по свойству
  документа обязателен.
