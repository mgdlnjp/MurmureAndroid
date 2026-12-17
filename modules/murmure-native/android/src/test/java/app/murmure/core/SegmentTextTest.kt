package app.murmure.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SegmentTextTest {
  @Test
  fun `premier segment en majuscule`() {
    assertEquals("Bonjour à tous", SegmentText.append("", "bonjour à tous"))
  }

  @Test
  fun `segments joints par un espace sans forcer la majuscule en milieu de phrase`() {
    assertEquals("Bonjour à tous et merci", SegmentText.append("Bonjour à tous", "et merci"))
  }

  @Test
  fun `majuscule apres une fin de phrase`() {
    assertEquals("C'est fini. On continue", SegmentText.append("C'est fini.", "on continue"))
    assertEquals("Vraiment ? Oui", SegmentText.append("Vraiment ?", "oui"))
  }

  @Test
  fun `segment vide ignore`() {
    assertEquals("Texte", SegmentText.append("Texte", "   "))
    assertEquals("", SegmentText.append("", ""))
  }

  @Test
  fun `apercu en direct`() {
    assertEquals("Un deux trois", SegmentText.live("Un deux", "trois"))
    assertEquals("Un deux", SegmentText.live("Un deux", ""))
  }

  @Test
  fun `fin du texte pour l'apercu`() {
    val long = (1..100).joinToString(" ") { "mot$it" }
    val tail = SegmentText.tail(long, 60)
    assertTrue(tail.startsWith("…"))
    assertTrue(tail.endsWith("mot100"))
    assertTrue(tail.length <= 61)
    assertEquals("court", SegmentText.tail("court", 60))
  }

  @Test
  fun `langue du moteur Android`() {
    assertEquals("fr-FR", SegmentText.languageTag("fr", "en"))
    assertEquals("en-US", SegmentText.languageTag("en", "fr"))
    assertEquals("en-US", SegmentText.languageTag("auto", "en"))
    assertEquals("fr-FR", SegmentText.languageTag("auto", "fr"))
    assertEquals("fr-FR", SegmentText.languageTag("auto", "de"))
  }

  @Test
  fun `auto prend toujours le plus rapide disponible`() {
    assertEquals(DictationEngine.GOOGLE_LOCAL, SegmentText.choose("auto", googleAvailable = true, whisperReady = true))
    assertEquals(DictationEngine.GOOGLE_LOCAL, SegmentText.choose("auto", googleAvailable = true, whisperReady = false))
    assertEquals(DictationEngine.WHISPER, SegmentText.choose("auto", googleAvailable = false, whisperReady = true))
    assertNull(SegmentText.choose("auto", googleAvailable = false, whisperReady = false))
  }

  @Test
  fun `choix force respecte`() {
    assertEquals(DictationEngine.WHISPER, SegmentText.choose("whisper", googleAvailable = true, whisperReady = true))
    assertNull(SegmentText.choose("whisper", googleAvailable = true, whisperReady = false))
    assertEquals(DictationEngine.GOOGLE_LOCAL, SegmentText.choose("google", googleAvailable = true, whisperReady = false))
    assertNull(SegmentText.choose("google", googleAvailable = false, whisperReady = true))
  }
}
