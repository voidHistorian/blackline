// SPDX-License-Identifier: GPL-3.0-only
// Only numeric playback state crosses back to the browser UI.
(command, value) => {
    const fullscreen = document.fullscreenElement;
    const items = fullscreen ? (fullscreen.tagName === "VIDEO" ? [fullscreen]
        : Array.from(fullscreen.querySelectorAll("video"))) : Array.from(document.querySelectorAll("video,audio"));
    if (!items.length) return null;
    const score = m => (!m.paused ? 8 : 0) + (m.currentTime > 0 ? 4 : 0)
        + (m.readyState ? 2 : 0) + Math.min(1, m.clientWidth * m.clientHeight / 1000000);
    const m = items.sort((a, b) => score(b) - score(a))[0];
    const tracks = Array.from(m.textTracks).filter(t => ["captions","subtitles"].includes(t.kind));
    const seekable = Number.isFinite(m.duration) && m.duration > 0;
    const seek = t => { if (seekable) m.currentTime = Math.max(0, Math.min(m.duration, t)); };
    switch (command) {
        case "play": if (m.paused) m.play().catch(() => {}); else m.pause(); break;
        case "skip": seek(m.currentTime + value); break;
        case "seek": seek(m.duration * value / 1000); break;
        case "mute": m.muted = !m.muted; break;
        case "rate": m.playbackRate = value; break;
        case "loop": m.loop = !m.loop; break;
        case "controls": m.controls = true; break;
        case "fit": m.style.objectFit = m.style.objectFit === "cover" ? "contain" : "cover"; break;
        case "captions": {
            const next = tracks.findIndex(t => t.mode === "showing") + 1;
            tracks.forEach((t, i) => t.mode = i === next ? "showing" : "disabled");
            break;
        }
    }
    return [m.currentTime || 0, seekable ? m.duration : 0, m.paused, m.muted, m.playbackRate,
        m.loop, tracks.length, tracks.findIndex(t => t.mode === "showing") + 1,
        m.tagName === "VIDEO", m.style.objectFit === "cover", m.videoWidth || 0, m.videoHeight || 0];
}
