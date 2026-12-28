import React from "react";
import {
  AbsoluteFill,
  Audio,
  continueRender,
  delayRender,
  Easing,
  interpolate,
  spring,
  staticFile,
  useCurrentFrame,
  useVideoConfig,
} from "remotion";

/**
 * Промо «Динамический остров для Android» в стиле презентаций Apple, формат TikTok 1080×1920:
 * чёрный фон, крупные заголовки, телефон крупным планом и главы по функциям.
 * Музыка и звуки — public/audio/promo.mp3 (генерируется scripts/make_audio.py, без чужих сэмплов).
 * Заголовки стоят ниже верхней панели TikTok, а важное — выше подписи и кнопок снизу.
 */

const C = {
  green: "#34C759",
  red: "#FF453A",
  orange: "#FF9F0A",
  lavender: "#C6C3F7",
  dim: "rgba(255,255,255,0.55)",
  sub: "#86868B",
};
const GRADIENT = "linear-gradient(90deg,#C6C3F7 0%,#F9A8D4 50%,#93C5FD 100%)";

// Телефон: экран 393 pt шириной
const PHONE_W = 880;
const SCREEN_W = PHONE_W - 44;
const PT = SCREEN_W / 393;

type Shape = { w: number; h: number; r: number };
const S = {
  idle: { w: 126, h: 37, r: 18.5 },
  compact: { w: 174, h: 37, r: 18.5 },
  pill: { w: 214, h: 37, r: 18.5 },
  wide: { w: 371, h: 62, r: 31 },
  player: { w: 371, h: 192, r: 44 }, // 160 + строка синхронного текста
  call: { w: 371, h: 84, r: 42 },
  message: { w: 371, h: 103, r: 38 },
  timer: { w: 371, h: 87, r: 43.5 },
  torch: { w: 200, h: 224, r: 44 },
} satisfies Record<string, Shape>;

// ——— Шрифт ———
export const useInter = () => {
  const [handle] = React.useState(() => delayRender("Шрифт Inter"));
  React.useEffect(() => {
    const faces = [
      new FontFace("Inter", `url(${staticFile("fonts/Inter-Regular.ttf")})`, { weight: "400" }),
      new FontFace("Inter", `url(${staticFile("fonts/Inter-SemiBold.ttf")})`, { weight: "600" }),
      new FontFace("Inter", `url(${staticFile("fonts/Inter-Bold.ttf")})`, { weight: "700" }),
    ];
    Promise.all(faces.map((f) => f.load()))
      .then((loaded) => {
        loaded.forEach((f) => document.fonts.add(f));
        continueRender(handle);
      })
      .catch(() => continueRender(handle));
  }, [handle]);
};

const T: React.CSSProperties = { fontFamily: "Inter", color: "white", fontWeight: 600, whiteSpace: "nowrap" };
const clamp = { extrapolateLeft: "clamp", extrapolateRight: "clamp" } as const;
const ease = Easing.bezier(0.25, 0.1, 0.25, 1);

// ——— Мелкие элементы ———
const Icon: React.FC<{ name: string; size: number; color: string; rotate?: number }> = ({ name, size, color, rotate = 0 }) => (
  <div
    style={{
      width: size,
      height: size,
      backgroundColor: color,
      WebkitMaskImage: `url(${staticFile(`icons/${name}.svg`)})`,
      WebkitMaskSize: "contain",
      WebkitMaskRepeat: "no-repeat",
      WebkitMaskPosition: "center",
      transform: `rotate(${rotate}deg)`,
      flexShrink: 0,
    }}
  />
);

const Wave: React.FC<{ color: string; t: number; w: number; h: number }> = ({ color, t, w, h }) => {
  const envelope = [0.48, 0.8, 1, 1, 1, 0.8, 0.48];
  const bw = w / (envelope.length + (envelope.length - 1) * 0.75);
  return (
    <div style={{ display: "flex", alignItems: "center", gap: bw * 0.75, width: w, height: h }}>
      {envelope.map((weight, i) => {
        const k = 0.25 + 0.75 * Math.abs(Math.sin(t / (5 + i * 1.3) + i * 1.7));
        return <div key={i} style={{ width: bw, height: Math.max(bw, h * k * weight), borderRadius: bw, background: color }} />;
      })}
    </div>
  );
};

