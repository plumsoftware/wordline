# Слова
Откройте [галерею](slova/index.html) локально. В папке [RuStore](slova/RuStore) лежат шесть промо v5 из docs/rustore/promo-v5/upload. Для рекламы подготовлены четыре формата по шесть изображений, шесть квадратов без заголовков, два немых слайд-шоу и тексты для ручного размещения в copy. Коды A01–A06 соответствуют номерам промо. Внутри телефонов показаны демонстрационные макеты.

Для пересборки из корня проекта на macOS с установленными Swift, Ruby и FFmpeg выполните команды по порядку.

```sh
cp docs/rustore/promo-v5/upload/*.jpg marketing/slova/RuStore/
swift marketing/render.swift
bash marketing/video.sh
ruby marketing/catalog.rb
(cd marketing && zip -qr slova-media.zip slova -x '*.DS_Store')
```
