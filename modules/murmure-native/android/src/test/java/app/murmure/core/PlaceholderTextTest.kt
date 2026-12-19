package app.murmure.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceholderTextTest {
  private fun field(text: String, sel: Int = 0, hint: String? = null) =
    FieldInfo("com.whatsapp", true, false, 1, text, false, sel, sel, hint)

  @Test fun reconnaitLesIndicationsCourantes() {
    listOf("Message", "message", "Message SMS", "Message texte", "Écrire un message…", "Type a message",
      "Rédiger un e-mail", "Ajouter un commentaire...", "Aa", "Répondre…")
      .forEach { assertTrue(it, PlaceholderText.looksLikeHint(it)) }
  }

  @Test fun laisseLesVraisTextes() {
    listOf("Message reçu, merci", "Bonjour", "On se voit demain ?", "Écrire un message à Paul demain")
      .forEach { assertFalse(it, PlaceholderText.looksLikeHint(it)) }
  }

  @Test fun champWhatsAppSansIndicationDeclareeEstVide() {
    assertTrue(field("Message", sel = 0).isEffectivelyEmpty())
    assertTrue(field("Message", sel = -1).isEffectivelyEmpty())
  }

  @Test fun messageAvecCurseurEnFinEstAussiVide() {
    assertTrue(field("Message", sel = 7).isEffectivelyEmpty())
  }

  @Test fun rechercheSeulementCurseurAuDebut() {
    assertTrue(field("Rechercher", sel = 0).isEffectivelyEmpty())
    assertFalse(field("Rechercher un hôtel", sel = 19).isEffectivelyEmpty())
    assertTrue(PlaceholderText.looksLikeSearchHint("Search Google"))
  }
}