const Battery: React.FC<{ level: number; color: string; w: number; h: number }> = ({ level, color, w, h }) => (
  <div style={{ display: "flex", alignItems: "center", gap: 1.5 * PT, width: w }}>
    <div style={{ position: "relative", flex: 1, height: h, padding: h * 0.17, boxSizing: "border-box" }}>
      <div style={{ position: "absolute", inset: 0, borderRadius: h * 0.32, border: `${h * 0.09}px solid ${color}`, opacity: 0.52 }} />
      <div style={{ width: `${level}%`, height: "100%", borderRadius: h * 0.2, background: color }} />
    </div>
    <div style={{ width: h * 0.16, height: h * 0.42, borderRadius: 4, background: color, opacity: 0.5 }} />
  </div>
);

const Art: React.FC<{ size: number }> = ({ size }) => (
  <div style={{ width: size, height: size, borderRadius: size * 0.24, background: "linear-gradient(135deg,#FF8AD8,#A78BFA 50%,#38BDF8)", flexShrink: 0 }} />
);

const Round: React.FC<{ size: number; bg: string; children: React.ReactNode }> = ({ size, bg, children }) => (
  <div style={{ width: size, height: size, borderRadius: "50%", background: bg, display: "flex", alignItems: "center", justifyContent: "center", flexShrink: 0 }}>
    {children}
  </div>
);

/** Свёрнутая капсула: значок у левого края, текст у правого, камера посередине */
const Compact: React.FC<{ left: React.ReactNode; right: React.ReactNode; start?: number }> = ({ left, right, start = 10.36 }) => (
  <div style={{ position: "absolute", inset: 0, display: "flex", alignItems: "center", justifyContent: "space-between", paddingLeft: start * PT, paddingRight: 10.36 * PT }}>
    {left}
    {right}
  </div>
);

const mmss = (s: number) => `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`;

// ——— Состояния острова (кадры совпадают со звуками в scripts/make_audio.py) ———
type IslandState = { from: number; shape: Shape; content: (t: number, fps: number) => React.ReactNode };

