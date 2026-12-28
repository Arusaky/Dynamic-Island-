import React from "react";
import { AbsoluteFill } from "remotion";
import {
  amber,
  Art,
  beat,
  center,
  ease,
  fade,
  fill,
  Glyph,
  key,
  lilac,
  pink,
  pop,
  Ring,
  row,
  sheet,
  Wave,
} from "./Visuals";

export type SceneProps = { t: number; en: boolean };
const ends = { ...row, justifyContent: "space-between" } as const;
const button: React.CSSProperties = {
  ...center,
  background: "#232323",
  borderRadius: 90,
  gap: 12,
  fontSize: 32,
  height: 90,
};
const ellipse = (size: number, background: string): React.CSSProperties => ({
  ...center,
  width: size,
  height: size,
  borderRadius: "50%",
  background,
});
const number: React.CSSProperties = {
  fontVariantNumeric: "tabular-nums",
  letterSpacing: -1,
};
const notchWidth = 820;
const Brief: React.FC<SceneProps> = ({ t, en }) => {
  const turn = ease(t, 275, 296);
  const n = Math.floor(4570 + 1470 * ease(t, 280, 320));
  return (
    <div style={{ ...sheet, padding: "78px 44px 20px", fontSize: 31 }}>
      <div style={{ ...ends, padding: "0 29px", height: 51 }}>
        <div style={{ transform: "rotate(180deg)", opacity: 0.4 + 0.6 * turn }}>
          <Glyph name="right" size={34} />
        </div>
        {en ? "Brief" : "Сводка"}
        <Glyph name="right" size={34} />
      </div>
      <div style={{ ...center, gap: 10, height: 22 }}>
        {[0, 1, 2].map((i) => (
          <div
            key={i}
            style={{
              ...ellipse(10, "white"),
              opacity:
                i === 0 ? 1 - turn * 0.73 : i === 1 ? 0.27 + 0.73 * turn : 0.27,
            }}
          />
        ))}
      </div>
      <div
        style={{
          position: "relative",
          borderRadius: 40,
          height: 250 - 45 * turn,
          background: "#101011",
          marginTop: 16,
          overflow: "hidden",
        }}
      >
        <div
          style={{
            ...sheet,
            padding: "20px 24px",
            transform: `translateY(${-turn * 100}%) scale(${1 - turn * 0.08})`,
            opacity: 1 - turn,
          }}
        >
          <div style={{ color: lilac, fontSize: 26 }}>
            {en ? "Date and time" : "Дата и время"}
          </div>
          <div style={{ fontWeight: 400, fontSize: 81, lineHeight: 1.26 }}>
            09:41
          </div>
          <div style={{ fontSize: 28, fontWeight: 400, opacity: 0.88 }}>
            {en ? "Monday, December 28" : "Понедельник, 28 декабря"}
          </div>
          <div style={{ ...row, gap: 13, marginTop: 15, fontSize: 25 }}>
            <div
              style={{
                width: 45,
                height: 23,
                padding: 3,
                border: "2px solid #fff9",
                borderRadius: 7,
              }}
            >
              <div
                style={{
                  background: "white",
                  width: "80%",
                  height: "100%",
                  borderRadius: 3,
                }}
              />
            </div>
            84%
          </div>
        </div>
        <div
          style={{
            ...sheet,
            padding: "24px 28px",
            transform: `translateY(${(1 - turn) * 100}%)`,
            opacity: turn,
          }}
        >
          <div style={{ color: lilac, fontSize: 27 }}>
            {en ? "Steps today" : "Шаги сегодня"}
          </div>
          <div style={{ ...ends, marginTop: 16 }}>
            <div style={{ ...number, fontSize: 77 }}>
              {n.toLocaleString(en ? "en-US" : "ru-RU")}
            </div>
            <Ring size={98} n={n / 8000} color="#ff476d">
              <Glyph name="activity" size={48} color="#ff476d" />
            </Ring>
          </div>
        </div>
      </div>
      <div style={{ ...row, gap: 19, marginTop: 32 }}>
        <div
          style={{
            ...ends,
            width: 380,
            height: 98,
            background: "#171717",
            padding: "0 13px",
            borderRadius: 70,
          }}
        >
          <div style={ellipse(73, "#333")}>−</div>5 {en ? "min" : "мин"}
          <div style={ellipse(73, "#333")}>+</div>
        </div>
        <div
          style={{
            ...button,
            flex: 1,
            height: 98,
            background: amber,
            color: "#14100a",
          }}
        >
          <Glyph name="go" size={30} />
          {en ? "Timer" : "Таймер"}
        </div>
      </div>
      <div style={{ ...row, gap: 20, marginTop: 24 }}>
        <div style={{ ...button, flex: 1 }}>
          <Glyph name="watch" size={36} />
          {en ? "Stopwatch" : "Секундомер"}
        </div>
        <div style={{ ...button, flex: 1 }}>
          <Glyph name="torch" size={34} />
          {en ? "Flashlight" : "Фонарик"}
        </div>
      </div>
    </div>
  );
};
const Music: React.FC<SceneProps> = ({ t }) => {
  const open = ease(t, 419, 439) * (1 - ease(t, 514, 527));
  const p = 0.313 + (t - 420) / 6840;
  const transition = pop(t, 356);
  return (
    <AbsoluteFill
      style={{
        opacity: fade(t, 354, 363),
        transform: `translateY(${(1 - transition) * 40}px)`,
      }}
    >
      <div
        style={{
          ...sheet,
          opacity: open,
          background:
            "radial-gradient(ellipse 29% 56% at 62% 36%,#795042 0%,#653d3a 84%,transparent 87%),linear-gradient(160deg,#2c0e1d,#6d283c 70%,#833c47)",
        }}
      />
      <div
        style={{
          ...ends,
          position: "relative",
          margin: 20 + 23 * open,
          alignItems: "center",
          height: 51 + 58 * open,
        }}
      >
        <Art size={51 + 58 * open} />
        <div
          style={{
            flex: 1,
            marginLeft: 25,
            opacity: open,
            transform: `translateY(${35 * (1 - open)}px)`,
            position: "absolute",
            left: 112,
            top: 6,
          }}
        >
          <div style={{ fontSize: 41 }}>Night Drive</div>
          <div
            style={{
              fontSize: 33,
              opacity: 0.82,
              marginTop: 4,
              fontWeight: 400,
            }}
          >
            Alex · Demo
          </div>
        </div>
        <Wave t={t} size={50 + 15 * open} />
      </div>
      <div
        style={{
          position: "absolute",
          top: 192,
          left: 48,
          right: 48,
          opacity: open,
          transform: `translateY(${(1 - open) * 65}px)`,
        }}
      >
        <div style={{ ...ends, color: "#ffe1e7", fontSize: 26, ...number }}>
          1:{String(13 + Math.floor((t - 420) / 30)).padStart(2, "0")}
          <svg width="530" height="50" viewBox="0 0 530 50">
            <path
              d="M0 25H530"
              stroke="#fff4"
              strokeWidth="7"
              strokeLinecap="round"
            />
            <polyline
              stroke="#ffbad0"
              strokeWidth="7"
              strokeLinecap="round"
              fill="none"
              points={Array.from({ length: 92 }, (_, i) =>
                [
                  (i / 91) * p * 530,
                  25 +
                    Math.sin(i * 0.45 - t * 0.31) *
                      (6 + 5 * beat(t)) *
                      Math.sin((i * Math.PI) / 91) ** 0.35,
                ].join(","),
              ).join(" ")}
            />
            <circle cx={530 * p} cy="25" r="9" fill="#ffbad0" />
          </svg>
          −2:{String(35 - Math.floor((t - 420) / 30)).padStart(2, "0")}
        </div>
        <div style={{ ...center, gap: 80, marginTop: 29 }}>
          <Glyph name="prev" size={64} />
          <Glyph name="pause" size={70} />
          <Glyph name="next" size={64} />
          <div style={{ position: "absolute", right: 0 }}>
            <Glyph name="air" size={48} />
          </div>
        </div>
      </div>
    </AbsoluteFill>
  );
};

