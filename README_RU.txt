LOADING VIDEO (Fabric, Minecraft 26.x) - видео + звук на экране загрузки

ВАЖНО: код написан без возможности скомпилировать и проверить на 26.3.
Названия классов/методов Minecraft могли поменяться. Если сборка ругается - см. раздел "Если не компилируется".

1) Что нужно: JDK 25, интернет для Gradle.
2) Самый надёжный способ сборки (чтобы был правильный gradle wrapper):
   - скачай шаблон https://github.com/FabricMC/fabric-example-mod (ветка 26.1.2, Code -> Download ZIP)
   - в шаблоне удали папку src
   - скопируй в шаблон папку src из этого архива
   - в gradle.properties поставь версии с https://fabricmc.net/develop (Minecraft 26.3)
   - в шаблоне открой терминал в папке и запусти:  gradlew build   (на Windows)
   - готовый мод: build/libs/loadingvideo-1.0.0.jar  (НЕ файл -sources)
3) Положи jar в .minecraft/mods
4) ВАРИАНТ А (с интерфейсом): запусти игру -> в главном меню слева сверху кнопка "Видео загрузки" ->
   перетащи видеофайл в окно игры. Мод сам обрежет чёрные края, сконвертирует картинку и звук.
   Нужен ffmpeg: скачай https://github.com/BtbN/FFmpeg-Builds/releases (ffmpeg-master-latest-win64-gpl.zip),
   из папки bin возьми ffmpeg.exe и положи в .minecraft/config/loadingvideo/  (или добавь ffmpeg в PATH).
   ВАРИАНТ Б (без ffmpeg): готовые файлы из архива loadingvideo_media.zip.
   Положи файлы frames.mjpg и audio.wav (архив loadingvideo_media.zip) в папку
   .minecraft/config/loadingvideo/
5) Запусти игру. Без этих файлов мод ничего не делает - остаётся обычная загрузка.

Что делает мод: на экране загрузки рисует видео на весь экран (края обрезаются, чёрных полос нет),
играет звук и рисует тонкую жёлтую полоску прогресса внизу.
Толщина и цвет полоски: McBridge.java (BAR_HEIGHT, BAR_COLOR).

Если не компилируется:
 - Все обращения к Minecraft лежат в McBridge.java и mixin/LoadingOverlayMixin.java. Правятся только они.
 - Типичные причины: GuiGraphics переименован, метод render у LoadingOverlay называется иначе,
   NativeImage.setPixelABGR -> setPixel, другой конструктор DynamicTexture.
 - Скопируй текст ошибки из терминала и пришли мне - исправлю.

=== БЕЗ УСТАНОВКИ JDK (сборка на GitHub) ===
1. Зарегистрируйся на github.com, нажми New repository (имя любое), создай.
2. На странице репозитория: "uploading an existing file" -> перетащи сюда ВСЁ содержимое папки loadingvideo
   (включая папку .github), нажми Commit changes.
3. Вкладка Actions -> дождись зелёной галочки у "build" (несколько минут).
4. Открой запуск -> внизу Artifacts -> loadingvideo-jar -> скачай, распакуй.
5. Файл loadingvideo-1.0.0.jar (без "-sources") положи в .minecraft/mods
6. Файлы из loadingvideo_media.zip положи в .minecraft/config/loadingvideo/
Если сборка красная - открой запуск, скопируй ошибку и пришли мне.
