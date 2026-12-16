package ninja.doskey.app.levana.ui.datepicker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.HebrewDateMatcher
import ninja.doskey.app.levana.domain.model.HebrewDateText
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.ui.calendar.CalendarHeaderFormatter
import java.util.Locale

/**
 * Typed input (TASK-57.13, Material 3's input mode): Day, Month and Year in Hebrew-led
 * mode, or one date field in the locale's pattern in Gregorian-led mode. A problem shows
 * under the fields once the field looks finished or on Done; OK waits for a valid date.
 */
@Composable
internal fun DateInputFields(
    state: DatePickerState,
    input: DateInputState,
    locale: Locale,
    onIntent: (DatePickerIntent) -> Unit,
    onConfirm: () -> Unit
) {
    val hebrewUi = CalendarHeaderFormatter.isHebrew(locale)
    val error = input.error?.takeIf { input.showError }
    val message = error?.let { errorMessage(it, hebrewUi, input.format.pattern) }
    val done = KeyboardActions(onDone = {
        onIntent(DatePickerIntent.CommitInput)
        if (DatePickerReducer.canConfirm(state)) onConfirm()
    })
    val commit = { onIntent(DatePickerIntent.CommitInput) }

    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 16.dp)) {
        if (state.leading == LeadingCalendar.HEBREW) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InputField(
                    value = input.day,
                    label = stringResource(R.string.date_picker_input_day),
                    errorMessage = message.takeIf { error?.field == InputField.DAY },
                    keyboard = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                    actions = KeyboardActions.Default,
                    onCommit = commit,
                    modifier = Modifier.width(60.dp).testTag(DAY_TAG)
                ) { onIntent(DatePickerIntent.EditDay(it)) }
                MonthField(state, input, hebrewUi, Modifier.weight(1f)) { onIntent(DatePickerIntent.EditMonth(it)) }
                InputField(
                    value = input.year,
                    label = stringResource(R.string.date_picker_input_year),
                    errorMessage = message.takeIf { error?.field == InputField.YEAR },
                    keyboard = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                    actions = done,
                    onCommit = commit,
                    modifier = Modifier.width(92.dp).testTag(YEAR_TAG)
                ) { onIntent(DatePickerIntent.EditYear(it)) }
            }
        } else {
            InputField(
                value = input.digits,
                label = stringResource(R.string.date_picker_input_date),
                errorMessage = message,
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                actions = done,
                onCommit = commit,
                placeholder = input.format.pattern,
                visualTransformation = DateDelimiterTransformation(input.format),
                modifier = Modifier.fillMaxWidth().testTag(DATE_TAG)
            ) { onIntent(DatePickerIntent.EditDigits(it)) }
        }
        val hint = if (state.leading == LeadingCalendar.HEBREW) stringResource(R.string.date_picker_input_hebrew_hint) else input.format.pattern
        Text(
            message ?: hint,
            style = MaterialTheme.typography.bodySmall,
            color = if (message != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            // Read out as soon as a problem appears or changes
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, top = 4.dp)
                .semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
}

@Composable
private fun InputField(
    value: String,
    label: String,
    errorMessage: String?,
    keyboard: KeyboardOptions,
    actions: KeyboardActions,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onValueChange: (String) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = true,
        isError = errorMessage != null,
        keyboardOptions = keyboard,
        keyboardActions = actions,
        visualTransformation = visualTransformation,
        modifier = modifier
            .onFocusChanged {
                // Leaving a field shows any problem with what was typed
                if (focused && !it.isFocused) onCommit()
                focused = it.isFocused
            }
            .semantics { if (errorMessage != null) error(errorMessage) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthField(
    state: DatePickerState,
    input: DateInputState,
    hebrewUi: Boolean,
    modifier: Modifier,
    onPick: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val months = DatePickerReducer.inputMonths(state)
    val leap = months.contains(JewishDate.ADAR_II)
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier) {
        OutlinedTextField(
            value = monthName(input.jewishMonth, leap, hebrewUi),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(stringResource(R.string.date_picker_input_month)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).testTag(MONTH_TAG)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            months.forEach { month ->
                DropdownMenuItem(
                    text = { Text(monthName(month, leap, hebrewUi)) },
                    onClick = {
                        onPick(month)
                        expanded = false
                    }
                )
            }
        }
    }
}

/** A month in the UI language: transliterated in English, Hebrew letters in Hebrew. */
private fun monthName(jewishMonth: Int, leap: Boolean, hebrewUi: Boolean): String =
    if (hebrewUi) HebrewMonth.hebrewName(jewishMonth, leap) else HebrewMonth.englishName(jewishMonth, leap)

@Composable
private fun errorMessage(error: DateInputError, hebrewUi: Boolean, pattern: String): String = when (error) {
    DateInputError.YearFormat -> stringResource(R.string.date_picker_error_year_format)
    DateInputError.DayFormat -> stringResource(R.string.date_picker_error_day_format)
    is DateInputError.YearOutOfRange -> stringResource(R.string.date_picker_error_year_range, error.first, error.last)
    is DateInputError.DayNotInMonth -> {
        val leap = HebrewDateMatcher.isEventLeapYear(error.year)
        val year = if (hebrewUi) HebrewDateText.hebrewYear(error.year) else error.year.toString()
        pluralStringResource(
            R.plurals.date_picker_error_day_not_in_month,
            error.length,
            monthName(error.jewishMonth, leap, hebrewUi),
            year,
            error.length
        )
    }
    DateInputError.Incomplete -> stringResource(R.string.date_picker_error_incomplete, pattern)
    DateInputError.InvalidDate -> stringResource(R.string.date_picker_error_invalid_date)
}

/** Shows the typed digits with the pattern's delimiters, as M3's date input does. */
internal class DateDelimiterTransformation(private val format: GregorianInputFormat) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val boundaries = format.boundaries
        return TransformedText(
            AnnotatedString(format.display(digits)),
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int =
                    offset + boundaries.count { it < offset && it < digits.length }

                override fun transformedToOriginal(offset: Int): Int {
                    // Delimiters sit at boundary + its index in the transformed text
                    val delimiters = boundaries.withIndex().count { (i, b) -> b < digits.length && b + i < offset }
                    return (offset - delimiters).coerceIn(0, digits.length)
                }
            }
        )
    }
}

internal const val DAY_TAG = "date_input_day"
internal const val MONTH_TAG = "date_input_month"
internal const val YEAR_TAG = "date_input_year"
internal const val DATE_TAG = "date_input_date"
