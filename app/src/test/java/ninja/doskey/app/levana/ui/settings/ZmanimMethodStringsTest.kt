package ninja.doskey.app.levana.ui.settings

import android.app.Application
import android.content.res.Configuration
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * TASK-133.2: the chooser's method names are the ones the enum carries for developer settings and
 * dayinfo, in both languages, and the rule lines name no source (owner).
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ZmanimMethodStringsTest {

    private fun resources(language: String) = RuntimeEnvironment.getApplication().let { app ->
        val config = Configuration(app.resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) }
        app.createConfigurationContext(config).resources
    }

    @Test
    fun namesMatchTheEnum() {
        val english = resources("en")
        val hebrew = resources("iw")
        for (method in ZmanimMethod.entries) {
            assertEquals(method.english, english.getString(method.nameRes))
            assertEquals(method.hebrew, hebrew.getString(method.nameRes))
        }
    }

    @Test
    fun rulesNameNoSource() {
        val sources = listOf("MyZmanim", "OU", "HaMefarsem", "Ezras Torah", "Itim", "Chabad.org", "Moreshet", "Maran",
            "המפרסם", "עזרת תורה", "עיתים", "מורשת")
        for (language in listOf("en", "iw")) {
            val res = resources(language)
            for (method in ZmanimMethod.entries) {
                val rule = res.getString(method.ruleRes)
                for (source in sources) assertFalse("$language $method: $rule", source in rule)
            }
        }
    }
}
