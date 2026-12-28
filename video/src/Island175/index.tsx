import React from "react";
import {
  AbsoluteFill,
  Audio,
  Sequence,
  staticFile,
  useCurrentFrame,
} from "remotion";
import { useInter } from "../IslandPromo";
import { Island, SceneProps } from "./Cards";
import {
  beat,
  center,
  ease,
  fade,
  Glyph,
  gradient,
  key,
  lilac,
  pop,
  row,
  sheet,
  Wallpaper,
  Wave,
} from "./Visuals";

const colors = [
  "#9e80ff",
  "#f58bab",
  "#dbbdff",
  "#77baff",
  "#79e7d4",
  "#ffb456",
  "#dddfff",
];
const Chapter: React.FC<{
  title: string;
  subtitle: string;
  accent: number;
  span: number;
}> = ({ title, subtitle, accent, span }) => {
  const t = useCurrentFrame();
  const open = pop(t, 0, 20);
  const line = pop(t, 4, 20);
  const end = ease(t, span - 11, span);
  return (
    <div
      style={{
        position: "absolute",
        left: 0,
        right: 0,
        textAlign: "center",
        top: 175,
        opacity: fade(t, 0, 8) * (1 - end),
        transform: `translateY(${(1 - open) * 93 - end * 60}px)`,
      }}
    >
      <div
        style={{
          ...center,
          gap: 18,
          marginBottom: 32,
          fontSize: 27,
          letterSpacing: 4,
          fontWeight: 600,
          color: "#d1cfe0",
        }}
      >
        <span style={{ color: colors[accent] }}>1.7.5</span>
        <div style={{ height: 2, width: 50, background: colors[accent] }} />
        <div>DYNAMIC ISLAND</div>
      </div>
      <div style={{ overflow: "hidden", height: 145 }}>
        <div
          style={{
            fontWeight: 700,
            fontSize: title.length > 15 ? 89 : title.length > 12 ? 101 : 114,
            letterSpacing: -5,
            lineHeight: 1.2,
            transform: `translateY(${(1 - open) * 135}px)`,
          }}
        >
          {title}
          <span style={{ color: colors[accent] }}>.</span>
        </div>
      </div>
      <div
        style={{
          fontWeight: 400,
          color: "#dcdbe6",
          fontSize: 47,
          letterSpacing: -1.55,
          lineHeight: 1.23,
          whiteSpace: "pre-line",
          opacity: fade(t, 4, 16),
          transform: `translateY(${(1 - line) * 70}px)`,
        }}
      >
        {subtitle}
      </div>
    </div>
  );
};

