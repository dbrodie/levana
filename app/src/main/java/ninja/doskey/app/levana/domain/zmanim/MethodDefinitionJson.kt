package ninja.doskey.app.levana.domain.zmanim

import kotlinx.serialization.json.Json

/**
 * The stored form of a [MethodDefinition] (TASK-134): JSON, each formula an object with its kind
 * in `"type"` (the `@SerialName`s in ZmanimFormula.kt), each time keyed by its [MethodTime]
 * name. Every value is written, defaults included, so a stored Custom method means the same after
 * a default changes. Unknown keys are ignored, so a newer version's additions don't break an older
 * reader; an unknown formula kind or time fails to decode, and the caller falls back.
 */
object MethodDefinitionJson {

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        classDiscriminator = "type"
    }

    fun encode(definition: MethodDefinition): String = json.encodeToString(MethodDefinition.serializer(), definition)

    /** The definition [text] stores; throws [kotlinx.serialization.SerializationException] or [IllegalArgumentException] when it isn't one. */
    fun decode(text: String): MethodDefinition = json.decodeFromString(MethodDefinition.serializer(), text)

    /** The definition [text] stores, or null when it can't be read. */
    fun decodeOrNull(text: String?): MethodDefinition? =
        text?.let { runCatching { decode(it) }.getOrNull() }
}
