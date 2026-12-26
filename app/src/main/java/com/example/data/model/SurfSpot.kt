package com.example.data.model

enum class SurfRegion(val labelHe: String) {
    ALL("כל הארץ"),
    NORTH("צפון"),
    HAIFA_BAY("מפרץ חיפה והקריות"),
    CARMEL("חיפה וכרמל"),
    SHARON("שרון"),
    CENTER("מרכז"),
    SOUTH("דרום")
}

enum class BreakType(val labelHe: String) {
    BEACH_BREAK("חוף חולי (Beach Break)"),
    REEF("ריף (Reef Break)"),
    POINT("פוינט / שובר (Point)")
}

data class CamPortalLink(
    val portalName: String,
    val url: String,
    val camHint: String
)

data class SurfSpot(
    val id: String,
    val nameHe: String,
    val subNameHe: String,
    val region: SurfRegion,
    val lat: Double,
    val lon: Double,
    val offshoreLat: Double = lat,
    val offshoreLon: Double = lon - 0.15,
    val beachFacingDeg: Int,
    val offshoreDeg: Int,
    val shelteredFromDegRange: IntRange?,
    val shelterAttenuation: Double = 0.42,
    val bestSwellDegRange: IntRange,
    val breakType: BreakType,
    val localTipHe: String,
    val mapX: Float, // 0..1 normalized position on stylized Israel coast canvas
    val mapY: Float, // 0..1 north (0.06) to south (0.94)
    val camPortals: List<CamPortalLink>,
    val youtubeSearchQuery: String
)

object VerifiedPortals {
    const val GOSURF = "https://gosurf.co.il/cameras"
    const val BEACHCAM = "https://beachcam.co.il/"
    const val SEANOW = "https://seanow.co.il/"
    const val WAVEHUB = "https://www.wavehub.co.il/"
    const val SURFO = "https://surfo.co.il/"
}

