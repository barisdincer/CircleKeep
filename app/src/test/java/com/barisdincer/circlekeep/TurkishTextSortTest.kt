package com.barisdincer.circlekeep

import com.barisdincer.circlekeep.data.containsTurkishIgnoreCase
import com.barisdincer.circlekeep.data.sortedByTurkish
import com.barisdincer.circlekeep.data.toTurkishLowercase
import com.barisdincer.circlekeep.data.toTurkishUppercase
import com.barisdincer.circlekeep.data.turkishInitials
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TurkishTextSortTest {
    @Test
    fun `sorts names by Turkish alphabet order`() {
        val names = listOf("Ömer", "Can", "Çağla", "İrem", "Işıl", "Şule", "Umut", "Ümit")

        val sorted = names.sortedByTurkish { it }

        assertEquals(
            listOf("Can", "Çağla", "Işıl", "İrem", "Ömer", "Şule", "Umut", "Ümit"),
            sorted,
        )
    }

    @Test
    fun `sorts circumflex letters spaces and q w x cleanly`() {
        val names = listOf("Zeynep", "Âdem", "Alia", "Ali B", "Kâmil", "Kerem", "Wanda", "Quentin")

        val sorted = names.sortedByTurkish { it }

        assertEquals(
            listOf("Âdem", "Ali B", "Alia", "Kâmil", "Kerem", "Quentin", "Wanda", "Zeynep"),
            sorted,
        )
    }

    @Test
    fun `handles Turkish dotted and dotless I casing search and initials`() {
        assertEquals("İREM IŞIK", "irem ışık".toTurkishUppercase())
        assertEquals("irem ışık", "İREM IŞIK".toTurkishLowercase())
        assertTrue("Işıl Demir".containsTurkishIgnoreCase("ışıl"))
        assertTrue("İrem Kaya".containsTurkishIgnoreCase("İREM"))
        assertFalse("Işıl".containsTurkishIgnoreCase("işıl"))
        assertEquals("İD", "irem demir".turkishInitials())
    }
}
