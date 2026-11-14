package dev.aura.mobile.device

/** Regle de ConfirmManager.resolve sortie en fonction pure pour etre testee en JVM (ConfirmRulesTest). */
object ConfirmRules {
  /** Marge avant l'echeance sous laquelle un refus de la montre vaut delai depasse. */
  const val WATCH_TIMEOUT_MARGIN_MS = 1500L

  /**
   * La montre repond `refused` (ok:false) quand SA minuterie expire (PROTOCOL.md §6) : a moins de 1,5 s de l'echeance
   * (inclus), c'est un delai depasse, pas un refus de l'utilisateur. Toute autre source ou issue reste telle quelle.
   */
  fun finalOutcome(source: String, outcome: String, nowMs: Long, deadlineMs: Long): String =
    if (source == "watch" && outcome == "refused" && nowMs >= deadlineMs - WATCH_TIMEOUT_MARGIN_MS) "timeout" else outcome
}
