package com.moxietech.family_tree.state

import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.GedcomDateDto
import com.moxietech.family_tree.api.LifeEventDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.format.IsoDate
import com.moxietech.family_tree.format.IsoDates
import com.moxietech.family_tree.person
import com.moxietech.family_tree.placeholder
import com.moxietech.family_tree.union
import kotlin.test.Test
import kotlin.test.assertEquals

/** FT-162: which occasions the calendar has, and on which days. */
class AnniversariesTest {

    private val viewer = Viewer(TreeDto(TREE_ID, "Romero", "owner", 0), AccountDto("member", "m@example.com", "Member", "en"))
    private val people = listOf(person("ana"), person("luis"), person("eva", living = true), placeholder("hidden"))
    private var next = 0

    private fun life(person: String, type: String, date: String?) = LifeEventDto("e${next++}", person, type, date?.let(::dated))
    private fun dated(date: String) = GedcomDateDto(date, null, null)
    private fun marriage(id: String, a: String, b: String?, start: String?, end: String? = null, reason: String? = null, type: String = "MARRIED") =
        union(id, a, b, type = type).copy(startDate = start?.let(::dated), endDate = end?.let(::dated), endReason = reason)

    private fun day(iso: String): Long = (IsoDates.parse(iso) as IsoDate.Point).let { IsoDates.epochDay(it.year, it.month!!, it.day!!)!! }

    private fun of(events: List<LifeEventDto> = emptyList(), unions: List<UnionDto> = emptyList()) =
        Anniversaries.of(TreeGraphDto(TREE_ID, people, unions, events), viewer)

    private fun Anniversaries.shown(iso: String) = on(day(iso)).map { "${it.occasion} ${it.personIds.joinToString("+")} ${it.date.iso}" }

    @Test
    fun birthdaysAndDeathsOfTheLivingAndTheDeceasedComeBackEveryYear() {
        val all = of(listOf(life("ana", "BIRTH", "1901-03-12"), life("ana", "DEATH", "1980-03-12"), life("eva", "BIRTH", "1990-03-12")))
        assertEquals(listOf("BIRTHDAY ana 1901-03-12", "BIRTHDAY eva 1990-03-12", "DEATH ana 1980-03-12"), all.shown("2027-03-12"))
        assertEquals(emptyList(), all.shown("2027-03-13"))
        // Nothing is remembered before it happened; its own day counts.
        assertEquals(listOf("BIRTHDAY ana 1901-03-12", "DEATH ana 1980-03-12"), all.shown("1980-03-12"))
        assertEquals(emptyList(), all.shown("1900-03-12"))
    }

    @Test
    fun onlyExactDatesCount() {
        for (date in listOf(null, "1901", "1901-03", "1901-03-12~", "[..1901-03-12]", "[1901-03-12..]", "[1901-03-12..1901-03-14]", "1901-03-12/1901-03-14", "nonsense")) {
            val all = of(listOf(life("ana", "BIRTH", date)), listOf(marriage("U", "ana", "luis", date)))
            assertEquals(emptyList(), (day("2027-01-01")..day("2027-12-31")).flatMap(all::on), "$date")
        }
    }

    @Test
    fun matchingRecordsCountOnceAndAConflictLeavesOutOnlyThatOccasion() {
        val death = life("ana", "DEATH", "1980-06-01")
        fun births(vararg dates: String) = of(dates.map { life("ana", "BIRTH", it) } + death)
        assertEquals(listOf("BIRTHDAY ana 1901-03-12"), births("1901-03-12", "1901-03-12").shown("2027-03-12"))
        // A less exact record that allows the date agrees with it.
        assertEquals(listOf("BIRTHDAY ana 1901-03-12"), births("1901-03-12", "1901", "1902~", "[..1905]").shown("2027-03-12"))
        for (other in listOf("1901-03-13", "1950", "[1902..]")) {
            val all = births("1901-03-12", other)
            assertEquals(emptyList(), all.shown("2027-03-12"), other)
            assertEquals(emptyList(), all.shown("2027-03-13"), other)
            assertEquals(listOf("DEATH ana 1980-06-01"), all.shown("2027-06-01"), other)
        }
    }

