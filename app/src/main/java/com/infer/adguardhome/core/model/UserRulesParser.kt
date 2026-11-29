package com.infer.adguardhome.core.model

enum class UserRuleKind {
    REWRITE,
    BLOCK,
    ALLOW,
    CUSTOM,
}

data class ParsedUserRule(
    val id: String,
    val rawRule: String,
    val enabled: Boolean,
    val kind: UserRuleKind,
    val domain: String,
    val rewriteTarget: String? = null,
    val category: String,
    val note: String? = null,
)

data class RuleCategoryGroup(
    val name: String,
    val rules: List<ParsedUserRule>,
)

private data class CategoryDefinition(
    val defaultName: String,
    val existingHeaderHints: List<String>,
    val domainKeywords: List<String>,
)

/**
 * Lossless-friendly parser, serializer & smart 18-category auto-sorter for AdGuard Home `user_rules`.
 */
object UserRulesParser {

    private const val OFF_PREFIX = "! [OFF] "
    private val separatorRegex = Regex("^[!#]\\s*[=\\-*_]{4,}\\s*$")
    private val dnsRewriteRegex = Regex("\\\$dnsrewrite=([^,\\s]+)", RegexOption.IGNORE_CASE)
    private val domainExtractRegex = Regex("""^(?:@@)?\|\|([^/^$*]+)\^?""")
    private val disabledRuleHintRegex = Regex("""^!\s*(?:\[OFF]\s*)?((?:@@)?\|\|.+|/[^/]+/.*)""")

    const val DEFAULT_CATEGORY = "Общие правила"