const TitleCard: React.FC<{ en: boolean; last?: boolean }> = ({
  en,
  last = false,
}) => {
  const t = useCurrentFrame();
  const arm = pop(t, 5);
  const reveal = ease(t, 6, 36);
  const end = last ? 0 : ease(t, 91, 117);
  const p = pop(t, 15, 20);
  const live = beat(t + 2);
  return (
    <AbsoluteFill
      style={{
        ...center,
        opacity: (1 - end) * fade(t, 0, 6),
        transform: `scale(${1 + end * 0.31 + 0.03 * ease(t, 20, 115)})`,
      }}
    >
      <div
        style={{
          ...center,
          position: "absolute",
          top: 145,
          fontSize: 27,
          letterSpacing: 7,
          color: "#d6d3ee",
          gap: 25,
          opacity: reveal,
        }}
      >
        <div style={{ background: lilac, width: 64, height: 2 }} /> ARUSAKY
        STUDIO <div style={{ background: lilac, width: 64, height: 2 }} />
      </div>
      <div
        style={{
          position: "absolute",
          top: 317,
          fontSize: 95,
          fontWeight: 700,
          letterSpacing: -5,
          transform: `translateY(${(1 - p) * 105}px)`,
          opacity: fade(t, 12, 24),
        }}
      >
        Dynamic Island<span style={{ color: lilac }}>.</span>
      </div>
      <div
        style={{
          ...gradient,
          position: "absolute",
          top: 425,
          fontSize: 258,
          lineHeight: 1.12,
          letterSpacing: -18,
          fontWeight: 700,
          transform: `scale(${pop(t, 20, 19)})`,
        }}
      >
        1.7.5
      </div>
      <div
        style={{
          position: "absolute",
          top: 775,
          ...center,
          width: 840,
          height: 305,
          transform: `scale(${arm}) rotate(${(1 - arm) * -16}deg)`,
        }}
      >
        {[0, 1, 2, 3, 4].map((i) => (
          <div
            key={i}
            style={{
              position: "absolute",
              width: 680 + 115 * i,
              height: 308 + 39 * i,
              borderRadius: "50%",
              border: "2px solid #d5ccff",
              opacity: (0.54 - i * 0.091) * reveal,
              transform: `rotate(${-16 + i * 8 + 9 * Math.sin(t * 0.028 + i * 0.47)}deg) scale(${1 + 0.028 * live})`,
            }}
          />
        ))}
        <div
          style={{
            ...center,
            position: "relative",
            background: "#030306",
            boxShadow:
              "0 2px 3px #fff6 inset, 0 24px 60px #090315cc, 0 0 105px #b19dff99",
            borderRadius: 250,
            width: 217 + 407 * reveal,
            height: 200,
            overflow: "hidden",
            gap: 64 + 136 * reveal,
          }}
        >
          <div
            style={{
              ...center,
              width: 131,
              height: 131,
              background: "linear-gradient(145deg,#fbd7ee,#bcb3ff 60%,#8465ed)",
              borderRadius: 44,
              transform: `scale(${reveal}) rotate(${-75 * (1 - reveal)}deg)`,
            }}
          >
            <Glyph name="activity" size={89} color="#181331" />
          </div>
          <Wave size={132} t={t} color={lilac} />
        </div>
      </div>
      <div
        style={{
          position: "absolute",
          top: 1240,
          ...center,
          flexDirection: "column",
          opacity: fade(t, 32, 49),
          transform: `translateY(${(1 - pop(t, 34, 21)) * 76}px)`,
        }}
      >
        <div style={{ fontSize: 67, fontWeight: 600, letterSpacing: -2.7 }}>
          {last
            ? en
              ? "Available on GitHub"
              : "Уже на GitHub"
            : en
              ? "What’s new on Android?"
              : "Что нового на Android?"}
        </div>
        <div
          style={{
            marginTop: 30,
            fontSize: 39,
            letterSpacing: -1,
            color: "#d5cfff",
            fontWeight: 400,
          }}
        >
          {last
            ? "github.com/Arusaky/Dynamic-Island-"
            : en
              ? "Turn up the sound"
              : "Включите звук"}
        </div>
        {last ? (
          <div
            style={{
              marginTop: 42,
              ...center,
              gap: 10,
              color: lilac,
              fontSize: 31,
              letterSpacing: 0.1,
            }}
          >
            Android 8+ · {en ? "Free · No ads" : "Бесплатно · Без рекламы"}
          </div>
        ) : (
          <div style={{ marginTop: 31, ...center, gap: 10 }}>
            {Array.from({ length: 19 }, (_, i) => (
              <div
                key={i}
                style={{
                  background: lilac,
                  borderRadius: 6,
                  width: 6,
                  height:
                    8 + (17 + 18 * live) * Math.sin(i * 0.27 + t * 0.16) ** 2,
                }}
              />
            ))}
          </div>
        )}
      </div>
    </AbsoluteFill>
  );
};

