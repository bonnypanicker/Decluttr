import React, { useState, useEffect, useRef } from "react";
import ReactDOM from "react-dom/client";
window.React = React;
window.ReactDOM = ReactDOM;

const ObGlyphPaths = {
  "pdf": ["M7 3h7l5 5v13H7z", "M14 3v5h5", "M10 13h6", "M10 17h4"],
  "tax": ["M6 3h12a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z", "M8 6.5h8v3H8z", "M8 12.5h2", "M14 12.5h2", "M8 16h2", "M14 16h2", "M8 19h2", "M14 19h2"],
  "translate": ["M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", "M3 12h18", "M12 3c2.8 2.5 4 6 4 9s-1.2 6.5-4 9c-2.8-2.5-4-6-4-9s1.2-6.5 4-9z"],
  "qr": ["M4 4h6v6H4z", "M14 4h6v6h-6z", "M4 14h6v6H4z", "M14 14h2v2h-2z", "M18 14h2v2h-2z", "M14 18h2v2h-2z", "M18.5 17.5h1.5v2.5h-1.5z"],
  "convert": ["M4 8h14", "M15 5l3 3-3 3", "M20 16H6", "M9 13l-3 3 3 3"],
  "currency": ["M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", "M12 7v10", "M15 9.5c-.5-.8-1.5-1.3-2.8-1.3-1.6 0-2.8.8-2.8 2.1 0 1.3 1.2 1.8 2.8 2.1 1.6.3 2.8.8 2.8 2.1 0 1.3-1.2 2.1-2.8 2.1-1.3 0-2.3-.5-2.8-1.3"],
  "recorder": ["M4 7h10a1 1 0 0 1 1 1v8a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V8a1 1 0 0 1 1-1z", "M15 10.5l5-3v9l-5-3", "M8.5 10a2 2 0 1 0 0 4 2 2 0 0 0 0-4z"],
  "tutor": ["M3 9.5L12 4l9 5.5-9 5.5-9-5.5z", "M7 12.5V16c0 1.5 2.2 2.8 5 2.8s5-1.3 5-2.8v-3.5", "M21 9.5V15"],
  "archive": ["M4 8h16v11a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V8z", "M3 4h18v4H3z", "M9 12h6"],
  "trash": ["M4 7h16", "M9 7V4h6v3", "M6 7l1 13h10l1-13", "M10 11v5", "M14 11v5"],
  "note": ["M4 20l4-1 11-11-3-3L5 16l-1 4z", "M13.5 6.5l3 3"],
};

const ObGlyph = ({ name, size = 16, strokeWidth = 1.8, color }) => (
  <svg
    width={size}
    height={size}
    viewBox="0 0 24 24"
    fill="none"
    stroke={color || "currentColor"}
    strokeWidth={strokeWidth}
    strokeLinecap="round"
    strokeLinejoin="round"
    aria-hidden="true"
  >
    {(ObGlyphPaths[name] || []).map((d, i) => <path key={i} d={d} />)}
  </svg>
);

const slides = [
  {
    id: 0,
    tag: "The problem",
    headline: ["Your phone is", "packed.", "Your focus", "isn't free."],
    body: "The average phone holds 80+ apps. Most haven't been opened in months — yet they quietly drain your battery, ping your notifications, and crowd the one screen you look at multiple times a day.",
    visual: "clutter",
    accent: "#FF6B35",
  },
  {
    id: 1,
    tag: "Sound familiar?",
    headline: ["You don't want", "to delete it.", "You just don't", "need it right now."],
    body: "After ten searches and five bad installs, you finally found the PDF merger that actually works. You use it twice a year. But you're keeping it — because finding it again would cost you an hour you don't have.",
    visual: "bookshelf",
    accent: "#4ECDC4",
    examples: ["PDF Merger", "Tax Calculator", "Travel Translator", "QR Scanner", "Unit Converter"],
  },
  {
    id: 2,
    tag: "The Decluttr way",
    headline: ["Remove it", "from your phone.", "Keep it on", "your shelf."],
    body: "Archive an app in one tap. It leaves your phone — storage freed, battery saved, home screen cleared — but lives in your personal archive, ready to reinstall from the Play Store the moment you need it again.",
    visual: "archive",
    accent: "#A78BFA",
  },
  {
    id: 3,
    tag: "The notes feature",
    headline: ["Leave yourself", "a note.", "Future you", "will know why."],
    body: "This is what makes Decluttr different. Before you archive, write what the app does best. Six months later, you won't open a mystery icon — you'll open your own review: \"Best PDF merger, handles scanned docs, no watermark on free tier.\"",
    visual: "notes",
    accent: "#F59E0B",
    noteExample: "Best PDF merger I found. Handles scanned docs, no watermark on free tier. Only use during tax season.",
  },
  {
    id: 4,
    tag: "Find what to clean",
    headline: ["Decluttr finds", "what you", "haven't touched", "in months."],
    body: "Connect your usage stats once and Decluttr surfaces your rarely-opened apps automatically. Review them in bulk, archive the ones worth keeping, uninstall the rest. One session, a lighter phone.",
    visual: "discover",
    accent: "#34D399",
    stats: [
      { label: "Storage freed", value: "2.4 GB" },
      { label: "Apps archived", value: "18" },
      { label: "Still accessible", value: "100%" },
    ],
  },
  {
    id: 5,
    tag: "Your shelf, everywhere",
    headline: ["Your archive", "lives in the", "cloud. Safe.", "Always yours."],
    body: "Every archived app — its link, your notes, your categories — syncs to your account. Switch phones, reinstall Decluttr, and your entire shelf is waiting.",
    visual: "cloud",
    accent: "#60A5FA",
    disclaimer: "Decluttr saves your app archive and notes — not the app itself. Reinstalling opens the Play Store listing. Your in-app data (game saves, documents) is managed by each app's own backup.",
  },
];