    private val CategoryCatalog: List<CategoryDefinition> = listOf(
        // 1. AI & Neural Networks
        CategoryDefinition(
            defaultName = "Нейросети и AI",
            existingHeaderHints = listOf("нейросет", "ии", " ai", "ai "),
            domainKeywords = listOf(
                "openai", "chatgpt", "oaistatic", "oaiusercontent", "sora.com",
                "claude.ai", "anthropic", "gemini.google", "aistudio.google", "deepmind",
                "notebooklm", "generativelanguage", "perplexity", "copilot", "githubcopilot",
                "midjourney", "deepseek", "grok.com", "x.ai", "poe.com", "character.ai",
                "huggingface", "hf.co", "mistral.ai", "cohere", "replicate.com", "stability.ai",
                "civitai", "leonardo.ai", "suno.com", "suno.ai", "udio.com", "runwayml",
                "elevenlabs", "cursor.sh", "cursor.com", "codeium", "windsurf", "phind",
                "you.com", "kimi.moonshot", "qwen", "ideogram", "klingai", "pika.art",
                "luma.ai", "heygen", "synthesia", "deepl.com", "grammarly", "quillbot",
                "gamma.app", "v0.dev", "bolt.new", "lovable.dev", "openrouter", "groq.com",
                "together.ai", "fireworks.ai", "ollama",
            ),
        ),
        // 2. IT Services & Development
        CategoryDefinition(
            defaultName = "IT-сервисы и разработка",
            existingHeaderHints = listOf("it-сервис", "разработ", "dev", "программир"),
            domainKeywords = listOf(
                "github", "githubusercontent", "githubassets", "gitlab", "bitbucket",
                "docker", "jetbrains", "visualstudio", "vscode", "msedge", "nuget",
                "cloudflare", "vercel", "netlify", "render.com", "railway.app", "fly.io",
                "heroku", "digitalocean", "hetzner", "vultr", "linode", "ovh", "contabo",
                "amazonaws", "aws.amazon", "azure", "cloud.google", "gcp", "oracle.com",
                "supabase", "firebase", "mongodb", "redis", "planetscale", "neon.tech",
                "npmjs", "unpkg", "jsdelivr", "cdnjs", "pypi.org", "pythonhosted",
                "maven", "gradle", "crates.io", "packagist", "rubygems", "homebrew",
                "stackoverflow", "stackexchange", "dev.to", "hashnode", "medium.com",
                "postman", "insomnia", "swagger", "datadog", "grafana", "newrelic",
                "cloudflareinsights", "tailscale", "ngrok", "zerotier", "portainer",
                "intel.com", "amd.com", "nvidia.com", "qualcomm", "arm.com",
                "atlassian", "jira", "confluence", "linear.app", "notion.so", "notion.site",
                "replit", "codesandbox", "codepen", "kaggle", "archlinux", "ubuntu.com",
                "debian.org", "fedora", "kernel.org", "gnu.org", "mozilla.org",
            ),
        ),
        // 3. Video, Music & Streaming
        CategoryDefinition(
            defaultName = "Видео, музыка и стриминг",
            existingHeaderHints = listOf("видео", "музык", "стриминг", "кино"),
            domainKeywords = listOf(
                "youtube", "youtu.be", "ytimg", "ggpht", "googlevideo", "twitch", "ttvnw",
                "netflix", "nflxvideo", "nflximg", "spotify", "scdn.co", "soundcloud",
                "music.apple", "tidal.com", "deezer", "pandora", "last.fm", "shazam",
                "bandcamp", "vimeo", "dailymotion", "disneyplus", "hbo", "max.com", "hulu",
                "primevideo", "crunchyroll", "funimation", "kinopoisk", "ivi.ru", "okko",
                "wink.ru", "more.tv", "start.ru", "premier.one", "rutube", "vkvideo",
                "plex.tv", "jellyfin", "kick.com", "trovo.live", "rumble.com", "bitchute",
                "bilibili", "nicovideo", "appletv", "paramountplus", "peacocktv",
            ),
        ),
        // 4. Social Networks & Messengers
        CategoryDefinition(
            defaultName = "Соцсети и мессенджеры",
            existingHeaderHints = listOf("соцсет", "мессенджер", "общен"),
            domainKeywords = listOf(
                "instagram", "cdninstagram", "facebook", "fbcdn", "fbsbx", "messenger.com",
                "threads.net", "twitter", "twimg", "x.com", "t.co", "tiktok", "tiktokcdn",
                "tiktokv", "musical.ly", "bytedance", "discord", "discordapp", "discord.gg",
                "telegram", "t.me", "tdesktop", "whatsapp", "viber", "signal.org", "skype",
                "zoom.us", "slack.com", "teams.microsoft", "reddit", "redd.it", "redditmedia",
                "vk.com", "vk.me", "userapi.com", "ok.ru", "odnoklassniki", "linkedin",
                "licdn", "pinterest", "pinimg", "snapchat", "sc-cdn", "bluesky", "bsky.app",
                "mastodon", "tumblr", "quora", "9gag", "4chan", "clubhouse", "wechat", "line.me",
            ),
        ),
        // 5. Games & Gaming Platforms
        CategoryDefinition(
            defaultName = "Игры и игровые платформы",
            existingHeaderHints = listOf("игр", "гейм", "gaming"),
            domainKeywords = listOf(
                "steam", "steampowered", "steamcommunity", "steamstatic", "steamcontent",
                "valvesoftware", "epicgames", "unrealengine", "riotgames", "valorant",
                "leagueoflegends", "blizzard", "battle.net", "activision", "callofduty",
                "ea.com", "origin.com", "ubisoft", "uplay", "rockstargames", "take2games",
                "playstation", "sonyentertainmentnetwork", "xbox", "xboxlive", "gamepass",
                "nintendo", "roblox", "rbxcdn", "minecraft", "mojang", "supercell",
                "brawlstars", "clashofclans", "clashroyale", "wargaming", "lesta",
                "gaijin", "warthunder", "hoyoverse", "mihoyo", "genshin", "faceit",
                "parsec.app", "geforcenow", "gog.com", "itch.io", "humblebundle",
                "nexusmods", "curseforge", "modrinth", "chess.com", "lichess",
                "bethesda", "cdprojektred", "capcom", "sega", "bandainamco", "square-enix",
                "konami", "2k.com", "bungie", "escapefromtarkov", "battlestategames",
            ),
        ),
        // 6. Ads, Trackers & Telemetry
        CategoryDefinition(
            defaultName = "Реклама, трекеры и телеметрия",
            existingHeaderHints = listOf("реклам", "трекер", "телеметр", "аналитик"),
            domainKeywords = listOf(
                "doubleclick", "googlesyndication", "googleadservices", "google-analytics",
                "googletagmanager", "app-measurement", "adservice", "pagead", "admob",
                "appmetrica", "mc.yandex", "an.yandex", "ads.", "ad.", "adserver", "adtech",
                "appsflyer", "adjust.com", "branch.io", "kochava", "singular.net", "mixpanel",
                "amplitude", "segment.io", "segment.com", "hotjar", "clarity.ms", "fullstory",
                "criteo", "taboola", "outbrain", "mgid", "pubmatic", "rubiconproject",
                "openx", "adnxs", "smartadserver", "unityads", "applovin", "ironsource",
                "vungle", "chartboost", "mopub", "flurry", "inmobi", "pangle", "bytedance",
                "telemetry", "metrics.", "metric.", "analytics.", "pixel.", "tracker.",
                "tracking.", "onetrust", "cookielaw", "bugsnag", "crashlytics", "sentry.io",
                "scorecardresearch", "quantserve", "comscore", "omtrdc", "demdex", "2o7.net",
                "events.data.microsoft", "vortex.data.microsoft", "watson.telemetry",
                "sdkconfig.ad", "diagmon", "dpm.demdex", "logs.", "log-ingestion",
            ),
        ),
        // 7. Cloud, Mail & Productivity
        CategoryDefinition(
            defaultName = "Облака, почта и офис",
            existingHeaderHints = listOf("облак", "почт", "офис", "продуктив"),
            domainKeywords = listOf(
                "drive.google", "docs.google", "mail.google", "gmail", "calendar.google",
                "icloud", "onedrive", "outlook", "office.com", "office365", "live.com",
                "sharepoint", "dropbox", "mega.nz", "mega.io", "proton.me", "protonmail",
                "tuta.com", "tutanota", "fastmail", "mail.ru", "e.mail.ru", "cloud.mail.ru",
                "disk.yandex", "mail.yandex", "rambler", "yahoo.com", "zoho", "box.com",
                "pcloud", "nextcloud", "owncloud", "sync.com", "backblaze", "wasabi",
                "miro.com", "trello.com", "asana.com", "clickup", "monday.com", "evernote",
                "obsidian.md", "todoist", "airtable", "coda.io", "calendly", "dropboxusercontent",
            ),
        ),
        // 8. Design, Photo & Creative
        CategoryDefinition(
            defaultName = "Дизайн, фото и креатив",
            existingHeaderHints = listOf("дизайн", "фото", "креатив", "график"),
            domainKeywords = listOf(
                "figma.com", "canva.com", "adobe.com", "adobelogin", "creativecloud",
                "behance", "dribbble", "unsplash", "pexels", "pixabay", "shutterstock",
                "gettyimages", "freepik", "flaticon", "icons8", "deviantart", "artstation",
                "pixiv", "flickr", "imgur", "giphy", "tenor.com", "blender.org",
                "autodesk", "sketch.com", "framer.com", "webflow", "fontshare", "fonts.google",
            ),
        ),
        // 9. Shopping & Marketplaces
        CategoryDefinition(
            defaultName = "Покупки и маркетплейсы",
            existingHeaderHints = listOf("покупк", "маркет", "магазин", "шоп"),
            domainKeywords = listOf(
                "amazon", "aliexpress", "alicdn", "alibaba", "ozon.ru", "wildberries",
                "wbstatic", "market.yandex", "avito.ru", "ebay", "temu.com", "shein",
                "etsy.com", "walmart", "target.com", "bestbuy", "ikea.com", "dns-shop",
                "mvideo", "eldorado", "citilink", "lamoda", "kazanexpress", "magnit",
                "sbermegamarket", "megamarket", "shopify", "asos.com", "zalando", "farfetch",
                "kufar", "onliner.by", "21vek.by", "emall.by",
            ),
        ),
        // 10. Finance, Banks & Crypto
        CategoryDefinition(
            defaultName = "Финансы, банки и крипто",
            existingHeaderHints = listOf("финанс", "банк", "крипт", "оплат"),
            domainKeywords = listOf(
                "paypal", "stripe", "wise.com", "revolut", "payoneer", "skrill",
                "binance", "bybit", "okx.com", "coinbase", "kraken", "kucoin", "gate.io",
                "bitget", "mexc", "htx.com", "trustwallet", "metamask", "phantom.app",
                "ton.org", "tonkeeper", "tradingview", "coinmarketcap", "coingecko",
                "blockchain.com", "etherscan", "sberbank", "tinkoff", "tbank", "alfabank",
                "vtb.ru", "gazprombank", "raiffeisen", "yoomoney", "qiwi", "visa.com",
                "mastercard", "swift.com", "robinhood", "interactivebrokers",
            ),
        ),
        // 11. Smart Home, IoT & Device Ecosystems
        CategoryDefinition(
            defaultName = "Умный дом и экосистемы",
            existingHeaderHints = listOf("умный дом", "iot", "устройств", "экосистем"),
            domainKeywords = listOf(
                "samsung", "samsungcloud", "smartthings", "galaxystore", "apple.com",
                "mzstatic", "aaplimg", "push.apple", "xiaomi", "mi.com", "miui.com",
                "micloud", "mijia", "huawei", "hicloud", "honor.com", "aqara", "tuya",
                "smartlife", "gree.com", "roborock", "dreame", "philips-hue", "meethue",
                "home-assistant", "nabucasa", "esphome", "shelly.cloud", "sonoff",
                "ewelink", "tplinkcloud", "tapo", "kasa", "lgthinq", "sonos.com",
                "garmin", "fitbit", "amazfit", "zepp", "dji.com", "gopro",
            ),
        ),
        // 12. News, Media & Communities
        CategoryDefinition(
            defaultName = "Новости, медиа и сообщества",
            existingHeaderHints = listOf("новост", "медиа", "сми", "блог"),
            domainKeywords = listOf(
                "wikipedia", "wikimedia", "wiktionary", "bbc.", "cnn.com", "reuters",
                "bloomberg", "forbes", "nytimes", "theguardian", "washingtonpost", "wsj.com",
                "theverge", "techcrunch", "arstechnica", "wired.com", "engadget", "gsmarena",
                "habr.com", "vc.ru", "dtf.ru", "pikabu", "4pda", "rbc.ru", "kommersant",
                "meduza", "ixbt", "rozetked", "overclockers", "3dnews", "iguides",
                "tjournal", "sports.ru", "championat", "lenta.ru", "ria.ru", "tass.ru",
            ),
        ),
        // 13. VPN, Proxy & Privacy
        CategoryDefinition(
            defaultName = "VPN, прокси и приватность",
            existingHeaderHints = listOf("vpn", "прокси", "приватн", "безопасн"),
            domainKeywords = listOf(
                "mullvad", "protonvpn", "nordvpn", "surfshark", "expressvpn", "cyberghost",
                "pia", "privateinternetaccess", "windscribe", "wireguard", "openvpn",
                "amnezia", "outline", "adguard", "nextdns", "controld", "quad9",
                "torproject", "duckduckgo", "brave.com", "startpage", "kagi.com",
                "1password", "bitwarden", "keepass", "dashlane", "lastpass", "kaspersky",
                "eset", "malwarebytes", "virustotal", "shodan", "2ip.", "ipleak", "whoer",
            ),
        ),
        // 14. Torrents, Archives & Downloads
        CategoryDefinition(
            defaultName = "Загрузки и торренты",
            existingHeaderHints = listOf("загрузк", "торрент", "файл", "софт"),
            domainKeywords = listOf(
                "rutracker", "nnmclub", "rutor", "kinozal", "1337x", "thepiratebay",
                "nyaa.si", "yts.", "qbittorrent", "utorrent", "transmission", "archive.org",
                "mediafire", "sourceforge", "apkmirror", "apkpure", "f-droid", "uptodown",
                "softpedia", "filehippo", "fosshub", "wetransfer", "sendanywhere",
            ),
        ),
        // 15. Education & Books
        CategoryDefinition(
            defaultName = "Образование и книги",
            existingHeaderHints = listOf("образован", "книг", "учёб", "учеб"),
            domainKeywords = listOf(
                "coursera", "udemy", "stepik", "duolingo", "khanacademy", "edx.org",
                "skillbox", "geekbrains", "practicum", "leetcode", "codeforces", "hackerrank",
                "litres", "flibusta", "goodreads", "z-lib", "annas-archive", "libgen",
                "quizlet", "ankiweb", "wolframalpha", "arxiv.org", "scholar.google",
                "researchgate", "scribd", "audible", "bookmate", "mybook",
            ),
        ),
        // 16. Maps, Transport & Travel
        CategoryDefinition(
            defaultName = "Карты, транспорт и путешествия",
            existingHeaderHints = listOf("карт", "транспорт", "путешеств", "навигац"),
            domainKeywords = listOf(
                "maps.google", "maps.yandex", "2gis", "openstreetmap", "waze", "uber",
                "bolt.eu", "lyft", "taxi.yandex", "booking.com", "airbnb", "agoda",
                "expedia", "ostrovok", "aviasales", "skyscanner", "kayak", "tripadvisor",
                "flightradar24", "rzd.ru", "tutu.ru", "aeroflot", "s7.ru", "belavia",
            ),
        ),
    )