export const ISLAND: IslandState[] = [
  { from: 0, shape: S.idle, content: () => null },
  {
    from: 205,
    shape: S.wide,
    content: (t) => (
      <div style={{ position: "absolute", inset: 0, display: "flex", alignItems: "center", padding: `0 ${20 * PT}px`, gap: 9 * PT }}>
        <Icon name="flash" size={22 * PT} color={C.green} />
        <span style={{ ...T, fontSize: 17 * PT, flex: 1 }}>Зарядка</span>
        <span style={{ ...T, fontSize: 17 * PT, color: C.green }}>75%</span>
        <Battery level={interpolate(t, [6, 34], [0, 75], { ...clamp, easing: ease })} color={C.green} w={30 * PT} h={14 * PT} />
      </div>
    ),
  },
  {
    from: 275,
    shape: S.compact,
    content: () => (
      <Compact
        left={<Icon name="flash" size={20 * PT} color={C.green} />}
        right={
          <div style={{ display: "flex", alignItems: "center", gap: 5 * PT }}>
            <span style={{ ...T, fontSize: 15 * PT, color: C.green }}>75%</span>
            <Battery level={75} color={C.green} w={22 * PT} h={11 * PT} />
          </div>
        }
      />
    ),
  },
  { from: 355, shape: S.compact, content: (t) => <Compact start={7} left={<Art size={23 * PT} />} right={<Wave color={C.lavender} t={t} w={23 * PT} h={19 * PT} />} /> },
  {
    from: 420,
    shape: S.player,
    content: (t) => {
      const lines = ["Пока горит свет в окне", "я пою эту строку прямо сейчас", "и остров поёт вместе со мной"];
      const idx = Math.min(2, Math.floor(t / 34));
      return (
        <div style={{ position: "absolute", inset: 0, padding: `${23 * PT}px ${20 * PT}px 0` }}>
          <div style={{ display: "flex", alignItems: "center", gap: 12 * PT }}>
            <Art size={52 * PT} />
            <div style={{ flex: 1 }}>
              <div style={{ ...T, fontSize: 17 * PT, letterSpacing: -0.3 * PT }}>Название трека</div>
              <div style={{ ...T, fontWeight: 400, fontSize: 15 * PT, letterSpacing: -0.2 * PT, color: "rgba(255,255,255,0.62)" }}>Исполнитель</div>
            </div>
            <Wave color={C.lavender} t={t} w={28 * PT} h={23 * PT} />
          </div>
          <div style={{ ...T, marginTop: 14 * PT, lineHeight: `${18 * PT}px`, fontSize: 14.5 * PT,
            opacity: interpolate(t - idx * 34, [0, 7], [0.35, 1], clamp) }}>
            {lines[idx]}
          </div>
          <div style={{ display: "flex", alignItems: "center", gap: 8 * PT, marginTop: 6 * PT, height: 22 * PT }}>
            <span style={{ ...T, fontWeight: 400, fontSize: 12 * PT, color: C.dim }}>2:50</span>
            <div style={{ flex: 1, height: 6 * PT, borderRadius: 3 * PT, background: "rgba(255,255,255,0.2)" }}>
              <div style={{ width: `${interpolate(t, [0, 110], [70, 80])}%`, height: "100%", borderRadius: 3 * PT, background: "white" }} />
            </div>
            <span style={{ ...T, fontWeight: 400, fontSize: 12 * PT, color: C.dim }}>-0:51</span>
          </div>
          <div style={{ position: "relative", display: "flex", justifyContent: "center", alignItems: "center", gap: 27 * PT, height: 48 * PT }}>
            <Icon name="play-back" size={34 * PT} color="white" />
            <Icon name="pause" size={39 * PT} color="white" />
            <Icon name="play-forward" size={34 * PT} color="white" />
            <div style={{ position: "absolute", right: 7 * PT }}>
              <Icon name="radio" size={22 * PT} color="white" />
            </div>
          </div>
        </div>
      );
    },
  },
  {
    from: 545,
    shape: S.call,
    content: () => (
      <div style={{ position: "absolute", inset: 0, display: "flex", alignItems: "center", padding: `0 ${17 * PT}px`, gap: 11 * PT }}>
        <Round size={50 * PT} bg="linear-gradient(#A3ACBA,#687789)">
          <span style={{ ...T, fontSize: 21 * PT }}>А</span>
        </Round>
        <div style={{ flex: 1 }}>
          <div style={{ ...T, fontWeight: 400, fontSize: 13 * PT, color: C.dim }}>Входящий вызов</div>
          <div style={{ ...T, fontSize: 17 * PT }}>Анна</div>
        </div>
        <Round size={48 * PT} bg={C.red}>
          <Icon name="call" size={26 * PT} color="white" rotate={135} />
        </Round>
        <Round size={48 * PT} bg={C.green}>
          <Icon name="call" size={26 * PT} color="white" />
        </Round>
      </div>
    ),
  },
  {
    from: 665,
    shape: S.message,
    content: () => (
      <div style={{ position: "absolute", inset: 0, padding: `0 ${20 * PT}px` }}>
        <div style={{ ...T, fontSize: 12 * PT, color: C.dim, fontWeight: 400, display: "flex", alignItems: "center",
          justifyContent: "space-between", height: 37 * PT, padding: `0 ${2 * PT}px` }}>
          <span>Сообщения</span>
          <span>сейчас</span>
        </div>
        <div style={{ display: "flex", alignItems: "center", marginTop: 6 * PT, gap: 12 * PT }}>
          <Round size={40 * PT} bg="linear-gradient(#A3ACBA,#687789)">
            <span style={{ ...T, fontSize: 17 * PT }}>М</span>
          </Round>
          <div>
            <div style={{ ...T, fontSize: 16 * PT, lineHeight: `${22 * PT}px` }}>Мама</div>
            <div style={{ ...T, fontWeight: 400, fontSize: 15 * PT, lineHeight: `${20 * PT}px`, color: "rgba(255,255,255,0.86)" }}>
              Ты где? Ужин уже на столе 🍝
            </div>
          </div>
        </div>
      </div>
    ),
  },
  {
    from: 790,
    shape: S.pill,
    content: (t) => (
      <Compact
        left={<Icon name="notifications-off" size={18.5 * PT} color={C.red} rotate={t < 45 ? 22 * Math.exp(-t / 9) * Math.sin(t * 1.3) : 0} />}
        right={<span style={{ ...T, fontSize: 16 * PT, color: C.red }}>Без звука</span>}
      />
    ),
  },
  {
    from: 900,
    shape: S.compact,
    content: (t, fps) => (
      <Compact
        left={
          <div style={{ position: "relative", display: "grid", placeItems: "center", width: 20 * PT, height: 20 * PT }}>
            <svg viewBox="0 0 20 20" style={{ position: "absolute", inset: 0 }} fill="none" stroke={C.orange} strokeWidth={2}>
              <circle cx={10} cy={10} r={9} opacity={0.22} />
              <circle cx={10} cy={10} r={9} pathLength={300} strokeDasharray={`${299 - t / fps} 300`} strokeLinecap="round" transform="rotate(-90 10 10)" />
            </svg>
            <Icon name="pause" size={13 * PT} color={C.orange} />
          </div>
        }
        right={<span style={{ ...T, fontSize: 17 * PT, color: C.orange, fontVariantNumeric: "tabular-nums" }}>{mmss(299 - Math.floor(t / fps))}</span>}
      />
    ),
  },
  {
    from: 960,
    shape: S.timer,
    content: (t, fps) => (
      <div style={{ position: "absolute", inset: 0, display: "flex", alignItems: "center", padding: `0 ${20 * PT}px`, gap: 12 * PT }}>
        <Round size={50 * PT} bg="rgba(255,159,10,0.22)">
          <Icon name="pause" size={28 * PT} color={C.orange} />
        </Round>
        <Round size={50 * PT} bg="rgba(255,255,255,0.18)">
          <svg width={24 * PT} height={24 * PT} viewBox="0 0 24 24">
            <path d="M5 5L19 19M5 19L19 5" stroke="white" strokeWidth="3" strokeLinecap="round" />
          </svg>
        </Round>
        <div style={{ flex: 1 }} />
        <span style={{ ...T, fontWeight: 400, fontSize: 15 * PT, color: C.orange, paddingTop: 14 * PT }}>Таймер</span>
        <span style={{ ...T, fontWeight: 400, fontSize: 44 * PT, color: C.orange, letterSpacing: -PT, fontVariantNumeric: "tabular-nums" }}>{mmss(297 - Math.floor(t / fps))}</span>
      </div>
    ),
  },
  {
    from: 1080,
    shape: S.torch,
    content: (t) => {
      const level = interpolate(t, [20, 60, 90], [0.55, 1, 0.8], { ...clamp, easing: ease });
      const glow = 0.92 + 0.08 * Math.sin(t / 8);
      return (
        <div style={{ position: "absolute", inset: 0 }}>
          <div
            style={{
              position: "absolute",
              left: 0,
              right: 0,
              top: 20 * PT,
              height: 125 * PT,
              clipPath: `polygon(50% 100%, ${50 - 36 * level}% 0%, ${50 + 36 * level}% 0%)`,
              background: `radial-gradient(70% 100% at 50% 100%, rgba(255,255,255,${0.95 * level * glow}) 0%, rgba(217,212,255,${0.5 * level}) 40%, rgba(142,135,255,0) 100%)`,
            }}
          />
          <div
            style={{
              position: "absolute",
              left: "50%",
              top: 143 * PT,
              width: 90 * PT * level * glow,
              height: 90 * PT * level * glow,
              transform: "translate(-50%,-50%)",
              borderRadius: "50%",
              background: `radial-gradient(circle, rgba(255,255,255,${0.9 * level}) 0%, rgba(185,180,255,0.3) 45%, rgba(0,0,0,0) 70%)`,
            }}
          />
          <div style={{ position: "absolute", left: "50%", top: 143 * PT, transform: "translateX(-50%)", display: "flex", flexDirection: "column", alignItems: "center" }}>
            <div style={{ width: 30 * PT, height: 14 * PT, background: "white", clipPath: "polygon(0 0,100% 0,78% 100%,22% 100%)" }} />
            <div style={{ width: 16 * PT, height: 36 * PT, background: "white", borderRadius: 5 * PT, marginTop: 2 * PT }} />
          </div>
          <div style={{ position: "absolute", right: 26 * PT, top: 40 * PT, ...T, fontSize: 14 * PT, opacity: 0.7 }}>☼</div>
        </div>
      );
    },
  },
  { from: 1205, shape: S.idle, content: () => null },
];

