# ZetaHemis — LSPosed модуль для кастомизации аватарки в HEMIS

**ZetaHemis** построен по архитектурным принципам **ZetaCard** (`io.github.hxfuxyy.zetacard`), но адаптирован специально для клиентского приложения **HEMIS** (`com.tmetjem.hemis`) на Android 10–17.

## Ключевые особенности
- **Дизайн в стиле ZetaCard (Material 3 + Jetpack Compose):** живая карточка предпросмотра профиля студента, адаптивные векторные иконки (`ic_launcher` + `monochrome` для Android 13–17), встроенный интерактивный кадрировщик с зумом и перетаскиванием.
- **Безопасная межпроцессная синхронизация через Root:** EXIF-корректное декодирование через `ImageDecoder`, сжатие в `512×512 PNG`, сериализованная запись через `su` в `/data/local/tmp/zetahemis/` с кэшированием по номеру ревизии (`REV #`).
- **Гибридный движок перехвата (Network + UI):**
  1. **Сетевой уровень (`OkHttpHook`):** перехватывает ответы `OkHttp3` / `OkHttp4` при загрузке изображения профиля и подменяет тело ответа на локальный `image/png`.
  2. **UI-уровень (`UiAvatarHook`):** перехватывает `ImageView.setImageBitmap` и `ImageView.setImageDrawable` с умной фильтрацией по ID и размерам, не затрагивая логотипы и системные иконки.
- **Автономная сборка без сбоев репозиториев:** в `app/libs/xposed-api-82.jar` уже включены скомпилированные `compileOnly`-заглушки Xposed API 82, а в `.github/workflows/build.yml` настроен готовый пайплайн сборки APK через GitHub Actions.

## Как собрать APK
1. Откройте папку `ZetaHemis` в **Android Studio** (Ladybug / Meerkat или новее) и выполните **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
2. Либо загрузите проект в GitHub — вкладка **Actions** автоматически соберёт `ZetaHemis-debug-apk`.

## Установка и настройка в LSPosed
1. Установите собранный APK и включите модуль **ZetaHemis** в **LSPosed Manager**.
2. В разделе **Scope (Область действия)** оставьте галочку только на **HEMIS** (`com.tmetjem.hemis`).
3. **Важно:** в настройках вашего root-менеджера (**Magisk** / **KernelSU** / **APatch**) отключите **Umount modules** (или уберите HEMIS из **DenyList**), иначе Zygisk не внедрит модуль в процесс приложения.
4. Откройте **ZetaHemis**, выберите фото, при необходимости включите круглую маску и нажмите **«Перезапуск»**.
