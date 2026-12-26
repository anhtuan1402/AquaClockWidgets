package com.aqua.clockwidgets

/** Original faces; IDs are stable and independent of localized labels. */
object StudioFaces {
    val groups = setOf(Collection.PRISM, Collection.SOFT, Collection.KINETIC, Collection.CIRCUIT, Collection.ATMOSPHERE, Collection.PETAL, Collection.JOURNAL)
    val gradients = mapOf("lens" to 0xff426b81L, "icefold" to 0xff495b84L, "afterglass" to 0xff4a3861L, "eclipse" to 0xff694450L, "aurora" to 0xff214d50L, "horizon" to 0xff496c89L, "apogee" to 0xff363b62L)
    val all = listOf(
        Face("lens", R.string.face_lens, Collection.PRISM, true, 0xff162d45, 0xfff2fbff, 0xff96daff, Font.SANS, bold = false, hand = Hand.NEEDLE, split = false),
        Face("icefold", R.string.face_icefold, Collection.PRISM, false, 0xff243b59, 0xfff3f9ff, 0xffb8dfff, Font.SANS, bold = false, hand = Hand.BATON, split = true),
        Face("afterglass", R.string.face_afterglass, Collection.PRISM, false, 0xff1d213a, 0xfff8f7ff, 0xffd0bcff, Font.SERIF, bold = false, hand = Hand.BATON, split = false),
        Face("pebble", R.string.face_pebble, Collection.SOFT, true, 0xfff0e7de, 0xff3c3434, 0xff914f43, Font.SANS, bold = false, hand = Hand.BATON, split = false),
        Face("porcelain", R.string.face_porcelain, Collection.SOFT, true, 0xffe8ece8, 0xff233a34, 0xff356f66, Font.SANS, bold = false, hand = Hand.SWORD, split = false),
        Face("pillowy", R.string.face_pillowy, Collection.SOFT, false, 0xffd6e3fc, 0xff223454, 0xff3456a2, Font.SANS, bold = true, hand = Hand.BATON, split = true),
        Face("sundial", R.string.face_sundial, Collection.KINETIC, true, 0xfffbe7a6, 0xff342d26, 0xff975317, Font.SANS, bold = true, hand = Hand.SWORD, split = false),
        Face("squircle", R.string.face_squircle, Collection.KINETIC, true, 0xffdfd0f4, 0xff38234b, 0xff744b9d, Font.SANS, bold = true, hand = Hand.BATON, split = false),
        Face("confetti", R.string.face_confetti, Collection.KINETIC, false, 0xffddf0db, 0xff1d432c, 0xff2e6950, Font.SANS, bold = true, hand = Hand.BATON, split = true),
        Face("pinboard", R.string.face_pinboard, Collection.CIRCUIT, true, 0xff1b2024, 0xfff2f4ee, 0xffff805d, Font.MONO, bold = false, hand = Hand.BATON, split = false),
        Face("terminal", R.string.face_terminal, Collection.CIRCUIT, false, 0xff16191b, 0xffe9f1e8, 0xff8af3b3, Font.MONO, bold = true, hand = Hand.BATON, split = true),
        Face("punchcard", R.string.face_punchcard, Collection.CIRCUIT, false, 0xffefede4, 0xff222925, 0xffa34b36, Font.MONO, bold = true, hand = Hand.BATON, split = false),
        Face("eclipse", R.string.face_eclipse, Collection.ATMOSPHERE, true, 0xff211b35, 0xfff6e6f5, 0xfff3b67c, Font.SANS, bold = false, hand = Hand.NEEDLE, split = false),
        Face("horizon", R.string.face_horizon, Collection.ATMOSPHERE, false, 0xff19354c, 0xffe9faff, 0xff9fdfe4, Font.SANS, bold = true, hand = Hand.BATON, split = true),
        Face("aurora", R.string.face_aurora, Collection.ATMOSPHERE, false, 0xff242a4e, 0xfff7f2ff, 0xffc7f0db, Font.SANS, bold = false, hand = Hand.BATON, split = false),
        Face("lotus", R.string.face_lotus, Collection.PETAL, true, 0xfff4dde6, 0xff5a3449, 0xffa04d75, Font.SERIF, bold = false, hand = Hand.NEEDLE, split = false),
        Face("crescent", R.string.face_crescent, Collection.PETAL, true, 0xffddeae3, 0xff264338, 0xff3e7665, Font.SANS, bold = false, hand = Hand.SWORD, split = false),
        Face("bloom", R.string.face_bloom, Collection.PETAL, false, 0xfff5d9c6, 0xff513629, 0xff9a4d42, Font.SERIF, bold = true, hand = Hand.BATON, split = true),
        Face("folio2", R.string.face_folio2, Collection.JOURNAL, false, 0xfff2e8d3, 0xff302a20, 0xff885020, Font.SERIF, bold = true, hand = Hand.BATON, split = true),
        Face("medallion", R.string.face_medallion, Collection.JOURNAL, true, 0xff3c2d29, 0xfffff1ce, 0xffeac079, Font.SERIF, bold = false, hand = Hand.SWORD, split = false),
        Face("baseline", R.string.face_baseline, Collection.JOURNAL, false, 0xfff4f3eb, 0xff222d34, 0xff2a6279, Font.SANS, bold = true, hand = Hand.BATON, split = true),
        Face("tessera", R.string.face_tessera, Collection.KINETIC, true, 0xff163d3d, 0xffe8fff4, 0xff92e2bc, Font.SANS, bold = false, hand = Hand.BATON, split = false),
        Face("apogee", R.string.face_apogee, Collection.ATMOSPHERE, true, 0xff172137, 0xffe4ecff, 0xffa9bfff, Font.SANS, bold = false, hand = Hand.NEEDLE, split = false),
        Face("marquee", R.string.face_marquee, Collection.CIRCUIT, false, 0xff30231d, 0xffffeadb, 0xffffc06c, Font.MONO, bold = true, hand = Hand.BATON, split = true),
    )
}