const islandAt = (frame: number) => {
  let i = 0;
  ISLAND.forEach((s, k) => {
    if (frame >= s.from) i = k;
  });
  return i;
};

const Island: React.FC<{ frame: number; fps: number }> = ({ frame, fps }) => {
  const i = islandAt(frame);
  const st = ISLAND[i];
  const previous = ISLAND[Math.max(0, i - 1)];
  const prev = previous.shape;
  const t = frame - st.from;
  // Пружина с отскоком — как стиль «Как Фрукт» в приложении
  const p = i === 0 ? 1 : spring({ frame: t, fps, config: { damping: 24, stiffness: 223, mass: 1 } });
  const mix = (a: number, b: number) => a + (b - a) * p;
  const w = mix(prev.w, st.shape.w) * PT;
  const h = mix(prev.h, st.shape.h) * PT;
  const r = mix(prev.r, st.shape.r) * PT;
  const presence = spring({ frame: t, fps, config: { damping: 73, stiffness: 1338, mass: 1 } });
  // Фиксируем размеры содержимого до перехода, чтобы строки не перестраивались на каждом кадре.
  const layer = (state: IslandState, time: number, opacity: number) => (
    <div style={{
      position: "absolute", top: 0, left: (w - state.shape.w * PT) / 2,
      width: state.shape.w * PT, height: state.shape.h * PT,
      scale: w / (state.shape.w * PT), transformOrigin: "50% 0%", opacity,
      filter: opacity >= 0.999 ? undefined : `blur(${9 * PT * Math.pow(1 - opacity, 1.5)}px)`,
    }}>{state.content(time, fps)}</div>
  );
  return (
    <div style={{ position: "absolute", top: 11 * PT, left: (SCREEN_W - w) / 2, width: w, height: h, borderRadius: r, background: "#000", overflow: "hidden" }}>
      <div style={{ position: "absolute", top: 12.5 * PT, left: w / 2 - 6 * PT, width: 12 * PT, height: 12 * PT, borderRadius: "50%", background: "#08080B", zIndex: 2 }} />
      {i > 0 && presence < 0.999 && layer(previous, st.from - previous.from - 1, 1 - presence)}
      {layer(st, t, presence)}
    </div>
  );
};

