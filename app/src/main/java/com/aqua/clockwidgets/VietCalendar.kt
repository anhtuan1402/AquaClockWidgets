package com.aqua.clockwidgets

import java.time.LocalDate
import java.time.ZoneOffset

data class MoonDate(val year: Int, val month: Int, val day: Int, val leap: Boolean,
                    val length: Int, val full: Int) {
    fun short(vi: Boolean) = "$day/$month" + if (leap) (if (vi) " nhuận" else " leap") else ""
    fun traditional() = "Giêng Hai Ba Tư Năm Sáu Bảy Tám Chín Mười Một Chạp".split(' ')[month-1]
    val yearName get() = VietCalendar.cycle(year + 6, year + 8)
    val monthName get() = VietCalendar.cycle(year * 12 + month + 3, month + 1)
    fun zodiac(vi: Boolean) = (if (vi) "Chuột Trâu Hổ Mèo Rồng Rắn Ngựa Dê Khỉ Gà Chó Lợn"
        else "Rat Buffalo Tiger Cat Dragon Snake Horse Goat Monkey Rooster Dog Pig").split(' ')[(year+8)%12]
}

object VietCalendar {
    val zone: ZoneOffset = ZoneOffset.ofHours(7)
    private val stems = "Giáp Ất Bính Đinh Mậu Kỷ Canh Tân Nhâm Quý".split(' ')
    private val branches = "Tý Sửu Dần Mão Thìn Tỵ Ngọ Mùi Thân Dậu Tuất Hợi".split(' ')
    private val solar = "Tiểu hàn|Đại hàn|Lập xuân|Vũ thủy|Kinh trập|Xuân phân|Thanh minh|Cốc vũ|Lập hạ|Tiểu mãn|Mang chủng|Hạ chí|Tiểu thử|Đại thử|Lập thu|Xử thử|Bạch lộ|Thu phân|Hàn lộ|Sương giáng|Lập đông|Tiểu tuyết|Đại tuyết|Đông chí".split('|')
    private val festivals = mapOf(101 to "Tết Nguyên Đán", 115 to "Rằm tháng Giêng",
        303 to "Tết Hàn Thực", 310 to "Giỗ Tổ Hùng Vương", 505 to "Tết Đoan Ngọ",
        715 to "Vu Lan", 815 to "Tết Trung Thu", 1223 to "Ông Công Ông Táo")
    fun cycle(a: Int, b: Int) = stems[Math.floorMod(a,10)] + " " + branches[Math.floorMod(b,12)]
    fun dayName(date: LocalDate): String {
        val jdn = date.toEpochDay().toInt()+2440588
        return cycle(jdn+9,jdn+1)
    }

    private val starts = IntArray(MOONS.length)
    private val months = ArrayList<MoonDate>()
    init {
        var start = FIRST_MOON
        var y = 1898
        var m = 10
        for ((index,code) in MOONS.withIndex()) {
            val bits = CODE.indexOf(code)
            val leap = bits >= 32
            if (!leap && ++m > 12) { m = 1; y++ }
            val length = 29 + (bits shr 4 and 1)
            starts[index] = start
            months.add(MoonDate(y,m,1,leap,length,10+(bits and 15)))
            start += length
        }
    }
    private fun index(date: LocalDate): Int {
        val i = starts.binarySearch(date.toEpochDay().toInt())
        return if (i >= 0) i else -i-2
    }
    fun lunar(date: LocalDate): MoonDate {
        require(date.year in 1899..2101)
        val i = index(date)
        return months[i].copy(day = date.toEpochDay().toInt()-starts[i]+1)
    }
    fun gregorian(year: Int, month: Int, day: Int, leap: Boolean = false): LocalDate? {
        val i = months.indexOfFirst { it.year == year && it.month == month && it.leap == leap }
        if (i < 0 || day !in 1..months[i].length) return null
        return LocalDate.ofEpochDay(starts[i].toLong()+day-1)
    }
    fun term(date: LocalDate): String {
        val idx = (date.year-1897)*24 + (date.monthValue-1)*2
        val step = when {
            date.dayOfMonth >= CODE.indexOf(TERMS[idx+1]) -> 1
            date.dayOfMonth >= CODE.indexOf(TERMS[idx]) -> 0
            else -> -1
        }
        return solar[Math.floorMod(idx+step,24)]
    }
    fun holiday(date: LocalDate, civil: Boolean = true, vi: Boolean = true): String? {
        val l = lunar(date)
        if (l.month == 12 && l.day == l.length && lunar(date.plusDays(1)).month == 1) return "Giao thừa"
        if (!l.leap) festivals[l.month*100+l.day]?.let { return it }
        if (!civil) return null
        return when (date.monthValue*100+date.dayOfMonth) {
            101 -> if (vi) "Tết Dương lịch" else "New Year"
            430 -> if (vi) "Ngày thống nhất" else "Reunification Day"
            501 -> if (vi) "Quốc tế Lao động" else "Labour Day"
            902 -> if (vi) "Quốc khánh" else "National Day"
            else -> null
        }
    }
    fun next(date: LocalDate, full: Boolean = false, tet: Boolean = false): LocalDate {
        for (i in index(date)..months.lastIndex) {
            val l = months[i]
            if (tet && (l.month != 1 || l.leap)) continue
            val candidate = LocalDate.ofEpochDay(starts[i].toLong() + if (full) l.full-1 else 0)
            if (!candidate.isBefore(date)) return candidate
        }
        error("Outside calendar")
    }
}
