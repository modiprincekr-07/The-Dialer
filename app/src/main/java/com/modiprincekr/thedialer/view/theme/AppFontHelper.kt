package com.modiprincekr.thedialer.view.theme

import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.modiprincekr.thedialer.R
import java.io.File

object AppFontConstants {
    const val FONT_ID_SYSTEM = "system"
    const val FONT_ID_PLAYWRITE = "playwrite_us_modern"
    const val FONT_ID_COMFORTAA = "comfortaa"
    const val FONT_ID_PATRICK_HAND = "patrick_hand"
    const val FONT_ID_GOCHI_HAND = "gochi_hand"
    const val FONT_ID_ADVENT_PRO = "advent_pro"
    const val FONT_ID_RIGHTEOUS = "righteous"
    const val FONT_ID_SILKSCREEN = "silkscreen"
    const val FONT_ID_DOT_GOTHIC_16 = "dot_gothic_16"
    const val FONT_ID_FREDOKA = "fredoka"
    const val FONT_ID_SNIGLET = "sniglet"
    const val FONT_ID_ALDRICH = "aldrich"
    const val FONT_ID_BRUNO_ACE_SC = "bruno_ace_sc"
    const val FONT_ID_RUSSO_ONE = "russo_one"
    const val FONT_ID_SARPANCH = "sarpanch"
    const val FONT_ID_NOVA_SQUARE = "nova_square"
    const val FONT_ID_TURRET_ROAD = "turret_road"
    const val FONT_ID_MEDIEVAL_SHARP = "medieval_sharp"
    const val FONT_ID_PIRATA_ONE = "pirata_one"
    const val FONT_ID_EATER = "eater"
    const val FONT_ID_AUDIOWIDE = "audiowide"
    const val FONT_ID_BLACK_OPS_ONE = "black_ops_one"
    const val FONT_ID_GRENZE_GOTISCH = "grenze_gotisch"

    val OFL_1_1_LICENSE_TEXT = """
SIL OPEN FONT LICENSE Version 1.1 - 26 February 2007

PREAMBLE
The goals of the Open Font License (OFL) are to stimulate worldwide development of collaborative font projects, to support the font creation efforts of academic and linguistic communities, and to provide a free and open framework in which fonts may be shared and improved in partnership with others.

The OFL allows the licensed fonts to be used, studied, modified and redistributed freely as long as they are not sold by themselves. The fonts, including any derivative works, can be bundled, embedded, redistributed and/or sold with any software provided that any reserved names are not used by derivative works. The fonts and derivatives, however, cannot be released under any other type of license. The requirement for fonts to remain under this license does not apply to any document created using the fonts or their derivatives.

DEFINITIONS
"Font Software" refers to the set of files released by the Copyright Holder(s) under this license and clearly marked as such. This may include source files, build scripts and documentation.

"Reserved Font Name" refers to any names specified as such after the copyright statement(s).

"Original Version" refers to the collection of Font Software components as distributed by the Copyright Holder(s).

"Modified Version" refers to any derivative made by adding to, deleting, or substituting -- in part or in whole -- any of the components of the Original Version, by changing formats or by porting the Font Software to a new environment.

"Author" refers to any designer, engineer, programmer, technical writer or other person who contributed to the Font Software.

PERMISSION & CONDITIONS
Permission is hereby granted, free of charge, to any person obtaining a copy of the Font Software, to use, study, copy, merge, embed, modify, redistribute, and sell modified and unmodified copies of the Font Software, subject to the following conditions:

1) Neither the Font Software nor any of its individual components, in Original or Modified Versions, may be sold by itself.

2) Original or Modified Versions of the Font Software may be bundled, redistributed and/or sold with any software, provided that each copy contains the above copyright notice and this license. These can be included either as stand-alone text files, human-readable headers or in the appropriate machine-readable metadata fields within text or binary files as long as those fields can be easily viewed by the user.

3) No Modified Version of the Font Software may use the Reserved Font Name(s) unless explicit written permission is granted by the corresponding Copyright Holder. This restriction only applies to the primary font name as presented to the users.

4) The name(s) of the Copyright Holder(s) or the Author(s) of the Font Software shall not be used to promote, endorse or advertise any Modified Version, except to acknowledge the contribution(s) of the Copyright Holder(s) and the Author(s) or with their explicit written permission.

5) The Font Software, modified or unmodified, in part or in whole, must be distributed entirely under this license, and must not be distributed under any other license. The requirement for fonts to remain under this license does not apply to any document created using the Font Software.

TERMINATION
This license becomes null and void if any of the above conditions are not met.

DISCLAIMER
THE FONT SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO ANY WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT OF COPYRIGHT, PATENT, TRADEMARK, OR OTHER RIGHT. IN NO EVENT SHALL THE COPYRIGHT HOLDER BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, INCLUDING ANY GENERAL, SPECIAL, INDIRECT, INCIDENTAL, OR CONSEQUENTIAL DAMAGES, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF THE USE OR INABILITY TO USE THE FONT SOFTWARE OR FROM OTHER DEALINGS IN THE FONT SOFTWARE.
""".trimIndent()
}

