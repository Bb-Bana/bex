# Bex UX and Feature Research Roadmap

Research baseline: 27 December 2026. This is a product/design roadmap, not a claim that every item is already implemented.

## Design direction

Bex should feel like a premium, calm media space: deep charcoal surfaces, violet as the main action color, restrained cyan highlights, translucent surfaces only where they improve hierarchy, and artwork as the visual focus. Keep frequent actions visible and move secondary actions into contextual menus or bottom sheets.

### Floating actions

The Home screen now uses one violet floating action button that expands into four clearly labelled actions: Browse files, Choose from gallery, Play a stream, and Mount a folder. This replaces the previous 2×2 quick-launch grid, reducing persistent visual clutter while preserving quick access.

Design rules:
- Keep one primary FAB per screen; show a small menu of related actions rather than several permanently stacked buttons.
- Use FABs only for constructive, high-frequency actions. Put destructive and low-frequency actions in overflow menus or selection toolbars.
- Hide or morph the FAB when it is irrelevant (for example, full-screen playback); never cover playback controls, subtitles, or navigation.
- Respect gesture navigation insets and provide accessible labels, at least 48dp touch targets, and clear expanded/collapsed states.

## Research-backed feature priorities

### P0 — Playback reliability and continuity
- Audit playback ownership: the current project contains both a `BexPlayerController` that creates an ExoPlayer/MediaSession and a separate `BexPlaybackService` that creates another player/session. Consolidate to one service-owned playback engine before adding more background features; otherwise the service session may not control the player shown in the UI.
- Verify background playback, notification metadata/artwork, headset buttons, audio focus, noisy-audio handling, and process recreation on real devices.
- Keep one source of truth for queue, shuffle, repeat, speed, sleep timer, and playback state.

### P1 — Player experience
- Add a compact, swipeable Queue / Lyrics / Up Next panel; only show synchronized lyrics when real timestamped lyrics are available. Offer plain lyrics separately when timing is unavailable.
- Make queue controls easier to reach: shuffle, repeat, sleep timer, clear queue, reorder, and add next.
- Add optional crossfade and gapless playback, with clear settings and sensible defaults.
- Add a compact visualizer mode and artwork-derived accent colors, with reduced-motion and battery-friendly settings.
- Improve the seek bar with elapsed/remaining time, chapter or bookmark markers, and a larger touch target.
- Add a polished audio information panel and playlist export/import (M3U/M3U8).

### P1 — Library and discovery
- Add library filters for Artists, Albums, Folders, Recently Added, Most Played, and Favorites.
- Add metadata editing and artwork repair for local files, with a preview and undo.
- Add playlist creation from selection, smart sorting, and persistent play queues.
- Make downloads more trustworthy: display source, file type, licence/rights notes when supplied, file size when known, and download/verification status. Never imply a source is licensed or downloadable when its metadata does not say so.

### P2 — File manager and utility workflows
- Use contextual floating toolbars for multi-select actions (share, move, copy, compress, delete) rather than a permanent row of buttons.
- Add storage cleanup suggestions with previews and explicit confirmation; never delete automatically.
- Improve large-folder performance with paging/lazy metadata and visible scan progress.
- Add media-specific file details: codec, resolution, bitrate, duration, sample rate, and file location where available.

## Visual and interaction system

- Background: near-black charcoal; cards use subtly lifted surfaces, not a stack of heavy borders.
- Accent: Bex violet for primary actions; cyan only for playback/active-state accents.
- Glass: reserve blur/translucency for the player backdrop, mini-player, and floating surfaces. Keep text backgrounds sufficiently opaque for contrast.
- Motion: short fade/scale/slide transitions; no continuous animation unless it communicates playback. Respect system reduced-motion preferences.
- Navigation: retain the four main destinations, but keep secondary actions contextual. On wide screens, use a rail; on phones, preserve the bottom navigation and mini-player.
- Empty states: show one helpful next action, not a grid of equally weighted buttons.

## Research references

- [Android Developers — Compose FAB menu](https://developer.android.com/develop/ui/compose/components/fab-menu): recommends a single FAB that reveals 2–6 related actions, keeping secondary actions hidden until needed.
- [Android Developers — FAB in Compose](https://developer.android.com/develop/ui/compose/components/fab): FABs should represent the primary action and remain contextually relevant.
- [Material Components — Floating toolbars](https://github.com/material-components/material-components-android/blob/master/docs/components/DockedFloatingToolbars.md): floating toolbars are for actions relevant to the current page.
- [Android Developers — MediaSessionService background playback](https://developer.android.com/media/media3/session/background-playback): the player and media session should live in a service for reliable background playback; the service can publish current metadata and controls.
- [Android Developers — MediaSession controls](https://developer.android.com/media/media3/session/control-playback): sessions expose playback to system UI, headphones, assistants, Wear OS, and Android Auto.
- [Spotify — Queue and listening controls (May 2025)](https://newsroom.spotify.com/2025-05-07/experience-a-new-dimension-of-music-discovery-with-more-controls-and-enhanced-tools/): queue controls combine shuffle, repeat, sleep timer, and suggested next tracks.
- [Poweramp — Music player features](https://play.google.com/store/apps/details?id=com.maxmpz.audioplayer): useful feature benchmark for synchronized/plain lyrics, gapless, crossfade, playlists, widgets, tag editing, and detailed audio information.

## Delivery policy

Group related changes into milestone batches. Do not start an APK build after each isolated feature. Build and test after a meaningful batch is complete, and report exactly which device/API levels were tested.
