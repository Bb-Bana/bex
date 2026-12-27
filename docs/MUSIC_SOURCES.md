# Bex music sources

Bex deliberately separates provider-owned playback from files that can be played or saved directly in Bex.

## Sources currently wired into the Get screen

- **YouTube Music** — opens the official YouTube Music Android app when installed, with a fallback to the official YouTube Music web search. Playback and any account/subscription requirements remain controlled by Google/YouTube.
- **YouTube** — opens YouTube search. Bex does not extract protected audio streams or bypass YouTube playback restrictions.
- **CeeNaija** — opens the site's own search page. Availability, downloads and rights are controlled by the site and the uploader.
- **Audius** — searchable from Bex's open catalogue and playable as a provider stream inside Bex; provider availability can vary.
- **Bandcamp** and **SoundCloud** — open their official search pages. Provider playback and access rules apply.
- **Internet Archive** — searchable from Bex for media with downloadable files. Check item-level rights and metadata before reusing.
- **Wikimedia Commons** — searchable from Bex for freely licensed audio/video files; license and attribution metadata are shown where supplied.
- **Podcast RSS/Atom** — user-supplied public feeds can be parsed for episode audio.

## Spotify

There is no Spotify sign-in or Spotify integration in this build. The shortcut has been removed as requested.

## Important playback and download boundaries

Bex only downloads direct media URLs or provider files that its catalogue resolves as downloadable. A provider search result or web page is not itself a downloadable media file. Bex does not rip streams, bypass DRM, or claim that protected YouTube Music, YouTube, SoundCloud, or other provider content can be downloaded for offline use.

YouTube Music is linked through its official app/web experience rather than embedded as an unrestricted background audio stream. The YouTube platform's playback rules do not permit treating arbitrary YouTube search results as direct media URLs.
