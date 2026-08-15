package com.stark.calendar.domain.holiday

import java.io.ByteArrayInputStream
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayFileValidatorTest {
    private val json = Json { ignoreUnknownKeys = false }

    @Test
    fun validSingleYearFileIsTrimmedAndAccepted() {
        val result = validate(
            """[
                {"date":"2027-01-01","name":" New Year ","isNational":true},
                {"date":"2027-02-01","name":"Joint leave","isNational":false}
            ]"""
        ).getOrThrow()

        assertEquals(2027, result.year)
        assertEquals("New Year", result.holidays.first().name)
        assertFalse(result.holidays.last().isNational)
    }

    @Test
    fun rootAndObjectShapeMustMatchTheContract() {
        assertInvalid("""{"date":"2027-01-01"}""")
        assertInvalid("""[]""")
        assertInvalid("""[{"date":"2027-01-01","name":"Holiday"}]""")
        assertInvalid("""[{"date":"2027-01-01","name":"Holiday","isNational":true,"extra":1}]""")
        assertInvalid("""[{"date":null,"name":"Holiday","isNational":true}]""")
        assertInvalid("""[{"date":true,"name":"Holiday","isNational":true}]""")
        assertInvalid("""[{"date":"2027-01-01","name":1,"isNational":true}]""")
        assertInvalid("""[{"date":"2027-01-01","name":"Holiday","isNational":"true"}]""")
        assertInvalid("""[{"date":"2027-01-01","name":"Holiday","isNational":null}]""")
    }

    @Test
    fun datesMustBeCanonicalSortedUniqueAndFromOneYear() {
        assertInvalid("""[{"date":"2027-2-01","name":"Holiday","isNational":true}]""")
        assertInvalid("""[{"date":"2027-02-30","name":"Holiday","isNational":true}]""")
        assertInvalid("""[
            {"date":"2027-02-01","name":"Later","isNational":true},
            {"date":"2027-01-01","name":"Earlier","isNational":true}
        ]""")
        assertInvalid("""[
            {"date":"2027-01-01","name":"First","isNational":true},
            {"date":"2027-01-01","name":"Duplicate","isNational":false}
        ]""")

        val mixedYears = validate(
            """[
                {"date":"2027-01-01","name":"First","isNational":true},
                {"date":"2028-01-01","name":"Second","isNational":true}
            ]"""
        )
        assertEquals(
            HolidayFileValidationFailure.MULTIPLE_YEARS,
            (mixedYears.exceptionOrNull() as HolidayFileValidationException).reason
        )
    }

    @Test
    fun namesHaveToBeMeaningfulAndBounded() {
        assertInvalid("""[{"date":"2027-01-01","name":"   ","isNational":true}]""")
        assertInvalid(
            """[{"date":"2027-01-01","name":"${"a".repeat(201)}","isNational":true}]"""
        )
    }

    @Test
    fun malformedAndOversizedInputIsRejected() {
        assertInvalid("""[{"date":"2027-01-01","name":}]""")
        assertTrue(
            runCatching {
                HolidayFileValidator.readUtf8(
                    ByteArrayInputStream(ByteArray(HolidayFileValidator.MAX_INPUT_BYTES + 1))
                )
            }.isFailure
        )
        assertTrue(
            runCatching {
                HolidayFileValidator.readUtf8(ByteArrayInputStream(byteArrayOf(0xC3.toByte(), 0x28)))
            }.isFailure
        )
    }

    @Test
    fun recordLimitIsEnforced() {
        val records = (1..HolidayFileValidator.MAX_RECORDS + 1).joinToString(",") { day ->
            """{"date":"2027-01-01","name":"Holiday $day","isNational":true}"""
        }
        assertTrue(validate("[$records]").isFailure)
    }

    private fun validate(input: String) = HolidayFileValidator.validate(input, json)

    private fun assertInvalid(input: String) {
        val result = validate(input)
        assertTrue(result.isFailure)
        assertEquals(
            HolidayFileValidationFailure.INVALID_DATA,
            (result.exceptionOrNull() as HolidayFileValidationException).reason
        )
    }
}
