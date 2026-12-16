# Android TV Rebuild

Independent Android TV and phone streaming-player prototype.

## Watching videos

Select a movie slot, then choose **Add video** to attach a video from the device or **Choose source** to enter a direct HTTPS video URL. You can name the movie in the source form; titles and sources are saved on the device. MP4/progressive video and HLS (`.m3u8`) playback use AndroidX Media3.

Only add media you own or are authorized to watch. The app does not bundle movies or provide debrid, torrent, IPTV, or catalog-provider integrations.

## Build

Requires JDK 17, Android SDK 35 and Gradle:

```sh
./gradlew assembleDebug
```