    fun parse(lines: List<String>): List<RuleCategoryGroup> {
        val result = mutableListOf<ParsedUserRule>()
        var currentCategory = DEFAULT_CATEGORY
        var pendingNote: String? = null
        var i = 0
        var ruleCounter = 0

        while (i < lines.size) {
            val raw = lines[i].trim()
            if (raw.isEmpty()) {
                i++
                continue
            }

            if (separatorRegex.matches(raw)) {
                val next = lines.getOrNull(i + 1)?.trim().orEmpty()
                val after = lines.getOrNull(i + 2)?.trim().orEmpty()
                if ((next.startsWith("!") || next.startsWith("#")) && !separatorRegex.matches(next)) {
                    val catName = next.removePrefix("!").removePrefix("#").trim()
                    if (catName.isNotEmpty()) {
                        currentCategory = catName
                        pendingNote = null
                    }
                    i += if (separatorRegex.matches(after)) 3 else 2
                    continue
                }
                i++
                continue
            }

            val disabledMatch = disabledRuleHintRegex.find(raw)
            if (disabledMatch != null) {
                val innerRule = disabledMatch.groupValues[1].trim()
                ruleCounter++
                result += buildParsedRule(
                    id = "r_${ruleCounter}_${innerRule.hashCode()}",
                    rawRule = innerRule,
                    enabled = false,
                    category = currentCategory,
                    note = pendingNote,
                )
                i++
                continue
            }

            if (raw.startsWith("!") || raw.startsWith("#")) {
                val text = raw.removePrefix("!").removePrefix("#").trim()
                if (text.isNotEmpty()) {
                    if (currentCategory == DEFAULT_CATEGORY && looksLikeCategoryHeader(text)) {
                        currentCategory = text
                        pendingNote = null
                    } else {
                        pendingNote = text
                    }
                }
                i++
                continue
            }

            ruleCounter++
            result += buildParsedRule(
                id = "r_${ruleCounter}_${raw.hashCode()}",
                rawRule = raw,
                enabled = true,
                category = currentCategory,
                note = pendingNote,
            )
            i++
        }

        val ordered = LinkedHashMap<String, MutableList<ParsedUserRule>>()
        for (rule in result) {
            ordered.getOrPut(rule.category) { mutableListOf() }.add(rule)
        }
        return ordered.map { (name, list) -> RuleCategoryGroup(name, list) }
    }

