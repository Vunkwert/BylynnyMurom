package ru.murom.bylynny

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.murom.bylynny.data.repository.EventFilter
import ru.murom.bylynny.util.ValidationUtils

class ValidationAndFilterTest {

    @Test
    fun russianName_validCases_returnsTrue() {
        assertTrue(ValidationUtils.isValidRussianName("Екатерина"))
        assertTrue(ValidationUtils.isValidRussianName("Анна-Мария"))
        assertTrue(ValidationUtils.isValidRussianName("Свистунова Екатерина"))
        assertTrue(ValidationUtils.isValidRussianName("Алёна"))
    }

    @Test
    fun russianName_invalidCases_returnsFalse() {
        assertFalse(ValidationUtils.isValidRussianName(""))
        assertFalse(ValidationUtils.isValidRussianName("А"))
        assertFalse(ValidationUtils.isValidRussianName("Ekaterina"))
        assertFalse(ValidationUtils.isValidRussianName("Иван123"))
        assertFalse(ValidationUtils.isValidRussianName("Иван!"))
    }

    @Test
    fun email_validAndInvalidCases() {
        assertTrue(ValidationUtils.isValidEmail("user@murom.ru"))
        assertTrue(ValidationUtils.isValidEmail("anna.belyakova@mail.ru"))

        assertFalse(ValidationUtils.isValidEmail(""))
        assertFalse(ValidationUtils.isValidEmail("usermurom.ru"))
        assertFalse(ValidationUtils.isValidEmail("user@.ru"))
        assertFalse(ValidationUtils.isValidEmail("user@murom"))
    }

    @Test
    fun russianPhone_validAndInvalidCases() {
        assertTrue(ValidationUtils.isValidRussianPhone("+79991234567"))
        assertTrue(ValidationUtils.isValidRussianPhone("8 (999) 123-45-67"))
        assertTrue(ValidationUtils.isValidRussianPhone("79001112233"))

        assertFalse(ValidationUtils.isValidRussianPhone(""))
        assertFalse(ValidationUtils.isValidRussianPhone("+19991234567"))
        assertFalse(ValidationUtils.isValidRussianPhone("8999123456"))
        assertFalse(ValidationUtils.isValidRussianPhone("8999abc4567"))
    }

    @Test
    fun dateAndTime_validationCases() {
        assertTrue(ValidationUtils.isValidIsoDate("2026-12-06"))
        assertFalse(ValidationUtils.isValidIsoDate("2026-02-30"))
        assertFalse(ValidationUtils.isValidIsoDate("06.12.2026"))

        assertTrue(ValidationUtils.isValidTimeHm("12:00"))
        assertTrue(ValidationUtils.isValidTimeHm("00:00"))
        assertFalse(ValidationUtils.isValidTimeHm("25:10"))
        assertFalse(ValidationUtils.isValidTimeHm("12:65"))
    }

    @Test
    fun nonNegativeNumbers_validationCases() {
        assertTrue(ValidationUtils.isValidNonNegativeInt("0"))
        assertTrue(ValidationUtils.isValidNonNegativeInt("500"))
        assertTrue(ValidationUtils.isValidNonNegativeInt(""))

        assertFalse(ValidationUtils.isValidNonNegativeInt("-50"))
        assertFalse(ValidationUtils.isValidNonNegativeInt("бесплатно"))
    }

    @Test
    fun eventFilter_defaultValuesAreEmpty() {
        val filter = EventFilter()
        assertEquals(null, filter.date)
        assertEquals(null, filter.timeFrom)
        assertEquals(null, filter.typeId)
    }
}