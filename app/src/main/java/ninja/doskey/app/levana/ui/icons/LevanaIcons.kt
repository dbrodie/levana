package ninja.doskey.app.levana.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.CalendarViewMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CalendarViewMonth
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.GpsNotFixed
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationDisabled
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NoFood
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stars
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.Holiday as HolidayModel
import ninja.doskey.app.levana.domain.model.HolidayCategory

/**
 * Every icon the app draws (TASK-57.37), named by what it means. Screens and widgets use only
 * these names, never `Icons.*` or `R.drawable.ic_*` (enforced by `IconMapGuardTest`), so the
 * same thing always gets the same icon and changing one is a single edit here. Observance and
 * holiday kinds map to icons only through [observance]. Content icons are Outlined; the
 * drawer's are [Selectable] (Outlined, Filled when selected, per M3). `specs/FIGMA.md` mirrors
 * this file in its "Icon map" table.
 */
object LevanaIcons {

    // ── Observances; kinds map to these only through [observance] ─────────────────────────────────────────────

    /** Candle lighting: the Material Symbols candle (TASK-57.4.10), not in material-icons-extended. */
    val CandleLighting: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.ic_candle)

    /** Havdalah, and nothing else (TASK-57.4.10). */
    val Havdalah = Icons.Outlined.LocalFireDepartment
    val Shabbat = Icons.AutoMirrored.Outlined.MenuBook
    /** The day sheet's "Tonight of …" preview, distinct from Havdalah and Rosh Chodesh. */
    val Tonight = Icons.Outlined.DarkMode
    val RoshChodesh = Icons.Outlined.NightsStay
    /** Every holiday that isn't a fast, Rosh Chodesh or a modern Israeli day, Chanukah included. */
    val Holiday = Icons.Outlined.Celebration
    val Fast = Icons.Outlined.NoFood
    val Omer = Icons.Outlined.Stars
    val ModernIsraeliHoliday = Icons.Outlined.Flag

    /** The one mapping from an observance kind to its icon. */
    @Composable
    fun observance(kind: ObservanceKind): ImageVector = when (kind) {
        ObservanceKind.CANDLE_LIGHTING -> CandleLighting
        ObservanceKind.HAVDALAH -> Havdalah
        ObservanceKind.SHABBAT -> Shabbat
        ObservanceKind.TONIGHT -> Tonight
        ObservanceKind.ROSH_CHODESH -> RoshChodesh
        ObservanceKind.HOLIDAY -> Holiday
        ObservanceKind.FAST -> Fast
        ObservanceKind.OMER -> Omer
        ObservanceKind.MODERN_ISRAELI_HOLIDAY -> ModernIsraeliHoliday
    }

    /** [observance] of a holiday's kind ([ObservanceKind.of]). */
    @Composable
    fun observance(holiday: HolidayModel): ImageVector = observance(ObservanceKind.of(holiday))

    // ── Events and people ──────────────────────────────────────────────────────────────────

    /** Yahrzeit rules in Settings and the walkthrough's sample yahrzeit; kept as is pending the Settings-icons task. */
    val Yahrzeit = Icons.Outlined.WbTwilight
    val Anniversary = Icons.Outlined.FavoriteBorder
    val Birthday = Icons.Outlined.Cake
    /** A contact: picking a contact, a birthday badge. */
    val Contact = Icons.Outlined.Person
    /** A contact without a photo, as a large placeholder. */
    val ContactAvatar = Icons.Filled.Person
    /** Personal events: the notification setting. The drawer has [MyEvents]. */
    val PersonalEvents = Icons.Outlined.Event
    val ShowInCalendar = Icons.Outlined.CalendarMonth
    val Reminder = Icons.Outlined.Notifications

    // ── Settings, About, walkthrough ───────────────────────────────────────────────────────

    val Location = Icons.Outlined.LocationOn
    val DeviceLocation = Icons.Outlined.GpsFixed
    val DeviceLocationNoFix = Icons.Outlined.GpsNotFixed
    val DeviceLocationDenied = Icons.Outlined.LocationDisabled
    val LocationPermission = Icons.Outlined.MyLocation
    val DeviceCalendars = Icons.Outlined.CalendarMonth
    val ContactsPermission = Icons.Outlined.Contacts
    val NotificationsPermission = Icons.Outlined.NotificationsActive
    val HalachicTimes = Icons.Outlined.Schedule
    val IsraelDiaspora = Icons.Outlined.Public
    /** The modern-Israeli-holidays setting: the same flag as the holidays themselves. */
    val ModernIsraeliHolidays = ModernIsraeliHoliday
    /** The holiday notification setting: the same icon as the holidays themselves. */
    val HolidayNotifications = Holiday
    /** The fast notification setting. */
    val FastNotifications = Fast
    /** The Omer notification setting. */
    val OmerNotifications = Omer
    val Language = Icons.Outlined.Language
    val Theme = Icons.Outlined.DarkMode
    val DynamicColor = Icons.Outlined.Wallpaper
    val HolidayTheming = Icons.Outlined.Palette
    val About = Icons.Outlined.Info
    val Note = Icons.Outlined.Info
    val CheckForUpdates = Icons.Outlined.SystemUpdate
    val Walkthrough = Icons.Outlined.AutoStories
    val Privacy = Icons.Outlined.PrivacyTip
    val Licenses = Icons.Outlined.Description
    val CityData = Icons.Outlined.Public
    val DateOverride = Icons.Outlined.CalendarMonth
    val ResetWalkthrough = Icons.Outlined.RestartAlt
    val TestCrash = Icons.Outlined.BugReport
    /** The Developer settings row (debug builds and after unlocking). */
    val DeveloperSettings = Icons.Outlined.Person
    val ReadOnly = Icons.Outlined.Lock
    val PermissionGranted = Icons.Filled.CheckCircle
    val Checked = Icons.Filled.CheckBox
    val Unchecked = Icons.Filled.CheckBoxOutlineBlank
    val QuickSettingsTile = Icons.Outlined.CalendarMonth

    // ── Actions and navigation ─────────────────────────────────────────────────────────────

    val Back = Icons.AutoMirrored.Filled.ArrowBack
    val Menu = Icons.Filled.Menu
    val MoreOptions = Icons.Filled.MoreVert
    val Search = Icons.Filled.Search
    val Add = Icons.Filled.Add
    val Remove = Icons.Filled.Remove
    val Clear = Icons.Filled.Close
    val Delete = Icons.Outlined.Delete
    val Selected = Icons.Filled.Check
    /** A row that opens another screen. */
    val OpenDetail = Icons.AutoMirrored.Outlined.ArrowForwardIos
    val Previous = Icons.AutoMirrored.Filled.KeyboardArrowLeft
    val Next = Icons.AutoMirrored.Filled.KeyboardArrowRight
    val Expand = Icons.Filled.ExpandMore
    val Collapse = Icons.Filled.ExpandLess
    val DropDown = Icons.Filled.ArrowDropDown
    val DropUp = Icons.Filled.ArrowDropUp
    /** The date picker's switch to typing the date. */
    val TypeDate = Icons.Filled.Edit
    /** The date picker's switch back to the calendar. */
    val PickFromCalendar = Icons.Outlined.CalendarToday
    /** A field that opens the date picker. */
    val PickDate = Icons.Outlined.EditCalendar
    /** The Today action's outline (Figma building block "icon/today (day number)"): a box with two rings; the day number is drawn over it. */
    val TodayOutline: ImageVector = ImageVector.Builder(
        name = "TodayOutline", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(
            "M5 4H19A2 2 0 0 1 21 6V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V6A2 2 0 0 1 5 4Z" +
                "M5 8V19H19V8Z M7 2H9V5H7Z M15 2H17V5H15Z"
        ),
        pathFillType = PathFillType.EvenOdd,
        fill = SolidColor(Color.Black),
    ).build()

    // ── Drawer: Outlined, Filled when selected (M3) ────────────────────────────────────────

    /** A drawer icon: [outlined] normally, [filled] for the selected destination. */
    class Selectable(private val outlined: ImageVector, private val filled: ImageVector) {
        fun of(selected: Boolean): ImageVector = if (selected) filled else outlined
    }

    val Month = Selectable(Icons.Outlined.CalendarViewMonth, Icons.Filled.CalendarViewMonth)
    val Agenda = Selectable(Icons.Outlined.ViewAgenda, Icons.Filled.ViewAgenda)
    val MyEvents = Selectable(Icons.Outlined.Event, Icons.Filled.Event)
    val Settings = Selectable(Icons.Outlined.Settings, Icons.Filled.Settings)
    val City = Selectable(Icons.Outlined.LocationOn, Icons.Filled.LocationOn)
    val CurrentLocationCity = Selectable(Icons.Outlined.GpsFixed, Icons.Filled.GpsFixed)
    /** The drawer's active-city badge: the selected city, so Filled. */
    val ActiveCity = Icons.Filled.LocationOn
    val ManageCities = Icons.Outlined.Edit
}