const ClutterVisual = ({ accent }) => {
  const h = React.createElement;
  const [tick, setTick] = useState(0);
  const [fit, setFit] = useState(1);
  const rootRef = useRef(null);
  useEffect(() => {
    const id = setInterval(() => setTick(t => t + 1), 2200);
    return () => clearInterval(id);
  }, []);
  useEffect(() => {
    const el = rootRef.current;
    if (!el) return;
    const measure = () => {
      const w = el.clientWidth || 0;
      const hgt = el.clientHeight || 0;
      if (!w || !hgt) return;
      const next = Math.max(0.5, Math.min(1, hgt / 328, (w + 56) / 342));
      setFit(Math.round(next * 100) / 100);
    };
    measure();
    let observer = null;
    if (typeof ResizeObserver !== "undefined") {
      observer = new ResizeObserver(measure);
      observer.observe(el);
    } else {
      window.addEventListener("resize", measure);
    }
    return () => {
      if (observer) observer.disconnect();
      else window.removeEventListener("resize", measure);
    };
  }, []);

  const iconPaths = {
    docs: ["M7 3h7l5 5v13H7z", "M14 3v5h5", "M10 13h6", "M10 17h4"],
    music: ["M9 18V5l10-2v13", "M9 8l10-2", "M9 18a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0", "M19 16a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0"],
    shop: ["M5 8h14l1 12H4L5 8z", "M9 8V6a3 3 0 0 1 6 0v2"],
    maps: ["M12 21s7-5.3 7-11a7 7 0 1 0-14 0c0 5.7 7 11 7 11z", "M12 8a2 2 0 1 1 0 4 2 2 0 0 1 0-4z"],
    tax: ["M6 3h12v18l-2-1.5L14 21l-2-1.5L10 21l-2-1.5L6 21V3z", "M9 8h6", "M9 12h6", "M9 16h3"],
    cam: ["M4 8h3l1.5-2h7L17 8h3v11H4V8z", "M12 12a3 3 0 1 1 0 6 3 3 0 0 1 0-6z"],
    news: ["M4 5h13v14H6a2 2 0 0 1-2-2V5z", "M17 9h3v8a2 2 0 0 1-2 2", "M7 8h7", "M7 12h7", "M7 16h4"],
    pdf: ["M6 3h8l4 4v14H6z", "M14 3v4h4", "M9 12h4", "M9 16h6"],
    chat: ["M4 5h16v11H9l-5 4V5z", "M8 9h8", "M8 12h5"],
    vpn: ["M12 3l7 3v6c0 4.5-3 7.4-7 9-4-1.6-7-4.5-7-9V6l7-3z", "M9 12l2 2 4-4"],
    fit: ["M12 20s-7-4.4-7-9.5A4.5 4.5 0 0 1 12 7a4.5 4.5 0 0 1 7 3.5C19 15.6 12 20 12 20z"],
    scan: ["M4 8V4h4", "M20 8V4h-4", "M4 16v4h4", "M20 16v4h-4", "M7 12h10"],
    stats: ["M5 20V12", "M10 20V7", "M15 20V10", "M20 20V4"],
    game: ["M7 8h10a4 4 0 0 1 4 4l-1 5a2 2 0 0 1-3.5 1L14 16h-4l-2.5 2A2 2 0 0 1 4 17l-1-5a4 4 0 0 1 4-4z", "M8 11v4", "M6 13h4", "M16 12h.01", "M18 14h.01"],
    weather: ["M8 9a4 4 0 0 1 7.5-1.5A4.5 4.5 0 0 1 19 16H8a3.5 3.5 0 0 1 0-7z"],
    bell: ["M6 16V11a6 6 0 0 1 12 0v5l2 2H4l2-2z", "M10 20a2 2 0 0 0 4 0", "M12 5V3"],
  };

  const renderIcon = (name, size) =>
    h(
      "svg",
      {
        width: size,
        height: size,
        viewBox: "0 0 24 24",
        fill: "none",
        stroke: "currentColor",
        strokeWidth: 1.8,
        strokeLinecap: "round",
        strokeLinejoin: "round",
        "aria-hidden": "true",
      },
      (iconPaths[name] || []).map((d, i) => h("path", { key: i, d }))
    );

  const apps = [
    { name: "Docs", glyph: "docs", badge: 0, dim: false, color: "#4A90E2" },
    { name: "Music", glyph: "music", badge: 0, dim: false, color: "#E2574A" },
    { name: "Shop", glyph: "shop", badge: 7, dim: true, color: "#F5A623" },
    { name: "Maps", glyph: "maps", badge: 0, dim: false, color: "#34A853" },
    { name: "Tax", glyph: "tax", badge: 0, dim: true, color: "#9B59B6" },
    { name: "Cam", glyph: "cam", badge: 0, dim: false, color: "#E74C3C" },
    { name: "News", glyph: "news", badge: 12, dim: true, color: "#1ABC9C" },
    { name: "PDF", glyph: "pdf", badge: 0, dim: true, color: "#E67E22" },
    { name: "Chat", glyph: "chat", badge: 3, dim: false, color: "#3498DB" },
    { name: "VPN", glyph: "vpn", badge: 0, dim: true, color: "#8E44AD" },
    { name: "Fit", glyph: "fit", badge: 1, dim: true, color: "#27AE60" },
    { name: "Scan", glyph: "scan", badge: 0, dim: true, color: "#E74C3C" },
    { name: "Stats", glyph: "stats", badge: 0, dim: true, color: "#2980B9" },
    { name: "Game", glyph: "game", badge: 5, dim: true, color: "#D35400" },
    { name: "Weathr", glyph: "weather", badge: 0, dim: false, color: "#16A085" },
    { name: "Notif", glyph: "bell", badge: 9, dim: true, color: "#C0392B" },
  ];

  const battery = 34 - (tick % 3);
  const notifCount = [12, 14, 11, 15][tick % 4];
  const callouts = ["37 notifications", "14 apps unused", `Battery at ${battery}%`];
  const dockApps = [
    { glyph: "chat", color: "#3498DB" },
    { glyph: "cam", color: "#E74C3C" },
    { glyph: "maps", color: "#34A853" },
    { glyph: "music", color: "#E2574A" },
  ];

  return h(
    "div",
    {
      ref: rootRef,
      style: {
        position: "relative",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        width: "100%",
        height: "100%",
        flex: 1,
      },
    },
    h("div", {
      style: {
        position: "absolute",
        width: 310,
        height: 350,
        borderRadius: "50%",
        background: `radial-gradient(ellipse, ${accent}24 0%, ${accent}0a 42%, transparent 72%)`,
        top: "50%",
        left: "50%",
        transform: "translate(-50%, -50%)",
        pointerEvents: "none",
      },
    }),
    h("div", {
      style: {
        position: "absolute",
        bottom: 2,
        left: "50%",
        transform: "translateX(-50%)",
        width: 148,
        height: 18,
        borderRadius: "50%",
        background: "radial-gradient(ellipse, rgba(0,0,0,0.55) 0%, transparent 70%)",
        filter: "blur(4px)",
        pointerEvents: "none",
      },
    }),
    h(
      "div",
      {
        style: {
          position: "relative",
          width: 174,
          height: 326,
          flexShrink: 0,
          zIndex: 2,
          transform: `scale(${fit})`,
          transformOrigin: "50% 50%",
          transition: "transform 0.25s ease",
        },
      },
      h(
        "div",
        {
          style: {
            position: "absolute",
            right: "calc(100% - 10px)",
            top: 0,
            height: "100%",
            display: "flex",
            flexDirection: "column",
            justifyContent: "space-between",
            alignItems: "flex-end",
            padding: "42px 0 52px",
            zIndex: 4,
          },
        },
        callouts.map((label, i) =>
          h(
            "div",
            {
              key: i,
              style: {
                display: "flex",
                alignItems: "center",
                gap: 3,
                animation: "fadeSlideIn 0.5s ease both",
                animationDelay: `${0.35 + i * 0.12}s`,
              },
            },
            h(
              "div",
              {
                style: {
                  display: "flex",
                  alignItems: "center",
                  gap: 3,
                  padding: "3.5px 6px",
                  borderRadius: 99,
                  background: "rgba(13,15,20,0.86)",
                  border: `1px solid ${accent}28`,
                  boxShadow: "0 4px 12px rgba(0,0,0,0.22)",
                  whiteSpace: "nowrap",
                },
              },
              h("span", {
                style: {
                  width: 4,
                  height: 4,
                  borderRadius: "50%",
                  background: accent,
                  boxShadow: `0 0 0 2px ${accent}22`,
                  animation: "calloutPulse 2.6s ease-in-out infinite",
                  animationDelay: `${i * 0.55}s`,
                },
              }),
              h(
                "span",
                {
                  style: {
                    fontSize: 7.6,
                    color: "rgba(255,255,255,0.74)",
                    fontFamily: "'DM Sans', sans-serif",
                    fontWeight: 700,
                    letterSpacing: "0.01em",
                  },
                },
                label
              )
            ),
            h("span", {
              style: {
                width: 7,
                height: 1,
                flexShrink: 0,
                background: `linear-gradient(to right, ${accent}30, ${accent}cc)`,
              },
            })
          )
        )
      ),
      h("div", {
        style: {
          position: "absolute",
          left: -2.5,
          top: 64,
          width: 3,
          height: 32,
          borderRadius: "2px 0 0 2px",
          background: "linear-gradient(to right, #3a4049, #23272e)",
          boxShadow: "inset 0 1px 0 rgba(255,255,255,0.14)",
        },
      }),
      h("div", {
        style: {
          position: "absolute",
          right: -2.5,
          top: 82,
          width: 3,
          height: 42,
          borderRadius: "0 2px 2px 0",
          background: "linear-gradient(to left, #3a4049, #23272e)",
          boxShadow: "inset 0 1px 0 rgba(255,255,255,0.14)",
        },
      }),
      h(
        "div",
        {
          style: {
            position: "relative",
            width: "100%",
            height: "100%",
            borderRadius: 31,
            padding: 6,
            background: "linear-gradient(145deg, #474e58 0%, #252a32 30%, #0d1015 100%)",
            border: "1px solid rgba(255,255,255,0.18)",
            boxShadow: `0 30px 58px -14px rgba(0,0,0,0.9), 0 16px 28px rgba(0,0,0,0.46), 0 0 0 1px rgba(0,0,0,0.6), inset 0 1px 0 rgba(255,255,255,0.2), inset 0 -1px 0 rgba(0,0,0,0.75)`,
            overflow: "hidden",
          },
        },
        h(
          "div",
          {
            style: {
              position: "relative",
              width: "100%",
              height: "100%",
              borderRadius: 25,
              overflow: "hidden",
              background: `radial-gradient(circle at 18% -4%, ${accent}30 0%, transparent 48%), radial-gradient(circle at 88% 88%, rgba(78,205,196,0.10) 0%, transparent 50%), linear-gradient(180deg, #131922 0%, #090b10 100%)`,
              border: "1px solid rgba(255,255,255,0.08)",
              boxShadow: "inset 0 0 0 1px rgba(0,0,0,0.5), inset 0 14px 30px rgba(0,0,0,0.38)",
              display: "flex",
              flexDirection: "column",
            },
          },
          h(
            "div",
            {
              style: {
                position: "relative",
                zIndex: 5,
                height: 23,
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                padding: "8px 9px 0",
                color: "rgba(255,255,255,0.72)",
                fontFamily: "'DM Sans', sans-serif",
                fontSize: 7.4,
                fontWeight: 700,
                flexShrink: 0,
              },
            },
            h("span", { style: { letterSpacing: "-0.01em" } }, "9:41"),
            h("div", {
              style: {
                position: "absolute",
                left: "50%",
                top: 8,
                transform: "translateX(-50%)",
                width: 8,
                height: 8,
                borderRadius: "50%",
                background: "#020304",
                boxShadow: "inset 0 0 0 1px rgba(255,255,255,0.08), 0 0 0 1px rgba(0,0,0,0.35)",
              },
            }),
            h(
              "div",
              { style: { display: "flex", alignItems: "center", gap: 2.5 } },
              h(
                "span",
                {
                  style: {
                    position: "relative",
                    display: "inline-flex",
                    alignItems: "center",
                    justifyContent: "center",
                    width: 12,
                    height: 12,
                    animation: "bellRing 3.4s ease-in-out infinite",
                    transformOrigin: "50% 20%",
                  },
                },
                h(
                  "span",
                  { style: { display: "inline-flex", color: "rgba(255,255,255,0.72)" } },
                  renderIcon("bell", 10)
                ),
                h(
                  "span",
                  {
                    style: {
                      position: "absolute",
                      top: -3.5,
                      right: -4.5,
                      minWidth: 10.5,
                      height: 10.5,
                      padding: "0 2px",
                      borderRadius: 9,
                      background: "#FF453A",
                      border: "1px solid #0b0d11",
                      color: "#fff",
                      fontSize: 5.4,
                      fontWeight: 800,
                      display: "flex",
                      alignItems: "center",
                      justifyContent: "center",
                      boxSizing: "border-box",
                      animation: "notifPulse 2.2s ease-in-out infinite",
                    },
                  },
                  notifCount
                ),
                h("span", {
                  style: {
                    position: "absolute",
                    top: -3.5,
                    right: -4.5,
                    width: 10.5,
                    height: 10.5,
                    borderRadius: "50%",
                    border: "1px solid rgba(255,69,58,0.9)",
                    opacity: 0,
                    animation: "notifRing 2.2s ease-out infinite",
                    pointerEvents: "none",
                  },
                })
              ),
              h(
                "span",
                {
                  style: {
                    display: "inline-flex",
                    alignItems: "flex-end",
                    gap: 1,
                    height: 8,
                  },
                },
                [3.5, 5, 6.5, 8].map((height, i) =>
                  h("i", {
                    key: i,
                    style: {
                      display: "block",
                      width: 1.7,
                      height,
                      borderRadius: 1,
                      background: i < 3 ? "rgba(255,255,255,0.62)" : "rgba(255,255,255,0.22)",
                    },
                  })
                )
              ),
              h(
                "svg",
                { width: 11, height: 9, viewBox: "0 0 10 8", fill: "none" },
                h("circle", { cx: 5, cy: 6.5, r: 0.9, fill: "rgba(255,255,255,0.62)" }),
                h("path", {
                  d: "M2.5 4.5C3.2 3.8 4 3.5 5 3.5s1.8.3 2.5 1",
                  stroke: "rgba(255,255,255,0.55)",
                  strokeWidth: 1,
                  strokeLinecap: "round",
                }),
                h("path", {
                  d: "M0.5 2.5C1.8 1.2 3.3 0.5 5 0.5s3.2 0.7 4.5 2",
                  stroke: "rgba(255,255,255,0.32)",
                  strokeWidth: 1,
                  strokeLinecap: "round",
                })
              ),
              h(
                "span",
                { style: { display: "inline-flex", alignItems: "center", gap: 2 } },
                h(
                  "span",
                  {
                    style: {
                      position: "relative",
                      display: "inline-flex",
                      alignItems: "center",
                      width: 16,
                      height: 8.5,
                      borderRadius: 2,
                      border: `1px solid ${battery < 20 ? accent : "rgba(255,255,255,0.38)"}`,
                      padding: 1,
                    },
                  },
                  h("span", {
                    style: {
                      display: "block",
                      height: "100%",
                      borderRadius: 1,
                      width: `${battery}%`,
                      background: battery < 20 ? accent : "rgba(255,255,255,0.65)",
                      transition: "width 0.8s ease",
                    },
                  })
                ),
                h("span", {
                  style: {
                    width: 1.5,
                    height: 4,
                    borderRadius: "0 1px 1px 0",
                    background: battery < 20 ? accent : "rgba(255,255,255,0.35)",
                  },
                }),
                h(
                  "span",
                  {
                    style: {
                      fontSize: 6.2,
                      color: battery < 20 ? accent : "rgba(255,255,255,0.42)",
                      fontVariantNumeric: "tabular-nums",
                    },
                  },
                  `${battery}%`
                )
              )
            )
          ),
          h(
            "div",
            {
              style: {
                position: "relative",
                zIndex: 2,
                flex: 1,
                display: "grid",
                gridTemplateColumns: "repeat(4, minmax(0, 1fr))",
                gap: "2px",
                padding: "4px 9px 0",
                alignContent: "space-evenly",
              },
            },
            apps.map((app, i) => {
              const delay = `${((i % 4) * 0.26 + Math.floor(i / 4) * 0.18).toFixed(2)}s`;
              const badge =
                app.badge > 0
                  ? h(
                      React.Fragment,
                      null,
                      h("span", {
                        style: {
                          position: "absolute",
                          top: -4.5,
                          right: -4.5,
                          width: 14,
                          height: 14,
                          borderRadius: "50%",
                          border: "1.4px solid rgba(255,69,58,0.9)",
                          opacity: 0,
                          pointerEvents: "none",
                          zIndex: 0,
                          animation: "notifRing 2.4s ease-out infinite",
                          animationDelay: delay,
                        },
                      }),
                      h(
                        "span",
                        {
                          style: {
                            position: "absolute",
                            zIndex: 1,
                            top: -4,
                            right: -4,
                            minWidth: 14,
                            height: 14,
                            padding: "0 3px",
                            borderRadius: 8,
                            background: "linear-gradient(145deg, #ff5a4f, #e8322a)",
                            border: "1.5px solid #0b0d11",
                            boxShadow: "0 2px 5px rgba(0,0,0,0.4)",
                            color: "#fff",
                            fontSize: 6.8,
                            fontWeight: 800,
                            lineHeight: 1,
                            display: "flex",
                            alignItems: "center",
                            justifyContent: "center",
                            animation: "notifPulse 2.4s ease-in-out infinite",
                            animationDelay: delay,
                          },
                        },
                        app.badge
                      )
                    )
                  : null;
              return h(
                "div",
                {
                  key: i,
                  style: {
                    display: "flex",
                    flexDirection: "column",
                    alignItems: "center",
                    gap: 2.5,
                    minWidth: 0,
                    opacity: app.dim ? 0.56 : 1,
                    animation: "fadeSlideIn 0.4s ease both",
                    animationDelay: `${i * 0.025}s`,
                  },
                },
                h(
                  "div",
                  { style: { position: "relative" } },
                  h(
                    "div",
                    {
                      style: {
                        width: 34,
                        height: 34,
                        borderRadius: 10,
                        background: `linear-gradient(145deg, ${app.color}${app.dim ? "70" : "e6"}, ${app.color}${app.dim ? "22" : "66"})`,
                        border: `1px solid ${app.color}${app.dim ? "3a" : "66"}`,
                        boxShadow: app.dim
                          ? "inset 0 1px 0 rgba(255,255,255,0.08)"
                          : `inset 0 1px 0 rgba(255,255,255,0.25), 0 4px 9px ${app.color}22`,
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "center",
                        color: "#fff",
                        filter: app.dim ? "saturate(0.64) brightness(0.86)" : "none",
                      },
                    },
                    renderIcon(app.glyph, 16.5)
                  ),
                  badge
                ),
                h(
                  "span",
                  {
                    style: {
                      maxWidth: 36,
                      overflow: "hidden",
                      textOverflow: "ellipsis",
                      whiteSpace: "nowrap",
                      fontSize: 6.7,
                      lineHeight: 1.1,
                      color: app.dim ? "rgba(255,255,255,0.34)" : "rgba(255,255,255,0.76)",
                      fontFamily: "'DM Sans', sans-serif",
                      fontWeight: 600,
                      textAlign: "center",
                    },
                  },
                  app.name
                )
              );
            })
          ),
          h(
            "div",
            {
              style: {
                position: "relative",
                zIndex: 2,
                margin: "0 10px 4px",
                height: 31,
                borderRadius: 12,
                background: "rgba(255,255,255,0.065)",
                border: "1px solid rgba(255,255,255,0.085)",
                boxShadow: "inset 0 1px 0 rgba(255,255,255,0.07)",
                display: "flex",
                alignItems: "center",
                justifyContent: "space-around",
                padding: "0 8px",
                flexShrink: 0,
              },
            },
            dockApps.map((dockApp, i) =>
              h(
                "span",
                {
                  key: i,
                  style: {
                    width: 23,
                    height: 23,
                    borderRadius: 7,
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    background: `linear-gradient(145deg, ${dockApp.color}dd, ${dockApp.color}55)`,
                    border: "1px solid rgba(255,255,255,0.16)",
                    color: "#fff",
                    boxShadow: `0 3px 7px ${dockApp.color}22`,
                  },
                },
                renderIcon(dockApp.glyph, 11.5)
              )
            )
          ),
          h(
            "div",
            {
              style: {
                position: "relative",
                zIndex: 2,
                height: 12,
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                flexShrink: 0,
              },
            },
            h("span", {
              style: {
                width: 46,
                height: 3.5,
                borderRadius: 2,
                background: "rgba(255,255,255,0.3)",
              },
            })
          ),
          h("div", {
            style: {
              position: "absolute",
              inset: 0,
              zIndex: 3,
              pointerEvents: "none",
              borderRadius: 25,
              boxShadow: "inset 0 0 0 1px rgba(255,255,255,0.05)",
              background:
                "linear-gradient(132deg, rgba(255,255,255,0.075) 0%, rgba(255,255,255,0) 24%, rgba(255,255,255,0) 74%, rgba(255,255,255,0.02) 100%)",
            },
          })
        )
      )
    )
  );
};

