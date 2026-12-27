# Bex Player Design System

This design system is the visual foundation for the Bex Now Playing and locked-player experiences. It takes inspiration from the artwork-led glassmorphism and immersive listening atmosphere of Phoenix Project, while keeping Bex's own identity and supporting both music and video playback.

## Visual direction

- Near-black, midnight-violet surfaces with electric violet and cyan highlights.
- Artwork-led backgrounds with a soft blur and a strong contrast veil.
- Frosted translucent panels with thin, luminous borders.
- Large, rounded album artwork; restrained breathing and ambient motion.
- Clear hierarchy: artwork first, track identity second, playback controls third.
- Keep secondary tools out of the main listening focus.

## Color tokens

| Token | Value | Use |
|---|---|---|
| Brand 50 | #F4F2FD | Light tint |
| Brand 100 | #E9E5FC | Soft surface tint |
| Brand 200 | #CCC1FA | Decorative highlight |
| Brand 300 | #A995FA | Glass border / glow |
| Brand 400 | #7C5CFF | Brand accent |
| Brand 500 | #4F25FC | Strong accent |
| Brand 600 | #3306EB | Pressed accent |
| Brand 700 | #2B07C0 | Deep accent |
| Brand 800 | #230796 | Deep accent |
| Brand 900 | #1C0771 | Deep accent |
| Brand 950 | #110544 | Deepest accent |
| Dark background | #121018 | Main background |
| Dark surface | #1E1B27 | Cards and panels |
| Dark border | #383546 | Structural borders |
| Dark text | #EFEEF1 | Primary text |
| Dark muted text | #A8A5B6 | Secondary text |
| Dark primary | #8669FF | Main accent |
| Cyan highlight | #67E8F9 | Visualizer and active states |
| Success | #12883E | Success state |
| Warning | #B45309 | Warning state |
| Error | #DC2626 | Error state |
| Info | #2563EB | Informational state |

## Typography

Use Android Roboto/system typography.

| Style | Size | Line height | Weight |
|---|---:|---:|---:|
| Display | 49 sp | 59 sp | 700 |
| H1 | 39 sp | 47 sp | 700 |
| H2 | 31 sp | 37 sp | 700 |
| H3 | 25 sp | 30 sp | 600 |
| H4 | 20 sp | 30 sp | 600 |
| Body | 16 sp | 24 sp | 400 |
| Small | 13 sp | 20 sp | 400 |
| Caption | 12 sp | 18 sp | 400 |

## Layout and components

- Spacing scale: 4, 8, 12, 16, 24, 32, 40, 48, 64 dp.
- Corner radii: 6 dp small, 10 dp medium, 16 dp large, 28-30 dp for hero glass panels.
- Buttons: 48 dp minimum height; 16 dp horizontal padding.
- Cards: 16 dp horizontal padding.
- Icon artwork: 24 dp.
- Minimum interactive target: 48 x 48 dp.

## Accessibility checks

The UI Design accessibility check returned 100/100 for the tested dark player palette and sample touch targets. Tested color contrast ratios: white on dark background 18.87:1; secondary text 13.25:1; violet accent 4.92:1; cyan visualizer 11.67:1; violet glass border 7.52:1. Tested controls were at least 48 x 48 dp. This is an automated sample check, not a substitute for on-device TalkBack and real-device testing.

## Implementation notes

- Use a blurred artwork backdrop with a dark gradient veil so controls remain legible.
- Keep animation subtle and low-cost: slow artwork breathing and ambient rings rather than continuous high-frequency motion.
- Preserve Media3 playback, queue, equalizer, subtitle, and notification/lock-screen integrations.
- Android system lock-screen presentation remains OS-controlled; Bex supplies media metadata and artwork.
