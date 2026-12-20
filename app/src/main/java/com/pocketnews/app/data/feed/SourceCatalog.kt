package com.pocketnews.app.data.feed

import com.pocketnews.app.data.model.Category
import com.pocketnews.app.data.model.Category.ANDROID
import com.pocketnews.app.data.model.Category.BUSINESS
import com.pocketnews.app.data.model.Category.CULTURE
import com.pocketnews.app.data.model.Category.DIY
import com.pocketnews.app.data.model.Category.GAMING
import com.pocketnews.app.data.model.Category.HARDWARE
import com.pocketnews.app.data.model.Category.HEALTH
import com.pocketnews.app.data.model.Category.POLITICS
import com.pocketnews.app.data.model.Category.SCIENCE
import com.pocketnews.app.data.model.Category.SMART_HOME
import com.pocketnews.app.data.model.Category.SPORTS
import com.pocketnews.app.data.model.Category.TECH
import com.pocketnews.app.data.model.Category.TOP
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.data.model.NewsLanguage.AR
import com.pocketnews.app.data.model.NewsLanguage.DE
import com.pocketnews.app.data.model.NewsLanguage.EL
import com.pocketnews.app.data.model.NewsLanguage.EN
import com.pocketnews.app.data.model.NewsLanguage.ES
import com.pocketnews.app.data.model.NewsLanguage.FA
import com.pocketnews.app.data.model.NewsLanguage.FR
import com.pocketnews.app.data.model.NewsLanguage.HE
import com.pocketnews.app.data.model.NewsLanguage.HI
import com.pocketnews.app.data.model.NewsLanguage.IT
import com.pocketnews.app.data.model.NewsLanguage.JA
import com.pocketnews.app.data.model.NewsLanguage.KO
import com.pocketnews.app.data.model.NewsLanguage.NL
import com.pocketnews.app.data.model.NewsLanguage.PL
import com.pocketnews.app.data.model.NewsLanguage.PT
import com.pocketnews.app.data.model.NewsLanguage.RU
import com.pocketnews.app.data.model.NewsLanguage.TR
import com.pocketnews.app.data.model.NewsLanguage.UK
import com.pocketnews.app.data.model.NewsLanguage.ZH
import com.pocketnews.app.data.model.NewsSource
import com.pocketnews.app.data.model.Region
import com.pocketnews.app.data.model.Region.AFRICA
import com.pocketnews.app.data.model.Region.AMERICAS
import com.pocketnews.app.data.model.Region.ASIA_PACIFIC
import com.pocketnews.app.data.model.Region.EUROPE
import com.pocketnews.app.data.model.Region.GREECE_CYPRUS
import com.pocketnews.app.data.model.Region.MIDDLE_EAST
import com.pocketnews.app.data.model.Region.WORLD

/**
 * Built-in sources. Every feed below was checked live (HTTP 200, fresh, dated items) when the
 * catalogue was assembled.
 *
 * - `cat` is the section of the outlet the feed comes from (front page = TOP, foreign desk = WORLD…).
 * - `region` is where the coverage is focused.
 * - `on = true` marks recommended sources: they are switched on when the user follows the language
 *   (on a fresh install that's the phone's own languages plus English).
 */
object SourceCatalog {

    /** Bumped whenever recommended sources are added, so existing installs pick them up. */
    const val VERSION = 5

    private val W = Category.WORLD

    private fun s(
        id: String, name: String, url: String, lang: NewsLanguage, region: Region,
        country: String, cat: Category = W, on: Boolean = false,
    ) = NewsSource(id, name, url, lang, region, country, cat, defaultEnabled = on)