// ——— Камера: у каждой главы свой ракурс, переходы — «вжух» вбок ———
type Cam = { f: number; x: number; s: number; ry: number; rz: number };
const CAM: Cam[] = [
  { f: 110, x: 0, s: 1, ry: 0, rz: 0 },
  { f: 175, x: 0, s: 1.05, ry: -10, rz: 0 },
  { f: 205, x: 0, s: 1.22, ry: 0, rz: 0 }, // наезд на зарядку
  { f: 275, x: 30, s: 1.45, ry: 8, rz: -2 }, // компактная капсула крупно
  { f: 345, x: -40, s: 1.6, ry: 14, rz: 2 }, // музыка
  { f: 420, x: 0, s: 1.22, ry: -6, rz: 0 }, // плеер
  { f: 535, x: 40, s: 1.24, ry: -12, rz: -3 }, // звонок
  { f: 655, x: -30, s: 1.22, ry: 14, rz: 2 }, // уведомление
  { f: 780, x: 0, s: 1.75, ry: 0, rz: 0 }, // режим звука — крупно
  { f: 890, x: 30, s: 1.5, ry: -10, rz: -2 }, // таймер
  { f: 960, x: 0, s: 1.24, ry: 6, rz: 0 },
  { f: 1070, x: -20, s: 1.7, ry: -8, rz: 3 }, // фонарик
  { f: 1205, x: 0, s: 1, ry: 0, rz: 0 },
];

const camAt = (frame: number, fps: number) => {
  let i = 0;
  CAM.forEach((c, k) => {
    if (frame >= c.f) i = k;
  });
  const cur = CAM[i];
  const prev = CAM[Math.max(0, i - 1)];
  const p = spring({ frame: frame - cur.f, fps, config: { damping: 15, stiffness: 90, mass: 1 } });
  const m = (a: number, b: number) => a + (b - a) * p;
  return { x: m(prev.x, cur.x), s: m(prev.s, cur.s), ry: m(prev.ry, cur.ry), rz: m(prev.rz, cur.rz) };
};

const BEAT = (30 * 60) / 112;