    fun serialize(groups: List<RuleCategoryGroup>): List<String> {
        val out = mutableListOf<String>()
        groups.filter { it.rules.isNotEmpty() }.forEachIndexed { groupIdx, group ->
            if (groupIdx > 0) out += ""
            out += "! ========================================="
            out += "! ${group.name}"
            out += "! ========================================="

            var lastNote: String? = null
            for (rule in group.rules) {
                if (!rule.note.isNullOrBlank() && rule.note != lastNote) {
                    out += "! ${rule.note}"
                    lastNote = rule.note
                }
                val line = if (rule.enabled) rule.rawRule else "$OFF_PREFIX${rule.rawRule}"
                out += line
            }
        }
        return out
    }

    fun extractRewriteTargets(groups: List<RuleCategoryGroup>): List<String> =
        groups.asSequence()
            .flatMap { it.rules.asSequence() }
            .mapNotNull { it.rewriteTarget }
            .filter { it.isNotBlank() }
            .distinct()
            .toList()

    fun autoSortAndCategorize(groups: List<RuleCategoryGroup>): List<RuleCategoryGroup> {
        val existingNames = groups.map { it.name }.filter { it != DEFAULT_CATEGORY && it.isNotBlank() }
        val allRules = groups.flatMap { it.rules }
        val categorized = allRules.map { rule ->
            val cat = if (rule.category == DEFAULT_CATEGORY || rule.category.isBlank()) {
                inferCategory(rule, existingNames)
            } else {
                rule.category
            }
            rule.copy(category = cat)
        }

        val grouped = categorized.groupBy { it.category }
        return grouped.entries
            .sortedWith(
                compareBy<Map.Entry<String, List<ParsedUserRule>>> { extractOrderNumber(it.key) }
                    .thenBy { it.key.lowercase() }
            )
            .map { (cat, list) ->
                RuleCategoryGroup(
                    name = cat,
                    rules = list.sortedWith(
                        compareBy<ParsedUserRule> { it.note?.lowercase() ?: "" }
                            .thenBy { it.domain.lowercase() }
                            .thenBy { it.rawRule.lowercase() }
                    ),
                )
            }
    }

