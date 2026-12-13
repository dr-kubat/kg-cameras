# Камеры КР — веб-камеры Кыргызстана для Android

Приложение для просмотра публичных онлайн-камер Кыргызстана: Бишкек, Иссык-Куль, Нарын, Талас, Ош, Баткен и другие.

**Интерфейс:** русский, кыргызский, английский (переключается кнопкой 🌐 или в настройках Android 13+).

## Возможности

- Прямые трансляции 24 панорамных камер ОАО «Кыргызтелеком» (HLS)
- 21 камера ElCat с сайта [kg.camera](https://kg.camera/ru): перевал Тоо-Ашуу, Суусамыр, лыжная база Каракол, Чолпон-Ата, Кызыл-Кия, Кадамжай и другие
- Списки камер подтягиваются с `online.kt.kg` и `kg.camera`, поэтому новые камеры появляются без обновления приложения
- Фильтр по регионам, поиск, избранное
- Превью каждой камеры и текущая погода в точке установки
- Полноэкранный режим с поворотом экрана
- Работа без сети: показывается последний сохранённый список
- Дополнительные камеры (HLS или обновляемые снимки) из файла [`cameras/extra_cameras.json`](cameras/extra_cameras.json)

## Скачать APK

Каждый пуш в `main` собирается через GitHub Actions:

- **Releases → «Последняя сборка» → `kg-cameras.apk`** (если репозиторий публичный или у вас есть доступ)
- или **Actions → последний запуск «Build APK» → Artifacts → `kg-cameras-apk`**

Для установки разрешите на телефоне установку из неизвестных источников.

## Сборка локально

Нужна Android Studio (Ladybug или новее) или JDK 17 + Android SDK 35.

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## Как добавить свои камеры

Отредактируйте `cameras/extra_cameras.json` в ветке `main`. Приложение загружает этот файл при каждом обновлении списка. Для этого репозиторий должен быть **публичным**, иначе используется копия из `app/src/main/assets/extra_cameras.json`.

```json
{
  "version": 1,
  "cameras": [
    {
      "id": "karakol-ski",
      "names": { "ru": "Каракол, лыжная база", "ky": "Каракол, лыжа базасы", "en": "Karakol ski base" },
      "region": "issyk_kul",
      "type": "hls",
      "url": "https://example.com/live/stream.m3u8",
      "preview": "https://example.com/preview.jpg",
      "source": "Название владельца",
      "sourceUrl": "https://example.com"
    },
    {
      "id": "pass-snapshot",
      "names": { "ru": "Перевал (снимок)" },
      "region": "chuy",
      "type": "image",
      "url": "https://example.com/snapshot.jpg",
      "refreshSeconds": 60,
      "source": "Название владельца",
      "sourceUrl": "https://example.com"
    }
  ]
}
```

| Поле | Значение |
|---|---|
| `id` | уникальный идентификатор |
| `names` | названия по языкам: `ru`, `ky`, `en` |
| `region` | `bishkek`, `chuy`, `issyk_kul`, `naryn`, `talas`, `osh`, `jalal_abad`, `batken`, `other` |
| `type` | `hls` (видеопоток `.m3u8`) или `image` (картинка, обновляется каждые `refreshSeconds` секунд) |
| `url` | адрес потока или картинки (только `https`) |
| `preview` | необязательно, картинка для списка |
| `source`, `sourceUrl` | владелец камеры и ссылка на него (показываются в приложении) |
| `referer` | необязательно, заголовок Referer, если поток его требует |

Добавляйте только камеры, чьи владельцы разрешают ретрансляцию.

## Устройство проекта

```
app/src/main/java/kg/cameras/
├── data/
│   ├── Camera.kt            модель камеры, регионы
│   ├── KtCatalog.kt         переводы названий и регионы камер Кыргызтелекома
│   ├── ElcatCatalog.kt      то же для камер ElCat (kg.camera)
│   ├── CameraRepository.kt  загрузка списков (API КТ, kg.camera, extra JSON), кэш, погода
│   └── FavoritesStore.kt    избранное
└── ui/
    ├── MainActivity.kt      точка входа, тема
    ├── MainViewModel.kt     состояние экрана
    ├── CameraListScreen.kt  сетка камер, фильтры, выбор языка
    └── PlayerScreen.kt      плеер (Media3 ExoPlayer), полноэкранный режим
```

Стек: Kotlin, Jetpack Compose (Material 3), AndroidX Media3, Coil. minSdk 24 (Android 7.0).

## Источники трансляций

- ОАО «Кыргызтелеком», [online.kt.kg](https://online.kt.kg/)
- ElCat, [kg.camera](https://kg.camera/ru) (потоки с `webcam.elcat.kg`)

Видео «Кыргызтелекома»: По условиям сайта при ретрансляции нужно указывать Кыргызтелеком и ссылку на страницу, поэтому приложение показывает эту подпись в списке и на экране камеры. Архив видео не ведётся. Перед публикацией в Google Play стоит получить письменное согласие обоих владельцев камер.
