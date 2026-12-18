import io.github.keiyoushi.gradle.api.ContentWarning

plugins {
    alias(kei.plugins.extension)
}

keiyoushi {
    name = "LogLio"
    versionCode = 1
    contentWarning = ContentWarning.NSFW

    source {
        name = "無料エロ漫画ぱらりずむ"
        lang = "ja"
        baseUrl = "https://log-lio.com"
    }
}