    fun inferCategory(
        rule: ParsedUserRule,
        existingCategories: List<String> = emptyList(),
    ): String {
        val d = rule.domain.lowercase()
        val matchedDef = CategoryCatalog.firstOrNull { def ->
            def.domainKeywords.any { kw -> d.contains(kw) }
        }
        if (matchedDef != null) {
            // Prefer user's existing matching category (e.g. "1. НЕЙРОСЕТИ И AI") so we don't create duplicates!
            val existingMatch = existingCategories.firstOrNull { cat ->
                val lower = " ${cat.lowercase()} "
                matchedDef.existingHeaderHints.any { hint -> lower.contains(hint) } ||
                    cat.equals(matchedDef.defaultName, ignoreCase = true)
            }
            return existingMatch ?: matchedDef.defaultName
        }

        return when (rule.kind) {
            UserRuleKind.REWRITE -> "DNS-перезаписи"
            UserRuleKind.ALLOW -> "Исключения"
            UserRuleKind.BLOCK -> "Блокировки"
            UserRuleKind.CUSTOM -> DEFAULT_CATEGORY
        }
    }

    fun buildRewriteRule(domain: String, targetIpOrHost: String): String {
        val cleanDomain = cleanDomain(domain)
        val cleanTarget = targetIpOrHost.trim()
        return "||$cleanDomain^\$dnsrewrite=$cleanTarget"
    }