    val sources: List<NewsSource> = listOf(
        // ═════════════════════════════ English ═════════════════════════════
        // World
        s("bbc_world", "BBC News · World", "https://feeds.bbci.co.uk/news/world/rss.xml", EN, WORLD, "GB", on = true),
        s("guardian_world", "The Guardian · World", "https://www.theguardian.com/world/rss", EN, WORLD, "GB", on = true),
        s("aljazeera", "Al Jazeera English", "https://www.aljazeera.com/xml/rss/all.xml", EN, WORLD, "QA", on = true),
        s("nyt_world", "The New York Times · World", "https://rss.nytimes.com/services/xml/rss/nyt/World.xml", EN, WORLD, "US", on = true),
        s("npr_world", "NPR · World", "https://feeds.npr.org/1004/rss.xml", EN, WORLD, "US", on = true),
        s("dw_en", "DW · World", "https://rss.dw.com/xml/rss-en-world", EN, WORLD, "DE", on = true),
        s("f24_en", "France 24", "https://www.france24.com/en/rss", EN, WORLD, "FR", on = true),
        s("un_en", "UN News", "https://news.un.org/feed/subscribe/en/news/all/rss.xml", EN, WORLD, "UN", on = true),
        s("wapo_world", "The Washington Post · World", "https://feeds.washingtonpost.com/rss/world", EN, WORLD, "US"),
        s("sky_world", "Sky News · World", "https://feeds.skynews.com/feeds/rss/world.xml", EN, WORLD, "GB"),
        s("independent_world", "The Independent · World", "https://www.independent.co.uk/news/world/rss", EN, WORLD, "GB"),
        s("lemonde_en", "Le Monde in English", "https://www.lemonde.fr/en/rss/une.xml", EN, WORLD, "FR"),
        s("rfi_en", "RFI English", "https://www.rfi.fr/en/rss", EN, WORLD, "FR"),
        s("aa_en", "Anadolu Agency · World", "https://www.aa.com.tr/en/rss/default?cat=world", EN, WORLD, "TR"),
        s("globalvoices", "Global Voices", "https://globalvoices.org/feed/", EN, WORLD, ""),
        s("foreignpolicy", "Foreign Policy", "https://foreignpolicy.com/feed/", EN, WORLD, "US"),
        s("economist_intl", "The Economist · International", "https://www.economist.com/international/rss.xml", EN, WORLD, "GB"),
        s("fox_world", "Fox News · World", "https://moxie.foxnews.com/google-publisher/world.xml", EN, WORLD, "US"),
        s("cbs_world", "CBS News · World", "https://www.cbsnews.com/latest/rss/world", EN, WORLD, "US"),
        s("abcnews_us", "ABC News · International", "https://abcnews.go.com/abcnews/internationalheadlines", EN, WORLD, "US"),
        s("latimes_world", "Los Angeles Times · World & Nation", "https://www.latimes.com/world-nation/rss2.0.xml", EN, WORLD, "US"),
        s("cgtn_world", "CGTN · World", "https://www.cgtn.com/subscribe/rss/section/world.xml", EN, WORLD, "CN"),
        s("tass_en", "TASS", "https://tass.com/rss/v2.xml", EN, WORLD, "RU"),
        s("euronews_en", "Euronews", "https://www.euronews.com/rss?format=mrss&level=theme&name=news", EN, EUROPE, "", on = true),
        s("bbc_europe", "BBC News · Europe", "https://feeds.bbci.co.uk/news/world/europe/rss.xml", EN, EUROPE, "GB"),
        s("guardian_europe", "The Guardian · Europe", "https://www.theguardian.com/world/europe-news/rss", EN, EUROPE, "GB"),
        s("irishtimes_world", "The Irish Times · World", "https://www.irishtimes.com/arc/outboundfeeds/feed-world/?outputType=xml", EN, EUROPE, "IE"),
        s("hurriyet", "Hürriyet Daily News · World", "https://www.hurriyetdailynews.com/rss/world", EN, EUROPE, "TR"),
        s("bbc_usca", "BBC News · US & Canada", "https://feeds.bbci.co.uk/news/world/us_and_canada/rss.xml", EN, AMERICAS, "GB", on = true),
        s("bbc_latam", "BBC News · Latin America", "https://feeds.bbci.co.uk/news/world/latin_america/rss.xml", EN, AMERICAS, "GB", on = true),
        s("guardian_americas", "The Guardian · Americas", "https://www.theguardian.com/world/americas/rss", EN, AMERICAS, "GB"),
        s("cbc_world", "CBC News · World", "https://www.cbc.ca/webfeed/rss/rss-world", EN, AMERICAS, "CA", on = true),
        s("mee", "Middle East Eye", "https://www.middleeasteye.net/rss", EN, MIDDLE_EAST, "GB", on = true),
        s("bbc_mideast", "BBC News · Middle East", "https://feeds.bbci.co.uk/news/world/middle_east/rss.xml", EN, MIDDLE_EAST, "GB", on = true),
        s("guardian_mideast", "The Guardian · Middle East", "https://www.theguardian.com/world/middleeast/rss", EN, MIDDLE_EAST, "GB"),
        s("f24_en_mideast", "France 24 · Middle East", "https://www.france24.com/en/middle-east/rss", EN, MIDDLE_EAST, "FR"),
        s("almonitor", "Al-Monitor", "https://www.al-monitor.com/rss", EN, MIDDLE_EAST, "US"),
        s("africanews_en", "Africanews", "https://www.africanews.com/feed/rss", EN, AFRICA, "", on = true),
        s("bbc_africa", "BBC News · Africa", "https://feeds.bbci.co.uk/news/world/africa/rss.xml", EN, AFRICA, "GB"),
        s("guardian_africa", "The Guardian · Africa", "https://www.theguardian.com/world/africa/rss", EN, AFRICA, "GB"),
        s("f24_en_africa", "France 24 · Africa", "https://www.france24.com/en/africa/rss", EN, AFRICA, "FR"),
        s("scmp_world", "South China Morning Post", "https://www.scmp.com/rss/91/feed", EN, ASIA_PACIFIC, "HK", on = true),
        s("bbc_asia", "BBC News · Asia", "https://feeds.bbci.co.uk/news/world/asia/rss.xml", EN, ASIA_PACIFIC, "GB", on = true),
        s("guardian_asia", "The Guardian · Asia Pacific", "https://www.theguardian.com/world/asia-pacific/rss", EN, ASIA_PACIFIC, "GB"),
        s("abc_au_world", "ABC News Australia · World", "https://www.abc.net.au/news/feed/51120/rss.xml", EN, ASIA_PACIFIC, "AU"),
        s("smh_world", "The Sydney Morning Herald · World", "https://www.smh.com.au/rss/world.xml", EN, ASIA_PACIFIC, "AU"),
        s("cna_world", "CNA · World", "https://www.channelnewsasia.com/api/v1/rss-outbound-feed?_format=xml&category=6311", EN, ASIA_PACIFIC, "SG"),
        s("straitstimes", "The Straits Times · World", "https://www.straitstimes.com/news/world/rss.xml", EN, ASIA_PACIFIC, "SG"),
        s("diplomat", "The Diplomat", "https://thediplomat.com/feed/", EN, ASIA_PACIFIC, ""),
        s("hindu_intl", "The Hindu · International", "https://www.thehindu.com/news/international/feeder/default.rss", EN, ASIA_PACIFIC, "IN"),
        s("toi_world", "Times of India · World", "https://timesofindia.indiatimes.com/rssfeeds/296589292.cms", EN, ASIA_PACIFIC, "IN"),
        s("ndtv_world", "NDTV · World", "https://feeds.feedburner.com/ndtvnews-world-news", EN, ASIA_PACIFIC, "IN"),
        s("tribune_pk", "The Express Tribune · World", "https://tribune.com.pk/feed/world", EN, ASIA_PACIFIC, "PK"),
        s("bangkokpost", "Bangkok Post · World", "https://www.bangkokpost.com/rss/data/world.xml", EN, ASIA_PACIFIC, "TH"),
        s("inquirer", "Inquirer · Global Nation", "https://globalnation.inquirer.net/feed", EN, ASIA_PACIFIC, "PH"),
        // Top stories
        s("bbc_top", "BBC News · Top stories", "https://feeds.bbci.co.uk/news/rss.xml", EN, EUROPE, "GB", TOP),
        s("guardian_uk", "The Guardian · UK", "https://www.theguardian.com/uk/rss", EN, EUROPE, "GB", TOP),
        s("nyt_home", "The New York Times · Home", "https://rss.nytimes.com/services/xml/rss/nyt/HomePage.xml", EN, AMERICAS, "US", TOP),
        s("npr_top", "NPR · News", "https://feeds.npr.org/1001/rss.xml", EN, AMERICAS, "US", TOP),
        s("cbc_top", "CBC News · Top stories", "https://www.cbc.ca/webfeed/rss/rss-topstories", EN, AMERICAS, "CA", TOP),
        s("ekathimerini", "eKathimerini", "https://www.ekathimerini.com/infeeds/rss/nx-rss-feed.xml", EN, GREECE_CYPRUS, "GR", TOP),
        s("greekreporter", "Greek Reporter", "https://greekreporter.com/feed/", EN, GREECE_CYPRUS, "GR", TOP),
        s("tovima_en", "To Vima (English)", "https://www.tovima.com/feed/", EN, GREECE_CYPRUS, "GR", TOP),
        s("cyprusmail", "Cyprus Mail", "https://cyprus-mail.com/feed/", EN, GREECE_CYPRUS, "CY", TOP),
        s("in_cyprus", "in-cyprus", "https://in-cyprus.philenews.com/feed/", EN, GREECE_CYPRUS, "CY", TOP),
        s("balkaninsight", "Balkan Insight", "https://balkaninsight.com/feed/", EN, EUROPE, "", TOP),
        s("elpais_en", "El País English", "https://feeds.elpais.com/mrss-s/pages/ep/site/english.elpais.com/portada", EN, EUROPE, "ES", TOP),
        s("ansa_en", "ANSA English", "https://www.ansa.it/english/news/english_nr_rss.xml", EN, EUROPE, "IT", TOP),
        s("pravda_eng", "Ukrainska Pravda", "https://www.pravda.com.ua/eng/rss/", EN, EUROPE, "UA", TOP),
        s("ukrinform", "Ukrinform", "https://www.ukrinform.net/rss/block-lastnews", EN, EUROPE, "UA", TOP),
        s("moscowtimes", "The Moscow Times", "https://www.themoscowtimes.com/rss/news", EN, EUROPE, "RU", TOP),
        s("meduza_en", "Meduza", "https://meduza.io/rss/en/all", EN, EUROPE, "LV", TOP),
        s("mercopress", "MercoPress", "https://en.mercopress.com/rss/", EN, AMERICAS, "UY", TOP),
        s("batimes", "Buenos Aires Times", "https://www.batimes.com.ar/feed", EN, AMERICAS, "AR", TOP),
        s("mexiconewsdaily", "Mexico News Daily", "https://mexiconewsdaily.com/feed/", EN, AMERICAS, "MX", TOP),
        s("riotimes", "The Rio Times", "https://www.riotimesonline.com/feed/", EN, AMERICAS, "BR", TOP),
        s("thenational", "The National", "https://www.thenationalnews.com/arc/outboundfeeds/rss/?outputType=xml", EN, MIDDLE_EAST, "AE", TOP),
        s("timesofisrael", "The Times of Israel", "https://www.timesofisrael.com/feed/", EN, MIDDLE_EAST, "IL", TOP),
        s("jpost", "The Jerusalem Post", "https://www.jpost.com/rss/rssfeedsfrontpage.aspx", EN, MIDDLE_EAST, "IL", TOP),
        s("allafrica", "AllAfrica", "https://allafrica.com/tools/headlines/rdf/latest/headlines.rdf", EN, AFRICA, "", TOP),
        s("premiumtimes", "Premium Times", "https://www.premiumtimesng.com/feed", EN, AFRICA, "NG", TOP),
        s("punch_ng", "Punch", "https://punchng.com/feed/", EN, AFRICA, "NG", TOP),
        s("nation_ke", "Daily Nation", "https://nation.africa/kenya/rss.xml", EN, AFRICA, "KE", TOP),
        s("eastafrican", "The EastAfrican", "https://www.theeastafrican.co.ke/rss.xml", EN, AFRICA, "KE", TOP),
        s("japantimes", "The Japan Times", "https://www.japantimes.co.jp/feed/", EN, ASIA_PACIFIC, "JP", TOP),
        s("yonhap", "Yonhap News", "https://en.yna.co.kr/RSS/news.xml", EN, ASIA_PACIFIC, "KR", TOP),
        s("dawn", "Dawn", "https://www.dawn.com/feeds/home", EN, ASIA_PACIFIC, "PK", TOP),
        // Politics
        s("politico_us", "Politico", "https://rss.politico.com/politics-news.xml", EN, AMERICAS, "US", POLITICS, on = true),
        s("politico_eu", "Politico Europe", "https://www.politico.eu/feed/", EN, EUROPE, "BE", POLITICS, on = true),
        s("euractiv", "Euractiv", "https://www.euractiv.com/feed/", EN, EUROPE, "BE", POLITICS),
        s("bbc_politics", "BBC News · Politics", "https://feeds.bbci.co.uk/news/politics/rss.xml", EN, EUROPE, "GB", POLITICS),
        s("guardian_politics", "The Guardian · Politics", "https://www.theguardian.com/politics/rss", EN, EUROPE, "GB", POLITICS),
        s("thehill", "The Hill", "https://thehill.com/news/feed/", EN, AMERICAS, "US", POLITICS),
        s("npr_politics", "NPR · Politics", "https://feeds.npr.org/1014/rss.xml", EN, AMERICAS, "US", POLITICS),
        // Business
        s("bbc_business", "BBC News · Business", "https://feeds.bbci.co.uk/news/business/rss.xml", EN, WORLD, "GB", BUSINESS, on = true),
        s("guardian_business", "The Guardian · Business", "https://www.theguardian.com/uk/business/rss", EN, WORLD, "GB", BUSINESS),
        s("nyt_business", "The New York Times · Business", "https://rss.nytimes.com/services/xml/rss/nyt/Business.xml", EN, WORLD, "US", BUSINESS),
        s("cnbc_intl", "CNBC International", "https://www.cnbc.com/id/100727362/device/rss/rss.html", EN, WORLD, "US", BUSINESS),
        s("economist_finance", "The Economist · Finance & economics", "https://www.economist.com/finance-and-economics/rss.xml", EN, WORLD, "GB", BUSINESS),
        s("dw_business", "DW · Business", "https://rss.dw.com/xml/rss-en-bus", EN, WORLD, "DE", BUSINESS),
        s("fortune", "Fortune", "https://fortune.com/feed/", EN, WORLD, "US", BUSINESS),
        s("marketwatch", "MarketWatch", "https://feeds.content.dowjones.io/public/rss/mw_topstories", EN, AMERICAS, "US", BUSINESS),
        // Technology
        s("ars", "Ars Technica", "https://feeds.arstechnica.com/arstechnica/index", EN, WORLD, "US", TECH, on = true),
        s("verge", "The Verge", "https://www.theverge.com/rss/index.xml", EN, WORLD, "US", TECH),
        s("techcrunch", "TechCrunch", "https://techcrunch.com/feed/", EN, WORLD, "US", TECH),
        s("wired", "Wired", "https://www.wired.com/feed/rss", EN, WORLD, "US", TECH),
        s("bbc_tech", "BBC News · Technology", "https://feeds.bbci.co.uk/news/technology/rss.xml", EN, WORLD, "GB", TECH),
        s("guardian_tech", "The Guardian · Technology", "https://www.theguardian.com/technology/rss", EN, WORLD, "GB", TECH),
        s("engadget", "Engadget", "https://www.engadget.com/rss.xml", EN, WORLD, "US", TECH),
        s("restofworld", "Rest of World", "https://restofworld.org/feed/latest/", EN, WORLD, "", TECH),
        s("mittr", "MIT Technology Review", "https://www.technologyreview.com/feed/", EN, WORLD, "US", TECH),
        // Science & environment
        s("bbc_science", "BBC News · Science & environment", "https://feeds.bbci.co.uk/news/science_and_environment/rss.xml", EN, WORLD, "GB", SCIENCE, on = true),
        s("guardian_science", "The Guardian · Science", "https://www.theguardian.com/science/rss", EN, WORLD, "GB", SCIENCE),
        s("guardian_env", "The Guardian · Environment", "https://www.theguardian.com/environment/rss", EN, WORLD, "GB", SCIENCE),
        s("newscientist", "New Scientist", "https://www.newscientist.com/feed/home/", EN, WORLD, "GB", SCIENCE),
        s("nature", "Nature", "https://www.nature.com/nature.rss", EN, WORLD, "GB", SCIENCE),
        s("sciencedaily", "ScienceDaily", "https://www.sciencedaily.com/rss/all.xml", EN, WORLD, "US", SCIENCE),
        s("nasa", "NASA", "https://www.nasa.gov/news-release/feed/", EN, WORLD, "US", SCIENCE),
        s("sciam", "Scientific American", "http://rss.sciam.com/ScientificAmerican-Global", EN, WORLD, "US", SCIENCE),
        s("physorg", "Phys.org", "https://phys.org/rss-feed/", EN, WORLD, "", SCIENCE),
        s("carbonbrief", "Carbon Brief", "https://www.carbonbrief.org/feed", EN, WORLD, "GB", SCIENCE),
        // Health
        s("bbc_health", "BBC News · Health", "https://feeds.bbci.co.uk/news/health/rss.xml", EN, WORLD, "GB", HEALTH, on = true),
        s("guardian_health", "The Guardian · Health", "https://www.theguardian.com/society/health/rss", EN, WORLD, "GB", HEALTH),
        s("nyt_health", "The New York Times · Health", "https://rss.nytimes.com/services/xml/rss/nyt/Health.xml", EN, WORLD, "US", HEALTH),
        s("statnews", "STAT", "https://www.statnews.com/feed/", EN, WORLD, "US", HEALTH),
        s("npr_health", "NPR · Health", "https://feeds.npr.org/1128/rss.xml", EN, WORLD, "US", HEALTH),
        s("medxpress", "Medical Xpress", "https://medicalxpress.com/rss-feed/", EN, WORLD, "", HEALTH),
        // Sports
        s("bbc_sport", "BBC Sport", "https://feeds.bbci.co.uk/sport/rss.xml", EN, WORLD, "GB", SPORTS, on = true),
        s("guardian_sport", "The Guardian · Sport", "https://www.theguardian.com/uk/sport/rss", EN, WORLD, "GB", SPORTS),
        s("skysports", "Sky Sports", "https://www.skysports.com/rss/12040", EN, EUROPE, "GB", SPORTS),
        s("yahoo_sports", "Yahoo Sports", "https://sports.yahoo.com/rss/", EN, AMERICAS, "US", SPORTS),
        // Culture
        s("guardian_culture", "The Guardian · Culture", "https://www.theguardian.com/culture/rss", EN, WORLD, "GB", CULTURE, on = true),
        s("bbc_culture", "BBC News · Entertainment & arts", "https://feeds.bbci.co.uk/news/entertainment_and_arts/rss.xml", EN, WORLD, "GB", CULTURE),
        s("nyt_arts", "The New York Times · Arts", "https://rss.nytimes.com/services/xml/rss/nyt/Arts.xml", EN, WORLD, "US", CULTURE),
        s("variety", "Variety", "https://variety.com/feed/", EN, WORLD, "US", CULTURE),
        s("hollywoodreporter", "The Hollywood Reporter", "https://www.hollywoodreporter.com/feed/", EN, WORLD, "US", CULTURE),
        s("npr_arts", "NPR · Arts & life", "https://feeds.npr.org/1008/rss.xml", EN, WORLD, "US", CULTURE),
        s("rollingstone", "Rolling Stone", "https://www.rollingstone.com/feed/", EN, WORLD, "US", CULTURE),
        // Smartphones
        s("androidauthority", "Android Authority", "https://www.androidauthority.com/feed/", EN, WORLD, "US", ANDROID, on = true),
        s("androidpolice", "Android Police", "https://www.androidpolice.com/feed/", EN, WORLD, "US", ANDROID, on = true),
        s("9to5google", "9to5Google", "https://9to5google.com/feed/", EN, WORLD, "US", ANDROID, on = true),
        s("xda", "XDA", "https://www.xda-developers.com/feed/", EN, WORLD, "US", ANDROID, on = true),
        s("androidcentral", "Android Central", "https://www.androidcentral.com/feeds.xml", EN, WORLD, "US", ANDROID),
        s("droidlife", "Droid Life", "https://www.droid-life.com/feed/", EN, WORLD, "US", ANDROID),
        s("androidheadlines", "Android Headlines", "https://www.androidheadlines.com/feed", EN, WORLD, "US", ANDROID),
        s("phonearena", "PhoneArena", "https://www.phonearena.com/feed", EN, WORLD, "", ANDROID),
        s("sammobile", "SamMobile", "https://www.sammobile.com/feed/", EN, WORLD, "", ANDROID),
        s("gizmochina", "Gizmochina", "https://www.gizmochina.com/feed/", EN, WORLD, "", ANDROID),
        s("android_devs", "Android Developers Blog", "https://developer.android.com/static/blog/atom.xml", EN, WORLD, "US", ANDROID),
        s("tomsguide_phones", "Tom's Guide · Phones", "https://www.tomsguide.com/feeds/tag/phones", EN, WORLD, "US", ANDROID, on = true),
        s("9to5mac", "9to5Mac", "https://9to5mac.com/feed/", EN, WORLD, "US", ANDROID),
        s("macrumors", "MacRumors", "https://feeds.macrumors.com/MacRumors-All", EN, WORLD, "US", ANDROID),
        s("appleinsider", "AppleInsider", "https://appleinsider.com/rss/news/", EN, WORLD, "US", ANDROID),
        s("huaweicentral", "Huawei Central", "https://www.huaweicentral.com/feed/", EN, WORLD, "", ANDROID),
        // Computers
        s("tomshardware", "Tom's Hardware", "https://www.tomshardware.com/feeds.xml", EN, WORLD, "US", HARDWARE, on = true),
        s("techpowerup", "TechPowerUp", "https://www.techpowerup.com/rss/news", EN, WORLD, "US", HARDWARE, on = true),
        s("raspberrypi", "Raspberry Pi", "https://www.raspberrypi.com/news/feed/", EN, WORLD, "GB", HARDWARE, on = true),
        s("jeffgeerling", "Jeff Geerling", "https://www.jeffgeerling.com/blog.xml", EN, WORLD, "US", HARDWARE, on = true),
        s("liliputing", "Liliputing", "https://liliputing.com/feed/", EN, WORLD, "US", HARDWARE),
        s("wccftech", "Wccftech", "https://wccftech.com/feed/", EN, WORLD, "", HARDWARE),
        s("kitguru", "KitGuru", "https://www.kitguru.net/feed/", EN, WORLD, "GB", HARDWARE),
        s("techspot", "TechSpot", "https://www.techspot.com/backend.xml", EN, WORLD, "US", HARDWARE),
        s("phoronix", "Phoronix", "https://www.phoronix.com/rss.php", EN, WORLD, "US", HARDWARE),
        s("servethehome", "ServeTheHome", "https://www.servethehome.com/feed/", EN, WORLD, "US", HARDWARE),
        s("tweaktown", "TweakTown", "https://www.tweaktown.com/feeds/news-mf.xml", EN, WORLD, "AU", HARDWARE),
        s("hothardware", "HotHardware", "https://hothardware.com/rss/news.aspx", EN, WORLD, "US", HARDWARE),
        s("notebookcheck", "Notebookcheck", "https://www.notebookcheck.net/News.152.100.html", EN, WORLD, "DE", HARDWARE),
        s("pcworld", "PCWorld", "https://www.pcworld.com/feed", EN, WORLD, "US", HARDWARE),
        s("neowin", "Neowin", "https://www.neowin.net/news/rss/", EN, WORLD, "", HARDWARE, on = true),
        s("windowscentral", "Windows Central", "https://www.windowscentral.com/feeds.xml", EN, WORLD, "US", HARDWARE),
        s("windowslatest", "Windows Latest", "https://www.windowslatest.com/feed/", EN, WORLD, "", HARDWARE),
        s("notebookcheck_reviews", "Notebookcheck · Laptop reviews", "https://www.notebookcheck.net/RSS-Feed-Notebook-Reviews.8156.0.html", EN, WORLD, "DE", HARDWARE),
        s("verge_laptops", "The Verge · Laptops", "https://www.theverge.com/rss/laptops/index.xml", EN, WORLD, "US", HARDWARE),
        s("omgubuntu", "OMG! Ubuntu", "https://www.omgubuntu.co.uk/feed", EN, WORLD, "GB", HARDWARE),
        s("itsfoss", "It's FOSS", "https://itsfoss.com/news/rss/", EN, WORLD, "", HARDWARE),
        // DIY & electronics
        s("hackaday", "Hackaday", "https://hackaday.com/blog/feed/", EN, WORLD, "US", DIY, on = true),
        s("cnx", "CNX Software", "https://www.cnx-software.com/feed/", EN, WORLD, "", DIY, on = true),
        s("randomnerd", "Random Nerd Tutorials", "https://randomnerdtutorials.com/feed/", EN, WORLD, "", DIY, on = true),
        s("hackster", "Hackster.io", "https://www.hackster.io/news.atom", EN, WORLD, "US", DIY),
        s("adafruit", "Adafruit", "https://blog.adafruit.com/feed/", EN, WORLD, "US", DIY),
        s("arduino", "Arduino Blog", "https://blog.arduino.cc/feed/", EN, WORLD, "IT", DIY),
        s("magpi", "The MagPi", "https://magazine.raspberrypi.com/feed", EN, WORLD, "GB", DIY),
        s("makezine", "Make:", "https://makezine.com/feed/", EN, WORLD, "US", DIY),
        s("electronicslab", "Electronics-Lab", "https://www.electronics-lab.com/feed/", EN, WORLD, "", DIY),
        s("espressif", "Espressif Developer Blog", "https://developer.espressif.com/blog/index.xml", EN, WORLD, "CN", DIY),
        // Smart home
        s("homeassistant", "Home Assistant", "https://www.home-assistant.io/atom.xml", EN, WORLD, "", SMART_HOME, on = true),
        s("smarthomescene", "SmartHomeScene", "https://smarthomescene.com/feed/", EN, WORLD, "", SMART_HOME, on = true),
        s("verge_smarthome", "The Verge · Smart home", "https://www.theverge.com/rss/smart-home/index.xml", EN, WORLD, "US", SMART_HOME, on = true),
        s("howtogeek_smarthome", "How-To Geek · Smart home", "https://www.howtogeek.com/feed/category/smart-home/", EN, WORLD, "US", SMART_HOME),
        s("matteralpha", "Matter Alpha", "https://www.matteralpha.com/feed", EN, WORLD, "", SMART_HOME),
        s("cnet_smarthome", "CNET · Smart home", "https://www.cnet.com/rss/smart-home/", EN, WORLD, "US", SMART_HOME),
        s("simplehomelab", "SimpleHomelab", "https://www.simplehomelab.com/feed/", EN, WORLD, "US", SMART_HOME),
        s("9to5mac_homekit", "9to5Mac · HomeKit", "https://9to5mac.com/guides/homekit/feed/", EN, WORLD, "US", SMART_HOME),
        // Gaming
        s("ign", "IGN", "https://feeds.feedburner.com/ign/all", EN, WORLD, "US", GAMING, on = true),
        s("pcgamer", "PC Gamer", "https://www.pcgamer.com/rss/", EN, WORLD, "US", GAMING, on = true),
        s("vgc", "VGC", "https://www.videogameschronicle.com/feed/", EN, WORLD, "GB", GAMING, on = true),
        s("pocketgamer", "Pocket Gamer", "https://www.pocketgamer.com/index.rss", EN, WORLD, "GB", GAMING, on = true),
        s("eurogamer", "Eurogamer", "https://www.eurogamer.net/feed", EN, WORLD, "GB", GAMING),
        s("polygon", "Polygon", "https://www.polygon.com/feed/", EN, WORLD, "US", GAMING),
        s("gamespot", "GameSpot", "https://www.gamespot.com/feeds/mashup/", EN, WORLD, "US", GAMING),
        s("rps", "Rock Paper Shotgun", "https://www.rockpapershotgun.com/feed", EN, WORLD, "GB", GAMING),
        s("kotaku", "Kotaku", "https://kotaku.com/feed", EN, WORLD, "US", GAMING),
        s("guardian_games", "The Guardian · Games", "https://www.theguardian.com/games/rss", EN, WORLD, "GB", GAMING),
        s("gamesindustry", "GamesIndustry.biz", "https://www.gamesindustry.biz/feed", EN, WORLD, "GB", GAMING),
        s("nintendolife", "Nintendo Life", "https://www.nintendolife.com/feeds/latest", EN, WORLD, "GB", GAMING),
        s("pushsquare", "Push Square", "https://www.pushsquare.com/feeds/latest", EN, WORLD, "GB", GAMING),
        s("purexbox", "Pure Xbox", "https://www.purexbox.com/feeds/latest", EN, WORLD, "GB", GAMING),
        s("destructoid", "Destructoid", "https://www.destructoid.com/feed/", EN, WORLD, "US", GAMING),
        s("gamingonlinux", "GamingOnLinux", "https://www.gamingonlinux.com/article_rss.php", EN, WORLD, "GB", GAMING),
        s("gematsu", "Gematsu", "https://www.gematsu.com/feed", EN, WORLD, "US", GAMING),

        // ═════════════════════════════ Ελληνικά ═════════════════════════════
        s("ingr_world", "in.gr · Κόσμος", "https://www.in.gr/world/feed/", EL, WORLD, "GR", on = true),
        s("protothema_world", "Πρώτο Θέμα · Κόσμος", "https://www.protothema.gr/rss/news/world/", EL, WORLD, "GR", on = true),
        s("tovima_world", "Το Βήμα · Κόσμος", "https://www.tovima.gr/category/world/feed/", EL, WORLD, "GR", on = true),
        s("naftemporiki_world", "Ναυτεμπορική · Κόσμος", "https://www.naftemporiki.gr/world/feed/", EL, WORLD, "GR", on = true),
        s("euronews_gr", "Euronews Ελληνικά", "https://gr.euronews.com/rss?format=mrss&level=theme&name=news", EL, EUROPE, "", on = true),
        s("dw_gr", "DW Ελληνικά", "https://rss.dw.com/rdf/rss-gre-all", EL, EUROPE, "DE", on = true),
        // Επικαιρότητα
        s("kathimerini", "Η Καθημερινή", "https://www.kathimerini.gr/infeeds/rss/nx-rss-feed.xml", EL, GREECE_CYPRUS, "GR", TOP, on = true),
        s("ertnews", "ΕΡΤ News", "https://www.ertnews.gr/feed/", EL, GREECE_CYPRUS, "GR", TOP, on = true),
        s("iefimerida", "iefimerida", "https://www.iefimerida.gr/rss.xml", EL, GREECE_CYPRUS, "GR", TOP, on = true),
        s("efsyn", "Εφημερίδα των Συντακτών", "https://www.efsyn.gr/rss.xml", EL, GREECE_CYPRUS, "GR", TOP, on = true),
        s("philenews", "Φιλελεύθερος", "https://www.philenews.com/feed/", EL, GREECE_CYPRUS, "CY", TOP, on = true),
        s("ingr", "in.gr", "https://www.in.gr/feed/", EL, GREECE_CYPRUS, "GR", TOP),
        s("protothema", "Πρώτο Θέμα", "https://www.protothema.gr/rss/", EL, GREECE_CYPRUS, "GR", TOP),
        s("tovima", "Το Βήμα", "https://www.tovima.gr/feed/", EL, GREECE_CYPRUS, "GR", TOP),
        s("tanea", "Τα Νέα", "https://www.tanea.gr/feed/", EL, GREECE_CYPRUS, "GR", TOP),
        s("ethnos", "Έθνος", "https://www.ethnos.gr/rss", EL, GREECE_CYPRUS, "GR", TOP),
        s("eleftherostypos", "Ελεύθερος Τύπος", "https://eleftherostypos.gr/feed/", EL, GREECE_CYPRUS, "GR", TOP),
        s("avgi", "Η Αυγή", "https://www.avgi.gr/rss.xml", EL, GREECE_CYPRUS, "GR", TOP),
        s("documento", "Documento", "https://www.documentonews.gr/feed/", EL, GREECE_CYPRUS, "GR", TOP),
        s("lifo", "LiFO", "https://www.lifo.gr/rss.xml", EL, GREECE_CYPRUS, "GR", TOP),
        s("newsit", "Newsit", "https://www.newsit.gr/feed/", EL, GREECE_CYPRUS, "GR", TOP),
        s("newsbomb", "Newsbomb", "https://www.newsbomb.gr/oles-oi-eidhseis?format=feed&type=rss", EL, GREECE_CYPRUS, "GR", TOP),
        s("newsbeast", "Newsbeast", "https://www.newsbeast.gr/feed", EL, GREECE_CYPRUS, "GR", TOP),
        s("thetoc", "The TOC", "https://www.thetoc.gr/rss", EL, GREECE_CYPRUS, "GR", TOP),
        s("star", "Star.gr", "https://www.star.gr/rss", EL, GREECE_CYPRUS, "GR", TOP),
        s("megatv", "MEGA", "https://www.megatv.com/feed/", EL, GREECE_CYPRUS, "GR", TOP),
        s("zougla", "Zougla", "https://www.zougla.gr/rss", EL, GREECE_CYPRUS, "GR", TOP),
        s("makthes", "Μακεδονία", "https://www.makthes.gr/feed/", EL, GREECE_CYPRUS, "GR", TOP),
        s("typosthes", "Τύπος Θεσσαλονίκης", "https://www.typosthes.gr/rss.xml", EL, GREECE_CYPRUS, "GR", TOP),
        s("neakriti", "Νέα Κρήτη", "https://www.neakriti.gr/rss.xml", EL, GREECE_CYPRUS, "GR", TOP),
        s("sigmalive", "Sigmalive", "https://www.sigmalive.com/rss", EL, GREECE_CYPRUS, "CY", TOP),
        s("cyprustimes", "Cyprus Times", "https://cyprustimes.com/feed/", EL, GREECE_CYPRUS, "CY", TOP),
        s("hellasjournal", "Hellas Journal", "https://hellasjournal.com/feed/", EL, AMERICAS, "US", TOP),
        // Πολιτική
        s("ingr_politics", "in.gr · Πολιτική", "https://www.in.gr/politics/feed/", EL, GREECE_CYPRUS, "GR", POLITICS, on = true),
        s("protothema_politics", "Πρώτο Θέμα · Πολιτική", "https://www.protothema.gr/rss/news/politics/", EL, GREECE_CYPRUS, "GR", POLITICS),
        s("tovima_politics", "Το Βήμα · Πολιτική", "https://www.tovima.gr/category/politics/feed/", EL, GREECE_CYPRUS, "GR", POLITICS),
        s("naftemporiki_politics", "Ναυτεμπορική · Πολιτική", "https://www.naftemporiki.gr/politics/feed/", EL, GREECE_CYPRUS, "GR", POLITICS),
        s("newsit_politics", "Newsit · Πολιτική", "https://www.newsit.gr/category/politikh/feed/", EL, GREECE_CYPRUS, "GR", POLITICS),
        // Οικονομία
        s("insider_gr", "Insider.gr", "https://www.insider.gr/rss.xml", EL, GREECE_CYPRUS, "GR", BUSINESS, on = true),
        s("naftemporiki", "Ναυτεμπορική", "https://www.naftemporiki.gr/feed/", EL, GREECE_CYPRUS, "GR", BUSINESS),
        s("naftemporiki_finance", "Ναυτεμπορική · Οικονομία", "https://www.naftemporiki.gr/finance/feed/", EL, GREECE_CYPRUS, "GR", BUSINESS),
        s("ot", "Οικονομικός Ταχυδρόμος", "https://www.ot.gr/feed/", EL, GREECE_CYPRUS, "GR", BUSINESS),
        s("businessdaily", "Business Daily", "https://www.businessdaily.gr/rss.xml", EL, GREECE_CYPRUS, "GR", BUSINESS),
        s("mononews", "Mononews", "https://www.mononews.gr/feed", EL, GREECE_CYPRUS, "GR", BUSINESS),
        s("newmoney", "Newmoney", "https://www.newmoney.gr/feed/", EL, GREECE_CYPRUS, "GR", BUSINESS),
        s("powergame", "Powergame", "https://www.powergame.gr/feed/", EL, GREECE_CYPRUS, "GR", BUSINESS),
        s("ingr_economy", "in.gr · Οικονομία", "https://www.in.gr/economy/feed/", EL, GREECE_CYPRUS, "GR", BUSINESS),
        s("protothema_economy", "Πρώτο Θέμα · Οικονομία", "https://www.protothema.gr/rss/news/economy/", EL, GREECE_CYPRUS, "GR", BUSINESS),
        s("tovima_finance", "Το Βήμα · Οικονομία", "https://www.tovima.gr/category/finance/feed/", EL, GREECE_CYPRUS, "GR", BUSINESS),
        // Τεχνολογία
        s("techgear", "Techgear", "https://www.techgear.gr/feed", EL, WORLD, "GR", TECH, on = true),
        s("techblog_gr", "Techblog", "https://www.techblog.gr/feed/", EL, WORLD, "GR", TECH),
        s("unboxholics", "Unboxholics", "https://unboxholics.com/feed", EL, WORLD, "GR", TECH),
        s("digitallife", "Digital Life", "https://www.digitallife.gr/feed", EL, WORLD, "GR", TECH),
        s("naftemporiki_tech", "Ναυτεμπορική · Τεχνολογία", "https://www.naftemporiki.gr/techscience/feed/", EL, WORLD, "GR", TECH),
        // Επιστήμη
        s("physicsgg", "physicsgg", "https://physicsgg.me/feed/", EL, WORLD, "GR", SCIENCE, on = true),
        s("tovima_science", "Το Βήμα · Επιστήμη", "https://www.tovima.gr/category/science/feed/", EL, WORLD, "GR", SCIENCE),
        // Υγεία
        s("iatropedia", "Iatropedia", "https://www.iatropedia.gr/feed/", EL, GREECE_CYPRUS, "GR", HEALTH, on = true),
        s("healthreport", "Healthreport", "https://www.healthreport.gr/feed/", EL, GREECE_CYPRUS, "GR", HEALTH),
        s("ygeiamou", "ygeiamou.gr", "https://www.ygeiamou.gr/feed/", EL, GREECE_CYPRUS, "GR", HEALTH),
        // Αθλητικά
        s("gazzetta_gr", "Gazzetta", "https://www.gazzetta.gr/rss", EL, GREECE_CYPRUS, "GR", SPORTS, on = true),
        s("novasports", "Novasports", "https://www.novasports.gr/rss", EL, GREECE_CYPRUS, "GR", SPORTS),
        s("ertsports", "ΕΡΤ Sports", "https://www.ertsports.gr/feed/", EL, GREECE_CYPRUS, "GR", SPORTS),
        s("sportfm", "Sport FM", "https://www.sport-fm.gr/rss/news", EL, GREECE_CYPRUS, "GR", SPORTS),
        s("sportime", "Sportime", "https://www.sportime.gr/feed/", EL, GREECE_CYPRUS, "GR", SPORTS),
        s("to10", "to10.gr", "https://www.to10.gr/feed/", EL, GREECE_CYPRUS, "GR", SPORTS),
        // Πολιτισμός
        s("elculture", "elculture", "https://www.elculture.gr/feed/", EL, GREECE_CYPRUS, "GR", CULTURE, on = true),
        s("tovima_culture", "Το Βήμα · Πολιτισμός", "https://www.tovima.gr/category/culture/feed/", EL, GREECE_CYPRUS, "GR", CULTURE),
        s("culturenow", "Culturenow", "https://www.culturenow.gr/feed/", EL, GREECE_CYPRUS, "GR", CULTURE),
        s("bovary", "Bovary", "https://www.bovary.gr/rss.xml", EL, GREECE_CYPRUS, "GR", CULTURE),
        s("mixanitouxronou", "Η Μηχανή του Χρόνου", "https://www.mixanitouxronou.gr/feed/", EL, GREECE_CYPRUS, "GR", CULTURE),
        // Smartphones
        s("techmaniacs", "Techmaniacs", "https://techmaniacs.gr/feed/", EL, WORLD, "GR", ANDROID),
        s("techblog_mobile", "Techblog · Κινητά", "https://techblog.gr/mobile/feed/", EL, WORLD, "GR", ANDROID, on = true),
        s("myphone", "MyPhone", "https://myphone.gr/feed/", EL, WORLD, "GR", ANDROID, on = true),
        s("insomnia_google", "Insomnia · Google & Android", "https://www.insomnia.gr/rss/6-google-news.xml/", EL, WORLD, "GR", ANDROID),
        s("insomnia_apple", "Insomnia · Apple", "https://www.insomnia.gr/rss/3-apple-news.xml/", EL, WORLD, "GR", ANDROID),
        s("pcsteps_mobile", "PCsteps · Smartphones", "https://www.pcsteps.gr/category/smartphones-tablets/feed/", EL, WORLD, "GR", ANDROID),
        // Υπολογιστές
        s("techblog_computers", "Techblog · Υπολογιστές", "https://techblog.gr/computers/feed/", EL, WORLD, "GR", HARDWARE, on = true),
        s("insomnia_hardware", "Insomnia · Hardware", "https://www.insomnia.gr/rss/7-hardware-news.xml/", EL, WORLD, "GR", HARDWARE, on = true),
        s("insomnia_os", "Insomnia · Windows & OS", "https://www.insomnia.gr/rss/10-os-browsers-news.xml/", EL, WORLD, "GR", HARDWARE),
        s("pcsteps_hardware", "PCsteps · Hardware", "https://www.pcsteps.gr/category/hardware/feed/", EL, WORLD, "GR", HARDWARE),
        s("iguru_linux", "iGuru · Linux", "https://iguru.gr/tag/linux/feed/", EL, WORLD, "GR", HARDWARE),
        // Gaming
        s("ragequit", "RageQuit", "https://ragequit.gr/feed/", EL, WORLD, "GR", GAMING, on = true),
        s("gameover_gr", "GameOver", "https://gameover.gr/feed/", EL, WORLD, "GR", GAMING),
        s("insomnia_games", "Insomnia · Games", "https://www.insomnia.gr/rss/5-games-news.xml/", EL, WORLD, "GR", GAMING, on = true),
        s("digitallife_gaming", "Digital Life · Gaming", "https://digitallife.gr/category/gaming/feed/", EL, WORLD, "GR", GAMING, on = true),
        s("techmaniacs_gaming", "Techmaniacs · Gaming", "https://techmaniacs.gr/category/gaming/feed/", EL, WORLD, "GR", GAMING),

        // ═════════════════════════════ Français ═════════════════════════════
        s("lemonde_intl", "Le Monde · International", "https://www.lemonde.fr/international/rss_full.xml", FR, WORLD, "FR", on = true),
        s("f24_fr", "France 24", "https://www.france24.com/fr/rss", FR, WORLD, "FR", on = true),
        s("rfi_fr", "RFI", "https://www.rfi.fr/fr/rss", FR, WORLD, "FR", on = true),
        s("figaro_intl", "Le Figaro · International", "https://www.lefigaro.fr/rss/figaro_international.xml", FR, WORLD, "FR", on = true),
        s("franceinfo_monde", "franceinfo · Monde", "https://www.francetvinfo.fr/monde.rss", FR, WORLD, "FR", on = true),
        s("courrier", "Courrier international", "https://www.courrierinternational.com/feed/all/rss.xml", FR, WORLD, "FR", on = true),
        s("tv5monde", "TV5MONDE Info", "https://information.tv5monde.com/rss.xml", FR, WORLD, "FR", on = true),
        s("rts_monde", "RTS Info · Monde", "https://www.rts.ch/info/monde/?format=rss/news", FR, WORLD, "CH", on = true),
        s("radiocanada_intl", "Radio-Canada · International", "https://ici.radio-canada.ca/rss/96", FR, WORLD, "CA", on = true),
        s("onuinfo", "ONU Info", "https://news.un.org/feed/subscribe/fr/news/all/rss.xml", FR, WORLD, "UN"),
        s("liberation_intl", "Libération · International", "https://www.liberation.fr/arc/outboundfeeds/rss-all/category/international/?outputType=xml", FR, WORLD, "FR"),
        s("20min_monde", "20 Minutes · Monde", "https://www.20minutes.fr/feeds/rss-monde.xml", FR, WORLD, "FR"),
        s("lexpress_monde", "L'Express · Monde", "https://www.lexpress.fr/arc/outboundfeeds/rss/monde.xml", FR, WORLD, "FR"),
        s("lacroix_monde", "La Croix · Monde", "https://www.la-croix.com/RSS/UNIVERS_WMON", FR, WORLD, "FR"),
        s("lobs_monde", "L'Obs · Monde", "https://www.nouvelobs.com/monde/rss.xml", FR, WORLD, "FR"),
        s("huffpost_fr", "HuffPost · International", "https://www.huffingtonpost.fr/international/rss_headline.xml", FR, WORLD, "FR"),
        s("humanite_monde", "L'Humanité · Monde", "https://www.humanite.fr/sections/monde/feed", FR, WORLD, "FR"),
        s("bfm_intl", "BFMTV · International", "https://www.bfmtv.com/rss/international/", FR, WORLD, "FR"),
        s("sudouest_intl", "Sud Ouest · International", "https://www.sudouest.fr/international/rss.xml", FR, WORLD, "FR"),
        s("lemonde_diplo", "Le Monde diplomatique", "https://www.monde-diplomatique.fr/rss/", FR, WORLD, "FR"),
        s("tdg_monde", "Tribune de Genève · Monde", "https://www.tdg.ch/monde/rss.html", FR, WORLD, "CH"),
        s("lalibre_monde", "La Libre Belgique · International", "https://www.lalibre.be/arc/outboundfeeds/rss/section/international/?outputType=xml", FR, WORLD, "BE"),
        s("euronews_fr", "Euronews (FR)", "https://fr.euronews.com/rss?format=mrss&level=theme&name=news", FR, EUROPE, "", on = true),
        s("lemonde_europe", "Le Monde · Europe", "https://www.lemonde.fr/europe/rss_full.xml", FR, EUROPE, "FR"),
        s("rfi_europe", "RFI · Europe", "https://www.rfi.fr/fr/europe/rss", FR, EUROPE, "FR"),
        s("lemonde_ameriques", "Le Monde · Amériques", "https://www.lemonde.fr/ameriques/rss_full.xml", FR, AMERICAS, "FR"),
        s("rfi_ameriques", "RFI · Amériques", "https://www.rfi.fr/fr/ameriques/rss", FR, AMERICAS, "FR", on = true),
        s("lapresse_intl", "La Presse · International", "https://www.lapresse.ca/international/rss", FR, AMERICAS, "CA", on = true),
        s("ledevoir_monde", "Le Devoir · Monde", "https://www.ledevoir.com/rss/section/monde.xml", FR, AMERICAS, "CA"),
        s("lemonde_porient", "Le Monde · Proche-Orient", "https://www.lemonde.fr/proche-orient/rss_full.xml", FR, MIDDLE_EAST, "FR"),
        s("rfi_moyenorient", "RFI · Moyen-Orient", "https://www.rfi.fr/fr/moyen-orient/rss", FR, MIDDLE_EAST, "FR", on = true),
        s("jeuneafrique", "Jeune Afrique", "https://www.jeuneafrique.com/feed/", FR, AFRICA, "FR", on = true),
        s("lemonde_afrique", "Le Monde Afrique", "https://www.lemonde.fr/afrique/rss_full.xml", FR, AFRICA, "FR"),
        s("rfi_afrique", "RFI · Afrique", "https://www.rfi.fr/fr/afrique/rss", FR, AFRICA, "FR"),
        s("f24_fr_afrique", "France 24 · Afrique", "https://www.france24.com/fr/afrique/rss", FR, AFRICA, "FR"),
        s("africanews_fr", "Africanews (FR)", "https://fr.africanews.com/feed/rss", FR, AFRICA, ""),
        s("lemonde_asie", "Le Monde · Asie-Pacifique", "https://www.lemonde.fr/asie-pacifique/rss_full.xml", FR, ASIA_PACIFIC, "FR"),
        s("rfi_asie", "RFI · Asie-Pacifique", "https://www.rfi.fr/fr/asie-pacifique/rss", FR, ASIA_PACIFIC, "FR", on = true),
        // À la une
        s("lemonde_une", "Le Monde · À la une", "https://www.lemonde.fr/rss/une.xml", FR, EUROPE, "FR", TOP),
        s("franceinfo_titres", "franceinfo · Titres", "https://www.francetvinfo.fr/titres.rss", FR, EUROPE, "FR", TOP),
        s("figaro_actu", "Le Figaro · Actualités", "https://www.lefigaro.fr/rss/figaro_actualites.xml", FR, EUROPE, "FR", TOP),
        s("20min_une", "20 Minutes · À la une", "https://www.20minutes.fr/feeds/rss-une.xml", FR, EUROPE, "FR", TOP),
        s("letemps", "Le Temps", "https://www.letemps.ch/articles.rss", FR, EUROPE, "CH", TOP),
        s("mediapart", "Mediapart", "https://www.mediapart.fr/articles/feed", FR, EUROPE, "FR", TOP),
        s("ouestfrance", "Ouest-France", "https://www.ouest-france.fr/rss/une", FR, EUROPE, "FR", TOP),
        s("journaldemontreal", "Le Journal de Montréal", "https://www.journaldemontreal.com/rss.xml", FR, AMERICAS, "CA", TOP),
        s("hespress_fr", "Hespress FR", "https://fr.hespress.com/feed", FR, AFRICA, "MA", TOP),
        s("tsa", "TSA Algérie", "https://www.tsa-algerie.com/feed/", FR, AFRICA, "DZ", TOP),
        s("mosaiquefm", "Mosaïque FM", "https://www.mosaiquefm.net/fr/rss", FR, AFRICA, "TN", TOP),
        s("lesoleil_sn", "Le Soleil", "https://lesoleil.sn/feed/", FR, AFRICA, "SN", TOP),
        // Politique
        s("lemonde_politique", "Le Monde · Politique", "https://www.lemonde.fr/politique/rss_full.xml", FR, EUROPE, "FR", POLITICS, on = true),
        s("figaro_politique", "Le Figaro · Politique", "https://www.lefigaro.fr/rss/figaro_politique.xml", FR, EUROPE, "FR", POLITICS),
        s("franceinfo_politique", "franceinfo · Politique", "https://www.francetvinfo.fr/politique.rss", FR, EUROPE, "FR", POLITICS),
        s("liberation_politique", "Libération · Politique", "https://www.liberation.fr/arc/outboundfeeds/rss-all/category/politique/?outputType=xml", FR, EUROPE, "FR", POLITICS),
        s("20min_politique", "20 Minutes · Politique", "https://www.20minutes.fr/feeds/rss-politique.xml", FR, EUROPE, "FR", POLITICS),
        // Économie
        s("lemonde_economie", "Le Monde · Économie", "https://www.lemonde.fr/economie/rss_full.xml", FR, EUROPE, "FR", BUSINESS, on = true),
        s("latribune", "La Tribune", "https://www.latribune.fr/feed.xml", FR, EUROPE, "FR", BUSINESS),
        s("figaro_economie", "Le Figaro · Économie", "https://www.lefigaro.fr/rss/figaro_economie.xml", FR, EUROPE, "FR", BUSINESS),
        s("bfm_economie", "BFM · Économie", "https://www.bfmtv.com/rss/economie/", FR, EUROPE, "FR", BUSINESS),
        s("challenges", "Challenges", "https://www.challenges.fr/rss.xml", FR, EUROPE, "FR", BUSINESS),
        s("franceinfo_eco", "franceinfo · Économie", "https://www.francetvinfo.fr/economie.rss", FR, EUROPE, "FR", BUSINESS),
        // Tech
        s("numerama", "Numerama", "https://www.numerama.com/feed/", FR, WORLD, "FR", TECH, on = true),
        s("01net", "01net", "https://www.01net.com/actualites/feed/", FR, WORLD, "FR", TECH),
        s("lesnumeriques", "Les Numériques", "https://www.lesnumeriques.com/rss.xml", FR, WORLD, "FR", TECH),
        s("lemonde_pixels", "Le Monde · Pixels", "https://www.lemonde.fr/pixels/rss_full.xml", FR, WORLD, "FR", TECH),
        s("clubic", "Clubic", "https://www.clubic.com/feed/news.rss", FR, WORLD, "FR", TECH),
        s("zdnet_fr", "ZDNet France", "https://www.zdnet.fr/feeds/rss/actualites/", FR, WORLD, "FR", TECH),
        s("journaldugeek", "Journal du Geek", "https://www.journaldugeek.com/feed/", FR, WORLD, "FR", TECH),
        // Sciences
        s("lemonde_sciences", "Le Monde · Sciences", "https://www.lemonde.fr/sciences/rss_full.xml", FR, WORLD, "FR", SCIENCE, on = true),
        s("lemonde_planete", "Le Monde · Planète", "https://www.lemonde.fr/planete/rss_full.xml", FR, WORLD, "FR", SCIENCE),
        s("futura", "Futura", "https://www.futura-sciences.com/rss/actualites.xml", FR, WORLD, "FR", SCIENCE),
        s("sciencesetavenir", "Sciences et Avenir", "https://www.sciencesetavenir.fr/rss.xml", FR, WORLD, "FR", SCIENCE),
        s("scienceetvie", "Science & Vie", "https://www.science-et-vie.com/feed", FR, WORLD, "FR", SCIENCE),
        s("conversation_fr", "The Conversation France", "https://theconversation.com/fr/articles.atom", FR, WORLD, "FR", SCIENCE),
        s("franceinfo_sciences", "franceinfo · Sciences", "https://www.francetvinfo.fr/sciences.rss", FR, WORLD, "FR", SCIENCE),
        s("cnrs", "CNRS Le journal", "https://lejournal.cnrs.fr/rss", FR, WORLD, "FR", SCIENCE),
        s("reporterre", "Reporterre", "https://reporterre.net/spip.php?page=backend", FR, WORLD, "FR", SCIENCE),
        // Santé
        s("franceinfo_sante", "franceinfo · Santé", "https://www.francetvinfo.fr/sante.rss", FR, EUROPE, "FR", HEALTH, on = true),
        s("lemonde_sante", "Le Monde · Santé", "https://www.lemonde.fr/sante/rss_full.xml", FR, EUROPE, "FR", HEALTH),
        s("figaro_sante", "Le Figaro · Santé", "https://www.lefigaro.fr/rss/figaro_sante.xml", FR, EUROPE, "FR", HEALTH),
        s("20min_sante", "20 Minutes · Santé", "https://www.20minutes.fr/feeds/rss-sante.xml", FR, EUROPE, "FR", HEALTH),
        // Sport
        s("lequipe", "L'Équipe", "https://dwh.lequipe.fr/api/edito/rss?path=/", FR, EUROPE, "FR", SPORTS, on = true),
        s("rmcsport", "RMC Sport", "https://rmcsport.bfmtv.com/rss/fil-sport/", FR, EUROPE, "FR", SPORTS),
        s("franceinfo_sports", "franceinfo · Sports", "https://www.francetvinfo.fr/sports.rss", FR, EUROPE, "FR", SPORTS),
        s("figaro_sport", "Le Figaro · Sport", "https://www.lefigaro.fr/rss/figaro_sport.xml", FR, EUROPE, "FR", SPORTS),
        s("20min_sport", "20 Minutes · Sport", "https://www.20minutes.fr/feeds/rss-sport.xml", FR, EUROPE, "FR", SPORTS),
        s("lemonde_sport", "Le Monde · Sport", "https://www.lemonde.fr/sport/rss_full.xml", FR, EUROPE, "FR", SPORTS),
        // Culture
        s("telerama", "Télérama", "https://www.telerama.fr/rss/une.xml", FR, EUROPE, "FR", CULTURE, on = true),
        s("lemonde_culture", "Le Monde · Culture", "https://www.lemonde.fr/culture/rss_full.xml", FR, EUROPE, "FR", CULTURE),
        s("inrocks", "Les Inrockuptibles", "https://www.lesinrocks.com/feed/", FR, EUROPE, "FR", CULTURE),
        s("franceinfo_culture", "franceinfo · Culture", "https://www.francetvinfo.fr/culture.rss", FR, EUROPE, "FR", CULTURE),
        s("figaro_culture", "Le Figaro · Culture", "https://www.lefigaro.fr/rss/figaro_culture.xml", FR, EUROPE, "FR", CULTURE),
        // Smartphones
        s("frandroid", "Frandroid", "https://www.frandroid.com/feed", FR, WORLD, "FR", ANDROID, on = true),
        s("phonandroid", "Phonandroid", "https://www.phonandroid.com/feed", FR, WORLD, "FR", ANDROID),
        s("android_mt", "Android MT", "https://android-mt.ouest-france.fr/feed/", FR, WORLD, "FR", ANDROID),
        // Ordinateurs
        s("tomshardware_fr", "Tom's Hardware France", "https://www.tomshardware.fr/feed/", FR, WORLD, "FR", HARDWARE, on = true),
        s("comptoir_hardware", "Le Comptoir du Hardware", "https://www.comptoir-hardware.com/home.xml", FR, WORLD, "FR", HARDWARE),
        s("overclocking_com", "Overclocking.com", "https://overclocking.com/feed/", FR, WORLD, "FR", HARDWARE),
        // Maison connectée
        s("maison_domotique", "Maison et Domotique", "https://www.maison-et-domotique.com/feed/", FR, WORLD, "FR", SMART_HOME, on = true),
        s("domoblog", "Domo-blog", "https://www.domo-blog.fr/feed/", FR, WORLD, "FR", SMART_HOME),
        // Jeux vidéo
        s("jeuxvideo", "Jeuxvideo.com", "https://www.jeuxvideo.com/rss/rss.xml", FR, WORLD, "FR", GAMING, on = true),
        s("gamekult", "Gamekult", "https://www.gamekult.com/feed.xml", FR, WORLD, "FR", GAMING),
        s("gameblog", "Gameblog", "https://www.gameblog.fr/rssmap/rss_all.xml", FR, WORLD, "FR", GAMING),
        s("nofrag", "NoFrag", "https://nofrag.com/feed/", FR, WORLD, "FR", GAMING),

        // ═════════════════════════════ Español ═════════════════════════════
        s("elpais", "El País", "https://feeds.elpais.com/mrss-s/pages/ep/site/elpais.com/portada", ES, EUROPE, "ES", TOP, on = true),
        s("elpais_intl", "El País · Internacional", "https://feeds.elpais.com/mrss-s/pages/ep/site/elpais.com/section/internacional/portada", ES, WORLD, "ES", on = true),
        s("bbc_mundo", "BBC News Mundo", "https://feeds.bbci.co.uk/mundo/rss.xml", ES, WORLD, "GB", on = true),
        s("infobae", "Infobae", "https://www.infobae.com/arc/outboundfeeds/rss/", ES, AMERICAS, "AR", TOP, on = true),
        s("lanacion", "La Nación", "https://www.lanacion.com.ar/arc/outboundfeeds/rss/?outputType=xml", ES, AMERICAS, "AR", TOP),
        s("clarin", "Clarín", "https://www.clarin.com/rss/lo-ultimo/", ES, AMERICAS, "AR", TOP),
        s("elmundo_es", "El Mundo", "https://e00-elmundo.uecdn.es/elmundo/rss/portada.xml", ES, EUROPE, "ES", TOP),
        s("elmundo_intl", "El Mundo · Internacional", "https://e00-elmundo.uecdn.es/elmundo/rss/internacional.xml", ES, WORLD, "ES"),
        s("abc_es", "ABC", "https://www.abc.es/rss/2.0/portada/", ES, EUROPE, "ES", TOP),
        s("lavanguardia", "La Vanguardia", "https://www.lavanguardia.com/rss/home.xml", ES, EUROPE, "ES", TOP),
        s("20minutos", "20minutos", "https://www.20minutos.es/rss/", ES, EUROPE, "ES", TOP),
        s("dw_es", "DW Español", "https://rss.dw.com/xml/rss-sp-all", ES, WORLD, "DE"),
        s("f24_es", "France 24 Español", "https://www.france24.com/es/rss", ES, WORLD, "FR"),
        s("euronews_es", "Euronews Español", "https://es.euronews.com/rss?format=mrss&level=theme&name=news", ES, EUROPE, ""),
        s("elpais_economia", "El País · Economía", "https://feeds.elpais.com/mrss-s/pages/ep/site/elpais.com/section/economia/portada", ES, EUROPE, "ES", BUSINESS),
        s("elpais_tecnologia", "El País · Tecnología", "https://feeds.elpais.com/mrss-s/pages/ep/site/elpais.com/section/tecnologia/portada", ES, WORLD, "ES", TECH),
        s("xataka", "Xataka", "https://www.xataka.com/feedburner.xml", ES, WORLD, "ES", TECH),
        s("elpais_ciencia", "El País · Ciencia", "https://feeds.elpais.com/mrss-s/pages/ep/site/elpais.com/section/ciencia/portada", ES, WORLD, "ES", SCIENCE),
        s("elpais_deportes", "El País · Deportes", "https://feeds.elpais.com/mrss-s/pages/ep/site/elpais.com/section/deportes/portada", ES, EUROPE, "ES", SPORTS),
        s("marca", "Marca", "https://e00-marca.uecdn.es/rss/portada.xml", ES, EUROPE, "ES", SPORTS),
        s("elpais_cultura", "El País · Cultura", "https://feeds.elpais.com/mrss-s/pages/ep/site/elpais.com/section/cultura/portada", ES, EUROPE, "ES", CULTURE),

        // ═════════════════════════════ Deutsch ═════════════════════════════
        s("tagesschau", "tagesschau", "https://www.tagesschau.de/index~rss2.xml", DE, EUROPE, "DE", TOP, on = true),
        s("spiegel", "DER SPIEGEL", "https://www.spiegel.de/schlagzeilen/index.rss", DE, EUROPE, "DE", TOP, on = true),
        s("spiegel_ausland", "DER SPIEGEL · Ausland", "https://www.spiegel.de/ausland/index.rss", DE, WORLD, "DE", on = true),
        s("dw_de", "DW Deutsch", "https://rss.dw.com/xml/rss-de-all", DE, WORLD, "DE", on = true),
        s("tagesschau_ausland", "tagesschau · Ausland", "https://www.tagesschau.de/ausland/index~rss2.xml", DE, WORLD, "DE"),
        s("zeit", "ZEIT ONLINE", "https://newsfeed.zeit.de/index", DE, EUROPE, "DE", TOP),
        s("faz", "FAZ", "https://www.faz.net/rss/aktuell/", DE, EUROPE, "DE", TOP),
        s("sz", "Süddeutsche Zeitung", "https://rss.sueddeutsche.de/rss/Topthemen", DE, EUROPE, "DE", TOP),
        s("welt", "WELT", "https://www.welt.de/feeds/latest.rss", DE, EUROPE, "DE", TOP),
        s("tagesspiegel", "Tagesspiegel", "https://www.tagesspiegel.de/contentexport/feed/home", DE, EUROPE, "DE", TOP),
        s("nzz", "NZZ", "https://www.nzz.ch/recent.rss", DE, EUROPE, "CH", TOP),
        s("derstandard", "DER STANDARD", "https://www.derstandard.at/rss", DE, EUROPE, "AT", TOP),
        s("orf", "ORF News", "https://rss.orf.at/news.xml", DE, EUROPE, "AT", TOP),
        s("spiegel_politik", "DER SPIEGEL · Politik", "https://www.spiegel.de/politik/index.rss", DE, EUROPE, "DE", POLITICS),
        s("zeit_politik", "ZEIT ONLINE · Politik", "https://newsfeed.zeit.de/politik/index", DE, EUROPE, "DE", POLITICS),
        s("spiegel_wirtschaft", "DER SPIEGEL · Wirtschaft", "https://www.spiegel.de/wirtschaft/index.rss", DE, EUROPE, "DE", BUSINESS),
        s("handelsblatt", "Handelsblatt", "https://www.handelsblatt.com/contentexport/feed/top-themen", DE, EUROPE, "DE", BUSINESS),
        s("heise", "heise online", "https://www.heise.de/rss/heise-atom.xml", DE, WORLD, "DE", TECH),
        s("spiegel_netzwelt", "DER SPIEGEL · Netzwelt", "https://www.spiegel.de/netzwelt/index.rss", DE, WORLD, "DE", TECH),
        s("spiegel_wissenschaft", "DER SPIEGEL · Wissenschaft", "https://www.spiegel.de/wissenschaft/index.rss", DE, WORLD, "DE", SCIENCE),
        s("spektrum", "Spektrum.de", "https://www.spektrum.de/alias/rss/spektrum-de-rss-feed/996406", DE, WORLD, "DE", SCIENCE),
        s("spiegel_gesundheit", "DER SPIEGEL · Gesundheit", "https://www.spiegel.de/gesundheit/index.rss", DE, EUROPE, "DE", HEALTH),
        s("kicker", "kicker", "https://newsfeed.kicker.de/news/aktuell", DE, EUROPE, "DE", SPORTS),
        s("spiegel_sport", "DER SPIEGEL · Sport", "https://www.spiegel.de/sport/index.rss", DE, EUROPE, "DE", SPORTS),
        s("spiegel_kultur", "DER SPIEGEL · Kultur", "https://www.spiegel.de/kultur/index.rss", DE, EUROPE, "DE", CULTURE),

        // ═════════════════════════════ Italiano ═════════════════════════════
        s("ansa", "ANSA", "https://www.ansa.it/sito/notizie/topnews/topnews_rss.xml", IT, EUROPE, "IT", TOP, on = true),
        s("ansa_mondo", "ANSA · Mondo", "https://www.ansa.it/sito/notizie/mondo/mondo_rss.xml", IT, WORLD, "IT", on = true),
        s("repubblica", "la Repubblica", "https://www.repubblica.it/rss/homepage/rss2.0.xml", IT, EUROPE, "IT", TOP, on = true),
        s("internazionale", "Internazionale", "https://www.internazionale.it/sitemaps/rss.xml", IT, WORLD, "IT", on = true),
        s("repubblica_esteri", "la Repubblica · Esteri", "https://www.repubblica.it/rss/esteri/rss2.0.xml", IT, WORLD, "IT"),
        s("rainews", "RaiNews", "https://www.rainews.it/rss/tutti", IT, EUROPE, "IT", TOP),
        s("skytg24", "Sky TG24", "https://tg24.sky.it/rss/tg24_flipboard.xml", IT, EUROPE, "IT", TOP),
        s("euronews_it", "Euronews Italiano", "https://it.euronews.com/rss?format=mrss&level=theme&name=news", IT, EUROPE, ""),
        s("ansa_economia", "ANSA · Economia", "https://www.ansa.it/sito/notizie/economia/economia_rss.xml", IT, EUROPE, "IT", BUSINESS),
        s("sole24ore", "Il Sole 24 Ore", "https://www.ilsole24ore.com/rss/economia.xml", IT, EUROPE, "IT", BUSINESS),
        s("ansa_sport", "ANSA · Sport", "https://www.ansa.it/sito/notizie/sport/sport_rss.xml", IT, EUROPE, "IT", SPORTS),
        s("ansa_cultura", "ANSA · Cultura", "https://www.ansa.it/sito/notizie/cultura/cultura_rss.xml", IT, EUROPE, "IT", CULTURE),

        // ═════════════════════════════ Português ═════════════════════════════
        s("g1", "g1", "https://g1.globo.com/rss/g1/", PT, AMERICAS, "BR", TOP, on = true),
        s("g1_mundo", "g1 · Mundo", "https://g1.globo.com/rss/g1/mundo/", PT, WORLD, "BR", on = true),
        s("publico_pt", "Público", "https://feeds.feedburner.com/PublicoRSS", PT, EUROPE, "PT", TOP, on = true),
        s("bbc_brasil", "BBC News Brasil", "https://feeds.bbci.co.uk/portuguese/rss.xml", PT, WORLD, "GB", on = true),
        s("rtp", "RTP Notícias", "https://www.rtp.pt/noticias/rss", PT, EUROPE, "PT", TOP),
        s("observador", "Observador", "https://observador.pt/feed/", PT, EUROPE, "PT", TOP),
        s("folha", "Folha de S.Paulo", "https://feeds.folha.uol.com.br/emcimadahora/rss091.xml", PT, AMERICAS, "BR", TOP),
        s("folha_mundo", "Folha · Mundo", "https://feeds.folha.uol.com.br/mundo/rss091.xml", PT, WORLD, "BR"),
        s("agenciabrasil", "Agência Brasil", "https://agenciabrasil.ebc.com.br/rss/ultimasnoticias/feed.xml", PT, AMERICAS, "BR", TOP),
        s("dw_pt", "DW Português", "https://rss.dw.com/xml/rss-br-all", PT, WORLD, "DE"),
        s("rfi_pt", "RFI Português", "https://www.rfi.fr/pt/rss", PT, WORLD, "FR"),
        s("euronews_pt", "Euronews Português", "https://pt.euronews.com/rss?format=mrss&level=theme&name=news", PT, EUROPE, ""),

        // ═════════════════════════════ Nederlands ═════════════════════════════
        s("nos", "NOS Nieuws", "https://feeds.nos.nl/nosnieuwsalgemeen", NL, EUROPE, "NL", TOP, on = true),
        s("nos_buitenland", "NOS · Buitenland", "https://feeds.nos.nl/nosnieuwsbuitenland", NL, WORLD, "NL", on = true),
        s("nu_nl", "NU.nl", "https://www.nu.nl/rss/Algemeen", NL, EUROPE, "NL", TOP, on = true),
        s("volkskrant", "de Volkskrant", "https://www.volkskrant.nl/voorpagina/rss.xml", NL, EUROPE, "NL", TOP),
        s("nrc", "NRC", "https://www.nrc.nl/rss/", NL, EUROPE, "NL", TOP),
        s("nos_sport", "NOS · Sport", "https://feeds.nos.nl/nossportalgemeen", NL, EUROPE, "NL", SPORTS),

        // ═════════════════════════════ Polski ═════════════════════════════
        s("tvn24", "TVN24", "https://tvn24.pl/najnowsze.xml", PL, EUROPE, "PL", TOP, on = true),
        s("tvn24_swiat", "TVN24 · Świat", "https://tvn24.pl/swiat.xml", PL, WORLD, "PL", on = true),
        s("onet", "Onet Wiadomości", "https://wiadomosci.onet.pl/.feed", PL, EUROPE, "PL", TOP),
        s("polsatnews", "Polsat News", "https://www.polsatnews.pl/rss/wszystkie.xml", PL, EUROPE, "PL", TOP),
        s("dw_pl", "DW Polski", "https://rss.dw.com/xml/rss-pol-all", PL, WORLD, "DE", on = true),

        // ═════════════════════════════ Русский ═════════════════════════════
        s("meduza", "Медуза", "https://meduza.io/rss/all", RU, EUROPE, "LV", TOP, on = true),
        s("bbc_russian", "BBC News Русская служба", "https://feeds.bbci.co.uk/russian/rss.xml", RU, WORLD, "GB", on = true),
        s("dw_ru", "DW на русском", "https://rss.dw.com/xml/rss-ru-all", RU, WORLD, "DE", on = true),
        s("novayagazeta", "Новая газета Европа", "https://novayagazeta.eu/feed/rss", RU, EUROPE, "LV", TOP, on = true),
        s("theins", "The Insider", "https://theins.ru/feed", RU, EUROPE, "", TOP),
        s("euronews_ru", "Euronews по-русски", "https://ru.euronews.com/rss?format=mrss&level=theme&name=news", RU, EUROPE, ""),
        s("kommersant", "Коммерсантъ", "https://www.kommersant.ru/RSS/news.xml", RU, EUROPE, "RU", TOP),
        s("rbc", "РБК", "https://rssexport.rbc.ru/rbcnews/news/30/full.rss", RU, EUROPE, "RU", BUSINESS),
        s("interfax", "Интерфакс", "https://www.interfax.ru/rss.asp", RU, EUROPE, "RU", TOP),
        s("tass_ru", "ТАСС", "https://tass.ru/rss/v2.xml", RU, EUROPE, "RU", TOP),

        // ═════════════════════════════ Українська ═════════════════════════════
        s("pravda_ua", "Українська правда", "https://www.pravda.com.ua/rss/", UK, EUROPE, "UA", TOP, on = true),
        s("suspilne", "Суспільне Новини", "https://suspilne.media/rss/all.rss", UK, EUROPE, "UA", TOP, on = true),
        s("bbc_ukrainian", "BBC News Україна", "https://feeds.bbci.co.uk/ukrainian/rss.xml", UK, WORLD, "GB", on = true),
        s("ukrinform_ua", "Укрінформ", "https://www.ukrinform.ua/rss/block-lastnews", UK, EUROPE, "UA", TOP),
        s("unian", "УНІАН", "https://rss.unian.net/site/news_ukr.rss", UK, EUROPE, "UA", TOP),
        s("lb_ua", "LB.ua", "https://lb.ua/rss/ukr/news.xml", UK, EUROPE, "UA", TOP),
        s("dw_ua", "DW Українською", "https://rss.dw.com/xml/rss-ukr-all", UK, WORLD, "DE"),

        // ═════════════════════════════ Türkçe ═════════════════════════════
        s("bbc_turkce", "BBC News Türkçe", "https://feeds.bbci.co.uk/turkce/rss.xml", TR, WORLD, "GB", on = true),
        s("dw_tr", "DW Türkçe", "https://rss.dw.com/xml/rss-tur-all", TR, WORLD, "DE", on = true),
        s("bianet", "bianet", "https://bianet.org/biamag.rss", TR, EUROPE, "TR", TOP, on = true),
        s("cumhuriyet", "Cumhuriyet", "https://www.cumhuriyet.com.tr/rss/son_dakika.xml", TR, EUROPE, "TR", TOP, on = true),
        s("hurriyet_tr", "Hürriyet", "https://www.hurriyet.com.tr/rss/anasayfa", TR, EUROPE, "TR", TOP),
        s("sozcu", "Sözcü", "https://www.sozcu.com.tr/feeds-rss-category-sozcu", TR, EUROPE, "TR", TOP),
        s("aa_tr", "Anadolu Ajansı", "https://www.aa.com.tr/tr/rss/default?cat=guncel", TR, EUROPE, "TR", TOP),
        s("euronews_tr", "Euronews Türkçe", "https://tr.euronews.com/rss?format=mrss&level=theme&name=news", TR, EUROPE, ""),

        // ═════════════════════════════ العربية ═════════════════════════════
        s("bbc_arabic", "بي بي سي عربي", "https://feeds.bbci.co.uk/arabic/rss.xml", AR, WORLD, "GB", on = true),
        s("aljazeera_ar", "الجزيرة نت", "https://www.aljazeera.net/aljazeerarss/a7c186be-1baa-4bd4-9d80-a84db769f779/73d0e1b4-532f-45ef-b135-bfdff8b8cab9", AR, MIDDLE_EAST, "QA", TOP, on = true),
        s("f24_ar", "فرانس 24", "https://www.france24.com/ar/rss", AR, WORLD, "FR", on = true),
        s("independentarabia", "اندبندنت عربية", "https://www.independentarabia.com/rss.xml", AR, MIDDLE_EAST, "GB", TOP, on = true),
        s("dw_ar", "DW عربية", "https://rss.dw.com/xml/rss-ar-all", AR, WORLD, "DE"),
        s("skynewsarabia", "سكاي نيوز عربية", "https://www.skynewsarabia.com/rss", AR, MIDDLE_EAST, "AE", TOP),
        s("aawsat", "الشرق الأوسط", "https://aawsat.com/feed", AR, MIDDLE_EAST, "SA", TOP),
        s("euronews_ar", "يورونيوز عربي", "https://arabic.euronews.com/rss?format=mrss&level=theme&name=news", AR, EUROPE, ""),

        // ═════════════════════════════ فارسی ═════════════════════════════
        s("bbc_persian", "بی‌بی‌سی فارسی", "https://feeds.bbci.co.uk/persian/rss.xml", FA, MIDDLE_EAST, "GB", on = true),
        s("iranintl", "ایران اینترنشنال", "https://www.iranintl.com/fa/feed", FA, MIDDLE_EAST, "GB", TOP, on = true),
        s("dw_fa", "DW فارسی", "https://rss.dw.com/xml/rss-per-all", FA, WORLD, "DE", on = true),
        s("euronews_fa", "یورونیوز فارسی", "https://parsi.euronews.com/rss?format=mrss&level=theme&name=news", FA, EUROPE, ""),

        // ═════════════════════════════ עברית ═════════════════════════════
        s("haaretz_he", "הארץ", "https://www.haaretz.co.il/srv/htz---all-articles", HE, MIDDLE_EAST, "IL", TOP, on = true),
        s("ynet", "ynet", "https://www.ynet.co.il/Integration/StoryRss2.xml", HE, MIDDLE_EAST, "IL", TOP, on = true),
        s("walla", "וואלה! חדשות", "https://rss.walla.co.il/feed/1", HE, MIDDLE_EAST, "IL", TOP, on = true),
        s("maariv", "מעריב", "https://www.maariv.co.il/Rss/RssChadashot", HE, MIDDLE_EAST, "IL", TOP),

        // ═════════════════════════════ हिन्दी ═════════════════════════════
        s("bbc_hindi", "बीबीसी हिंदी", "https://feeds.bbci.co.uk/hindi/rss.xml", HI, WORLD, "GB", on = true),
        s("bhaskar", "दैनिक भास्कर", "https://www.bhaskar.com/rss-v1--category-1061.xml", HI, ASIA_PACIFIC, "IN", TOP, on = true),
        s("aajtak", "आज तक", "https://www.aajtak.in/rssfeeds/?id=home", HI, ASIA_PACIFIC, "IN", TOP, on = true),
        s("ndtv_hindi", "NDTV इंडिया", "https://feeds.feedburner.com/ndtvkhabar-latest", HI, ASIA_PACIFIC, "IN", TOP),
        s("amarujala", "अमर उजाला", "https://www.amarujala.com/rss/breaking-news.xml", HI, ASIA_PACIFIC, "IN", TOP),

        // ═════════════════════════════ 中文 ═════════════════════════════
        s("bbc_chinese", "BBC 中文", "https://feeds.bbci.co.uk/zhongwen/simp/rss.xml", ZH, WORLD, "GB", on = true),
        s("dw_zh", "德国之声", "https://rss.dw.com/xml/rss-chi-all", ZH, WORLD, "DE", on = true),
        s("rfi_zh", "法广", "https://www.rfi.fr/cn/rss", ZH, WORLD, "FR", on = true),
        s("nyt_cn", "纽约时报中文网", "https://cn.nytimes.com/rss/", ZH, WORLD, "US", on = true),
        s("rthk_local", "香港電台 · 本地", "https://rthk.hk/rthk/news/rss/c_expressnews_clocal.xml", ZH, ASIA_PACIFIC, "HK", TOP),
        s("rthk_intl", "香港電台 · 國際", "https://rthk.hk/rthk/news/rss/c_expressnews_cinternational.xml", ZH, WORLD, "HK"),
        s("cna_tw", "中央社", "https://feeds.feedburner.com/rsscna/politics", ZH, ASIA_PACIFIC, "TW", POLITICS),

        // ═════════════════════════════ 日本語 ═════════════════════════════
        s("asahi", "朝日新聞", "https://www.asahi.com/rss/asahi/newsheadlines.rdf", JA, ASIA_PACIFIC, "JP", TOP, on = true),
        s("mainichi", "毎日新聞", "https://mainichi.jp/rss/etc/mainichi-flash.rss", JA, ASIA_PACIFIC, "JP", TOP, on = true),
        s("cnn_jp", "CNN.co.jp", "https://feeds.cnn.co.jp/rss/cnn/cnn.rdf", JA, WORLD, "US", on = true),
        s("itmedia", "ITmedia", "https://rss.itmedia.co.jp/rss/2.0/itmedia_all.xml", JA, ASIA_PACIFIC, "JP", TECH),

        // ═════════════════════════════ 한국어 ═════════════════════════════
        s("yonhap_ko", "연합뉴스", "https://www.yna.co.kr/rss/news.xml", KO, ASIA_PACIFIC, "KR", TOP, on = true),
        s("yonhap_intl", "연합뉴스 · 국제", "https://www.yna.co.kr/rss/international.xml", KO, WORLD, "KR", on = true),
        s("bbc_korean", "BBC 코리아", "https://feeds.bbci.co.uk/korean/rss.xml", KO, WORLD, "GB", on = true),
        s("khan", "경향신문", "https://www.khan.co.kr/rss/rssdata/total_news.xml", KO, ASIA_PACIFIC, "KR", TOP),
        s("donga", "동아일보", "https://rss.donga.com/total.xml", KO, ASIA_PACIFIC, "KR", TOP),
    )