/** Удары: пульс в такт музыке и «подскок» при каждой смене острова */
const kicks = (frame: number) => {
  let beat = 0;
  if (frame >= 110 && frame < 1235) {
    const ph = (frame - 110) % BEAT;
    beat = Math.exp(-ph / 3.5);
  }
  let punch = 0;
  ISLAND.forEach((st) => {
    const d = frame - st.from;
    if (st.from > 0 && d >= 0 && d < 20) punch = Math.max(punch, Math.exp(-d / 4));
  });
  return { beat, punch };
};

/** Резкий сдвиг вбок со смазом на стыке глав */
const whip = (frame: number) => {
  let x = 0;
  let blur = 0;
  CHAPTERS.forEach((c, i) => {
    if (i === 0) return;
    const d = frame - c.from;
    if (d > -8 && d < 10) {
      const dir = i % 2 ? 1 : -1;
      const k = d < 0 ? (d + 8) / 8 : 1 - d / 10;
      x += dir * 260 * Math.sin((Math.PI / 2) * k) * (d < 0 ? 1 : -1);
      blur = Math.max(blur, 18 * k);
    }
  });
  return { x, blur };
};

const Phone: React.FC<{ frame: number; fps: number }> = ({ frame, fps }) => {
  const reveal = spring({ frame: frame - 110, fps, config: { damping: 200, stiffness: 60 } });
  const outro = interpolate(frame, [1235, 1290], [0, 1], { ...clamp, easing: ease });
  const cam = camAt(frame, fps);
  const { beat, punch } = kicks(frame);
  const w = whip(frame);
  const y = interpolate(reveal, [0, 1], [700, 0]) + outro * 900 + Math.sin(frame / 40) * 10;
  const scale = interpolate(reveal, [0, 1], [1.25, 1]) * cam.s * (1 + 0.012 * beat + 0.05 * punch);
  const tilt = interpolate(reveal, [0, 1], [18, 0]) + Math.sin(frame / 55) * 2;
  return (
    <div
      style={{
        position: "absolute",
        left: (1080 - PHONE_W) / 2,
        top: 760,
        width: PHONE_W,
        height: 1900,
        transform: `translateX(${cam.x + w.x}px) translateY(${y}px) perspective(2400px) rotateX(${tilt}deg) rotateY(${cam.ry}deg) rotateZ(${cam.rz}deg) scale(${scale})`,
        transformOrigin: "50% 0%",
        opacity: reveal * (1 - outro),
        filter: w.blur > 0.5 ? `blur(${w.blur}px)` : undefined,
      }}
    >
      <div style={{ position: "absolute", inset: 0, borderRadius: 150, background: "linear-gradient(160deg,#5B5A63,#2A2930 40%,#4A4952)", boxShadow: "0 40px 120px rgba(120,110,255,0.25)" }} />
      {/* Блик на корпусе, бегущий при поворотах */}
      <div style={{ position: "absolute", inset: 0, borderRadius: 150, background: `linear-gradient(${110 + cam.ry * 4}deg, rgba(255,255,255,0) 40%, rgba(255,255,255,0.18) 50%, rgba(255,255,255,0) 60%)` }} />
      <div style={{ position: "absolute", inset: 22, borderRadius: 130, overflow: "hidden", background: "radial-gradient(120% 70% at 50% 0%, #4B4680 0%, #23203A 45%, #0E0D16 100%)" }}>
        <div style={{ position: "absolute", top: 16 * PT, left: 30 * PT, right: 30 * PT, display: "flex", justifyContent: "space-between", alignItems: "center", ...T, fontSize: 16 * PT }}>
          <span>9:41</span>
          <Battery level={80} color="white" w={24 * PT} h={11 * PT} />
        </div>
        <Island frame={frame} fps={fps} />
      </div>
    </div>
  );
};

// ——— Фон: пятна света в цвет главы ———
const CHAPTER_COLORS = ["#7C6CFF", "#34C759", "#F472B6", "#34C759", "#0A84FF", "#FF453A", "#FF9F0A", "#FFF3B0"];