const BookshelfVisual = ({ examples, accent }) => {
  const glyphs = {
    "PDF Merger": "pdf",
    "Tax Calculator": "tax",
    "Travel Translator": "translate",
    "QR Scanner": "qr",
    "Unit Converter": "convert",
  };
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 10, width: "100%" }}>
      {examples.map((name, i) => (
        <div
          key={i}
          style={{
            display: "flex",
            alignItems: "center",
            gap: 12,
            padding: "10px 14px",
            borderRadius: 12,
            background: "rgba(255,255,255,0.04)",
            border: "1px solid rgba(255,255,255,0.08)",
            animation: `slideIn 0.4s ease both`,
            animationDelay: `${i * 0.08}s`,
          }}
        >
          <div style={{
            width: 36, height: 36, borderRadius: 8,
            background: `linear-gradient(135deg, ${accent}30, ${accent}10)`,
            border: `1px solid ${accent}40`,
            flexShrink: 0,
            display: "flex", alignItems: "center", justifyContent: "center",
            color: accent,
          }}>
            <ObGlyph name={glyphs[name] || "pdf"} size={19} />
          </div>
          <div style={{ flex: 1 }}>
            <div style={{ fontSize: 13, fontWeight: 600, color: "rgba(255,255,255,0.9)", fontFamily: "'DM Sans', sans-serif" }}>{name}</div>
            <div style={{ fontSize: 11, color: "rgba(255,255,255,0.35)", marginTop: 2, fontFamily: "'DM Sans', sans-serif" }}>Used twice in the last year</div>
          </div>
          <div style={{
            fontSize: 10, fontWeight: 700, color: accent,
            background: `${accent}15`, padding: "3px 8px", borderRadius: 20,
            fontFamily: "'DM Sans', sans-serif", letterSpacing: "0.05em",
          }}>KEEP</div>
        </div>
      ))}
    </div>
  );
};