    val byId: Map<String, NewsSource> = sources.associateBy { it.id }

    /** Recommended sources for a set of followed languages (and English in the five enthusiast topics). */
    fun recommendedFor(languages: Set<NewsLanguage>): Set<String> =
        sources.filter { it.defaultEnabled && it.shownFor(languages) }.map { it.id }.toSet()

    /**
     * Sources recommended up to catalogue version 2 but no longer (eKathimerini moved out of the
     * English picks so they stay international). Existing installs that never customised their
     * sources keep them switched on, so an update doesn't change what they see.
     */
    val DROPPED_RECOMMENDATIONS: Set<String> = setOf("ekathimerini")

    /**
     * Recommended sources an install at catalogue [storedVersion] has not been offered yet, for the
     * [languages] it follows. Sources recommended before that version are left as the user set them.
     */
    fun newlyRecommended(storedVersion: Int, languages: Set<NewsLanguage>): Set<String> {
        val recommended = recommendedFor(languages)
        return when {
            storedVersion >= VERSION -> emptySet()
            storedVersion <= 1 -> recommended - V1_IDS
            else -> recommended - recommendedAt(storedVersion, languages)
        }
    }

    /**
     * What [recommendedFor] gave at catalogue [version] (2 to 4): recommended sources in the followed
     * languages only (English in the five enthusiast topics came with version 5), less those added since.
     */
    private fun recommendedAt(version: Int, languages: Set<NewsLanguage>): Set<String> {
        val since = buildSet {
            if (version < 4) addAll(V4_IDS)
            if (version < 5) addAll(V5_IDS)
        }
        return sources.filter { it.defaultEnabled && it.language in languages && it.id !in since }.map { it.id }.toSet()
    }

