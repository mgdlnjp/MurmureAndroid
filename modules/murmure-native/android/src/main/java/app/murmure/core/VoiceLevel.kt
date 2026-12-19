package app.murmure.core

import kotlin.math.sqrt

/**
 * Niveau de la voix (0 à 1) pendant l'écoute, écrit par le moteur actif et lu
 * par l'onde animée de la bulle. Aucun son n'est gardé : seulement ce nombre.
 */
object VoiceLevel {
  @Volatile
  var value: Float = 0f
    private set

  /** Moteur Android : rmsdB va d'environ -2 (silence) à 10 (voix forte). */
  fun fromRmsDb(rmsdB: Float) {
    value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
  }

  /** Whisper : échantillons PCM 16 bits bruts. */
  fun fromPcm(buf: ShortArray, n: Int) {
    if (n <= 0) return
    var sum = 0.0
    for (i in 0 until n) {
      val s = buf[i] / 32768.0
      sum += s * s
    }
    // Une voix normale tourne autour de 0,03 à 0,1 de RMS.
    value = (sqrt(sum / n) * 9.0).toFloat().coerceIn(0f, 1f)
  }

  fun reset() {
    value = 0f
  }
}