const Lights: React.FC<{ frame: number }> = ({ frame }) => {
  let idx = 0;
  CHAPTERS.forEach((c, i) => {
    if (frame >= c.from) idx = i + 1;
  });
  const color = CHAPTER_COLORS[Math.min(idx, CHAPTER_COLORS.length - 1)];
  const { beat } = kicks(frame);
  const vis = interpolate(frame, [110, 170, 1230, 1300], [0, 1, 1, 0.35], clamp);
  const blob = (x: number, y: number, size: number, op: number) => (
    <div
      style={{
        position: "absolute",
        left: x - size / 2,
        top: y - size / 2,
        width: size,
        height: size,
        borderRadius: "50%",
        background: `radial-gradient(circle, ${color} 0%, rgba(0,0,0,0) 65%)`,
        opacity: op * vis,
      }}
    />
  );
  return (
    <AbsoluteFill style={{ filter: "blur(40px)" }}>
      {blob(540 + Math.sin(frame / 37) * 320, 1250 + Math.cos(frame / 51) * 260, 1100, 0.32 + 0.1 * beat)}
      {blob(540 + Math.cos(frame / 29) * 380, 700 + Math.sin(frame / 43) * 200, 800, 0.18)}
    </AbsoluteFill>
  );
};

// ——— Заголовки глав ———
type Chapter = { from: number; to: number; title: string; sub: string };
export const CHAPTERS: Chapter[] = [
  { from: 175, to: 340, title: "Зарядка.", sub: "Широко — когда важно.\nКомпактно — всегда." },
  { from: 345, to: 530, title: "Музыка.", sub: "Любой плеер. Обложка, волна\nи текст песни в такт." },
  { from: 535, to: 650, title: "Звонки.", sub: "Ответить — одним касанием.\nС любой звонилкой." },
  { from: 655, to: 775, title: "Уведомления.", sub: "Сообщения обтекают камеру —\nкак на iPhone." },
  { from: 780, to: 885, title: "Режим звука.", sub: "Остров вздрагивает.\nКолокольчик качается." },
  { from: 890, to: 1065, title: "Таймер.", sub: "Время — всегда на виду.\nПауза в один жест." },
  { from: 1070, to: 1200, title: "Фонарик.", sub: "Свайп — ярче.\nКасание — выключить." },
];

const Headline: React.FC<{ frame: number; c: Chapter }> = ({ frame, c }) => {
  const t = frame - c.from;
  const len = c.to - c.from;
  const outA = interpolate(t, [len - 12, len], [1, 0], clamp);
  const outY = interpolate(t, [len - 12, len], [0, -40], clamp);
  const subIn = interpolate(t, [12, 30], [0, 1], { ...clamp, easing: ease });
  return (
    <div style={{ position: "absolute", top: 230, left: 0, right: 0, textAlign: "center", opacity: outA, transform: `translateY(${outY}px)` }}>
      <div style={{ ...T, fontWeight: 700, fontSize: 124, letterSpacing: -3, display: "flex", justifyContent: "center" }}>
        {Array.from(c.title).map((ch, i) => {
          const k = spring({ frame: t - i * 1.6, fps: 30, config: { damping: 13, stiffness: 160 } });
          return (
            <span
              key={i}
              style={{
                display: "inline-block",
                opacity: Math.min(1, k * 1.4),
                transform: `translateY(${(1 - k) * 70}px) scale(${0.6 + 0.4 * k})`,
                filter: `blur(${Math.max(0, 1 - k) * 12}px)`,
                whiteSpace: "pre",
              }}
            >
              {ch}
            </span>
          );
        })}
      </div>
      <div style={{ ...T, whiteSpace: "pre-line", fontWeight: 600, fontSize: 46, lineHeight: 1.25, color: C.sub, marginTop: 24, opacity: subIn, transform: `translateY(${(1 - subIn) * 20}px)` }}>
        {c.sub}
      </div>
    </div>
  );
};

/** Текст появляется из размытия и снизу, как в роликах Apple */
const Reveal: React.FC<{ frame: number; at: number; children: React.ReactNode; style?: React.CSSProperties }> = ({ frame, at, children, style }) => {
  const k = interpolate(frame - at, [0, 20], [0, 1], { ...clamp, easing: ease });
  return <div style={{ opacity: k, filter: `blur(${(1 - k) * 16}px)`, transform: `translateY(${(1 - k) * 40}px)`, ...style }}>{children}</div>;
};

const GradientText: React.FC<{ children: React.ReactNode }> = ({ children }) => (
  <span style={{ background: GRADIENT, WebkitBackgroundClip: "text", backgroundClip: "text", color: "transparent" }}>{children}</span>
);

