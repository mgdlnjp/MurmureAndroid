package app.murmure.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

  @Test
  fun `indication WhatsApp traitee comme champ vide`() {
    fun field(text: String?, hint: String?, showing: Boolean = false) =
      FieldInfo("com.whatsapp", true, false, 1, text, showing, 7, 7, hint)
    assertTrue(field("Message", "Message").isEffectivelyEmpty())
    assertTrue(field("message", "Message").isEffectivelyEmpty())
    assertTrue(field("", null).isEffectivelyEmpty())
    assertTrue(field("Message", null, showing = true).isEffectivelyEmpty())
    assertFalse(field("Salut", "Message").isEffectivelyEmpty())
    // WhatsApp ne déclare pas toujours son indication : « Message » seul est reconnu quand même.
    assertTrue(field("Message", null).isEffectivelyEmpty())
    assertEquals("Bonjour", TextMerge.merge("Message", true, 7, 7, "Bonjour").text)
  }
}
