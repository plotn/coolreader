# Аудит поддержки EPUB в KnownReader (CoolReader/crengine)

Дата: 2026-11-04. Ветка: kr-opengl-pilot. Актуальный стандарт: EPUB 3.3 (W3C Recommendation),
ведётся работа над EPUB 3.4.

## Кратко

Ядро EPUB 2.0.1 и базовая часть EPUB 3 (OCF, OPF, nav/NCX, reflowable XHTML, CSS subset)
реализованы. Систематически отсутствуют: Fixed Layout, Media Overlays, скрипты, remote resources,
CFI, WOFF/WOFF2, IDPF-обфускация шрифтов, page-progression-direction, multiple renditions.

## Матрица

| Возможность | Статус | Где |
|---|---|---|
| ZIP/OCF, container.xml | Да | epubfmt.cpp |
| OPF2: NCX, guide, cover, metadata | Да | epubfmt.cpp |
| OPF3 metadata: title/creator/language/identifier/subject/description/date/publisher | Да | epubfmt.cpp, jni/cr3engine.cpp |
| OPF3 belongs-to-collection/group-position, calibre series | Да | epubfmt.cpp |
| OPF3 nav toc + page-list | Да | epubfmt.cpp |
| OPF3 landmarks nav | Нет | — |
| NCX fallback | Да | epubfmt.cpp |
| spine linear=no | Да | epubfmt.cpp |
| spine page-progression-direction (RTL) | Нет | — |
| manifest properties: nav, cover-image, scripted | Частично | epubfmt.cpp |
| manifest fallback chains | Нет | — |
| bindings | Нет | — |
| Fixed Layout (rendition:layout, viewport, spread) | Нет (проверено: текст reflow) | — |
| Media Overlays (SMIL) | Нет | — |
| Scripted content (JS) | Нет | — |
| Remote resources | Нет | — |
| Multiple renditions | Нет | — |
| encryption.xml | Частично: только Adobe pdf/enc#RC; иначе вся книга = warning | epubfmt.cpp |
| IDPF font obfuscation (2008/embedding) | Нет | — |
| CFI (epubcfi) | Нет | — |
| XHTML5 | Частично | lvtinydom |
| CSS subset (@font-face, page-break, ruby, bidi) | Частично | lvstsheet |
| CSS flex/grid, columns, @page margin boxes | Нет | — |
| vertical writing-mode / text-orientation | Нет | — |
| SVG | Частично (nanosvg) | lvimg |
| MathML | Частично | mathml.cpp |
| WOFF/WOFF2 | Нет (TTF/OTF) | — |
| WebP | Да | lvwebpimagesource |
| AVIF | Нет | — |
| Audio/video | Нет | — |
| EPUB 3.3 accessibility metadata | Не отображается | — |
| TTS (свой, не Media Overlays) | Да | android |

## Найденные конкретные проблемы

1. **IDPF-обфускация шрифтов блокирует книгу.** `hasUnsupportedEncryption()` считает
   неподдерживаемым любой метод, кроме `http://ns.adobe.com/pdf/enc#RC`, и тогда вместо книги
   создаётся документ "Encrypted content" (epubfmt.cpp:1031). Книги с IDPF-обфускацией шрифтов
   (частая практика в коммерческих EPUB) откроются как заглушка.
2. **cover-image ищется сравнением строки целиком** (`props == "cover-image"`), поэтому
   `properties="cover-image svg"` не находится.
3. **Fixed Layout игнорируется**: абсолютное позиционирование, viewport и pre-paginated
   спреды не учитываются; комиксы/детские книги верстаются как обычный текст.
4. **page-progression-direction="rtl"** не учитывается.
5. **Media Overlays/SMIL** отсутствуют, хотя TTS есть свой.
6. **CFI-ссылки** (`epubcfi(...)`) не разрешаются.
7. **WOFF/WOFF2** не поддерживаются.

## Что проверить тестами W3C

Использовать https://w3c.github.io/epub-tests/ (EPUB 3.3 test suite) для оценки:
- package-document, navigation, content-document;
- fixed-layout, media-overlays, scripting;
- remote-resources, multiple-renditions.

## Приоритетный план

P0 (ломает открытие книги):
- поддержать IDPF font obfuscation (SHA-1 идентификатора, XOR первых 1040 байт);
- не заменять всю книгу warning'ом при неизвестном методе — пропускать только затронутый ресурс.

P1 (частые реальные книги):
- Fixed Layout (хотя бы pre-paginated + viewport + масштаб под экран);
- page-progression-direction / RTL;
- WOFF/WOFF2;
- token-разбор manifest properties (cover-image, svg, mathml, scripted).

P2:
- Media Overlays + подсветка по SMIL;
- CFI;
- landmarks;
- multiple renditions;
- accessibility metadata.

## Результаты прогона W3C epub-tests (подмножество, Xiaomi, 2026-11-04)

| Тест | Результат | Комментарий |
|---|---|---|
| pkg-creator-order | PASS | порядок creator отображается |
| cnt-css-fonts_tt | PASS | встроенный TTF (Lobster) применяется |
| cnt-css-fonts_ot | PASS | встроенный OTF применяется |
| cnt-css-fonts_woff2 | FAIL | WOFF2 не поддерживается (FreeType без Brotli) |
| fxl-layout-duplication | FAIL | Fixed Layout игнорируется (reflow) |
| nav-access | не оценён | нужен harness |
| mol-support_xhtml | не оценён | Media Overlays отсутствуют |
| scr-readingsystem-support | не оценён | скрипты отсутствуют |

### Найдено и исправлено в ходе прогона

1. `joinPropertyValueList()` оборачивал имена font-family в кавычки, поэтому CSS
   `font-family: 'Lobster'` не находил встроенный шрифт `Lobster`. Исправлено — встроенные
   TTF/OTF и IDPF-обфусцированные шрифты теперь применяются.
2. Реализована IDPF-обфускация шрифтов (`http://www.idpf.org/2008/embedding`), проверено на
   синтетическом EPUB: DejaVu Serif рендерится.
3. Встроенные шрифты/стили включаются per-book флагами; при первом открытии книги они берутся из
   настроек `crengine.doc.embedded.fonts.enabled` / `...styles.enabled`.

### Группа pkg-* (31 тест)

Все 31 теста открылись без ошибок открытия и без FATAL (`open_err=0`, `fatal=0`).
Критерии прохождения (порядок spine, RTL progression, duplicate spine и т.п.) требуют
визуальной/полуавтоматической проверки — она ещё не автоматизирована.

### Обновление: WOFF/WOFF2

- В FreeType включён Brotli (вендор `thirdparty/brotli-1.1.0`, только decoder), добавлен
  `FT_CONFIG_OPTION_USE_BROTLI`.
- `cnt-css-fonts_woff` — **PASS**, `cnt-css-fonts_woff2` — **PASS** (Macondo применяется).

### Fixed Layout: этап 1 (детекция)

- Разбирается `rendition:layout` (global) и per-item `rendition:layout-pre-paginated` /
  `rendition:layout-reflowable`; результат сохраняется в свойствах документа
  (`crengine.epub.rendition.layout`, `crengine.epub.fixed.layout.spine`).
- Проверено на `fxl-page-spread-center.epub`: 4 из 4 spine-элементов помечены как fixed-layout;
  обычная книга — 0.
- Рендеринг fixed-layout (viewport, абсолютное позиционирование, масштабирование,
  spread) пока не реализован — это следующий этап.
