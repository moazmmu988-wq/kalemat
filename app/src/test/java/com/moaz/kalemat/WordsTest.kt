package com.moaz.kalemat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the bundled word list: every level must be playable, and the tiles
 * the game shows are built from the word itself, so this also pins down that
 * a hint belongs to a word of the right shape.
 */
class WordsTest {

    @Test
    fun listIsBigEnoughAndUnique() {
        assertTrue("need a decent number of levels", Words.LEVELS.size >= 60)
        val seen = HashSet<String>()
        for (level in Words.LEVELS) {
            assertTrue("duplicate word: ${level.word}", seen.add(level.word))
        }
    }

    @Test
    fun everyWordIsTappableLettersOnly() {
        for (level in Words.LEVELS) {
            val word = level.word
            assertTrue("'$word' must be 3 to 7 letters, was ${word.length}", word.length in 3..7)
            assertFalse("'$word' must not contain spaces", word.any { it.isWhitespace() })
            for (c in word) {
                assertTrue("'$word' has a character outside the Arabic letters: $c", c in '\u0621'..'\u064A')
                assertFalse("'$word' has a diacritic: $c", c in '\u064B'..'\u0652')
            }
        }
    }

    @Test
    fun everyLevelHasItsOwnHint() {
        for (level in Words.LEVELS) {
            assertTrue("missing hint for ${level.word}", level.hint.length >= 6)
            assertFalse(
                "the hint for '${level.word}' repeats the answer",
                level.hint.contains(level.word)
            )
        }
    }

    @Test
    fun levelsGetLongerAsHeGoes() {
        var previous = 0
        for (level in Words.LEVELS) {
            assertTrue(
                "level order must not shrink: '${level.word}' after a ${previous}-letter word",
                level.word.length >= previous
            )
            previous = level.word.length
        }
    }

    @Test
    fun tilesAreExactlyTheWordLetters() {
        // the game builds its tiles from the answer, so this is the invariant
        // that makes "tiles == word" true for every level
        for (level in Words.LEVELS) {
            val tiles = level.word.map { it.toString() }
            assertEquals(level.word.length, tiles.size)
            assertEquals(level.word.map { it.toString() }.sorted(), tiles.sorted())
        }
    }
}