const ArchiveVisual = ({ accent }) => (
  <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 16, width: "100%" }}>
    <div style={{ display: "flex", alignItems: "center", gap: 0, width: "100%", justifyContent: "center" }}>
      {/* Phone side */}
      <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 8 }}>
        <div style={{
          width: 72, height: 120, borderRadius: 14, border: "2px solid rgba(255,255,255,0.15)",
          background: "rgba(255,255,255,0.04)", display: "flex", flexDirection: "column",
          padding: 8, gap: 4, position: "relative", overflow: "hidden"
        }}>
          <div style={{ fontSize: 8, color: "rgba(255,255,255,0.3)", textAlign: "center", fontFamily: "'DM Sans', sans-serif", marginBottom: 2 }}>PHONE</div>
          {[1, 2].map(i => (
            <div key={i} style={{ height: 22, borderRadius: 6, background: "rgba(255,255,255,0.07)", border: "1px solid rgba(255,255,255,0.05)" }} />
          ))}
          <div style={{ height: 22, borderRadius: 6, background: `${accent}20`, border: `1px solid ${accent}40`, display: "flex", alignItems: "center", justifyContent: "center" }}>
            <span style={{ fontSize: 7, color: accent, fontFamily: "'DM Sans', sans-serif", fontWeight: 700 }}>PDF Merger</span>
          </div>
          <div style={{ height: 22, borderRadius: 6, background: "rgba(255,255,255,0.07)", border: "1px solid rgba(255,255,255,0.05)" }} />
          {/* X mark overlay */}
          <div style={{
            position: "absolute", top: 0, left: 0, right: 0, bottom: 0,
            background: "rgba(0,0,0,0.5)", display: "flex", alignItems: "center", justifyContent: "center",
            borderRadius: 12,
          }}>
            <div style={{ fontSize: 28, color: `${accent}cc` }}>↗</div>
          </div>
        </div>
        <span style={{ fontSize: 10, color: "rgba(255,255,255,0.4)", fontFamily: "'DM Sans', sans-serif" }}>Freed</span>
      </div>

      {/* Arrow */}
      <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 4, padding: "0 16px" }}>
        <div style={{ width: 50, height: 2, background: `linear-gradient(to right, transparent, ${accent}, transparent)` }} />
        <span style={{ fontSize: 9, color: accent, fontFamily: "'DM Sans', sans-serif", fontWeight: 700, letterSpacing: "0.1em" }}>ARCHIVE</span>
      </div>

      {/* Shelf side */}
      <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 8 }}>
        <div style={{
          width: 72, height: 120, borderRadius: 14, border: `2px solid ${accent}40`,
          background: `${accent}08`, display: "flex", flexDirection: "column",
          padding: 8, gap: 4
        }}>
          <div style={{ fontSize: 8, color: `${accent}80`, textAlign: "center", fontFamily: "'DM Sans', sans-serif", marginBottom: 2 }}>YOUR SHELF</div>
          {["Tax Calc", "QR Scan", "PDF Merger", "VPN Pro"].map((name, i) => (
            <div key={i} style={{
              height: 20, borderRadius: 5,
              background: i === 2 ? `${accent}25` : "rgba(255,255,255,0.06)",
              border: `1px solid ${i === 2 ? accent + "50" : "rgba(255,255,255,0.05)"}`,
              display: "flex", alignItems: "center", paddingLeft: 5
            }}>
              <span style={{ fontSize: 6, color: i === 2 ? accent : "rgba(255,255,255,0.4)", fontFamily: "'DM Sans', sans-serif" }}>{name}</span>
            </div>
          ))}
        </div>
        <span style={{ fontSize: 10, color: `${accent}aa`, fontFamily: "'DM Sans', sans-serif" }}>Remembered</span>
      </div>
    </div>

    <div style={{
      width: "100%", padding: "10px 14px", borderRadius: 10,
      background: `${accent}10`, border: `1px solid ${accent}25`,
    }}>
      <p style={{ fontSize: 11, color: "rgba(255,255,255,0.6)", margin: 0, fontFamily: "'DM Sans', sans-serif", lineHeight: 1.6, textAlign: "center" }}>
        One tap reinstall via Play Store — whenever you need it back
      </p>
    </div>
  </div>
);

