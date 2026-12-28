import React from "react";
import { AbsoluteFill, Easing, interpolate, spring } from "remotion";

export const clamp = (x: number) => Math.max(0, Math.min(1, x));
export const ease = (t: number, from: number, end: number) =>
  Easing.bezier(0.22, 0.75, 0.19, 1)(clamp((t - from) / (end - from)));
export const fade = (t: number, from: number, end: number) =>
  clamp((t - from) / (end - from));
export const pop = (frame: number, delay = 0, damping = 17) =>
  spring({
    frame: frame - delay,
    fps: 30,
    config: { mass: 0.77, stiffness: 173, damping },
  });
export const key = (t: number, times: number[], values: number[]) =>
  interpolate(t, times, values, {
    easing: Easing.bezier(0.42, 0, 0.24, 1),
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
export const beat = (t: number) =>
  Math.pow(Math.max(0, Math.cos(((t - 110) * Math.PI * 2 * 112) / 1800)), 5);
export const amber = "#ffa50d";
export const pink = "#ff9db7";
export const lilac = "#c6c3f7";
export const sheet: React.CSSProperties = { position: "absolute", inset: 0 };
export const row: React.CSSProperties = {
  display: "flex",
  alignItems: "center",
};
export const center: React.CSSProperties = { ...row, justifyContent: "center" };
export const fill: React.CSSProperties = { ...sheet, ...center };
export const gradient: React.CSSProperties = {
  background:
    "linear-gradient(112deg,#f9f8ff 12%,#bebaff 40%,#ffa8cf 70%,#ffe4b2)",
  WebkitBackgroundClip: "text",
  color: "transparent",
};

const paths = {
  pause: "M8 5v14 M16 5v14",
  prev: "M3 5v14 M11 5l-8 7 8 7z M20 5l-8 7 8 7z",
  next: "M21 5v14 M13 5l8 7-8 7z M4 5l8 7-8 7z",
  go: "M6 4l13 8-13 8z",
  torch: "M5 2h14v2H5z M5 7h14l-4 5v9a1 1 0 0 1-1 1h-4a1 1 0 0 1-1-1v-9z",
  right: "M9 5l7 7-7 7",
  watch:
    "M10 2h4 M12 2v3 M18 7l2-2 M12 9v5l-3 2 M20 14a8 8 0 1 1-16 0 8 8 0 1 1 16 0",
  plane: "M2 12l3 2 6-2-5-8 2-1 9 7 4-1q3 0 1 2L5 17 2 14z M2 21h20",
  send: "M2 11L22 3l-5 18-6-5-3 3v-6L19 6l-12 7z",
  tick: "M4 13l5 5L20 6",
  up: "M12 21V4 M4 12l8-8 8 8",
  sport:
    "M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0 M12 7l5 4-2 5H9l-2-5z M12 7V2 M7 11L3 9 M17 11l4-2 M9 16l-3 4 M15 16l3 4",
  air: "M9 21l3-6 3 6 M7 18a9 9 0 1 1 10 0 M9 15a5 5 0 1 1 6 0",
  sun: "M17 12a5 5 0 1 1-10 0 5 5 0 1 1 10 0 M12 1v2 M12 21v2 M1 12h2 M21 12h2 M4 4l2 2 M18 18l2 2 M4 20l2-2 M18 6l2-2",
  activity: "M1 12h4l3-9 5 18 4-14 3 5h3",
  timer: "M7 3h10 M7 21h10 M8 3v4l8 10v4 M16 3v4L8 17v4",
};
export const Glyph: React.FC<{
  name: keyof typeof paths;
  size?: number;
  color?: string;
}> = ({ name, size = 42, color = "currentColor" }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" style={{ flexShrink: 0 }}>
    <path
      d={paths[name]}
      stroke={color}
      fill={
        ["go", "next", "prev", "torch", "send", "plane"].includes(name)
          ? color
          : "none"
      }
      strokeWidth={name === "pause" ? 4.8 : name === "torch" ? 1 : 1.9}
      strokeLinejoin="round"
      strokeLinecap="round"
    />
  </svg>
);

export const Art: React.FC<{ size: number }> = ({ size }) => (
  <svg
    style={{ borderRadius: size * 0.26 }}
    width={size}
    height={size}
    viewBox="0 0 100 100"
  >
    <defs>
      <linearGradient id="dusk" x1="0" x2="0" y1="0" y2="1">
        <stop stopColor="#2f143b" />
        <stop offset=".56" stopColor="#df3662" />
        <stop offset="1" stopColor="#ffba73" />
      </linearGradient>
    </defs>
    <path d="M0 0h100v100H0z" fill="url(#dusk)" />
    <circle cx={60} cy={48} r={25} fill="#ffe195" />
    <path d="M0 55Q54 54 100 100H0" fill="#912257" />
    <path d="M0 100Q66 59 100 61V100" fill="#361339" />
    <path d="M0 72Q55 77 69 100H0" fill="#210f29" />
  </svg>
);
export const Wave: React.FC<{ t: number; size: number; color?: string }> = ({
  t,
  size,
  color = pink,
}) => (
  <div style={{ ...center, width: size, height: size, gap: size * 0.061 }}>
    {[0.33, 0.68, 1, 0.8, 1, 0.64, 0.34].map((gain, i) => (
      <div
        key={i}
        style={{
          width: size * 0.084,
          height:
            size *
            (0.11 +
              gain *
                (0.25 +
                  0.48 * Math.sin(t * 0.25 + i * 0.72) ** 2 +
                  0.16 * beat(t))),
          borderRadius: 50,
          background: color,
        }}
      />
    ))}
  </div>
);
export const Ring: React.FC<{
  n: number;
  size: number;
  color?: string;
  width?: number;
  children?: React.ReactNode;
}> = ({ n, size, color = amber, width = 7, children }) => (
  <div style={{ position: "relative", ...center, width: size, height: size }}>
    <svg
      style={sheet}
      width={size}
      height={size}
      viewBox="0 0 100 100"
      fill="none"
      stroke={color}
      strokeWidth={width}
    >
      <circle cx="50" cy="50" r="44" opacity=".22" />
      <circle
        cx="50"
        cy="50"
        r="44"
        pathLength={1}
        strokeDasharray={clamp(n) + " 1"}
        transform="rotate(-90 50 50)"
        strokeLinecap="round"
      />
    </svg>
    {children}
  </div>
);

export const Wallpaper: React.FC<{ t: number }> = ({ t }) => {
  const d = Math.sin(t / 80);
  return (
    <AbsoluteFill
      style={{
        background:
          "linear-gradient(156deg,#37276b,#614da0 28%,#11112f 68%,#33283e)",
      }}
    >
      <svg
        width="100%"
        height="100%"
        viewBox="0 0 900 1840"
        preserveAspectRatio="none"
      >
        <defs>
          <linearGradient id="ocean" x1="0" y1="1" x2=".95" y2="0">
            <stop stopColor="#131222" />
            <stop offset=".52" stopColor="#161942" />
            <stop offset=".92" stopColor="#7160a8" />
            <stop offset="1" stopColor="#bbadfc" />
          </linearGradient>
          <linearGradient id="silk" x1=".1" y1=".9" x2=".7" y2="0">
            <stop stopColor="#13112c" />
            <stop offset=".68" stopColor="#3c295e" />
            <stop offset=".89" stopColor="#ae6b97" />
            <stop offset="1" stopColor="#ffd2b8" />
          </linearGradient>
          <radialGradient id="shell">
            <stop stopColor="#ffbfd4" />
            <stop offset="1" stopColor="#ffb5ce" stopOpacity="0" />
          </radialGradient>
        </defs>
        <ellipse
          cx={700 - 120 * d}
          cy={210 + 65 * d}
          rx="620"
          ry="720"
          fill="url(#shell)"
        />
        <g transform={`rotate(${-18 + 7 * d} 435 650)`}>
          <ellipse
            cx="-122"
            cy="1209"
            rx="620"
            ry="1070"
            fill="url(#ocean)"
            stroke="#d7ccff"
            strokeWidth="2"
          />
          <ellipse
            cx="872"
            cy="1440"
            rx="676"
            ry="1057"
            fill="url(#silk)"
            stroke="#ffdad5"
            strokeWidth="2"
          />
          <ellipse cx="897" cy="1483" rx="695" ry="1060" fill="url(#ocean)" />
          <ellipse cx="975" cy="1520" rx="762" ry="1048" fill="url(#ocean)" />
          <ellipse cx="30" cy="1832" rx="672" ry="1084" fill="url(#silk)" />
          <ellipse cx="22" cy="1868" rx="691" ry="1096" fill="url(#ocean)" />
        </g>
      </svg>
    </AbsoluteFill>
  );
};
