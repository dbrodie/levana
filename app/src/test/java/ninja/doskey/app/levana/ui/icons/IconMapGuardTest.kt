package ninja.doskey.app.levana.ui.icons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Every icon is drawn through [LevanaIcons] (TASK-57.37): no Kotlin file under `ui/` or
 * `widget/` other than the icon map names a Material icon (`Icons.*`, or imports one) or an
 * icon drawable (`R.drawable.ic_*`). There are no exceptions; generic action icons (back,
 * menu, more) are in the map too. Add any new icon to [LevanaIcons] by what it means.
 */
class IconMapGuardTest {

    private val sourceRoot = File("src/main/java/ninja/doskey/app/levana")
    private val iconMap = File(sourceRoot, "ui/icons/LevanaIcons.kt")

    private val forbidden = listOf(
        Regex("""(?<![\w.])Icons\."""),
        Regex("""import\s+androidx\.compose\.material\.icons\."""),
        Regex("""R\.drawable\.ic_"""),
    )

    @Test
    fun screensAndWidgetsUseOnlyTheIconMap() {
        assertTrue("icon map not found at ${iconMap.absolutePath}", iconMap.isFile)
        val files = listOf("ui", "widget").flatMap { dir ->
            File(sourceRoot, dir).walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        }
        assertTrue("no sources scanned", files.size > 10)
        val violations = files.filter { it.canonicalFile != iconMap.canonicalFile }.flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                if (forbidden.any { it.containsMatchIn(line) }) {
                    "${file.relativeTo(sourceRoot)}:${index + 1}: ${line.trim()}"
                } else {
                    null
                }
            }
        }
        assertEquals(
            "Use LevanaIcons (ui/icons/LevanaIcons.kt) instead of Icons.* or R.drawable.ic_*:\n" +
                violations.joinToString("\n"),
            emptyList<String>(),
            violations,
        )
    }

    @Test
    fun theGuardCatchesADirectReference() {
        val samples = listOf(
            "Icon(Icons.Outlined.WbTwilight, null)",
            "import androidx.compose.material.icons.outlined.NoFood",
            "painterResource(R.drawable.ic_candle)",
        )
        samples.forEach { sample -> assertTrue(sample, forbidden.any { it.containsMatchIn(sample) }) }
        assertTrue(forbidden.none { it.containsMatchIn("Icon(LevanaIcons.Havdalah, null)") })
    }
}