const NotesVisual = ({ accent, noteExample }) => (
  <div style={{ width: "100%", position: "relative" }}>
    <div style={{
      borderRadius: 16, border: `1px solid ${accent}30`,
      background: `linear-gradient(135deg, ${accent}08, rgba(255,255,255,0.02))`,
      padding: 16, position: "relative", overflow: "hidden"
    }}>
      {/* App header */}
      <div style={{ display: "flex", alignItems: "center", gap: 10, marginBottom: 14 }}>
        <div style={{
          width: 42, height: 42, borderRadius: 10,
          background: `linear-gradient(135deg, ${accent}40, ${accent}15)`,
          border: `1px solid ${accent}50`,
          display: "flex", alignItems: "center", justifyContent: "center",
          color: accent, flexShrink: 0,
        }}>
          <ObGlyph name="pdf" size={22} strokeWidth={1.7} />
        </div>
        <div>
          <div style={{ fontSize: 13, fontWeight: 700, color: "rgba(255,255,255,0.9)", fontFamily: "'DM Sans', sans-serif" }}>PDF Merger Pro</div>
          <div style={{ fontSize: 11, color: "rgba(255,255,255,0.35)", fontFamily: "'DM Sans', sans-serif" }}>Archived · 3 months ago</div>
        </div>
        <div style={{
          marginLeft: "auto", fontSize: 10, color: accent, fontWeight: 700,
          background: `${accent}15`, padding: "4px 10px", borderRadius: 20,
          border: `1px solid ${accent}30`, fontFamily: "'DM Sans', sans-serif"
        }}>Tools</div>
      </div>

      {/* Note card */}
      <div style={{
        background: "rgba(0,0,0,0.25)", borderRadius: 10, padding: "12px 14px",
        border: "1px solid rgba(255,255,255,0.07)", position: "relative"
      }}>
        <div style={{
          display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: 8
        }}>
          <div style={{ display: "flex", alignItems: "center", gap: 6 }}>
            <div style={{ width: 6, height: 6, borderRadius: "50%", background: accent }} />
            <span style={{ fontSize: 10, fontWeight: 700, color: `${accent}cc`, fontFamily: "'DM Sans', sans-serif", letterSpacing: "0.08em" }}>YOUR NOTE</span>
          </div>
          <ObGlyph name="note" size={13} color={`${accent}aa`} />
        </div>
        <p style={{
          fontSize: 12, color: "rgba(255,255,255,0.75)", margin: 0,
          fontFamily: "'Georgia', serif", lineHeight: 1.7,
          fontStyle: "italic"
        }}>
          "{noteExample}"
        </p>
        {/* Cursor blink */}
        <span style={{
          display: "inline-block", width: 2, height: 14, background: accent,
          marginLeft: 2, verticalAlign: "middle",
          animation: "blink 1s step-end infinite"
        }} />
      </div>
    </div>
  </div>
);

