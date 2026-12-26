package com.aqua.clockwidgets

/** These styles use the same native clocks in Explore, the editor and the launcher. */
object DigitalDrop {
    val all = listOf(
        Face("dew", R.string.face_dew, Collection.LIQUID, false, 0xff112b42, 0xfff5fcff, 0xffdcf7ff, bold = true),
        Face("surge", R.string.face_surge, Collection.LIQUID, false, 0xff092449, 0xfff2fcff, 0xffaaf5f1),
        Face("twinpool", R.string.face_twinpool, Collection.LIQUID, false, 0xff231737, 0xfffffbff, 0xffffd6eb, bold = true, split = true),
        Face("cascade", R.string.face_cascade, Collection.LIQUID, false, 0xff102639, 0xfffbffff, 0xffb7f6e3, bold = true, split = true),
        Face("puff", R.string.face_puff, Collection.ROUND, false, 0xfff3ecdf, 0xff2f241f, 0xff934129, bold = true),
        Face("duet", R.string.face_duet, Collection.ROUND, false, 0xff191a20, 0xfffcf8ed, 0xffb6abff, bold = true, split = true),
        Face("almond", R.string.face_almond, Collection.ROUND, false, 0xffe1effc, 0xff142944, 0xff214b88, bold = true),
        Face("daybreak", R.string.face_daybreak, Collection.ROUND, false, 0xff2d1428, 0xfffff4e3, 0xffffb788, split = true),
    )
    val glass = all.filter { it.group == Collection.LIQUID }
    val round = all.filter { it.group == Collection.ROUND }
    val featured = listOf("surge", "puff", "dew", "duet", "twinpool", "almond", "cascade", "daybreak")
        .map { id -> all.first { it.id == id } }

    fun defaults(base: Config): Config {
        val c = base.copy(padding = 6, tracking = -3, scale = 125, radius = 36, period = false)
        return when (c.face) {
            "dew" -> c.copy(surface = SurfaceMode.CLEAR, radius = 48, date = false, weekday = false)
            "surge" -> c.copy(surface = SurfaceMode.GRADIENT, end = 0xff075961.toInt())
            "twinpool" -> c.copy(surface = SurfaceMode.GRADIENT, end = 0xff573865.toInt(),
                date = false, weekday = false, radius = 30)
            "cascade" -> c.copy(surface = SurfaceMode.GRADIENT, end = 0xff21534f.toInt(), radius = 44)
            "puff" -> c.copy(radius = 80, scale = 136)
            "duet" -> c.copy(radius = 42, date = false, weekday = false, scale = 138)
            "almond" -> c.copy(radius = 28)
            "daybreak" -> c.copy(surface = SurfaceMode.GRADIENT, end = 0xff683334.toInt(), radius = 32)
            else -> base
        }
    }
}

val Face.isGlass get() = group == Collection.LIQUID
val Face.isDrop get() = isGlass || group == Collection.ROUND