object IsraelSurfSpots {
    val all: List<SurfSpot> = listOf(
        // === NORTH ===
        SurfSpot(
            id = "achziv_betzet",
            nameHe = "אכזיב / בצת",
            subNameHe = "לגונות וריפים צפוניים",
            region = SurfRegion.NORTH,
            lat = 33.0528,
            lon = 35.1014,
            beachFacingDeg = 285,
            offshoreDeg = 105,
            shelteredFromDegRange = null,
            bestSwellDegRange = 265..310,
            breakType = BreakType.REEF,
            localTipHe = "פועל הכי נקי במזרחית בוקר. זהירות מקיפודי ים ומסלעים רדודים בשפל — קיר פתוח וארוך בסוואל צפון-מערבי.",
            mapX = 0.72f,
            mapY = 0.07f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: בצת / נהריה"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "אזור הגליל המערבי")
            ),
            youtubeSearchQuery = "אכזיב נהריה חוף לייב מצלמה live cam"
        ),
        SurfSpot(
            id = "nahariya",
            nameHe = "נהריה (סוקולוב / גלי גליל)",
            subNameHe = "פיקים פתוחים ושובר",
            region = SurfRegion.NORTH,
            lat = 33.0086,
            lon = 35.0872,
            beachFacingDeg = 282,
            offshoreDeg = 102,
            shelteredFromDegRange = 195..230,
            shelterAttenuation = 0.72,
            bestSwellDegRange = 260..305,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "ספוט חזק לסוואל חורפי, שובר הגלים נותן קצת סדר ברוחות דרומיות-מערביות. טוב לשורטבורד כשהפריוד מעל 7 שניות.",
            mapX = 0.70f,
            mapY = 0.115f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: נהריה / שבי ציון"),
                CamPortalLink("SeaNow", VerifiedPortals.SEANOW, "מצלמת חוף נהריה")
            ),
            youtubeSearchQuery = "נהריה חוף גלישה live cam"
        ),
        SurfSpot(
            id = "shavei_zion",
            nameHe = "שבי ציון",
            subNameHe = "שובר צפוני ופיקים מסודרים",
            region = SurfRegion.NORTH,
            lat = 32.9802,
            lon = 35.0785,
            beachFacingDeg = 285,
            offshoreDeg = 105,
            shelteredFromDegRange = 200..235,
            shelterAttenuation = 0.70,
            bestSwellDegRange = 265..310,
            breakType = BreakType.POINT,
            localTipHe = "קלאסי לימי ביניים עם סוואל מערבי-צפון-מערבי. פחות צפוף מהמרכז, אחלה פוש בבוקר.",
            mapX = 0.69f,
            mapY = 0.155f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: נהריה / שבי ציון"),
                CamPortalLink("WaveHub", VerifiedPortals.WAVEHUB, "מצלמות צפון")
            ),
            youtubeSearchQuery = "שבי ציון חוף live cam"
        ),
        SurfSpot(
            id = "akko",
            nameHe = "עכו (ארגמן)",
            subNameHe = "חצי-מוגן במפרץ עכו",
            region = SurfRegion.NORTH,
            lat = 32.9154,
            lon = 35.0772,
            beachFacingDeg = 265,
            offshoreDeg = 85,
            shelteredFromDegRange = 290..335,
            shelterAttenuation = 0.55,
            bestSwellDegRange = 245..285,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "אופציה רגועה ללונגבורד וסופט כשבחוץ סוער ומכבסה. עובד כשבכל שאר הארץ כבר גדול מדי.",
            mapX = 0.68f,
            mapY = 0.20f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: עכו / קריות"),
                CamPortalLink("Surfo", VerifiedPortals.SURFO, "אזור מפרץ חיפה")
            ),
            youtubeSearchQuery = "עכו חוף ארגמן live cam"
        ),

        // === HAIFA BAY & KRAYOT (explicit Rosh HaCarmel & Haifa Port shielding!) ===
        SurfSpot(
            id = "kiryat_yam",
            nameHe = "קריית ים (זבולון)",
            subNameHe = "פונה ~290°, מוגן חלקית מדרום-מערב",
            region = SurfRegion.HAIFA_BAY,
            lat = 32.8528,
            lon = 35.0630,
            beachFacingDeg = 290,
            offshoreDeg = 110,
            shelteredFromDegRange = 230..274,
            shelterAttenuation = 0.48,
            bestSwellDegRange = 280..320,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "חשוף טוב יותר מקריית חיים לסוואל צפון-מערבי, אבל סוואל דרומי-מערבי נחתך חזק ע\"י ראש הכרמל ונמל חיפה. אחלה גלאסי במזרחית בוקר!",
            mapX = 0.67f,
            mapY = 0.245f,
            camPortals = listOf(
                CamPortalLink("Surfo", VerifiedPortals.SURFO, "חפש: מצלמת קריית ים"),
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: קזינו בת גלים / קריות"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "אזור חיפה והקריות")
            ),
            youtubeSearchQuery = "קריית ים חוף זבולון live cam"
        ),
        SurfSpot(
            id = "kiryat_haim_north",
            nameHe = "קריית חיים צפון",
            subNameHe = "חוף 292° | הצללת כרמל ונמל 274°–276°",
            region = SurfRegion.HAIFA_BAY,
            lat = 32.8336,
            lon = 35.0568,
            beachFacingDeg = 292,
            offshoreDeg = 112,
            shelteredFromDegRange = 225..276,
            shelterAttenuation = 0.36,
            bestSwellDegRange = 282..325,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "ראש הכרמל ושובר הנמל (274°–276°) מסננים דרומיות-מערביות והופכים ימי סערה לגל נקי ומסודר. סוואל WNW (285°+) נכנס ישירות עם קירות פתוחים!",
            mapX = 0.66f,
            mapY = 0.275f,
            camPortals = listOf(
                CamPortalLink("Surfo", VerifiedPortals.SURFO, "חפש: קריית ים / קריות"),
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: קזינו בת גלים / חוף הכרמל"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "חפש: בת גלים / מרידיאן")
            ),
            youtubeSearchQuery = "קריית חיים חוף גלישה live cam"
        ),
        SurfSpot(
            id = "kiryat_haim_south",
            nameHe = "קריית חיים דרום (נאות / דגניה)",
            subNameHe = "חוף 292° | הצללה חזקה 274°–276°",
            region = SurfRegion.HAIFA_BAY,
            lat = 32.8194,
            lon = 35.0522,
            beachFacingDeg = 292,
            offshoreDeg = 112,
            shelteredFromDegRange = 220..276,
            shelterAttenuation = 0.30,
            bestSwellDegRange = 285..325,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "הכי מוגן בקריות מפני סוואל SW ורוחות דרומיות. כשהים בכרמל מטר וחצי מכבסה, כאן תמצאו פיקים נקיים בגובה מותן-חזה. שווה בוקר מזרחי!",
            mapX = 0.655f,
            mapY = 0.30f,
            camPortals = listOf(
                CamPortalLink("Surfo", VerifiedPortals.SURFO, "חפש: קריית ים / מפרץ חיפה"),
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: קזינו בת גלים / חוף הכרמל"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "חפש: בת גלים / מרידיאן")
            ),
            youtubeSearchQuery = "קריית חיים דרום נאות חוף live cam"
        ),

        // === HAIFA CITY & CARMEL ===
        SurfSpot(
            id = "bat_galim",
            nameHe = "בת גלים (בקדור / הריף / קזינו)",
            subNameHe = "פוינט וריף אגדי בראש הכרמל",
            region = SurfRegion.CARMEL,
            lat = 32.8340,
            lon = 34.9742,
            beachFacingDeg = 330,
            offshoreDeg = 150,
            shelteredFromDegRange = 180..245,
            shelterAttenuation = 0.62,
            bestSwellDegRange = 275..335,
            breakType = BreakType.REEF,
            localTipHe = "הפוינט הכי איכותי בצפון — עובד קסם ברוח דרומית-מזרחית / דרומית שהורסת את כל שאר הארץ! כניסה זהירה מעל הריף בקזינו או בבקדור.",
            mapX = 0.56f,
            mapY = 0.285f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: קזינו בת גלים / הבקדור"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "חפש: בת גלים"),
                CamPortalLink("SeaNow", VerifiedPortals.SEANOW, "מצלמות בת גלים")
            ),
            youtubeSearchQuery = "בת גלים חיפה גלישה live cam"
        ),
        SurfSpot(
            id = "dado_carmel",
            nameHe = "דדו / חוף הכרמל (מרידיאן)",
            subNameHe = "שוברים ופיקים פתוחים לכל סוואל",
            region = SurfRegion.CARMEL,
            lat = 32.7962,
            lon = 34.9554,
            beachFacingDeg = 280,
            offshoreDeg = 100,
            shelteredFromDegRange = null,
            bestSwellDegRange = 255..305,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "חשוף לחלוטין למערב — תופס כל סוואל הכי מהר באזור חיפה. שובר מרידיאן מחזיק קיר יפה כשהרוח דרומית קלה.",
            mapX = 0.54f,
            mapY = 0.335f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: חוף הכרמל / מרידיאן"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "חפש: מרידיאן / זמיר"),
                CamPortalLink("WaveHub", VerifiedPortals.WAVEHUB, "מצלמות חיפה")
            ),
            youtubeSearchQuery = "חוף הכרמל דדו חיפה live cam"
        ),
        SurfSpot(
            id = "atlit",
            nameHe = "עתלית (מבצר / נווה ים)",
            subNameHe = "מפרץ טבעי מוגן ומבצר הצלבנים",
            region = SurfRegion.CARMEL,
            lat = 32.7052,
            lon = 34.9336,
            beachFacingDeg = 285,
            offshoreDeg = 105,
            shelteredFromDegRange = 190..235,
            shelterAttenuation = 0.65,
            bestSwellDegRange = 265..310,
            breakType = BreakType.POINT,
            localTipHe = "אווירת טבע אמיתית. שוניות הכורכר יוצרות פיקים נקיים וארוכים כשהסוואל מעל מטר ופריוד 7+ שניות.",
            mapX = 0.525f,
            mapY = 0.39f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: חוף הכרמל / דור"),
                CamPortalLink("SeaNow", VerifiedPortals.SEANOW, "אזור חוף הכרמל")
            ),
            youtubeSearchQuery = "עתלית נווה ים חוף live cam"
        ),
        SurfSpot(
            id = "dor_nahsholim",
            nameHe = "חוף דור / נחשולים",
            subNameHe = "איים, לגונות וריף חיצוני",
            region = SurfRegion.CARMEL,
            lat = 32.6114,
            lon = 34.9167,
            beachFacingDeg = 282,
            offshoreDeg = 102,
            shelteredFromDegRange = 210..250,
            shelterAttenuation = 0.58,
            bestSwellDegRange = 265..310,
            breakType = BreakType.REEF,
            localTipHe = "הלגונה מוגנת ומושלמת למתחילים/לונגבורד, והריף החיצוני מתעורר בסוואל חורפי רציני.",
            mapX = 0.51f,
            mapY = 0.44f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: דור / שדות ים"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "אזור חוף הכרמל")
            ),
            youtubeSearchQuery = "חוף דור נחשולים live cam"
        ),

        // === SHARON ===
        SurfSpot(
            id = "sdot_yam",
            nameHe = "שדות ים (קיסריה)",
            subNameHe = "מועדון שייט וריפים צפוניים",
            region = SurfRegion.SHARON,
            lat = 32.4930,
            lon = 34.8878,
            beachFacingDeg = 285,
            offshoreDeg = 105,
            shelteredFromDegRange = 195..230,
            shelterAttenuation = 0.72,
            bestSwellDegRange = 265..310,
            breakType = BreakType.REEF,
            localTipHe = "פיקים נקיים מאוד בסוואל צפון-מערבי, קצת רוח צפונית אחה\"צ? כאן זה גם ספוט על לקייט/ווינג.",
            mapX = 0.49f,
            mapY = 0.495f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: שדות ים / קיסריה"),
                CamPortalLink("WaveHub", VerifiedPortals.WAVEHUB, "מצלמות שדות ים")
            ),
            youtubeSearchQuery = "שדות ים קיסריה חוף live cam"
        ),
        SurfSpot(
            id = "beit_yanai",
            nameHe = "בית ינאי",
            subNameHe = "שפך נחל אלכסנדר וחוף פתוח",
            region = SurfRegion.SHARON,
            lat = 32.3820,
            lon = 34.8632,
            beachFacingDeg = 285,
            offshoreDeg = 105,
            shelteredFromDegRange = null,
            bestSwellDegRange = 260..310,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "חוף רחב עם המון פיקים אז תמיד יש איפה להתמקם לבד. שים לב לאיכות המים אחרי גשם חזק ליד הנחל.",
            mapX = 0.47f,
            mapY = 0.545f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: בית ינאי / קונטיקי"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "חפש: בית ינאי")
            ),
            youtubeSearchQuery = "בית ינאי חוף גלישה live cam"
        ),
        SurfSpot(
            id = "poleg_netanya",
            nameHe = "פולג / נתניה (קונטיקי / סירונית)",
            subNameHe = "חוף חזק עם שרטונים עמוקים",
            region = SurfRegion.SHARON,
            lat = 32.2756,
            lon = 34.8328,
            beachFacingDeg = 285,
            offshoreDeg = 105,
            shelteredFromDegRange = null,
            bestSwellDegRange = 260..308,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "גל עוצמתי ומהיר כשהשרטון יושב טוב. בקונטיקי יש שובר שמסדר את הכניסה, בפולג פיקים פתוחים לכל האורך.",
            mapX = 0.445f,
            mapY = 0.595f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: קונטיקי / פולג"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "חפש: נתניה / סירונית"),
                CamPortalLink("SeaNow", VerifiedPortals.SEANOW, "מצלמות נתניה")
            ),
            youtubeSearchQuery = "נתניה חוף פולג קונטיקי live cam"
        ),
        SurfSpot(
            id = "herzliya_zvulun",
            nameHe = "הרצליה (זבולון / דבוש / מרינה)",
            subNameHe = "הקלאסיקה של השרון",
            region = SurfRegion.SHARON,
            lat = 32.1695,
            lon = 34.7966,
            beachFacingDeg = 288,
            offshoreDeg = 108,
            shelteredFromDegRange = 195..235,
            shelterAttenuation = 0.74,
            bestSwellDegRange = 265..312,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "המרינה נותנת רייט מטורף בסוואל גדול ובדרומיות, זבולון ודבוש מספקים פיקים קונסיסטנטיים לכל הרמות.",
            mapX = 0.415f,
            mapY = 0.645f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: הרצליה מרינה / זבולון / דבוש"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "חפש: הרצליה"),
                CamPortalLink("WaveHub", VerifiedPortals.WAVEHUB, "מצלמות הרצליה")
            ),
            youtubeSearchQuery = "הרצליה מרינה חוף זבולון live cam"
        ),

        // === CENTER ===
        SurfSpot(
            id = "tlv_maaravi_tzuk",
            nameHe = "תל אביב (הצוק / מערבי)",
            subNameHe = "צפון ת\"א — ריפים ושרטונים פתוחים",
            region = SurfRegion.CENTER,
            lat = 32.1388,
            lon = 34.7892,
            beachFacingDeg = 288,
            offshoreDeg = 108,
            shelteredFromDegRange = null,
            bestSwellDegRange = 265..312,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "פחות צפוף מהילטון, אחלה קירות ארוכים בגובה חזה עם שחר מזרחי.",
            mapX = 0.405f,
            mapY = 0.678f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: תל ברוך / מערבי"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "חפש: הצוק / מערבי")
            ),
            youtubeSearchQuery = "תל אביב חוף הצוק מערבי live cam"
        ),
        SurfSpot(
            id = "tlv_hilton",
            nameHe = "תל אביב — הילטון (A / B)",
            subNameHe = "הריף האייקוני של תל אביב",
            region = SurfRegion.CENTER,
            lat = 32.0901,
            lon = 34.7690,
            beachFacingDeg = 290,
            offshoreDeg = 110,
            shelteredFromDegRange = 200..235,
            shelterAttenuation = 0.72,
            bestSwellDegRange = 265..315,
            breakType = BreakType.REEF,
            localTipHe = "הילטון A ללונגבורד וקרוזים חלקים, הילטון B (ליד המרינה) לפוש חריף ושורטבורד. שווה לכוון שעון ל-06:00 לפני העומס!",
            mapX = 0.39f,
            mapY = 0.715f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: הילטון תל אביב"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "חפש: הילטון"),
                CamPortalLink("SeaNow", VerifiedPortals.SEANOW, "מצלמת הילטון ת\"א")
            ),
            youtubeSearchQuery = "תל אביב חוף הילטון גלישה live cam"
        ),
        SurfSpot(
            id = "tlv_gordon",
            nameHe = "תל אביב — גורדון / פרישמן",
            subNameHe = "שוברים מסודרים וים נקי",
            region = SurfRegion.CENTER,
            lat = 32.0815,
            lon = 34.7668,
            beachFacingDeg = 288,
            offshoreDeg = 108,
            shelteredFromDegRange = 190..230,
            shelterAttenuation = 0.75,
            bestSwellDegRange = 265..310,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "שוברי הגלים חותכים זרמים ועושים סדר בימים מבולגנים. אידיאלי לסשן מהיר לפני עבודה.",
            mapX = 0.388f,
            mapY = 0.735f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: גורדון / פרישמן"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "חפש: גורדון / אביב")
            ),
            youtubeSearchQuery = "תל אביב חוף גורדון live cam"
        ),
        SurfSpot(
            id = "tlv_dolphinarium",
            nameHe = "תל אביב — הדולפינריום / אביב",
            subNameHe = "פיקים חזקים ואיזור גולשים וותיק",
            region = SurfRegion.CENTER,
            lat = 32.0674,
            lon = 34.7602,
            beachFacingDeg = 290,
            offshoreDeg = 110,
            shelteredFromDegRange = 195..230,
            shelterAttenuation = 0.72,
            bestSwellDegRange = 265..315,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "לפט מהיר ליד שובר המסגד ופיקים פתוחים בחוף אביב. בסוואל 8+ שניות קח בחשבון סגירות בשפל.",
            mapX = 0.382f,
            mapY = 0.758f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: דולפינריום / אביב"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "חפש: אביב / דולפינריום")
            ),
            youtubeSearchQuery = "תל אביב חוף אביב דולפינריום live cam"
        ),
        SurfSpot(
            id = "bat_yam",
            nameHe = "בת ים (טובגו / הסלע)",
            subNameHe = "ריפים ופיקים רדודים עם פוש",
            region = SurfRegion.CENTER,
            lat = 32.0196,
            lon = 34.7385,
            beachFacingDeg = 292,
            offshoreDeg = 112,
            shelteredFromDegRange = null,
            bestSwellDegRange = 270..315,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "טובגו תופס גל מעולה בסוואל צפון-מערבי, גל עם כתף חדה וכיפית לשורטבורד וטווין-פין.",
            mapX = 0.365f,
            mapY = 0.788f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: בת ים טובגו"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "חפש: בת ים")
            ),
            youtubeSearchQuery = "בת ים חוף טובגו הסלע live cam"
        ),
        SurfSpot(
            id = "rishon_lezion",
            nameHe = "ראשון לציון (4x4 / החוף השקט)",
            subNameHe = "חוף חולי רחב עם פיקים מפוזרים",
            region = SurfRegion.CENTER,
            lat = 31.9722,
            lon = 34.7218,
            beachFacingDeg = 294,
            offshoreDeg = 114,
            shelteredFromDegRange = null,
            bestSwellDegRange = 270..320,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "שרטונים משתנים — שווה להסתכל 5 דקות מהטיילת לפני שנכנסים כדי לזהות את הפיק הכי פתוח בלי סגירות.",
            mapX = 0.352f,
            mapY = 0.818f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: ראשון לציון"),
                CamPortalLink("WaveHub", VerifiedPortals.WAVEHUB, "מצלמות מרכז")
            ),
            youtubeSearchQuery = "ראשון לציון חוף גלישה live cam"
        ),
        SurfSpot(
            id = "palmachim",
            nameHe = "פלמחים",
            subNameHe = "חוף טבעי פראי וצוק כורכר",
            region = SurfRegion.CENTER,
            lat = 31.9296,
            lon = 34.6968,
            beachFacingDeg = 296,
            offshoreDeg = 116,
            shelteredFromDegRange = null,
            bestSwellDegRange = 275..325,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "אחד החופים הכי יפים בארץ. מים נקיים, זרמים חזקים בסוואל גדול — קיר חלומי בגאות-ביניים.",
            mapX = 0.335f,
            mapY = 0.845f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: פלמחים"),
                CamPortalLink("SeaNow", VerifiedPortals.SEANOW, "אזור פלמחים")
            ),
            youtubeSearchQuery = "חוף פלמחים גלישה live cam"
        ),

        // === SOUTH ===
        SurfSpot(
            id = "ashdod",
            nameHe = "אשדוד (הקשתות / גיל / מרינה)",
            subNameHe = "מעצמת הגלישה של הדרום",
            region = SurfRegion.SOUTH,
            lat = 31.7975,
            lon = 34.6305,
            beachFacingDeg = 300,
            offshoreDeg = 120,
            shelteredFromDegRange = 200..235,
            shelterAttenuation = 0.72,
            bestSwellDegRange = 275..328,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "חוף גיל והקשתות עובדים אש בסוואל צפון-מערבי — לרוב 20% יותר נקי וגדול מהמרכז כשיש מזרחית דרומית!",
            mapX = 0.285f,
            mapY = 0.885f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: אשדוד הקשתות / גיל"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "חפש: אשדוד"),
                CamPortalLink("WaveHub", VerifiedPortals.WAVEHUB, "מצלמות אשדוד")
            ),
            youtubeSearchQuery = "אשדוד חוף הקשתות גיל live cam"
        ),
        SurfSpot(
            id = "ashkelon",
            nameHe = "אשקלון (דלילה / מרינה)",
            subNameHe = "שוברים מסודרים וים ארוך",
            region = SurfRegion.SOUTH,
            lat = 31.6788,
            lon = 34.5515,
            beachFacingDeg = 305,
            offshoreDeg = 125,
            shelteredFromDegRange = 200..240,
            shelterAttenuation = 0.70,
            bestSwellDegRange = 280..335,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "דלילה והמרינה מחזיקות יופי סוואל WNW-NNW. דרומית-מזרחית כאן היא אופשור מושלם!",
            mapX = 0.23f,
            mapY = 0.922f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: אשקלון דלילה / מרינה"),
                CamPortalLink("BeachCam", VerifiedPortals.BEACHCAM, "חפש: אשקלון")
            ),
            youtubeSearchQuery = "אשקלון חוף דלילה מרינה live cam"
        ),
        SurfSpot(
            id = "zikim",
            nameHe = "זיקים",
            subNameHe = "חוף דרומי פתוח לסוואל צפון-מערבי",
            region = SurfRegion.SOUTH,
            lat = 31.6114,
            lon = 34.5022,
            beachFacingDeg = 308,
            offshoreDeg = 128,
            shelteredFromDegRange = null,
            bestSwellDegRange = 285..340,
            breakType = BreakType.BEACH_BREAK,
            localTipHe = "תופס זוויות צפון-מערביות הכי חזק בארץ. מומלץ לבדוק זמינות גישה לחוף לפני נסיעה.",
            mapX = 0.19f,
            mapY = 0.955f,
            camPortals = listOf(
                CamPortalLink("GoSurf", VerifiedPortals.GOSURF, "חפש: אשקלון / דרום"),
                CamPortalLink("SeaNow", VerifiedPortals.SEANOW, "אזור דרום")
            ),
            youtubeSearchQuery = "אשקלון זיקים חוף גלישה live cam"
        )
    )

    fun byId(id: String): SurfSpot = all.firstOrNull { it.id == id } ?: all.first { it.id == "kiryat_haim_north" }
}