val PlaywriteUsModernFontFamily = FontFamily(
    Font(R.font.playwrite_us_modern_thin, FontWeight.Thin),
    Font(R.font.playwrite_us_modern_extralight, FontWeight.ExtraLight),
    Font(R.font.playwrite_us_modern_light, FontWeight.Light),
    Font(R.font.playwrite_us_modern_regular, FontWeight.Normal),
    Font(R.font.playwrite_us_modern_regular, FontWeight.Medium),
    Font(R.font.playwrite_us_modern_regular, FontWeight.SemiBold),
    Font(R.font.playwrite_us_modern_regular, FontWeight.Bold)
)

val ComfortaaFontFamily = FontFamily(
    Font(R.font.comfortaa_light, FontWeight.Light),
    Font(R.font.comfortaa_regular, FontWeight.Normal),
    Font(R.font.comfortaa_medium, FontWeight.Medium),
    Font(R.font.comfortaa_semibold, FontWeight.SemiBold),
    Font(R.font.comfortaa_bold, FontWeight.Bold)
)

val PatrickHandFontFamily = FontFamily(
    Font(R.font.patrick_hand_regular, FontWeight.Normal)
)

val GochiHandFontFamily = FontFamily(
    Font(R.font.gochi_hand_regular, FontWeight.Normal)
)

val AdventProFontFamily = FontFamily(
    Font(R.font.advent_pro_thin, FontWeight.Thin),
    Font(R.font.advent_pro_extralight, FontWeight.ExtraLight),
    Font(R.font.advent_pro_light, FontWeight.Light),
    Font(R.font.advent_pro_regular, FontWeight.Normal),
    Font(R.font.advent_pro_medium, FontWeight.Medium),
    Font(R.font.advent_pro_semibold, FontWeight.SemiBold),
    Font(R.font.advent_pro_bold, FontWeight.Bold),
    Font(R.font.advent_pro_extrabold, FontWeight.ExtraBold),
    Font(R.font.advent_pro_black, FontWeight.Black)
)

val RighteousFontFamily = FontFamily(
    Font(R.font.righteous, FontWeight.Normal)
)

val SilkscreenFontFamily = FontFamily(
    Font(R.font.silkscreen, FontWeight.Normal)
)

val DotGothic16FontFamily = FontFamily(
    Font(R.font.dot_gothic_16, FontWeight.Normal)
)

val FredokaFontFamily = FontFamily(
    Font(R.font.fredoka, FontWeight.Light),
    Font(R.font.fredoka, FontWeight.Normal),
    Font(R.font.fredoka, FontWeight.Medium),
    Font(R.font.fredoka, FontWeight.SemiBold),
    Font(R.font.fredoka, FontWeight.Bold)
)

val SnigletFontFamily = FontFamily(
    Font(R.font.sniglet, FontWeight.Normal)
)

val AldrichFontFamily = FontFamily(
    Font(R.font.aldrich, FontWeight.Normal)
)

val BrunoAceScFontFamily = FontFamily(
    Font(R.font.bruno_ace_sc, FontWeight.Normal)
)

val RussoOneFontFamily = FontFamily(
    Font(R.font.russo_one, FontWeight.Normal)
)

val SarpanchFontFamily = FontFamily(
    Font(R.font.sarpanch, FontWeight.Normal)
)

val NovaSquareFontFamily = FontFamily(
    Font(R.font.nova_square, FontWeight.Normal)
)