const Title: React.FC = () => (
  <GradientText>
    Динамический
    <br />
    остров.
  </GradientText>
);

const Intro: React.FC<{ frame: number }> = ({ frame }) => (
  <AbsoluteFill style={{ alignItems: "center", justifyContent: "center", opacity: interpolate(frame, [96, 112], [1, 0], clamp) }}>
    <Reveal frame={frame} at={6} style={{ ...T, fontSize: 64, color: C.sub }}>
      Знакомьтесь.
    </Reveal>
    <Reveal frame={frame} at={30} style={{ ...T, fontSize: 132, fontWeight: 700, letterSpacing: -4, marginTop: 20, textAlign: "center", whiteSpace: "normal", lineHeight: 1.05 }}>
      <Title />
    </Reveal>
    <Reveal frame={frame} at={58} style={{ ...T, fontSize: 64, marginTop: 28 }}>
      Для Android.
    </Reveal>
  </AbsoluteFill>
);

const MORE = ["Текст песен", "Наушники и заряд", "Wi‑Fi и режим полёта", "Загрузки", "Запись экрана", "Секундомер", "Свои цвета и жесты"];
export const MORE_AT = (i: number) => 1310 + i * 12;

const More: React.FC<{ frame: number }> = ({ frame }) => (
  <AbsoluteFill style={{ alignItems: "center", justifyContent: "center", opacity: interpolate(frame, [1440, 1460], [1, 0], clamp) }}>
    <Reveal frame={frame} at={1290} style={{ ...T, fontSize: 112, fontWeight: 700, letterSpacing: -3 }}>
      И ещё.
    </Reveal>
    <div style={{ marginTop: 50, display: "flex", flexDirection: "column", alignItems: "center", gap: 18 }}>
      {MORE.map((s, i) => (
        <Reveal
          key={s}
          frame={frame}
          at={MORE_AT(i)}
          style={{
            ...T,
            fontSize: 58,
            color: i % 2 ? "white" : C.lavender,
            translate: `${interpolate(frame - MORE_AT(i), [0, 14], [i % 2 ? 260 : -260, 0], { ...clamp, easing: ease })}px 0`,
          }}
        >
          {s}
        </Reveal>
      ))}
    </div>
  </AbsoluteFill>
);

const Outro: React.FC<{ frame: number }> = ({ frame }) => (
  <AbsoluteFill style={{ alignItems: "center", justifyContent: "center", paddingBottom: 200 }}>
    <Reveal frame={frame} at={1468} style={{ ...T, fontSize: 132, fontWeight: 700, letterSpacing: -4, textAlign: "center", whiteSpace: "normal", lineHeight: 1.05 }}>
      <Title />
    </Reveal>
    <Reveal frame={frame} at={1490} style={{ ...T, fontSize: 52, color: C.sub, marginTop: 30 }}>
      Бесплатно. Для Android.
    </Reveal>
    <Reveal frame={frame} at={1515} style={{ marginTop: 70 }}>
      <div style={{ ...T, fontSize: 40, color: "#000", background: "white", borderRadius: 999, padding: "26px 56px" }}>Скачать на GitHub</div>
    </Reveal>
    <Reveal frame={frame} at={1530} style={{ ...T, fontWeight: 400, fontSize: 34, color: C.sub, marginTop: 34 }}>
      github.com/Akira9021/Dynamic-Island-
    </Reveal>
  </AbsoluteFill>
);

export const PROMO_FRAMES = 1620;

export const IslandPromo: React.FC = () => {
  useInter();
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  return (
    <AbsoluteFill style={{ background: "#000" }}>
      <Audio src={staticFile("audio/promo.mp3")} />
      <Lights frame={frame} />
      {frame < 115 ? <Intro frame={frame} /> : null}
      {frame >= 100 && frame < 1300 ? <Phone frame={frame} fps={fps} /> : null}
      {CHAPTERS.map((c) => (frame >= c.from && frame < c.to ? <Headline key={c.title} frame={frame} c={c} /> : null))}
      {frame >= 1280 && frame < 1465 ? <More frame={frame} /> : null}
      {frame >= 1460 ? <Outro frame={frame} /> : null}
    </AbsoluteFill>
  );
};