const Phone: React.FC<SceneProps> = ({ t, en }) => {
  const fly = pop(t, 109, 23),
    out = ease(t, 1235, 1291);
  const times = [
    110, 165, 204, 258, 330, 355, 403, 450, 524, 550, 612, 654, 704, 768, 798,
    870, 909, 965, 1055, 1095, 1170, 1217, 1268,
  ];
  const zoom = key(
    t,
    times,
    [
      0.56, 1.08, 1.07, 1.11, 1.095, 1.44, 1.53, 1.1, 1.35, 1.28, 1.26, 1.09,
      1.085, 1.1, 1.05, 1.12, 1.45, 1.07, 1.08, 1.25, 1.27, 1.07, 0.59,
    ],
  );
  const tilt = key(
    t,
    times,
    [
      -26, -9, -5, 2, 6, 12, 6, 0, -8, -10, 5, 4, -3, 6, 8, -3, -12, -6, 5, -11,
      6, 10, 26,
    ],
  );
  const punch = Math.max(
    ...[205, 275, 355, 420, 545, 665, 790, 900, 960, 1080, 1205].map((at) =>
      Math.exp(-((t - at) ** 2) / 43),
    ),
  );
  const y = key(
    t,
    times,
    [
      1200, 690, 645, 622, 620, 789, 775, 703, 790, 810, 760, 690, 662, 650,
      712, 690, 760, 714, 680, 615, 612, 727, 1646,
    ],
  );
  // Hide system indicators before the card or side circles occupy the status bar.
  const status = key(
    t,
    [
      168, 186, 338, 355, 393, 413, 649, 675, 766, 787, 889, 905, 944, 958,
      1209, 1222,
    ],
    [1, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1],
  );
  return (
    <div
      style={{
        position: "absolute",
        left: 70,
        top: y + (1 - fly) * 640,
        width: 940,
        height: 1900,
        borderRadius: 157,
        background:
          "linear-gradient(129deg,#565364,#eff1ff 13%,#9f99a9 22%,#434157 35%,#bdc1ce 51%,#242532 64%,#ccc)",
        boxShadow: "inset 0 0 0 3px #a5a5b1,0 22px 110px #000b",
        transformOrigin: "50% 12%",
        transform: `perspective(2650px) rotateY(${tilt}deg) rotateX(${(1 - fly) * 27 + 2.6 * Math.sin(t * 0.019)}deg) rotateZ(${tilt * 0.23}deg) scale(${zoom * (1 + 0.012 * punch + 0.003 * beat(t))})`,
        opacity: fade(t, 108, 124) * (1 - out),
      }}
    >
      <div
        style={{
          ...sheet,
          borderRadius: 157,
          background: `linear-gradient(${127 + tilt * 7}deg,transparent 35%,#fff9 47%,transparent 55%)`,
        }}
      />
      <div
        style={{
          position: "absolute",
          inset: 10,
          background: "#070709",
          borderRadius: 149,
        }}
      />
      <div
        style={{
          position: "absolute",
          inset: 28,
          borderRadius: 134,
          overflow: "hidden",
          background: "#222",
        }}
      >
        <Wallpaper t={t} />
        <div
          style={{
            ...row,
            justifyContent: "space-between",
            position: "absolute",
            left: 92,
            right: 95,
            top: 51,
            fontWeight: 700,
            fontSize: 35,
            opacity: status,
          }}
        >
          9:41
          <div style={{ ...row, gap: 19 }}>
            <div style={{ ...row, gap: 5, alignItems: "end" }}>
              {[12, 18, 24, 30].map((h) => (
                <div
                  key={h}
                  style={{
                    background: "white",
                    height: h,
                    width: 8,
                    borderRadius: 3,
                  }}
                />
              ))}
            </div>
            <div
              style={{
                width: 60,
                height: 30,
                border: "3px solid #fffb",
                padding: 3,
                borderRadius: 10,
              }}
            >
              <div
                style={{
                  width: "85%",
                  height: "100%",
                  background: "white",
                  borderRadius: 4,
                }}
              />
            </div>
          </div>
        </div>
        <Island t={t} en={en} />
      </div>
    </div>
  );
};

const Recap: React.FC<{ en: boolean }> = ({ en }) => {
  const t = useCurrentFrame();
  const list = en
    ? [
        "Custom card styles",
        "Activity glow",
        "Quick Share",
        "Camera & mic indicators",
        "VPN shortcut",
        "Haptic strength",
        "Settings backups",
      ]
    : [
        "Стили карточек",
        "Свечение событий",
        "Quick Share",
        "Камера и микрофон",
        "Кнопка VPN",
        "Сила вибрации",
        "Резервные копии",
      ];
  return (
    <AbsoluteFill
      style={{
        alignItems: "center",
        opacity: fade(t, 0, 12) * (1 - ease(t, 160, 187)),
        transform: `scale(${1 - 0.13 * ease(t, 160, 187)})`,
      }}
    >
      <div
        style={{
          position: "absolute",
          top: 172,
          fontSize: 107,
          fontWeight: 700,
          letterSpacing: -6,
          ...gradient,
        }}
      >
        {en ? "And more." : "И ещё."}
      </div>
      <div style={{ position: "absolute", top: 405, width: 860 }}>
        {list.map((title, i) => {
          const a = pop(t, 30 + i * 12, 18);
          return (
            <div
              key={title}
              style={{
                ...row,
                height: 150,
                gap: 37,
                opacity: fade(t, 30 + 12 * i, 39 + 12 * i),
                transform: `translateX(${110 * (1 - a)}px)`,
                borderBottom: "1px solid #ffffff27",
              }}
            >
              <div
                style={{
                  ...center,
                  width: 78,
                  height: 78,
                  borderRadius: 80,
                  background: colors[i] + "25",
                  transform: `scale(${a})`,
                }}
              >
                <Glyph name="tick" color={colors[i]} />
              </div>
              <div style={{ fontSize: 57, letterSpacing: -2 }}>{title}</div>
            </div>
          );
        })}
      </div>
    </AbsoluteFill>
  );
};