const DiscoverVisual = ({ accent, stats }) => {
  const items = [
    { name: "Currency Converter", glyph: "currency", days: 184, size: "24 MB" },
    { name: "QR Code Reader", glyph: "qr", days: 97, size: "18 MB" },
    { name: "Screen Recorder", glyph: "recorder", days: 220, size: "61 MB" },
    { name: "Language Tutor", glyph: "tutor", days: 145, size: "89 MB" },
  ];
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 10, width: "100%" }}>
      <div style={{ display: "flex", gap: 8, marginBottom: 4 }}>
        {stats.map((s, i) => (
          <div key={i} style={{
            flex: 1, padding: "8px 6px", borderRadius: 10,
            background: "rgba(255,255,255,0.04)", border: "1px solid rgba(255,255,255,0.07)",
            textAlign: "center"
          }}>
            <div style={{ fontSize: 15, fontWeight: 800, color: accent, fontFamily: "'DM Sans', sans-serif" }}>{s.value}</div>
            <div style={{ fontSize: 9, color: "rgba(255,255,255,0.4)", fontFamily: "'DM Sans', sans-serif", marginTop: 2 }}>{s.label}</div>
          </div>
        ))}
      </div>
      {items.map((item, i) => (
        <div key={i} style={{
          display: "flex", alignItems: "center", gap: 10, padding: "9px 12px",
          borderRadius: 10, background: "rgba(255,255,255,0.03)",
          border: "1px solid rgba(255,255,255,0.07)",
          animation: "slideIn 0.3s ease both",
          animationDelay: `${i * 0.07}s`,
        }}>
          <div style={{
            width: 32, height: 32, borderRadius: 8,
            background: `linear-gradient(135deg, ${accent}20, ${accent}08)`,
            border: `1px solid ${accent}30`, flexShrink: 0,
            display: "flex", alignItems: "center", justifyContent: "center",
            color: accent,
          }}>
            <ObGlyph name={item.glyph} size={17} />
          </div>
          <div style={{ flex: 1, minWidth: 0 }}>
            <div style={{ fontSize: 12, fontWeight: 600, color: "rgba(255,255,255,0.85)", fontFamily: "'DM Sans', sans-serif", whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis" }}>{item.name}</div>
            <div style={{ fontSize: 10, color: "rgba(255,255,255,0.3)", fontFamily: "'DM Sans', sans-serif", marginTop: 1 }}>Last used {item.days} days ago · {item.size}</div>
          </div>
          <div style={{ display: "flex", gap: 5 }}>
            <div style={{
              width: 26, height: 26, borderRadius: 6,
              background: `${accent}20`, border: `1px solid ${accent}35`,
              display: "flex", alignItems: "center", justifyContent: "center",
              color: accent, cursor: "pointer"
            }}>
              <ObGlyph name="archive" size={13} />
            </div>
            <div style={{
              width: 26, height: 26, borderRadius: 6,
              background: "rgba(255,80,80,0.1)", border: "1px solid rgba(255,80,80,0.2)",
              display: "flex", alignItems: "center", justifyContent: "center",
              color: "rgba(248,113,113,0.9)", cursor: "pointer"
            }}>
              <ObGlyph name="trash" size={13} />
            </div>
          </div>
        </div>
      ))}
    </div>
  );
};

const SyncStatusBar = ({ accent }) => {
  const [tick, setTick] = useState(0);
  useEffect(() => {
    const id = setInterval(() => setTick(t => (t + 1) % 3), 600);
    return () => clearInterval(id);
  }, []);

  return (
    <div style={{
      display: "flex",
      alignItems: "center",
      gap: 10,
      padding: "10px 14px",
      borderRadius: 12,
      background: `${accent}08`,
      border: `1px solid ${accent}20`,
    }}>
      <div style={{
        width: 32,
        height: 32,
        borderRadius: 8,
        flexShrink: 0,
        background: `${accent}18`,
        border: `1px solid ${accent}35`,
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        position: "relative",
      }}>
        <div style={{
          position: "absolute",
          inset: -4,
          borderRadius: 12,
          background: `${accent}12`,
          filter: "blur(6px)",
          pointerEvents: "none",
        }} />
        <svg width="18" height="13" viewBox="0 0 18 13" fill="none" style={{ position: "relative" }}>
          <path
            d="M14.5 12H4a3 3 0 0 1-.35-5.98A4.5 4.5 0 0 1 12.6 5.4 2.5 2.5 0 0 1 14.5 10v2Z"
            fill={accent}
            fillOpacity="0.9"
          />
        </svg>
      </div>

      <div style={{ display: "flex", alignItems: "center", gap: 5, flex: 1 }}>
        {[0, 1, 2].map(i => (
          <div
            key={i}
            style={{
              width: i === tick ? 18 : 6,
              height: 4,
              borderRadius: 2,
              background: i === tick ? accent : `${accent}30`,
              transition: "all 0.35s ease",
            }}
          />
        ))}
      </div>

      <div style={{
        display: "flex",
        alignItems: "center",
        gap: 4,
        padding: "3px 9px",
        borderRadius: 20,
        background: "rgba(52,211,153,0.1)",
        border: "1px solid rgba(52,211,153,0.25)",
      }}>
        <div style={{ width: 5, height: 5, borderRadius: "50%", background: "#34D399" }} />
        <span style={{
          fontSize: 9,
          fontWeight: 700,
          color: "#34D399",
          fontFamily: "'DM Sans', sans-serif",
          letterSpacing: "0.06em",
        }}>SYNCED</span>
      </div>
    </div>
  );
};

const CloudVisual = ({ accent, disclaimer }) => {
  const wish = "#F472B6";
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 10, width: "100%" }}>
      <div style={{
        borderRadius: 14,
        border: `1px solid ${accent}20`,
        background: `${accent}05`,
        padding: "12px 14px",
      }}>
        <SyncStatusBar accent={accent} />
      </div>

      <div style={{
        borderRadius: 12,
        border: `1px solid ${wish}22`,
        background: `${wish}06`,
        padding: "10px 12px",
        display: "flex",
        flexDirection: "column",
        gap: 8
      }}>
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between" }}>
          <div style={{ display: "flex", alignItems: "center", gap: 6 }}>
            <div style={{ width: 4, height: 4, borderRadius: "50%", background: wish, opacity: 0.7 }} />
            <span style={{
              fontSize: 9,
              fontWeight: 700,
              color: `${wish}99`,
              fontFamily: "'DM Sans', sans-serif",
              letterSpacing: "0.1em",
              textTransform: "uppercase"
            }}>ALSO INCLUDED. WISHLIST</span>
          </div>
          <span style={{
            fontSize: 8,
            fontWeight: 600,
            color: `${wish}55`,
            fontFamily: "'DM Sans', sans-serif",
            letterSpacing: "0.06em"
          }}>ADD-ON</span>
        </div>

        <div style={{
          display: "flex",
          alignItems: "center",
          gap: 9,
          padding: "7px 9px",
          borderRadius: 9,
          background: "rgba(255,255,255,0.03)",
          border: "1px solid rgba(255,255,255,0.06)"
        }}>
          <div style={{ display: "flex", alignItems: "center", gap: 5, flexShrink: 0 }}>
            <div style={{
              width: 26,
              height: 26,
              borderRadius: 7,
              background: "rgba(255,255,255,0.06)",
              border: "1px solid rgba(255,255,255,0.1)",
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              fontSize: 12
            }}>
              <img
                src="file:///android_asset/play_icon.png"
                alt="Play Store"
                style={{ width: 14, height: 14, objectFit: "contain" }}
              />
            </div>
            <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 1 }}>
              <div style={{ width: 12, height: 1.5, background: `linear-gradient(to right,${wish}30,${wish}65)` }} />
              <span style={{
                fontSize: 7,
                color: `${wish}55`,
                fontFamily: "'DM Sans', sans-serif",
                letterSpacing: "0.06em",
                textTransform: "uppercase"
              }}>share</span>
            </div>
            <div style={{
              width: 26,
              height: 26,
              borderRadius: 7,
              background: `${wish}15`,
              border: `1px solid ${wish}30`,
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              fontSize: 12
            }}>
              <img
                src="file:///android_asset/icon_final.png"
                alt="Decluttr"
                style={{ width: 14, height: 14, objectFit: "contain" }}
              />
            </div>
          </div>
          <div style={{ flex: 1 }}>
            <div style={{ fontSize: 11, fontWeight: 600, color: "rgba(255,255,255,0.75)", fontFamily: "'DM Sans', sans-serif" }}>
              Share app from Play Store page
            </div>
            <div style={{ fontSize: 10, color: "rgba(255,255,255,0.3)", fontFamily: "'DM Sans', sans-serif", marginTop: 1 }}>
              It lands straight in your Wishlist
            </div>
          </div>
        </div>

        <div style={{
          display: "flex",
          alignItems: "center",
          gap: 9,
          padding: "7px 9px",
          borderRadius: 9,
          background: "rgba(255,255,255,0.03)",
          border: "1px solid rgba(255,255,255,0.06)"
        }}>
          <div style={{
            width: 26,
            height: 26,
            borderRadius: 7,
            background: "rgba(255,255,255,0.06)",
            border: "1px solid rgba(255,255,255,0.1)",
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            fontSize: 12,
            flexShrink: 0,
          }}>🔖</div>
          <div style={{ flex: 1 }}>
            <div style={{ fontSize: 11, fontWeight: 600, color: "rgba(255,255,255,0.75)", fontFamily: "'DM Sans', sans-serif" }}>
              Dedicated Wishlist tab in the app
            </div>
            <div style={{ fontSize: 10, color: "rgba(255,255,255,0.3)", fontFamily: "'DM Sans', sans-serif", marginTop: 1 }}>
              Browse saved apps, add notes, open in Play Store
            </div>
          </div>
        </div>
      </div>

      <div style={{
        borderRadius: 12,
        border: "1px solid rgba(255,255,255,0.08)",
        background: "rgba(255,255,255,0.03)",
        padding: "10px 12px"
      }}>
        <div style={{ display: "flex", gap: 8, alignItems: "flex-start" }}>
          <div style={{ fontSize: 14, flexShrink: 0, marginTop: 1 }}>💡</div>
          <div>
            <div style={{
              fontSize: 11,
              fontWeight: 700,
              color: "rgba(255,255,255,0.6)",
              fontFamily: "'DM Sans', sans-serif",
              marginBottom: 4,
              letterSpacing: "0.04em"
            }}>GOOD TO KNOW</div>
            <p style={{
              fontSize: 11,
              color: "rgba(255,255,255,0.45)",
              margin: 0,
              fontFamily: "'DM Sans', sans-serif",
              lineHeight: 1.55
            }}>{disclaimer}</p>
          </div>
        </div>
      </div>
    </div>
  );
};

