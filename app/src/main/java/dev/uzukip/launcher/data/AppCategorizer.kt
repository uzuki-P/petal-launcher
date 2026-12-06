package dev.uzukip.launcher.data

import android.content.pm.ApplicationInfo
import android.os.Build
import dev.uzukip.launcher.model.AppCategory

object AppCategorizer {

    fun categorize(
        packageName: String,
        label: String,
        applicationInfo: ApplicationInfo?,
        overrideCategory: AppCategory? = null
    ): AppCategory {
        if (overrideCategory != null) return overrideCategory

        val pkg = packageName.lowercase()
        val name = label.lowercase()

        // 1. High-confidence package/name rules first for accurate Smart Launcher style buckets.
        if (matchesSettings(pkg, name)) return AppCategory.SETTINGS
        if (matchesCommunication(pkg, name)) return AppCategory.COMMUNICATION
        if (matchesGames(pkg, name, applicationInfo)) return AppCategory.GAMES
        if (matchesMedia(pkg, name)) return AppCategory.MEDIA
        if (matchesInternet(pkg, name)) return AppCategory.INTERNET

        // 2. Android ApplicationInfo.category (API 26+).
        if (applicationInfo != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (applicationInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.MEDIA
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.COMMUNICATION
                ApplicationInfo.CATEGORY_NEWS,
                ApplicationInfo.CATEGORY_MAPS -> return AppCategory.INTERNET
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.UTILITIES
            }
        }

        return AppCategory.UTILITIES
    }

    private fun matchesSettings(pkg: String, name: String): Boolean {
        val pkgKeywords = listOf(
            "com.android.settings",
            "settings",
            "systemui",
            "packageinstaller",
            "permissioncontroller",
            "dev.uzukip.launcher",
            "launcher",
            "theme",
            "wallpaper",
            "simtoolkit",
            "stk",
            "updater",
            "securitycenter",
            "wellbeing",
            "provision",
            "setupwizard"
        )
        val nameKeywords = listOf("settings", "launcher", "wallpaper", "themes", "sim toolkit")
        return pkgKeywords.any { pkg.contains(it) } || nameKeywords.any { name == it || name.startsWith("$it ") }
    }

    private fun matchesCommunication(pkg: String, name: String): Boolean {
        val pkgKeywords = listOf(
            "dialer", "phone", "telecom", "contacts", "messaging", "mms", "sms",
            "whatsapp", "telegram", "discord", "slack", "signal", "viber", "line",
            "messenger", "skype", "teams", "zoom", "meet", "gmail", "email", "mail",
            "k9", "thunderbird", "protonmail", "wechat", "kakao", "snapchat"
        )
        val nameKeywords = listOf(
            "phone", "contacts", "messages", "messaging", "mail", "gmail",
            "whatsapp", "telegram", "discord", "chat", "meet"
        )
        return pkgKeywords.any { pkg.contains(it) } || nameKeywords.any { name.contains(it) }
    }

    private fun matchesGames(pkg: String, name: String, appInfo: ApplicationInfo?): Boolean {
        if (appInfo != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            appInfo.category == ApplicationInfo.CATEGORY_GAME
        ) {
            return true
        }
        val pkgKeywords = listOf(
            "game", "playgames", "steam", "epicgames", "mihoyo", "hoyoverse",
            "supercell", "riotgames", "mojang", "minecraft", "roblox", "unity3d",
            "retroarch", "ppsspp", "dolphinemu", "yuzu", "limelight", "moonlight",
            "chess", "sudoku", "solitaire"
        )
        return pkgKeywords.any { pkg.contains(it) } || name.contains("game")
    }

    private fun matchesMedia(pkg: String, name: String): Boolean {
        val pkgKeywords = listOf(
            "camera", "gallery", "photos", "music", "audio", "video", "player",
            "youtube", "spotify", "soundcloud", "metrolist", "vlc", "mxtech",
            "netflix", "twitch", "disney", "primevideo", "hulu", "crunchyroll",
            "podcast", "audible", "recorder", "soundrecorder", "fmradio", "radio",
            "snapseed", "lightroom", "photoshop", "capcut", "tiktok", "plex", "jellyfin", "mpv"
        )
        val nameKeywords = listOf(
            "camera", "gallery", "photos", "music", "video", "youtube",
            "spotify", "recorder", "radio", "movies", "tv"
        )
        return pkgKeywords.any { pkg.contains(it) } || nameKeywords.any { name.contains(it) }
    }

    private fun matchesInternet(pkg: String, name: String): Boolean {
        val pkgKeywords = listOf(
            "browser", "chrome", "firefox", "fenix", "brave", "opera", "edge", "vivaldi",
            "webview", "duckduckgo", "kiwibrowser", "torproject",
            "reddit", "twitter", "x.android", "instagram", "facebook", "threads", "bluesky", "mastodon",
            "maps", "waze", "uber", "grab", "gojek",
            "amazon", "shopee", "tokopedia", "lazada", "ebay", "aliexpress",
            "vpn", "wireguard", "tailscale", "nordvpn", "cloudflare", "warp",
            "play.vending", "vending", "fdroid", "aurora", "news", "rss", "feedly", "github", "gitlab"
        )
        val nameKeywords = listOf(
            "browser", "chrome", "firefox", "brave", "maps", "play store", "vpn", "news"
        )
        return pkgKeywords.any { pkg.contains(it) } || nameKeywords.any { name.contains(it) }
    }
}