    /**
     * Source ids new in catalogue version 4 (the Android, hardware, DIY, smart home and gaming topics),
     * or recommended for the first time in it (Frandroid, which moved from Tech to Android).
     */
    val V4_IDS: Set<String> = setOf(
        "androidauthority", "androidpolice", "9to5google", "xda", "androidcentral", "droidlife", "androidheadlines",
        "phonearena", "sammobile", "gizmochina", "android_devs", "tomshardware", "techpowerup", "raspberrypi",
        "jeffgeerling", "liliputing", "wccftech", "kitguru", "techspot", "phoronix", "servethehome", "tweaktown",
        "hothardware", "notebookcheck", "pcworld", "hackaday", "cnx", "randomnerd", "hackster", "adafruit",
        "arduino", "magpi", "makezine", "electronicslab", "espressif", "homeassistant", "smarthomescene",
        "verge_smarthome", "howtogeek_smarthome", "matteralpha", "cnet_smarthome", "simplehomelab",
        "9to5mac_homekit", "ign", "pcgamer", "vgc", "pocketgamer", "eurogamer", "polygon", "gamespot", "rps",
        "kotaku", "guardian_games", "gamesindustry", "nintendolife", "pushsquare", "purexbox", "destructoid",
        "gamingonlinux", "gematsu", "techmaniacs", "ragequit", "gameover_gr", "frandroid", "phonandroid",
        "android_mt", "tomshardware_fr", "comptoir_hardware", "overclocking_com", "maison_domotique", "domoblog",
        "jeuxvideo", "gamekult", "gameblog", "nofrag",
    )