    @Test
    fun onlyOngoingMarriagesCountEachOnItsOwn() {
        fun wedding(vararg unions: UnionDto) = of(unions = unions.toList()).shown("2027-05-20")
        val ours = marriage("U", "ana", "luis", "1950-05-20")
        assertEquals(listOf("WEDDING ana+luis 1950-05-20"), wedding(ours))
        assertEquals(emptyList(), wedding(ours.copy(endDate = dated("1960"))))
        assertEquals(emptyList(), wedding(ours.copy(endReason = "DIVORCE")))
        assertEquals(emptyList(), wedding(ours.copy(type = "DIVORCED")))
        assertEquals(emptyList(), wedding(ours.copy(type = "PARTNERS")))
        assertEquals(emptyList(), wedding(ours.copy(type = "UNKNOWN")))
        assertEquals(emptyList(), wedding(marriage("U", "ana", null, "1950-05-20")))
        // An ended marriage, then a current one: with someone else, or with each other again.
        assertEquals(listOf("WEDDING ana+eva 1970-05-20"), wedding(ours.copy(endReason = "DEATH"), marriage("V", "ana", "eva", "1970-05-20")))
        assertEquals(listOf("WEDDING ana+luis 1970-05-20"), wedding(ours.copy(endReason = "DIVORCE"), marriage("V", "ana", "luis", "1970-05-20")))
    }

    @Test
    fun aMarriageRecordedTwiceCountsOnceAndNotIfItsDatesOrEndingDisagree() {
        val ours = marriage("U", "ana", "luis", "1950-05-20")
        val again = marriage("V", "luis", "ana", "1950-05-20")
        fun shown(vararg unions: UnionDto) = of(unions = unions.toList()).let { it.shown("2027-05-20") + it.shown("2027-05-21") }
        assertEquals(listOf("WEDDING ana+luis 1950-05-20"), shown(ours, again))
        assertEquals(listOf("WEDDING ana+luis 1950-05-20"), shown(ours, again.copy(startDate = null)))
        assertEquals(emptyList(), shown(ours, again.copy(startDate = dated("1950-05-21"))))
        assertEquals(emptyList(), shown(ours, again.copy(endReason = "DIVORCE")))
    }

    @Test
    fun hiddenPeopleAndMarriagesWithThemAreLeftOutWhateverWasReceived() {
        val all = of(
            listOf(life("hidden", "BIRTH", "1990-05-20"), life("hidden", "DEATH", "1991-05-20")),
            listOf(marriage("U", "ana", "hidden", "1950-05-20"), marriage("V", "luis", "gone", "1950-05-20")),
        )
        assertEquals(emptyList(), all.shown("2027-05-20"))
    }

    @Test
    fun february29IsShownOnMarchFirstInCommonYearsOnly() {
        val all = of(listOf(life("eva", "BIRTH", "1990-03-01")), listOf(marriage("U", "ana", "luis", "1952-02-29")))
        assertEquals(emptyList(), all.shown("2027-02-28"))
        assertEquals(listOf("WEDDING ana+luis 1952-02-29", "BIRTHDAY eva 1990-03-01"), all.shown("2027-03-01"))
        assertEquals(listOf("WEDDING ana+luis 1952-02-29"), all.shown("2028-02-29"))
        assertEquals(listOf("BIRTHDAY eva 1990-03-01"), all.shown("2028-03-01"))
        // A century that isn't a leap year.
        assertEquals(2, all.shown("2100-03-01").size)
    }

    @Test
    fun weeksStartOnTheRegionsDayAcrossMonthsAndYears() {
        val newYearsEve = day("2026-12-31")
        assertEquals(4, CalendarDays.weekday(newYearsEve))
        fun week(first: Int) = CalendarDays.week(newYearsEve, first).map { IsoDates.dayAt(it).iso }
        assertEquals("2026-12-28" to "2027-01-03", week(1).let { it.first() to it.last() })
        assertEquals("2026-12-27" to "2027-01-02", week(7).let { it.first() to it.last() })
        assertEquals("2026-12-26" to "2027-01-01", week(6).let { it.first() to it.last() })
        // The first and last day of a week belong to it.
        for (first in 1..7) for (day in newYearsEve..newYearsEve + 6) {
            val week = CalendarDays.week(day, first)
            assertEquals(first, CalendarDays.weekday(week.first()))
            assertEquals(true, day in week)
            assertEquals(7, week.size)
        }
        // Before 1970, too.
        assertEquals(7, CalendarDays.weekday(day("1969-07-20")))
    }

    @Test
    fun monthsHaveAllTheirDaysAndSteppingKeepsTheDayWhereItCan() {
        assertEquals(listOf(28, 29, 31), listOf("2027-02-10", "2028-02-10", "2026-12-31").map { CalendarDays.month(day(it)).size })
        fun step(from: String, months: Int) = IsoDates.dayAt(CalendarDays.plusMonths(day(from), months)).iso
        assertEquals("2027-01-31", step("2026-12-31", 1))
        assertEquals("2027-02-28", step("2027-01-31", 1))
        assertEquals("2026-12-15", step("2027-01-15", -1))
    }
}
