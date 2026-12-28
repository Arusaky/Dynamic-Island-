# Dynamic Island 1.7.5 · Android

**Русский** · Ролик для TikTok, Reels и Shorts. Вертикальный формат 1080 × 1920, 30 кадров/с, 54 секунды. В кадре сводка, Follow Vocals, три активности, жидкое уведомление, счёт матча, рейс, несколько таймеров и фонарик. Это анимированная демонстрация с вымышленными данными. Звуковая дорожка прежнего ролика сохранена в `public/audio/promo.mp3`.

**English** · A 54-second vertical film for TikTok, Reels and Shorts at 1080 × 1920 and 30 fps. It shows Brief, Follow Vocals, three activities, Fluid Milk, a match score, a boarding gate, multiple timers and the flashlight. The animated demonstration uses sample data. Both languages use the original soundtrack in `public/audio/promo.mp3`.

## Сборка ролика / Rendering

```bash
npm ci
npm run dev
npm run lint
npx remotion render Island175 out/DynamicIsland-1.7.5-RU.mp4 --crf=18
npx remotion render Island175EN out/DynamicIsland-1.7.5-EN.mp4 --crf=18
```

Русский и английский тексты глав находятся в `src/Island175/index.tsx`. Анимация карточек и камеры рассчитывается по кадрам. Исходная композиция `IslandPromo` по-прежнему доступна.

Both languages share chapter timing in `src/Island175/index.tsx`. Card geometry and camera motion are generated per frame. The previous composition is still available as `IslandPromo`.

Inter (SIL OFL) · Ionicons (MIT)

## Предыдущий ролик / Original video

Вертикальное видео 1080×1920 для TikTok / Reels / Shorts в стиле презентаций Apple: заставка, телефон
крупным планом и главы по функциям (зарядка, музыка, звонки, уведомления, режим звука, таймер, фонарик),
«И ещё» и финальный экран со ссылкой на GitHub. Сделано на [Remotion](https://www.remotion.dev).

Музыка и звуки синтезируются скриптом `scripts/make_audio.py` с нуля — без чужих сэмплов,
поэтому ролик можно спокойно выкладывать. Моменты звуков совпадают с кадрами в `src/IslandPromo/index.tsx`.

```bash
npm install
python3 scripts/make_audio.py              # public/audio/promo.mp3
npm run dev                                 # просмотр в Remotion Studio
npx remotion render IslandPromo out/DynamicIsland-promo.mp4 --crf=18
```

Шрифт Inter (SIL OFL) и иконки Ionicons (MIT) — те же, что в приложении.