    /**
     * Source ids new in catalogue version 5, or recommended for the first time in it. (Version 5 also
     * shows the five enthusiast topics' English sources to every reader: see [NewsSource.shownFor].)
     */
    val V5_IDS: Set<String> = setOf(
        "tomsguide_phones", "9to5mac", "macrumors", "appleinsider", "huaweicentral", "neowin", "windowscentral",
        "windowslatest", "notebookcheck_reviews", "verge_laptops", "omgubuntu", "itsfoss", "techblog_mobile", "myphone",
        "insomnia_google", "insomnia_apple", "pcsteps_mobile", "techblog_computers", "insomnia_hardware", "insomnia_os",
        "pcsteps_hardware", "iguru_linux", "insomnia_games", "digitallife_gaming", "techmaniacs_gaming",
    )

    /** Source ids that shipped in catalogue version 1 (v1.0.x), used to migrate existing installs. */
    val V1_IDS: Set<String> = setOf(
        "bbc_world", "guardian_world", "aljazeera", "nyt_world", "npr_world", "dw_en", "f24_en", "un_en", "wapo_world",
        "sky_world", "independent_world", "lemonde_en", "rfi_en", "aa_en", "globalvoices", "foreignpolicy",
        "economist_intl", "fox_world", "cbs_world", "abcnews_us", "latimes_world", "cgtn_world", "tass_en",
        "euronews_en", "politico_eu", "bbc_europe", "guardian_europe", "euractiv", "balkaninsight", "irishtimes_world",
        "elpais_en", "ansa_en", "pravda_eng", "ukrinform", "moscowtimes", "meduza_en", "hurriyet", "ekathimerini",
        "greekreporter", "tovima_en", "cyprusmail", "in_cyprus", "bbc_usca", "bbc_latam", "guardian_americas",
        "cbc_world", "mercopress", "batimes", "mexiconewsdaily", "riotimes", "mee", "bbc_mideast", "guardian_mideast",
        "f24_en_mideast", "almonitor", "thenational", "timesofisrael", "jpost", "africanews_en", "bbc_africa",
        "guardian_africa", "f24_en_africa", "allafrica", "premiumtimes", "punch_ng", "nation_ke", "eastafrican",
        "scmp_world", "bbc_asia", "guardian_asia", "abc_au_world", "smh_world", "cna_world", "straitstimes",
        "japantimes", "yonhap", "diplomat", "hindu_intl", "toi_world", "ndtv_world", "dawn", "tribune_pk",
        "bangkokpost", "inquirer", "ingr_world", "protothema_world", "tovima_world", "naftemporiki_world",
        "euronews_gr", "dw_gr", "kathimerini", "ertnews", "iefimerida", "efsyn", "philenews", "ingr", "protothema",
        "tovima", "tanea", "naftemporiki", "ethnos", "eleftherostypos", "avgi", "documento", "ot", "lifo", "newsit",
        "newsbomb", "newsbeast", "thetoc", "star", "megatv", "zougla", "makthes", "typosthes", "neakriti",
        "sigmalive", "cyprustimes", "hellasjournal", "lemonde_intl", "f24_fr", "rfi_fr", "figaro_intl",
        "franceinfo_monde", "courrier", "tv5monde", "rts_monde", "radiocanada_intl", "onuinfo", "liberation_intl",
        "20min_monde", "lexpress_monde", "lacroix_monde", "lobs_monde", "huffpost_fr", "humanite_monde", "bfm_intl",
        "sudouest_intl", "lemonde_diplo", "tdg_monde", "lalibre_monde", "euronews_fr", "lemonde_europe", "rfi_europe",
        "letemps", "mediapart", "ouestfrance", "lemonde_ameriques", "rfi_ameriques", "lapresse_intl",
        "ledevoir_monde", "journaldemontreal", "lemonde_porient", "rfi_moyenorient", "jeuneafrique",
        "lemonde_afrique", "rfi_afrique", "f24_fr_afrique", "africanews_fr", "hespress_fr", "tsa", "mosaiquefm",
        "lesoleil_sn", "lequotidien_sn", "lemonde_asie", "rfi_asie",
    )
}