    fun buildBlockRule(domain: String, important: Boolean = false): String {
        val clean = cleanDomain(domain)
        return if (important) "||$clean^\$important" else "||$clean^"
    }

    fun buildAllowRule(domain: String): String = "@@||${cleanDomain(domain)}^"

    fun cleanDomain(raw: String): String = raw.trim()
        .removePrefix("https://")
        .removePrefix("http://")
        .substringBefore("/")
        .removePrefix("@@")
        .removePrefix("||")
        .removeSuffix("^")
        .trim()

    fun createParsedRule(
        rawRule: String,
        category: String?,
        note: String? = null,
        enabled: Boolean = true,
        existingCategories: List<String> = emptyList(),
    ): ParsedUserRule {
        val base = buildParsedRule(
            id = "new_${System.nanoTime()}_${rawRule.hashCode()}",
            rawRule = rawRule.trim(),
            enabled = enabled,
            category = category?.trim()?.ifBlank { null } ?: DEFAULT_CATEGORY,
            note = note?.trim()?.ifBlank { null },
        )
        return if (category.isNullOrBlank()) {
            base.copy(category = inferCategory(base, existingCategories))
        } else {
            base
        }
    }

    private fun buildParsedRule(
        id: String,
        rawRule: String,
        enabled: Boolean,
        category: String,
        note: String?,
    ): ParsedUserRule {
        val rewriteMatch = dnsRewriteRegex.find(rawRule)
        val kind = when {
            rewriteMatch != null -> UserRuleKind.REWRITE
            rawRule.startsWith("@@") -> UserRuleKind.ALLOW
            rawRule.startsWith("||") -> UserRuleKind.BLOCK
            else -> UserRuleKind.CUSTOM
        }
        val domain = domainExtractRegex.find(rawRule)?.groupValues?.getOrNull(1)
            ?: rawRule.substringBefore("$").removePrefix("@@").removePrefix("||").removeSuffix("^")
        return ParsedUserRule(
            id = id,
            rawRule = rawRule,
            enabled = enabled,
            kind = kind,
            domain = domain.ifBlank { rawRule },
            rewriteTarget = rewriteMatch?.groupValues?.getOrNull(1),
            category = category,
            note = note,
        )
    }

    private fun looksLikeCategoryHeader(text: String): Boolean {
        if (text.length > 48) return false
        return text.first().isDigit() || text == text.uppercase()
    }

    private fun extractOrderNumber(name: String): Int {
        val digits = name.trim().takeWhile { it.isDigit() }
        return digits.toIntOrNull() ?: Int.MAX_VALUE
    }
}
