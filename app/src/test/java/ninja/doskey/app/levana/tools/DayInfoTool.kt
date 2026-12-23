package ninja.doskey.app.levana.tools

import android.app.Application
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The entry point of scripts/dayinfo (TASK-120), not a regular test: skipped unless the
 * `levana.dayinfo` Gradle property names a file of arguments, one per line. Writes the report
 * (or the error and usage) next to it as report.txt; on an error it also writes `failed`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DayInfoTool {

    @Test
    fun run() {
        val argsFile = System.getProperty("levana.dayinfo")?.takeIf { it.isNotBlank() }?.let(::File)
        assumeTrue("Run with scripts/dayinfo", argsFile != null)
        val out = File(argsFile!!.parentFile, "report.txt")
        val args = argsFile.readLines().filter { it.isNotEmpty() }
        out.writeText(
            try {
                val batch = args.indexOf("--batch")
                if (batch >= 0) {
                    require(batch + 1 < args.size) { "--batch needs a file" }
                    // Render options beside --batch apply to every line (TASK-127)
                    val defaults = renderArguments(args.filterIndexed { i, _ -> i != batch && i != batch + 1 })
                    dayInfoBatch(RuntimeEnvironment.getApplication(), File(args[batch + 1]).readLines(), defaults)
                } else {
                    dayInfoReport(RuntimeEnvironment.getApplication(), args)
                }
            } catch (e: IllegalArgumentException) {
                // scripts/dayinfo exits non-zero when this file exists (TASK-135)
                if (e.message != "help") File(argsFile.parentFile, "failed").writeText("${e.message}\n")
                (if (e.message == "help") "" else "dayinfo: ${e.message}\n\n") + DAYINFO_USAGE + "\n"
            }
        )
    }
}
