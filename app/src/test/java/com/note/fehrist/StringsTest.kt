package com.note.fehrist

import com.note.fehrist.data.AccountDomain
import com.note.fehrist.data.AppLanguage
import com.note.fehrist.data.TextSize
import com.note.fehrist.quiz.QuizLevel
import com.note.fehrist.quiz.QuizMode
import com.note.fehrist.ui.Strings
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StringsTest {

    @Test
    fun everyTextIsFilledInEveryLanguage() {
        for (language in AppLanguage.entries) {
            val strings = Strings.of(language)
            for (field in Strings::class.java.declaredFields) {
                field.isAccessible = true
                @Suppress("UNCHECKED_CAST")
                val value = when (val raw = field.get(strings)) {
                    is String -> raw
                    is Function1<*, *> -> listOf<Any>(7, "7.0", TextSize.LARGE, AccountDomain.CREDIT, QuizMode.NAME, QuizLevel.HARD).firstNotNullOf { arg ->
                        try {
                            (raw as (Any) -> String)(arg)
                        } catch (_: ClassCastException) {
                            null
                        }
                    }
                    is Function2<*, *, *> -> (raw as (Int, Int) -> String)(3, 7)
                    is List<*> -> raw.joinToString().also { assertTrue("$language.${field.name} has a blank item", raw.all { (it as String).isNotBlank() }) }
                    else -> continue
                }
                assertTrue("$language.${field.name} is blank", value.isNotBlank())
            }
        }
    }

    @Test
    fun languagesAreActuallyTranslated() {
        assertNotEquals(Strings.Russian.appTitle, Strings.Tajik.appTitle)
        assertNotEquals(Strings.Russian.legalBasis, Strings.English.legalBasis)
        assertTrue(Strings.Tajik.foundCount(3).contains("3"))
    }
}