val TurretRoadFontFamily = FontFamily(
    Font(R.font.turret_road, FontWeight.Normal)
)

val MedievalSharpFontFamily = FontFamily(
    Font(R.font.medieval_sharp, FontWeight.Normal)
)

val PirataOneFontFamily = FontFamily(
    Font(R.font.pirata_one, FontWeight.Normal)
)

val EaterFontFamily = FontFamily(
    Font(R.font.eater, FontWeight.Normal)
)

val AudiowideFontFamily = FontFamily(
    Font(R.font.audiowide, FontWeight.Normal)
)

val BlackOpsOneFontFamily = FontFamily(
    Font(R.font.black_ops_one, FontWeight.Normal)
)

val GrenzeGotischFontFamily = FontFamily(
    Font(R.font.grenze_gotisch, FontWeight.Thin),
    Font(R.font.grenze_gotisch, FontWeight.ExtraLight),
    Font(R.font.grenze_gotisch, FontWeight.Light),
    Font(R.font.grenze_gotisch, FontWeight.Normal),
    Font(R.font.grenze_gotisch, FontWeight.Medium),
    Font(R.font.grenze_gotisch, FontWeight.SemiBold),
    Font(R.font.grenze_gotisch, FontWeight.Bold),
    Font(R.font.grenze_gotisch, FontWeight.ExtraBold),
    Font(R.font.grenze_gotisch, FontWeight.Black)
)

data class AppFontItem(
    val id: String,
    val name: String,
    val styleTag: String,
    val designer: String,
    val about: String,
    val upstreamUrl: String,
    val copyrightNotice: String,
    val licenseName: String,
    val licenseText: String,
    val fontFamily: FontFamily
)

