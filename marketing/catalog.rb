# encoding: UTF-8
require 'csv'
Dir.chdir(File.join(__dir__,'slova'))
ads=[
['Соберите слово из пяти букв','Проведите пальцем от буквы к букве. Сколько слов спрятано в круге?','Попробуйте начать со слова «сок». За короткими словами прячутся ответы подлиннее.','Найти первое слово'],
['Пять минут под сакурой','Оставьте спешку за экраном. Решайте кроссворды в своём темпе, без таймера.','Сделайте паузу в делах и загляните в сад сакуры. Здесь можно подумать над каждым словом столько, сколько хочется.','Сыграть без спешки'],
['Тренируйте память','Вспоминайте знакомые слова и ищите новые сочетания букв на снежных склонах.','Одни и те же буквы могут складываться в разные слова. Попробуйте найти ещё одно, прежде чем брать подсказку.','Собрать слово'],
['Из бухты в сад сакуры','Разгадывайте слова и открывайте новые миры. Какой пейзаж ждёт вас дальше?','Начните у маяка в Уютной бухте. За следующими кроссвордами вас ждут цветущая сакура и заснеженная долина.','Открыть первый мир'],
['Сколько слов найдёте без подсказок?','Собирайте слова, получайте медали и следите за своими успехами.','В игре «Слова» можно поставить себе цель на сегодня. Попробуйте пройти уровень без подсказок и загляните в достижения.','Начать игру'],
['Зарядка для ума на каждый день','Решите кроссворд дня и заберите награду за выполненные задания.','Загляните в задания дня. Найдите дополнительные слова, пройдите несколько уровней или возьмитесь за новый кроссворд.','Открыть задания']]
ids=(1..6).map{|n| 'A%02d'%n}
[['yandex',%w[Код Заголовок Текст],2],['vk',['Код','Заголовок','Короткий текст','Длинный текст','У кнопки'],4]].each do |name,header,n|
 File.write("copy/#{name}.csv","\uFEFF"+CSV.generate(col_sep:';'){|csv| csv<<header;ads.each_with_index{|a,i|csv<<[ids[i],*a.take(n)]}})
end
formats=%w[1x1 4x5 9x16 16x9 no-text RuStore]
html=<<~HTML
<!doctype html><html lang="ru"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Слова · Рекламная серия</title>
<style>*{box-sizing:border-box}body{margin:auto;max-width:1450px;background:#071929;color:#f6fafc;font:17px/1.48 system-ui;padding:4vw}header{display:flex;align-items:center;gap:22px}header img{width:88px;border-radius:22px}h1{font-size:clamp(34px,5vw,68px);margin:0;letter-spacing:-.045em}nav{display:flex;flex-wrap:wrap;gap:10px;margin:26px 0}a,button{color:#ffdc51;text-decoration:none;background:#163348;border:0;padding:10px 15px;border-radius:12px;font:inherit;cursor:pointer}button.active,a:hover{color:#071929;background:#ffdc51}main,footer{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(345px,100%),1fr));gap:22px}article{background:#10293b;border-radius:20px;overflow:hidden}article a{display:block;padding:0}article img,video{display:block;width:100%}section{padding:18px}strong{color:#ffdc51}p{color:#c6d9e3}video{height:460px}footer{margin-top:24px}summary{cursor:pointer}</style>
<header><img src="icon.png"><h1>Слова</h1></header><nav><a href="copy/yandex.csv">Яндекс Директ ↓</a><a href="copy/vk.csv">VK Реклама ↓</a><a href="icon.png">Иконка ↓</a></nav>
<p>Выберите формат и нажмите на изображение для сохранения. Внутри рамок показаны игровые макеты. Варианты без заголовка сохраняют текст интерфейса.</p><nav id="formats"></nav><main>
HTML
ads.each_with_index do |(title,short,long,action),i|
 files=formats.map{|f|Dir["#{f}/*.jpg"].sort.fetch(i)}
 html << %Q{<article data-files="#{files.join(',')}"><a href="#{files[0]}" download><img src="#{files[0]}" alt="#{title}"></a><section><strong>#{ids[i]} · #{title}</strong><p>#{short}</p><details><summary>Текст для VK</summary><p>#{long}</p>#{action}</details></section></article>}
end
html << <<~HTML
</main><h2>12 секунд · без звука</h2><footer><video controls preload="metadata" src="video/slova-12s-9x16.mp4"></video><video controls preload="metadata" src="video/slova-12s-1x1.mp4"></video></footer>
<script>['1:1','4:5','9:16','16:9','Без заголовка','RuStore'].forEach((name,i)=>{let b=document.createElement('button');b.textContent=name;b.onclick=()=>{document.querySelectorAll('button').forEach(t=>t.classList.toggle('active',t===b));document.querySelectorAll('article').forEach(a=>{let src=a.dataset.files.split(',')[i];a.querySelector('img').src=src;a.querySelector('a').href=src})};document.querySelector('#formats').append(b);if(!i)b.click()})</script></html>
HTML
File.write('index.html',html)