/** What a holiday, Shabbat or zman entry is, for its icon ([LevanaIcons.observance]). */
enum class ObservanceKind {
    CANDLE_LIGHTING, HAVDALAH, SHABBAT, TONIGHT, ROSH_CHODESH, HOLIDAY, FAST, OMER, MODERN_ISRAELI_HOLIDAY;

    companion object {
        /** A holiday's kind: Rosh Chodesh, a fast, a modern Israeli day, or any other holiday. */
        fun of(holiday: HolidayModel): ObservanceKind = of(holiday.name, holiday.category)

        /** The kind of a holiday by its English [name] (as `HolidayMapper` names it) and [category]. */
        fun of(name: String?, category: HolidayCategory): ObservanceKind = when {
            name == ROSH_CHODESH_NAME -> ROSH_CHODESH
            category == HolidayCategory.FAST || name == TAANIT_BECHOROT_NAME -> FAST
            category == HolidayCategory.MODERN_ISRAELI -> MODERN_ISRAELI_HOLIDAY
            else -> HOLIDAY
        }

        private const val ROSH_CHODESH_NAME = "Rosh Chodesh"
        /** Ta'anit Bechorot is MINOR (no fast notice or times) but still a fast to look at. */
        private const val TAANIT_BECHOROT_NAME = "Ta'anit Bechorot"
    }
}