const Stage: React.FC<{ en: boolean }> = ({ en }) => {
  const t = useCurrentFrame();
  const hue = key(
    t,
    [0, 330, 410, 535, 665, 786, 890, 1070, 1230, 1460],
    [253, 247, 315, 271, 211, 179, 29, 256, 255, 255],
  );
  return (
    <AbsoluteFill
      style={{
        background: `radial-gradient(ellipse 75% 47% at ${51 + 11 * Math.sin(t / 102)}% 49%,hsl(${hue} 47% 32%) 0%,hsl(${hue} 45% 13%) 53%,#05050a 100%)`,
      }}
    >
      {t >= 109 && t < 1292 ? <Phone t={t} en={en} /> : null}
    </AbsoluteFill>
  );
};
export const ReleaseFilm: React.FC<{ en: boolean }> = ({ en }) => {
  useInter();
  return (
    <AbsoluteFill
      style={{
        fontFamily: "Inter, sans-serif",
        color: "#fff",
        fontWeight: 600,
        letterSpacing: -0.6,
        whiteSpace: "nowrap",
        background: "#040409",
      }}
    >
      <Audio
        src={staticFile("audio/promo.mp3")}
        volume={(f) => 1 - fade(f, 1596, 1619)}
      />
      <Stage en={en} />
      <Sequence durationInFrames={118} name="Dynamic Island 1.7.5">
        <TitleCard en={en} />
      </Sequence>
      <Sequence from={143} durationInFrames={201} name="Brief">
        <Chapter
          title={en ? "Brief" : "Сводка"}
          subtitle={
            en
              ? "Swipe from your clock\nto your steps."
              : "Листайте от часов\nк шагам и погоде."
          }
          accent={0}
          span={201}
        />
      </Sequence>
      <Sequence from={344} durationInFrames={190} name="Music">
        <Chapter
          title="Follow Vocals"
          subtitle={
            en
              ? "The waveform moves\nwith the vocals."
              : "Волна плеера движется\nв такт вокалу."
          }
          accent={1}
          span={190}
        />
      </Sequence>
      <Sequence from={534} durationInFrames={120} name="Activities">
        <Chapter
          title={en ? "Three at once" : "Три активности"}
          subtitle={
            en
              ? "Switch between music, a timer\nand the flashlight."
              : "Плеер, таймер и фонарик\nвсегда под рукой."
          }
          accent={2}
          span={120}
        />
      </Sequence>
      <Sequence from={654} durationInFrames={126} name="Fluid Milk">
        <Chapter
          title={en ? "Fluid Milk" : "Капля"}
          subtitle={
            en
              ? "Open a message and reply\nright on the island."
              : "Читайте переписку и отвечайте\nпрямо в острове."
          }
          accent={3}
          span={126}
        />
      </Sequence>
      <Sequence from={780} durationInFrames={110} name="Live cards">
        <Chapter
          title={en ? "Live cards" : "События"}
          subtitle={
            en
              ? "From the latest score\nto your boarding gate."
              : "Счёт матча и выход\nна посадку."
          }
          accent={4}
          span={110}
        />
      </Sequence>
      <Sequence from={890} durationInFrames={180} name="My timers">
        <Chapter
          title={en ? "My timers" : "Мои таймеры"}
          subtitle={
            en
              ? "Name each timer.\nRun several at once."
              : "Дайте каждому имя.\nЗапустите сразу несколько."
          }
          accent={5}
          span={180}
        />
      </Sequence>
      <Sequence from={1070} durationInFrames={196} name="Flashlight">
        <Chapter
          title={en ? "Flashlight" : "Фонарик"}
          subtitle={
            en
              ? "Swipe to adjust\nthe brightness."
              : "Проведите пальцем,\nчтобы изменить яркость."
          }
          accent={6}
          span={196}
        />
      </Sequence>
      <Sequence from={1280} durationInFrames={187} name="More in this update">
        <Recap en={en} />
      </Sequence>
      <Sequence from={1460} durationInFrames={160} name="Download">
        <TitleCard en={en} last />
      </Sequence>
    </AbsoluteFill>
  );
};
