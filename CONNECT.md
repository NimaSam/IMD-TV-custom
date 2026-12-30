# FireFrame integration edition

Based on IMD TV 1.3.1, upstream revision b893398c6a9bedcdc403950e76ceb793d30be2fc. GPL-3.0 source and upstream notices are retained. The original installed app and its private data are not replaced or read.

Application ID: `org.imdtv.iptvtv.fireframe`. Label: IMD TV Connect.

The explicit ConnectActivity requires the signature permission `org.imdtv.iptvtv.fireframe.OPEN_CHANNEL`. FireFrame and this edition are signed with the same locally held FireFrame key. Unsigned callers are rejected by Android. Accepted requests contain either a stable `channel_id` (not a stream URL or database ID) or `sports=true`. Unknown/ambiguous IDs stop the direct-open attempt and show SportsHub; they never resolve to the last watched channel.

The activity relinquishes its task identity and opens MainActivity in its own task, handling repeated warm requests through a StateFlow. The initial default last-channel launch is suppressed for connection requests.

First use imports the two existing local FireFrame playlists, preserving their IDs and channel ordering. Catalogues are refreshed at most daily on this path. Channel resolution searches both enabled playlists and excludes hidden/locked/merged entries. The small local Iranian guide is imported without downloading bulk remote guides or logo catalogues on the direct-open path. Playback uses IMD TV's normal player and navigation.

Build from this directory with `JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/sam/Android/Sdk ./gradlew :app:assembleTvTest`. The tvTest variant is non-debuggable and uses release behavior without R8. Sign the output with the same FireFrame key before installing. The tested signed artifact is ../backups/sports-connect/imd-connect.apk. Retain the key for compatible updates. Upstream's updater is disabled for this separate edition to avoid offering an APK for a different application/signature; integration updates are maintained with FireFrame.

Checks: `:app:testDebugUnitTest --tests org.imdtv.iptvtv.connect.ConnectRequestTest`. On-device scenarios and widget evidence are recorded in ../backups/sports-connect/.

Back from a directly opened player (with its controls closed), or the initially opened SportsHub, returns to the caller task. Manual tab navigation restores IMD TV's usual Back behavior. Normal app launches retain native navigation.

Maintenance (Connect 1.3.1-connect.2 / FireFrame 2.0.0-rc.8)

FireFrame Settings → Maintenance & backups shows installed versions, guide freshness and local backups. There is no configured release host and no automatic update download. The original IMD TV updater remains disabled in this edition.

The exported provider `content://org.imdtv.iptvtv.fireframe.maintenance` requires the signature permission `org.imdtv.iptvtv.fireframe.MAINTENANCE`, including an explicit check for `call()`. `status`, `export`, `validate`, and `restore` use the native backup repository. Cold provider requests await application container initialization. Export omits playlist logins; restore requires matching existing credentials for protected playlists. The bounded Binder payload supports up to 200,000 characters and 30 playlists; larger libraries should use Connect's native backup UI.

Local combined JSON backups are saved in Downloads/FireFrame. They contain typed Home preferences, a custom wallpaper if present, and Connect playlists/favourites/settings. Original IMD TV and separate screensaver settings are outside this backup. Every restore validates both parts, saves a durable recovery copy, merges IPTV playlists/favourites via the native repository and replaces Home preferences. It does not remove extra IPTV playlists/favourites. A partial failure reports the recovery filename; this is not an atomic transaction across applications. Backup files may contain personal preferences and parental-control settings and should remain private.

Before releasing an update pair: build both apps; keep the existing signing key; test unsigned-call rejection, cold provider startup, local export and confirmed restore, recovery-copy creation, navigation/focus, catalogue counts, direct-channel launch and Back return. Install both signed APKs with replacement so existing app data is retained. The currently supported combined schema is 1. Never silently accept a newer schema.

Repository validation: `:app:testDebugUnitTest` is the supported JVM regression command. The tvTest variant is for release-like device checks, not JVM tests: its release-derived assets/manifest omit debug test fixtures. The smoke test expects this edition's application ID. Upstream updates are ported separately; this edition currently retains its tested 1.3.1 base.

Git: `origin` is NimaSam/IMD-TV-custom, `upstream` is majorleeevil/imd-tv. `custom/fire-tv` is the custom branch and fork default; upstream `main` is retained. The parent setup repository pins an exact custom commit. Latest upstream 1.4.0 changes require a separate integration; this tested snapshot remains based on 1.3.1.