const Chat: React.FC<SceneProps> = ({ t, en }) => {
  const u = ease(t, 685, 707);
  const a = ease(t, 713, 733);
  const sent = pop(t, 747);
  return (
    <AbsoluteFill style={{ opacity: fade(t, 663, 677) }}>
      <div
        style={{
          ...ellipse(95 + u * 5, "linear-gradient(135deg,#62ceff,#0076fa)"),
          position: "absolute",
          left: 1 + u * 44,
          top: 2 + u * 39,
          transform: `scale(${pop(t, 666)})`,
        }}
      >
        <Glyph name="send" size={57} />
      </div>
      <div
        style={{
          position: "absolute",
          left: 175,
          top: 41,
          opacity: u,
          width: 590,
        }}
      >
        <div style={{ ...ends, fontSize: 40 }}>
          {en ? "Alex" : "Саша"}
          <span style={{ fontSize: 26, opacity: 0.6 }}>
            {en ? "now" : "сейчас"}
          </span>
        </div>
        <div
          style={{
            fontSize: 34,
            marginTop: 13,
            fontWeight: 400,
            color: "#afafba",
          }}
        >
          {en ? "Coffee after work?" : "За кофе после работы?"}
        </div>
        <div
          style={{
            fontSize: 34,
            marginTop: 11,
            opacity: a,
            transform: `translateY(${(1 - a) * 36}px)`,
          }}
        >
          {en ? "Meet at six?" : "Встретимся в шесть?"}
        </div>
      </div>
      <div
        style={{
          position: "absolute",
          left: 44,
          right: 44,
          top: 183 + a * 65,
          opacity: u,
        }}
      >
        <div style={{ ...row, gap: 20, opacity: 1 - clampSent(sent) }}>
          <div
            style={{
              ...button,
              width: 300,
              color: lilac,
              transform: `scale(${1 - 0.08 * key(t, [738, 743, 746], [0, 1, 0])})`,
            }}
          >
            {en ? "Reply" : "Ответить"}
          </div>
          <div style={{ ...button, flex: 1, color: lilac }}>
            {en ? "Mark as read" : "Прочитано"}
          </div>
        </div>
        <div
          style={{
            ...button,
            ...sheet,
            opacity: clampSent(sent),
            transform: `scale(${0.65 + 0.35 * sent})`,
            color: "#41da89",
          }}
        >
          <Glyph name="tick" />
          {en ? "Sent" : "Отправлено"}
        </div>
      </div>
    </AbsoluteFill>
  );
};
const clampSent = (n: number) => Math.min(1, Math.max(0, n));
const Score: React.FC<SceneProps> = ({ t, en }) => {
  const flight = ease(t, 836, 852);
  return (
    <AbsoluteFill style={{ padding: "40px 54px" }}>
      <div
        style={{
          opacity: 1 - flight,
          transform: `translateX(${-flight * 800}px)`,
        }}
      >
        <div style={{ ...row, color: "#66ffd8", fontSize: 32, gap: 20 }}>
          <Glyph name="sport" />
          67′
        </div>
        <div style={{ ...row, fontSize: 66, marginTop: 12 }}>
          NTH{"\u00a0"}
          <div style={{ height: 83, overflow: "hidden" }}>
            <div
              style={{
                transform: `translateY(${-82 * pop(t, 805, 16)}px)`,
                lineHeight: "82px",
              }}
            >
              1<br />2
            </div>
          </div>
          –1 STH
        </div>
        <div
          style={{
            marginTop: 9,
            fontSize: 35,
            color: "#49dd85",
            opacity: ease(t, 805, 816),
          }}
        >
          {en ? "Goal" : "Гол"}
        </div>
      </div>
      <div
        style={{
          position: "absolute",
          left: 54,
          right: 54,
          opacity: flight,
          transform: `translateX(${(1 - flight) * 800}px)`,
        }}
      >
        <div style={{ ...row, color: "#72caff", fontSize: 34, gap: 20 }}>
          <Glyph name="plane" />
          DI 104
        </div>
        <div style={{ fontSize: 66, marginTop: 12 }}>
          {en ? "Gate B12" : "Выход B12"}
        </div>
        <div
          style={{
            opacity: 0.75,
            marginTop: 10,
            fontSize: 32,
            fontWeight: 400,
          }}
        >
          {en ? "Boarding · 18:40 · Paris" : "Посадка · 18:40 · Париж"}
        </div>
      </div>
    </AbsoluteFill>
  );
};
const Timers: React.FC<SceneProps> = ({ t, en }) => {
  const open = ease(t, 960, 980);
  return (
    <AbsoluteFill style={{ padding: 18 + 26 * open }}>
      <div style={{ ...ends, height: 56 }}>
        <Glyph name="timer" size={49} color={amber} />
        <span
          style={{
            fontSize: 39,
            opacity: open,
            position: "absolute",
            left: 120,
          }}
        >
          {en ? "My timers" : "Мои таймеры"}
        </span>
        <span style={{ ...number, color: amber, fontSize: 43 }}>
          {open < 0.5 ? "0:" + String(49 - Math.floor((t - 900) / 30)) : "+"}
        </span>
      </div>
      {[
        "0:" + String(47 - Math.floor((t - 960) / 30)),
        "4:" + String(58 - Math.floor((t - 960) / 30)),
      ].map((time, i) => (
        <div
          key={i}
          style={{
            ...ends,
            borderRadius: 44,
            height: 127,
            marginTop: 21,
            padding: "0 29px",
            background: "#181819",
            opacity: fade(t, 963 + 6 * i, 979 + 6 * i),
            transform: `translateY(${(1 - pop(t, 963 + i * 6)) * 72}px)`,
          }}
        >
          <div style={{ ...row, gap: 22, fontSize: 34 }}>
            <Ring
              size={67}
              n={(i ? 0.89 : 0.28) - (t - 960) / 5000}
              width={8}
            />
            {i ? (en ? "Tea" : "Чай") : en ? "Coffee" : "Кофе"}
          </div>
          <div style={{ ...row, gap: 29, fontSize: 46, ...number }}>
            {time}
            <div style={ellipse(76, "#41290e")}>
              <Glyph name="pause" size={38} color={amber} />
            </div>
          </div>
        </div>
      ))}
    </AbsoluteFill>
  );
};
const Torch: React.FC<SceneProps> = ({ t }) => {
  const a = key(
    t,
    [1080, 1100, 1140, 1167, 1191, 1206],
    [0, 0.36, 1, 0.48, 0.95, 0.15],
  );
  const w = 104 + 250 * a;
  return (
    <div style={{ ...fill, opacity: fade(t, 1083, 1095) }}>
      <svg width="510" height="680" viewBox="0 0 510 680">
        <defs>
          <radialGradient id="lamp">
            <stop stopColor="#fff" />
            <stop offset=".18" stopColor="#f7f5ff" stopOpacity=".93" />
            <stop offset=".42" stopColor="#d3d5ff" stopOpacity=".49" />
            <stop offset=".75" stopColor="#b6bae3" stopOpacity=".09" />
            <stop offset="1" stopColor="#969bca" stopOpacity="0" />
          </radialGradient>
          <linearGradient id="beam" x1="0" x2="0" y1="1" y2="0">
            <stop stopColor="#fff" />
            <stop offset="1" stopColor="#ebedff" stopOpacity="0" />
          </linearGradient>
        </defs>
        <path
          d="M75 253 Q255 84 435 253"
          fill="none"
          stroke="#555562"
          strokeWidth="4"
        />
        <path
          d="M75 253 Q255 84 435 253"
          fill="none"
          stroke="#e8e9ff"
          strokeLinecap="round"
          strokeWidth="5"
          pathLength={1}
          strokeDasharray={a + " 1"}
        />
        <ellipse
          cx="255"
          cy="391"
          rx={w * 0.79}
          ry={260 * a + 66}
          fill="url(#lamp)"
          opacity={a * 0.73}
        />
        <path
          d={`M237 443 L${255 - w * 0.6} 195H${255 + w * 0.6} L273 443Z`}
          fill="url(#beam)"
          opacity={a * 0.51}
        />
        <ellipse cx="255" cy="434" rx="129" ry="118" fill="url(#lamp)" />
        <rect x="223" y="469" width="64" height="15" rx="7" fill="#fff" />
        <path d="M224 493h62l-16 29v70q0 8-8 8h-14q-8 0-8-8v-70z" fill="#fff" />
      </svg>
      <div
        style={{
          position: "absolute",
          right: 34,
          top: 246,
          opacity: 0.42 + a * 0.58,
        }}
      >
        <Glyph name="sun" size={39} />
      </div>
    </div>
  );
};
const shapes: [number, number, number][] = [
  [110, 285, 87],
  [175, 285, 87],
  [205, notchWidth, 726],
  [275, notchWidth, 681],
  [333, 285, 87],
  [355, 415, 91],
  [420, 830, 400],
  [514, 415, 91],
  [646, 285, 87],
  [665, 98, 98],
  [686, 820, 316],
  [714, 820, 382],
  [773, 284, 87],
  [790, 820, 298],
  [883, 285, 87],
  [900, 340, 92],
  [960, 820, 449],
  [1062, 285, 87],
  [1080, 510, 680],
  [1205, 285, 87],
];
function body(t: number) {
  const i = shapes.reduce((index, [start], j) => (start <= t ? j : index), 0);
  const [at, w, h] = shapes[i];
  const [, pw, ph] = shapes[Math.max(0, i - 1)];
  const u = pop(t, at, at === 275 ? 24 : 19);
  const width = pw + (w - pw) * u,
    height = ph + (h - ph) * u;
  return { width, height };
}
export const Island: React.FC<SceneProps> = ({ t, en }) => {
  const { width, height } = body(t);
  const notch = ease(t, 173, 191) * (1 - ease(t, 334, 351));
  const drop = ease(t, 662, 678) * (1 - ease(t, 775, 789));
  const multi = ease(t, 543, 560) * (1 - ease(t, 630, 649));
  const color =
    t < 355
      ? lilac
      : t < 655
        ? pink
        : t < 775
          ? "#57aaff"
          : t < 887
            ? "#67f6d2"
            : t < 1070
              ? amber
              : "#dddfff";
  const h = Math.min(height, 90);
  const y =
    31 -
    31 * notch +
    drop *
      (118 +
        15 * Math.sin((t - 665) * 0.15) * Math.exp(-Math.max(t - 665, 0) / 20));
  const r = Math.min(height * 0.5, t >= 1070 ? 144 : 96);
  const props = { en, t };
  return (
    <AbsoluteFill>
      {drop > 0 ? (
        <>
          <div
            style={{
              position: "absolute",
              left: "50%",
              top: 31,
              transform: "translateX(-50%)",
              background: "black",
              borderRadius: 80,
              width: 285,
              height: 87,
              opacity: drop,
            }}
          />
          <div
            style={{
              position: "absolute",
              left: "50%",
              top: 81,
              transform: "translateX(-50%)",
              borderRadius: "50%",
              background: "black",
              width: 65,
              height: 90,
              opacity: 1 - ease(t, 674, 684),
            }}
          />
        </>
      ) : null}
      <div
        style={{
          position: "absolute",
          top: y,
          left: "50%",
          width,
          height,
          transform: "translateX(-50%)",
          borderRadius: `${(1 - notch) * r}px ${(1 - notch) * r}px ${r}px ${r}px`,
          background: "black",
          boxShadow: `0 25px 88px #10091b55,0 0 ${Math.round(45 + 20 * beat(t))}px ${color}44`,
        }}
      >
        {notch > 0.01
          ? [0, 1].map((i) => (
              <svg
                key={i}
                viewBox="0 0 40 40"
                style={{
                  position: "absolute",
                  width: 40 * notch,
                  height: 40 * notch,
                  top: 0,
                  [i ? "right" : "left"]: -40 * notch + 1,
                  transform: i ? "scaleX(-1)" : "",
                }}
              >
                <path d="M0 0H40V40Q40 0 0 0" />
              </svg>
            ))
          : null}
        <div
          style={{
            ...sheet,
            borderRadius: "inherit",
            overflow: "hidden",
            opacity: 1,
          }}
        >
          {t >= 205 && t < 346 ? (
            <div
              style={{
                ...sheet,
                opacity: fade(t, 209, 221) * (1 - fade(t, 332, 340)),
              }}
            >
              <Brief {...props} />
            </div>
          ) : null}
          {t >= 355 && t < 660 ? (
            <div style={{ ...sheet, opacity: 1 - fade(t, 643, 656) }}>
              <Music {...props} />
            </div>
          ) : null}
          {t >= 665 && t < 787 ? (
            <div style={{ ...sheet, opacity: 1 - fade(t, 772, 781) }}>
              <Chat {...props} />
            </div>
          ) : null}
          {t >= 790 && t < 898 ? (
            <div
              style={{
                ...sheet,
                opacity: fade(t, 791, 804) * (1 - fade(t, 880, 892)),
              }}
            >
              <Score {...props} />
            </div>
          ) : null}
          {t >= 900 && t < 1073 ? (
            <div
              style={{
                ...sheet,
                opacity: fade(t, 900, 910) * (1 - fade(t, 1059, 1069)),
              }}
            >
              <Timers {...props} />
            </div>
          ) : null}
          {t >= 1080 && t < 1219 ? (
            <div style={{ ...sheet, opacity: 1 - fade(t, 1203, 1213) }}>
              <Torch {...props} />
            </div>
          ) : null}
        </div>
        {multi > 0
          ? [-1, 1].map((side) => (
              <div
                key={side}
                style={{
                  ...ellipse(h, "black"),
                  position: "absolute",
                  top: 0,
                  left: "50%",
                  opacity: multi,
                  transform: `translateX(-50%) translateX(${side * (width / 2 + 74) * (side === 1 ? multi : ease(t, 562, 583) * (1 - ease(t, 625, 647)))}px) scale(${side === 1 ? multi : ease(t, 562, 583) * (1 - ease(t, 625, 642))})`,
                }}
              >
                {side === 1 ? (
                  <Ring size={59} n={0.71 - (t - 542) * 0.001}>
                    <Glyph name="pause" color={amber} size={24} />
                  </Ring>
                ) : (
                  <Glyph name="torch" size={49} color="#ffe455" />
                )}
              </div>
            ))
          : null}
      </div>
    </AbsoluteFill>
  );
};
