package com.stark.calendar.domain.holiday

import com.stark.calendar.data.local.entity.HolidayEntity
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

internal enum class HolidayFileValidationFailure {
    INVALID_DATA,
    MULTIPLE_YEARS
}

internal class HolidayFileValidationException(
    val reason: HolidayFileValidationFailure
) : IllegalArgumentException()

internal data class ValidatedHolidayYear(
    val year: Int,
    val holidays: List<HolidayEntity>
)

internal object HolidayFileValidator {
    const val MAX_INPUT_BYTES = 2_000_000
    const val MAX_RECORDS = 10_000
    const val MAX_NAME_LENGTH = 200

    private val requiredKeys = setOf("date", "name", "isNational")

    fun readUtf8(input: InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8_192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > MAX_INPUT_BYTES) invalid()
            output.write(buffer, 0, count)
        }
        return StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(output.toByteArray()))
            .toString()
    }

    fun validate(input: String, json: Json): Result<ValidatedHolidayYear> = try {
        Result.success(validateOrThrow(input, json))
    } catch (exception: HolidayFileValidationException) {
        Result.failure(exception)
    } catch (_: Exception) {
        Result.failure(HolidayFileValidationException(HolidayFileValidationFailure.INVALID_DATA))
    }

    private fun validateOrThrow(input: String, json: Json): ValidatedHolidayYear {
        val root = json.parseToJsonElement(input) as? JsonArray
            ?: invalid()
        if (root.isEmpty() || root.size > MAX_RECORDS) invalid()

        var fileYear: Int? = null
        var previousDate: LocalDate? = null
        val holidays = root.map { element ->
            val item = element as? JsonObject ?: invalid()
            if (item.keys != requiredKeys) invalid()

            val date = item.stringValue("date") ?: invalid()
            val name = item.stringValue("name")?.trim().orEmpty()
            val isNational = item.booleanValue("isNational") ?: invalid()
            if (name.isEmpty() || name.length > MAX_NAME_LENGTH) invalid()

            val parsedDate = runCatching { LocalDate.parse(date) }.getOrElse { invalid() }
            if (date != parsedDate.toString()) invalid()
            if (fileYear != null && fileYear != parsedDate.year) multipleYears()
            if (previousDate?.let { parsedDate <= it } == true) invalid()

            fileYear = parsedDate.year
            previousDate = parsedDate
            HolidayEntity(date = date, name = name, isNational = isNational)
        }

        return ValidatedHolidayYear(year = fileYear ?: invalid(), holidays = holidays)
    }

    private fun JsonObject.stringValue(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonObject.booleanValue(key: String): Boolean? {
        val value = this[key] as? JsonPrimitive ?: return null
        return value.takeIf { !it.isString }?.booleanOrNull
    }

    private fun invalid(): Nothing = throw HolidayFileValidationException(
        HolidayFileValidationFailure.INVALID_DATA
    )

    private fun multipleYears(): Nothing = throw HolidayFileValidationException(
        HolidayFileValidationFailure.MULTIPLE_YEARS
    )
}
