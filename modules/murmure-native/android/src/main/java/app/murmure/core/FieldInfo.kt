package app.murmure.core

/**
 * Instantané du champ focalisé, extrait d'un AccessibilityNodeInfo.
 * Logique pure (sans dépendance Android) pour rester testable en JVM.
 */
data class FieldInfo(
  val packageName: String?,
  val isEditable: Boolean,
  val isPassword: Boolean,
  val inputType: Int,
  val text: String?,
  val isShowingHint: Boolean,
  val selectionStart: Int,
  val selectionEnd: Int,
  /** Texte d'indication du champ (« Message » dans WhatsApp), ou sa description. */
  val hint: String? = null
)

/**
 * Vrai si le champ est en réalité vide : certaines apps (WhatsApp…) renvoient leur texte
 * d'indication comme contenu sans signaler isShowingHintText.
 */
fun FieldInfo.isEffectivelyEmpty(): Boolean {
  if (isShowingHint) return true
  val t = text?.trim().orEmpty()
  if (t.isEmpty()) return true
  val h = hint?.trim().orEmpty()
  if (h.isNotEmpty() && t.equals(h, ignoreCase = true)) return true
  // WhatsApp, Messages… ne déclarent pas leur indication : on reconnaît les formules habituelles
  // (« Message », « Écrire un message… »). Celles de recherche, plus proches d'un vrai texte,
  // ne comptent que si le curseur est au début ou inconnu.
  if (PlaceholderText.looksLikeHint(t)) return true
  val cursorAtStart = selectionStart <= 0 && selectionEnd <= 0
  return cursorAtStart && PlaceholderText.looksLikeSearchHint(t)
}

/** Formules d'indication courantes des champs de saisie (français et anglais). */
object PlaceholderText {
  private val PATTERNS = listOf(
    Regex("""^(nouveau |new |text |sms |rcs |chat )?(message|msg)( (sms|texte|text|rcs|chat))?$"""),
    Regex("""^(écrire|écrivez|écris|ecrire|rédiger|redige|rédigez|saisir|saisissez|tapez|tape|envoyer|envoie|ajouter|ajoute|type|write|send|enter|add|compose)( (un|une|votre|ton|ta|a|an|your))? ?(message|msg|commentaire|comment|réponse|reponse|reply|légende|legende|caption|texte|text|e-mail|email|mail|note|description|post|publication|quelque chose|something)(…|\.\.\.|\.)?$"""),
    Regex("""^(aa|message…|message\.\.\.|reply…|répondre…|répondre|reply)$""")
  )

  private val SEARCH = Regex("""^(rechercher|recherche|chercher|search)( .{0,30})?$""")

  private fun normalize(text: String): String? {
    val t = text.trim().lowercase().replace('’', '\'').replace(Regex("""\s+"""), " ")
    return if (t.isEmpty() || t.length > 48 || t.contains('\n')) null else t
  }

  fun looksLikeHint(text: String): Boolean {
    val t = normalize(text) ?: return false
    val bare = t.trimEnd('…', '.', ' ')
    return PATTERNS.any { it.matches(t) || it.matches(bare) }
  }

  fun looksLikeSearchHint(text: String): Boolean {
    val t = normalize(text) ?: return false
    return SEARCH.matches(t.trimEnd('…', '.', ' '))
  }
}

/** Valeurs d'android.text.InputType recopiées en dur pour les tests JVM. */
internal object InputTypes {
  const val TYPE_MASK_CLASS = 0x0000000f
  const val TYPE_MASK_VARIATION = 0x00000ff0
  const val TYPE_CLASS_TEXT = 0x00000001
  const val TYPE_CLASS_NUMBER = 0x00000002
  const val TYPE_TEXT_VARIATION_PASSWORD = 0x00000080
  const val TYPE_TEXT_VARIATION_VISIBLE_PASSWORD = 0x00000090
  const val TYPE_TEXT_VARIATION_WEB_PASSWORD = 0x000000e0
  const val TYPE_NUMBER_VARIATION_PASSWORD = 0x00000010
}

/** Vrai pour un champ mot de passe / sensible : la bulle n'y apparaît jamais, rien n'y est inséré. */
fun FieldInfo.isSensitive(): Boolean {
  if (isPassword) return true
  val cls = inputType and InputTypes.TYPE_MASK_CLASS
  val variation = inputType and InputTypes.TYPE_MASK_VARIATION
  return when (cls) {
    InputTypes.TYPE_CLASS_TEXT -> variation == InputTypes.TYPE_TEXT_VARIATION_PASSWORD ||
      variation == InputTypes.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
      variation == InputTypes.TYPE_TEXT_VARIATION_WEB_PASSWORD
    InputTypes.TYPE_CLASS_NUMBER -> variation == InputTypes.TYPE_NUMBER_VARIATION_PASSWORD
    else -> false
  }
}
