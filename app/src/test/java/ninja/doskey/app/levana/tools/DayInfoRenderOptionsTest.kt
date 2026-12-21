package ninja.doskey.app.levana.tools

import java.io.File
import java.time.LocalTime
import ninja.doskey.app.levana.screenshots.FoldableSize
import ninja.doskey.app.levana.screenshots.ScreenshotTest.Variant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** scripts/dayinfo --render's options and jobs (TASK-127); the rendering itself is DayInfoRender. */
class DayInfoRenderOptionsTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun renderOptionsAreSplitOffTheDayinfoArguments() {
        val (rest, render) = splitRenderOptions(
            listOf("2026-12-25", "--render", "month,daysheet", "--city", "Jerusalem", "--out", "/tmp/x", "--theme", "dark",
                "--size", "tablet", "--font-scale", "1.5", "--time", "19:30", "--render-only", "--brief")
        )
        assertEquals(listOf("2026-12-25", "--city", "Jerusalem", "--brief"), rest)
        render!!
        assertEquals(listOf(RenderScreen.MONTH, RenderScreen.DAYSHEET), render.screens)
        assertEquals("/tmp/x", render.outDir)
        assertTrue(render.dark && render.renderOnly)
        assertEquals("w800dp-h1280dp-port-mdpi-keyshidden-nonav", render.qualifiers)
        assertEquals("tablet", render.sizeTag)
        assertEquals(1.5f, render.fontScale)
        assertEquals(LocalTime.of(19, 30), render.time)
    }

    @Test
    fun withoutRenderNothingIsRendered() {
        assertNull(splitRenderOptions(listOf("2026-12-25", "--city", "Jerusalem")).second)
        assertEquals(RenderScreen.entries, splitRenderOptions(listOf("--render", "all")).second!!.screens)
    }

    @Test
    fun sizes() {
        fun size(s: String) = splitRenderOptions(listOf("--render", "month", "--size", s)).second!!
        assertNull(size("phone").qualifiers)
        assertEquals(FoldableSize.FOLD8_COVER.qualifiers, size("fold8_cover").qualifiers)
        assertEquals("w933dp-h704dp-land-mdpi-keyshidden-nonav", size("933x704").qualifiers)
        assertEquals("foldable", size("foldable").sizeTag)
    }

    @Test
    fun badValuesAreRefused() {
        listOf(
            listOf("--render", "weather"), listOf("--render"), listOf("--render", "month", "--theme", "sepia"),
            listOf("--render", "month", "--size", "huge"), listOf("--render", "month", "--time", "noon"),
        ).forEach { args -> assertThrows(args.toString(), IllegalArgumentException::class.java) { splitRenderOptions(args) } }
    }

    @Test
    fun renderArgumentsBesideBatchAreKeptWithTheirValues() {
        assertEquals(
            listOf("--render", "all", "--out", "out", "--render-only"),
            renderArguments(listOf("2026-12-25", "--render", "all", "--city", "out", "--out", "out", "--israel", "--render-only"))
        )
    }

    @Test
    fun aRangeRendersEachDay() {
        assertEquals(0, renderDayCount(listOf("2026-12-25", "--render", "month")))
        assertEquals(2, renderDayCount(listOf("2026-12-25", "--israel", "2026-12-27", "--city", "2026-01-01")))
        assertEquals(0, renderDayCount(listOf("--city", "Jerusalem")))
    }

    @Test
    fun jobsComeFromTheArgumentsFile() {
        assertEquals(emptyList<RenderJob>(), renderJobs(null))
        val args = tmp.newFile("args.txt").apply { writeText("2026-12-25\n2026-12-26\n--lang\nhe\n--render\nmonth\n") }
        val jobs = renderJobs(args)
        assertEquals(listOf(0L, 1L), jobs.map { it.dayOffset })
        assertTrue(jobs.all { it.variant == Variant.HE_LIGHT && it.line == null })

        tmp.newFile("report.txt").writeText("2026-12-25 --city Jerusalem\n")
        assertEquals(emptyList<RenderJob>(), renderJobs(File(tmp.root, "report.txt")))
    }

    @Test
    fun batchLinesTakeTheCommandLinesRenderOptions() {
        val batch = tmp.newFile("batch.txt").apply {
            writeText("# comment\n2026-12-25 --city \"Tel Aviv\"\n2026-12-25 --theme dark\n")
        }
        val args = tmp.newFile("args.txt").apply { writeText("--batch\n${batch.path}\n--render\nzmanim\n") }
        val jobs = renderJobs(args)
        assertEquals(listOf(1, 2), jobs.map { it.line })
        assertEquals(listOf("--render", "zmanim", "2026-12-25", "--city", "Tel Aviv"), jobs[0].args)
        assertEquals(listOf(Variant.EN_LIGHT, Variant.EN_DARK), jobs.map { it.variant })
    }
}