const visuals = {
  clutter: ClutterVisual,
  bookshelf: BookshelfVisual,
  archive: ArchiveVisual,
  notes: NotesVisual,
  discover: DiscoverVisual,
  cloud: CloudVisual,
};

export default function DecluttrOnboarding() {
  const [current, setCurrent] = useState(0);
  const [animDir, setAnimDir] = useState(1);
  const [isAnimating, setIsAnimating] = useState(false);
  const [visible, setVisible] = useState(true);
  const touchStartX = useRef(null);
  const isLastSlide = current === slides.length - 1;

  const goTo = (index, dir = 1) => {
    if (isAnimating || index === current) return;
    setIsAnimating(true);
    setAnimDir(dir);
    setVisible(false);
    setTimeout(() => {
      setCurrent(index);
      setVisible(true);
      setTimeout(() => setIsAnimating(false), 400);
    }, 250);
  };

  const next = () => current < slides.length - 1 && goTo(current + 1, 1);
  const prev = () => current > 0 && goTo(current - 1, -1);

  const onTouchStart = (e) => { touchStartX.current = e.touches[0].clientX; };
  const onTouchEnd = (e) => {
    if (!touchStartX.current) return;
    const diff = touchStartX.current - e.changedTouches[0].clientX;
    if (Math.abs(diff) > 40) diff > 0 ? next() : prev();
    touchStartX.current = null;
  };

  const slide = slides[current];
  const Visual = visuals[slide.visual];

  return (
    <>
      <style>{`
        @import url('https://fonts.googleapis.com/css2?family=DM+Serif+Display:ital@0;1&family=DM+Sans:wght@400;500;600;700;800&display=swap');
        * { box-sizing: border-box; margin: 0; padding: 0; }
        body { background: #0a0b0f; }

        @keyframes float0 { 0%,100%{transform:translateY(0) rotate(-4deg)} 50%{transform:translateY(-8px) rotate(-4deg)} }
        @keyframes float1 { 0%,100%{transform:translateY(0) rotate(2deg)} 50%{transform:translateY(-12px) rotate(2deg)} }
        @keyframes float2 { 0%,100%{transform:translateY(0) rotate(-1deg)} 50%{transform:translateY(-6px) rotate(-1deg)} }
        @keyframes blink { 0%,100%{opacity:1} 50%{opacity:0} }
        @keyframes notifPulse { 0%,100%{transform:scale(1);box-shadow:0 0 0 0 rgba(255,69,58,0.5),0 2px 5px rgba(0,0,0,0.38)} 50%{transform:scale(1.14);box-shadow:0 0 0 4px rgba(255,69,58,0),0 2px 5px rgba(0,0,0,0.38)} }
        @keyframes notifRing { 0%{transform:scale(0.9);opacity:0.8} 70%,100%{transform:scale(1.65);opacity:0} }
        @keyframes bellRing { 0%,68%,100%{transform:rotate(0)} 74%{transform:rotate(14deg)} 80%{transform:rotate(-11deg)} 86%{transform:rotate(6deg)} 92%{transform:rotate(-3deg)} }
        @keyframes calloutPulse { 0%,100%{opacity:0.5;transform:scale(0.82)} 50%{opacity:1;transform:scale(1.16)} }
        @keyframes slideIn { from{opacity:0;transform:translateX(20px)} to{opacity:1;transform:translateX(0)} }
        @keyframes fadeSlideIn { from{opacity:0;transform:translateY(16px)} to{opacity:1;transform:translateY(0)} }
        @keyframes fadeSlideOut { from{opacity:1;transform:translateY(0)} to{opacity:0;transform:translateY(-12px)} }
        @keyframes progressFill { from{width:0} to{width:100%} }

        .slide-enter { animation: fadeSlideIn 0.4s cubic-bezier(0.22,1,0.36,1) both; }
        .slide-exit { animation: fadeSlideOut 0.25s ease both; }

        .next-btn:hover { background: rgba(255,255,255,0.12) !important; }
        .dot:hover { transform: scale(1.3); }
        
        .get-started-btn:hover { filter: brightness(1.1); transform: translateY(-1px); box-shadow: 0 8px 24px rgba(0,0,0,0.4); }
        .get-started-btn { transition: all 0.2s ease; }

        .guest-entry-btn { transition: color 0.2s ease; }
        .guest-entry-btn:hover { color: rgba(255,255,255,0.65) !important; }
      `}</style>

      <div
        style={{
          width: "100%", maxWidth: 390, minHeight: "100dvh",
          margin: "0 auto", background: "#0a0b0f",
          display: "flex", flexDirection: "column",
          position: "relative", overflow: "hidden", userSelect: "none",
        }}
        onTouchStart={onTouchStart}
        onTouchEnd={onTouchEnd}
      >
        {/* Ambient background glow */}
        <div style={{
          position: "absolute", inset: 0, pointerEvents: "none",
          background: `radial-gradient(ellipse 80% 50% at 50% 0%, ${slide.accent}12 0%, transparent 60%)`,
          transition: "background 0.6s ease",
        }} />

        {/* Top bar */}
        <div style={{
          display: "flex", justifyContent: "space-between", alignItems: "center",
          padding: "calc(env(safe-area-inset-top, 0px) + 18px) 28px 0",
          position: "relative", zIndex: 10,
        }}>
          <div style={{ display: "flex", alignItems: "center", gap: 7 }}>
            <div style={{
              width: 28, height: 28, borderRadius: 8,
              background: "rgba(255,255,255,0.06)",
              border: "1px solid rgba(255,255,255,0.15)",
              display: "flex", alignItems: "center", justifyContent: "center",
            }}>
              <img src="file:///android_asset/icon_final.png" alt="Decluttr" style={{ width: 20, height: 20, objectFit: "contain" }} />
            </div>
            <span style={{ fontFamily: "'DM Serif Display', serif", fontSize: 16, color: "rgba(255,255,255,0.9)", letterSpacing: "-0.01em" }}>
              Decluttr
            </span>
          </div>
          {current < slides.length - 1 && (
            <button
              onClick={() => goTo(slides.length - 1, 1)}
              style={{
                background: "none", border: "none", cursor: "pointer",
                fontSize: 12, color: "rgba(255,255,255,0.35)",
                fontFamily: "'DM Sans', sans-serif", fontWeight: 600,
                letterSpacing: "0.06em", padding: "4px 0",
              }}
            >
              SKIP
            </button>
          )}
        </div>

        {/* Progress bar */}
        <div style={{ padding: "16px 28px 0", position: "relative", zIndex: 10 }}>
          <div style={{ display: "flex", gap: 5 }}>
            {slides.map((_, i) => (
              <div
                key={i}
                onClick={() => goTo(i, i > current ? 1 : -1)}
                style={{
                  flex: 1, height: 2, borderRadius: 2,
                  background: i <= current ? slide.accent : "rgba(255,255,255,0.1)",
                  cursor: "pointer",
                  transition: "background 0.4s ease",
                  overflow: "hidden",
                }}
              >
                {i === current && (
                  <div style={{
                    height: "100%", background: slide.accent, borderRadius: 2,
                    animation: "progressFill 6s linear forwards",
                  }} />
                )}
              </div>
            ))}
          </div>
        </div>

        {/* Main content */}
        <div
          key={current}
          className="slide-enter"
          style={{
            flex: 1, display: "flex", flexDirection: "column",
            padding: isLastSlide ? "28px 28px 12px" : "28px 28px 0",
            position: "relative",
            zIndex: 10,
            overflowY: isLastSlide ? "auto" : "hidden",
          }}
        >
          {/* Tag */}
          <div style={{
            display: "inline-flex", alignItems: "center", gap: 6, marginBottom: 18,
            alignSelf: "flex-start",
          }}>
            <div style={{ width: 4, height: 4, borderRadius: "50%", background: slide.accent }} />
            <span style={{
              fontSize: 11, fontWeight: 700, color: `${slide.accent}cc`,
              fontFamily: "'DM Sans', sans-serif", letterSpacing: "0.12em",
              textTransform: "uppercase",
            }}>{slide.tag}</span>
          </div>

          {/* Headline */}
          <div style={{ marginBottom: 20 }}>
            {slide.headline.map((line, i) => (
              <div
                key={i}
                style={{
                  fontFamily: "'DM Serif Display', serif",
                  fontSize: i % 2 === 1 ? 34 : 28,
                  lineHeight: 1.15,
                  color: i % 2 === 1 ? "rgba(255,255,255,0.98)" : "rgba(255,255,255,0.45)",
                  letterSpacing: "-0.02em",
                  animation: `fadeSlideIn 0.5s cubic-bezier(0.22,1,0.36,1) both`,
                  animationDelay: `${i * 0.07}s`,
                }}
              >
                {line}
              </div>
            ))}
          </div>

          {/* Body text */}
          <p style={{
            fontSize: 14, color: "rgba(255,255,255,0.5)",
            fontFamily: "'DM Sans', sans-serif", lineHeight: 1.7,
            marginBottom: isLastSlide ? 16 : 24,
            animation: "fadeSlideIn 0.5s ease both",
            animationDelay: "0.25s",
          }}>
            {slide.body}
          </p>

          {/* Visual area */}
          <div style={{
            flex: 1, minHeight: isLastSlide ? 140 : 180,
            maxHeight: slide.visual === "clutter" ? 332 : 280,
            display: slide.visual === "clutter" ? "flex" : undefined,
            animation: "fadeSlideIn 0.5s ease both",
            animationDelay: "0.3s",
          }}>
            <Visual {...slide} />
          </div>
        </div>

        {/* Bottom section */}
        <div style={{
          padding: isLastSlide ? "12px 28px 24px" : "20px 28px 40px",
          position: "relative", zIndex: 10,
          background: "linear-gradient(to top, #0a0b0f 70%, transparent)",
        }}>
          {current < slides.length - 1 ? (
            <>
              <button
                onClick={next}
                className="next-btn"
                style={{
                  width: "100%", height: 52, borderRadius: 14,
                  background: slide.accent,
                  border: "none", cursor: "pointer",
                  fontSize: 15, fontWeight: 700, color: "#0a0b0f",
                  fontFamily: "'DM Sans', sans-serif", letterSpacing: "-0.01em",
                  transition: "background 0.3s ease",
                  marginBottom: 12,
                }}
              >
                Continue →
              </button>

              {/* Dot navigation */}
              <div style={{ display: "flex", justifyContent: "center", gap: 6 }}>
                {slides.map((_, i) => (
                  <div
                    key={i}
                    className="dot"
                    onClick={() => goTo(i, i > current ? 1 : -1)}
                    style={{
                      width: i === current ? 20 : 6, height: 6, borderRadius: 3,
                      background: i === current ? slide.accent : "rgba(255,255,255,0.15)",
                      cursor: "pointer", transition: "all 0.3s ease",
                    }}
                  />
                ))}
              </div>
            </>
          ) : (
            /* Last slide — sign in */
            <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
              <button
                className="get-started-btn"
                style={{
                  width: "100%", height: 54, borderRadius: 14,
                  background: `linear-gradient(135deg, ${slide.accent}, ${slide.accent}cc)`,
                  border: "none", cursor: "pointer",
                  display: "flex", alignItems: "center", justifyContent: "center",
                  gap: 10,
                }}
              >
                <svg width="20" height="20" viewBox="0 0 24 24">
                  <path fill="white" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"/>
                  <path fill="white" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"/>
                  <path fill="white" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z"/>
                  <path fill="white" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"/>
                </svg>
                <span style={{
                  fontSize: 15, fontWeight: 700, color: "#0a0b0f",
                  fontFamily: "'DM Sans', sans-serif",
                }}>
                  Continue with Google
                </span>
              </button>
              <button
                className="guest-entry-btn"
                onClick={() => window.AndroidAuth && window.AndroidAuth.continueAsGuest && window.AndroidAuth.continueAsGuest()}
                style={{
                  width: "100%", padding: "3px 0",
                  background: "none", border: "none", cursor: "pointer",
                  fontSize: 13, fontWeight: 500, color: "rgba(255,255,255,0.38)",
                  fontFamily: "'DM Sans', sans-serif", letterSpacing: "0.01em",
                }}
              >
                Maybe later
              </button>              <p style={{
                fontSize: 11, color: "rgba(255,255,255,0.2)",
                fontFamily: "'DM Sans', sans-serif", textAlign: "center",
                lineHeight: 1.5, marginTop: 4,
              }}>
                By continuing you agree to our{" "}
                <span
                  style={{ color: "rgba(255,255,255,0.5)", textDecoration: "underline", cursor: "pointer" }}
                  onClick={() => window.AndroidAuth && window.AndroidAuth.openUrl('https://decluttr-3c299.web.app/terms-and-conditions.html')}
                >Terms</span>
                {" "}&{" "}
                <span
                  style={{ color: "rgba(255,255,255,0.5)", textDecoration: "underline", cursor: "pointer" }}
                  onClick={() => window.AndroidAuth && window.AndroidAuth.openUrl('https://decluttr-3c299.web.app/privacy-policy.html')}
                >Privacy Policy</span>
              </p>
            </div>
          )}
        </div>
      </div>
    </>
  );
}