val BuiltInAppFonts: List<AppFontItem> = listOf(
    AppFontItem(
        id = AppFontConstants.FONT_ID_SYSTEM,
        name = "System (Default)",
        styleTag = "Default Android Typeface",
        designer = "Google / Device Manufacturer",
        about = "The default typography provided by the Android OS (such as Roboto or Google Sans, matching your system settings and device theme).",
        upstreamUrl = "https://source.android.com",
        copyrightNotice = "Android Open Source Project / Device System",
        licenseName = "Apache License 2.0 / System Default",
        licenseText = "Standard Android open source system typeface provided by your operating system.",
        fontFamily = FontFamily.Default
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_PLAYWRITE,
        name = "Playwrite USA Modern",
        styleTag = "Elegant Cursive Script",
        designer = "TypeTogether, Veronika Burian, José Scaglione",
        about = """
In the absence of a unified national approach, elementary education in the United States is supported by several private companies that espouse different approaches to teaching handwriting. According to American handwriting expert Kate Gladstone, it is difficult to confidently determine which handwriting models are most commonly taught in the country, but among the most widespread are Zaner-Bloser and D’Nealian, both following a traditional style, and Handwriting Without Tears. Two other programs featuring modern cursive models — Getty-Dubay and Barchowsky Fluent Hand — are rapidly gaining interest as writing models not only for children but also for adults seeking to improve their handwriting.

Playwrite USA Modern is a variable font with a weight range from Thin (100) to Regular (400), and supports over 150 Latin-based languages. It has a single-weight sibling with Guides, Playwrite US Modern Guides, designed to harmonize seamlessly with this main font while providing a visual aid for primary school children.

To contribute, see github.com/TypeTogether/Playwrite.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Playwrite+US+Modern",
        copyrightNotice = "Copyright 2023 The Playwrite Project Authors (https://github.com/TypeTogether/Playwrite)",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = PlaywriteUsModernFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_COMFORTAA,
        name = "Comfortaa",
        styleTag = "Rounded Geometric Sans",
        designer = "Johan Aakerlund",
        about = """
Comfortaa is a rounded geometric sans-serif type design intended for large sizes. It is absolutely free, both for personal and commercial use.

If you like it please visit my DeviantArt page and fav it (but obviously only if you like it.) You are also more than welcome to comment about anything you want (I'm open to critique). I obviously would love to see how my font is being used, so feel free to comment with a link to your work, or send me a message.

I hope you will enjoy using my font!
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Comfortaa",
        copyrightNotice = "Copyright 2011 The Comfortaa Project Authors (https://github.com/alexeiva/comfortaa), with Reserved Font Name \"Comfortaa\".",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = ComfortaaFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_PATRICK_HAND,
        name = "Patrick Hand",
        styleTag = "Warm Handwriting Script",
        designer = "Patrick Wagesreiter",
        about = """
Patrick Hand is a font based on the designer's own handwriting. It is developed to bring an impressive and useful handwriting effect to your texts.

It has all the basic latin characters as well as most of the latin extended ones. It also includes some fancy glyphs like heavy quotation marks and the floral heart! Ligatures, small caps and old style numbers are available as OpenType features in the downloaded version of this font.
Updated with support for more European languages and Vietnamese, and a Small Caps sister family.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Patrick+Hand",
        copyrightNotice = "Copyright (c) 2010-2012 Patrick Wagesreiter (mail@patrickwagesreiter.at)",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = PatrickHandFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_GOCHI_HAND,
        name = "Gochi Hand",
        styleTag = "Spontaneous Casual Script",
        designer = "HT Fonts, Juan Pablo del Peral",
        about = """
Gochi Hand is a typographic interpretation of the handwriting of a teenager. The style is fresh, not like the letters made by a calligrapher, but those of an ordinary person. The text line is spontaneous but solid and consistent, expressive and works well on screen, even in small sizes. The glyphs were carefully designed with a good curve quality that makes it able to look good when printed too.

Designed by Juan Pablo del Peral for HT Fonts. To contribute, see github.com/huertatipografica/gochi-hand.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Gochi+Hand",
        copyrightNotice = "Copyright (c) 2011, Juan Pablo del Peral (juandelperal@htfonts.com), with Reserved Font Names \"Gochi\" and \"Gochi Hand\"",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = GochiHandFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_ADVENT_PRO,
        name = "Advent Pro",
        styleTag = "Modern Sans-Serif Variable",
        designer = "VivaRado",
        about = """
Advent Pro is a modern font designed for web and print. Advent Pro utilizes some of the universal characteristics of the sans-serif genre with modern characteristics to give an edge to your typography.

The family was upgraded to a variable font with additional Italic styles in December 2022. The spacing and kerning was improved, which could lead to a slightly different text line length than the previous version.

To contribute, see github.com/googlefonts/Advent.
        """.trimIndent(),
        upstreamUrl = "https://github.com/googlefonts/Advent",
        copyrightNotice = "Copyright 2018 The Advent Pro Project Authors (https://github.com/googlefonts/Advent)",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = AdventProFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_RIGHTEOUS,
        name = "Righteous",
        styleTag = "Geometric Display Sans",
        designer = "Astigmatic",
        about = """
Righteous was initially inspired by the all-capitals letterforms from the deco posters of Hungarian artist Robert Berény for Modiano. Grid-based and geometric in execution, the letterforms are highly readable across a wide range of point sizes, with a full lowercase for flexible display and UI use.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Righteous",
        copyrightNotice = "Copyright (c) 2011 by Brian J. Bonislawsky DBA Astigmatic (AOETI) (astigma@astigmatic.com), with Reserved Font Name \"Righteous\"",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = RighteousFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_SILKSCREEN,
        name = "Silkscreen",
        styleTag = "Pixel Bitmap Display",
        designer = "Jason Kottke",
        about = """
Silkscreen is a pixel typeface originally designed for rendering crisp type at small sizes, featuring a chunky, retro-computing look that also works boldly at larger sizes. Designed by Jason Kottke and expanded by the Silkscreen Project Authors.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Silkscreen",
        copyrightNotice = "Copyright 2001 The Silkscreen Project Authors (https://github.com/googlefonts/silkscreen)",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = SilkscreenFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_DOT_GOTHIC_16,
        name = "DotGothic16",
        styleTag = "Pixel Gothic Bitmap",
        designer = "Fontworks Inc.",
        about = """
DotGothic16 is based on the classic 16x16 Gothic bitmap font that recreates the feel of pixel fonts from classic video games, mobile phones, and vintage computer displays with high readability.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/DotGothic16",
        copyrightNotice = "Copyright 2020 The DotGothic16 Project Authors (https://github.com/fontworks-fonts/DotGothic16/)",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = DotGothic16FontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_FREDOKA,
        name = "Fredoka",
        styleTag = "Rounded Variable Display",
        designer = "Milena Brandao",
        about = """
Fredoka is a friendly, rounded display typeface ideal for approachable UI headlines and labels. Designed initially by Milena Brandão and expanded into a variable font with width and weight axes.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Fredoka",
        copyrightNotice = "Copyright 2016 The Fredoka Project Authors (https://github.com/hafontia/Fredoka-One)",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = FredokaFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_SNIGLET,
        name = "Sniglet",
        styleTag = "Rounded Soft Display",
        designer = "Haley Fiege",
        about = """
Sniglet is a soft, rounded display typeface created by Haley Fiege and expanded by Brenda Gallo and Pablo Impallari with a full Regular weight, kerning, and extended glyph support.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Sniglet",
        copyrightNotice = "Copyright (c) 2008, Haley Fiege (haley@kingdomofawesome.com), Copyright (c) 2012, Brenda Gallo, Copyright (c) 2013, Pablo Impallari, with no Reserved Font Name.",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = SnigletFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_ALDRICH,
        name = "Aldrich",
        styleTag = "Techno Geometric Sans",
        designer = "MADType",
        about = """
Aldrich is a rounded yet squarely proportioned techno sans typeface reminiscent of early 20th-century industrial gothic styles, combining a solid stance with confident mono-weight strokes.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Aldrich",
        copyrightNotice = "Copyright (c) Matthew Desmond, 2011. All rights reserved.",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = AldrichFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_BRUNO_ACE_SC,
        name = "Bruno Ace SC",
        styleTag = "Futuristic Small Caps",
        designer = "Astigmatic",
        about = """
Bruno Ace SC draws inspiration from modern automotive emblems. This futuristic small-caps geometric sans features a wide stance and tall x-height for strong visual impact.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Bruno+Ace+SC",
        copyrightNotice = "Copyright 2023 The Bruno Ace Project Authors (https://github.com/googlefonts/Bruno-ace)",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = BrunoAceScFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_RUSSO_ONE,
        name = "Russo One",
        styleTag = "Bold Geometric Display",
        designer = "Jovanny Lemonad",
        about = """
Russo One is a bold, geometric display typeface designed by Jovanny Lemonad for headlines and logotypes, combining simple, sturdy construction with clean modern appeal across Latin and Cyrillic scripts.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Russo+One",
        copyrightNotice = "Copyright (c) 2011-2012, Jovanny Lemonad (lemonad@jovanny.ru), with Reserved Font Name \"Russo\"",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = RussoOneFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_SARPANCH,
        name = "Sarpanch",
        styleTag = "Angular Devanagari & Latin Display",
        designer = "Indian Type Foundry",
        about = """
Sarpanch is an open-source display typeface supporting Devanagari and Latin scripts with wide, squared geometric proportions and angular details tailored for headlines and crisp on-screen legibility.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Sarpanch",
        copyrightNotice = "Copyright (c) 2014 Indian Type Foundry (info@indiantypefoundry.com)",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = SarpanchFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_NOVA_SQUARE,
        name = "Nova Square",
        styleTag = "Squared Geometric Display",
        designer = "Wojciech Kalinowski",
        about = """
Nova Square is part of Wojciech Kalinowski's Nova series, originating from carved stone inscriptions adapted into a distinctive squared geometric display typeface with clean digital curves.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Nova+Square",
        copyrightNotice = "Copyright (c) 2011, wmk69 (wmk69@o2.pl) with Reserved Font Names 'NovaSquare' and 'Nova Square'.",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = NovaSquareFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_TURRET_ROAD,
        name = "Turret Road",
        styleTag = "Mecha Sci-Fi Display",
        designer = "Dale Harris",
        about = """
Turret Road is a mecha and sci-fi geometric sans typeface featuring low contrast, a tall x-height, technical cutouts, and expressive angular geometry.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Turret+Road",
        copyrightNotice = "Copyright 2018 The Turret Road Project Authors (https://github.com/noponies/turret-road)",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = TurretRoadFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_MEDIEVAL_SHARP,
        name = "MedievalSharp",
        styleTag = "Gothic Calligraphic Display",
        designer = "Wojciech Kalinowski",
        about = """
MedievalSharp was created by Wojciech Kalinowski around architectural stone inscriptions, blending sharp gothic letterforms with crisp calligraphic display flair.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/MedievalSharp",
        copyrightNotice = "Copyright (c) 2011, Wojciech 'wmk69' Kalinowski (wmk69@o2.pl)",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = MedievalSharpFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_PIRATA_ONE,
        name = "Pirata One",
        styleTag = "Blackletter Display",
        designer = "Rodrigo Fuenzalida",
        about = """
Pirata One is a simplified and display-optimized gothic textura blackletter font designed by Rodrigo Fuenzalida and Nicolas Massi for sharp readability on modern screens.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Pirata+One",
        copyrightNotice = "Copyright (c) 2012, Rodrigo Fuenzalida (hello@rfuenzalida.com), Nicolas Massi, with Reserved Font Name 'Pirata'",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = PirataOneFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_EATER,
        name = "Eater",
        styleTag = "Distressed Horror Display",
        designer = "Typomondo",
        about = """
Eater is an expressive, distressed horror display typeface by Vernon Adams (Typomondo) featuring jagged silhouettes and rough organic edges.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Eater",
        copyrightNotice = "Copyright (c) 2011, Vernon Adams DBA Typomondo (vern@newtypography.co.uk), with Reserved Font Name \"Eater\"",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = EaterFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_AUDIOWIDE,
        name = "Audiowide",
        styleTag = "Techno Wide Display",
        designer = "Astigmatic",
        about = """
Audiowide is a technology-styled display sans composed of soft-corner tubular forms, balancing wide techno-futuristic personality with clean legibility.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Audiowide",
        copyrightNotice = "Copyright (c) 2012 by Brian J. Bonislawsky DBA Astigmatic (AOETI) (astigma@astigmatic.com), with Reserved Font Name \"Audiowide\"",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = AudiowideFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_BLACK_OPS_ONE,
        name = "Black Ops One",
        styleTag = "Military Stencil Display",
        designer = "James Grieshaber",
        about = """
Black Ops One is a low-contrast, semi-geometric typeface inspired by bold military stencil lettering, engineered for punchy high-impact headings and numerals.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Black+Ops+One",
        copyrightNotice = "Copyright 2022 The PinyonScript Project Authors (https://github.com/SorkinType/Black-Ops)",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = BlackOpsOneFontFamily
    ),
    AppFontItem(
        id = AppFontConstants.FONT_ID_GRENZE_GOTISCH,
        name = "Grenze Gotisch",
        styleTag = "Modern Blackletter Variable",
        designer = "Omnibus-Type",
        about = """
Grenze Gotisch is a dramatic blackletter variable family built on Grenze by Omnibus-Type, blending classic blackletter heritage with variable weight flexibility from Thin to Black.
        """.trimIndent(),
        upstreamUrl = "https://fonts.google.com/specimen/Grenze+Gotisch",
        copyrightNotice = "Copyright 2020 The Grenze Gotisch Project Authors (https://github.com/Omnibus-Type/Grenze-Gotisch)",
        licenseName = "SIL Open Font License, Version 1.1",
        licenseText = AppFontConstants.OFL_1_1_LICENSE_TEXT,
        fontFamily = GrenzeGotischFontFamily
    )
)

object AppFontHelper {
    private val builtInById: Map<String, AppFontItem> by lazy {
        BuiltInAppFonts.associateBy { it.id }
    }

    fun resolveFontFamily(fontKeyOrPath: String?): FontFamily {
        if (fontKeyOrPath.isNullOrEmpty() || fontKeyOrPath == AppFontConstants.FONT_ID_SYSTEM) {
            return FontFamily.Default
        }
        builtInById[fontKeyOrPath]?.let { return it.fontFamily }
        val file = File(fontKeyOrPath)
        if (file.exists()) {
            return try {
                FontFamily(Typeface.createFromFile(file))
            } catch (_: Exception) {
                FontFamily.Default
            }
        }
        return FontFamily.Default
    }

    fun getFontDisplayName(fontKeyOrPath: String?): String {
        if (fontKeyOrPath.isNullOrEmpty() || fontKeyOrPath == AppFontConstants.FONT_ID_SYSTEM) {
            return "System (Default)"
        }
        builtInById[fontKeyOrPath]?.let { return it.name }
        val file = File(fontKeyOrPath)
        return if (file.exists()) {
            "Custom (${file.name})"
        } else {
            "System (Default)"
        }
    }
}
