package dev.aura.mobile.device

/**
 * clipboard_set (revue securite du 27/10, N8) : un texte de paiement, celui qu'on colle dans un virement (IBAN, carte,
 * adresse de portefeuille), se fait confirmer sur le telephone : le remplacer en douce est le piege du presse-papiers.
 * Le reste (une adresse, un code de portail, un lien envoyes depuis un PC, telephone en poche) passe sans carte : une
 * confirmation systematique ferait echouer ces envois au bout du delai. Logique pure, testee en JVM (ClipboardGuardTest).
 */
object ClipGuard {
  /** Longueur maximale d'un texte copie (meme borne que le serveur). */
  const val CLIP_MAX = 2000

  // Candidat IBAN : minuscules ou majuscules, espaces facultatifs, colle ou non au debut du texte. Un candidat ne compte
  // que s'il porte un code pays IBAN connu, la longueur de ce pays et une cle mod 97 valide (ISO 13616) : sans cela,
  // un hachage ou un identifiant deviendrait un faux « paiement ».
  // Analyse a CHAQUE position sans consommer (anticipation) : un faux candidat (« FA24 0012 virement… ») ne doit pas avaler
  // le vrai IBAN qui le suit.
  private val IBAN_CAND = Regex("(?<![A-Za-z0-9])(?=([A-Za-z]{2}\\d{2}(?: ?[A-Za-z0-9]){11,30}))")

  /** Longueur d'un IBAN par pays (registre ISO 13616). */
  internal val ibanLengths: Map<String, Int> get() = IBAN_LEN
  private val IBAN_LEN: Map<String, Int> = mapOf(
    "AD" to 24, "AE" to 23, "AL" to 28, "AT" to 20, "AZ" to 28, "BA" to 20, "BE" to 16, "BG" to 22, "BH" to 22,
    "BR" to 29, "BY" to 28, "CH" to 21, "CR" to 22, "CY" to 28, "CZ" to 24, "DE" to 22, "DK" to 18, "DO" to 28,
    "EE" to 20, "EG" to 29, "ES" to 24, "FI" to 18, "FO" to 18, "FR" to 27, "GB" to 22, "GE" to 22, "GI" to 23,
    "GL" to 18, "GR" to 27, "GT" to 28, "HR" to 21, "HU" to 28, "IE" to 22, "IL" to 23, "IQ" to 23, "IS" to 26,
    "IT" to 27, "JO" to 30, "KW" to 30, "KZ" to 20, "LB" to 28, "LC" to 32, "LI" to 21, "LT" to 20, "LU" to 20,
    "LV" to 21, "MC" to 27, "MD" to 24, "ME" to 22, "MK" to 19, "MR" to 27, "MT" to 31, "MU" to 30, "NL" to 18,
    "NO" to 15, "PK" to 24, "PL" to 28, "PS" to 29, "PT" to 25, "QA" to 29, "RO" to 24, "RS" to 22, "SA" to 24,
    "SC" to 31, "SE" to 24, "SI" to 19, "SK" to 24, "SM" to 27, "ST" to 25, "SV" to 28, "TL" to 23, "TN" to 24,
    "TR" to 26, "UA" to 29, "VA" to 22, "VG" to 24, "XK" to 20,
    // pays rares du registre, ajoutes a la relecture du 14/11
    "BI" to 16, "DJ" to 27, "FK" to 18, "HN" to 28, "LY" to 25, "MN" to 20, "NI" to 28, "OM" to 23, "RU" to 33, "SD" to 18,
    "SO" to 23, "YE" to 30,
    // pays « IBAN-like » hors registre officiel mais courants pour un utilisateur francais (Maghreb, Afrique francophone)
    "DZ" to 26, "MA" to 28, "SN" to 28, "CI" to 28, "CM" to 27, "BF" to 28, "BJ" to 28, "ML" to 28, "MG" to 27,
    "MZ" to 25, "GA" to 27, "IR" to 26, "CV" to 25, "TG" to 28, "NE" to 28, "TD" to 27, "CF" to 27, "CG" to 27,
    "GQ" to 27, "GW" to 25, "KM" to 27, "AO" to 25)

  /** Cle mod 97 (ISO 7064) : les 4 premiers caracteres en fin, lettres A=10..Z=35, reste 1. */
  internal fun ibanChecksum(iban: String): Boolean {
    if (iban.length < 5) return false
    var rem = 0
    for (ch in iban.substring(4) + iban.substring(0, 4)) {
      val v = when (ch) { in '0'..'9' -> ch - '0'; in 'A'..'Z' -> ch - 'A' + 10; else -> return false }
      rem = if (v >= 10) (rem * 100 + v) % 97 else (rem * 10 + v) % 97
    }
    return rem == 1
  }

  /** Les IBAN valides du texte, tels qu'ecrits (espaces compris), en s'arretant a la longueur du pays. */
  private fun ibans(t: String): List<String> = IBAN_CAND.findAll(t).mapNotNull { m ->
    val cand = m.groupValues[1]
    val len = IBAN_LEN[cand.substring(0, 2).uppercase()] ?: return@mapNotNull null
    var n = 0; var end = 0
    for ((i, ch) in cand.withIndex()) { if (ch != ' ') n++; if (n == len) { end = i + 1; break } }
    if (n < len) return@mapNotNull null
    val raw = cand.substring(0, end)
    if (ibanChecksum(raw.replace(" ", "").uppercase())) raw else null
  }.toList()
  // Ethereum (0x + 40 hex), Bitcoin bech32 (bc1…) et base58 (1… / 3…)
  private val CRYPTO = Regex("\\b(?:0x[0-9a-fA-F]{40}|bc1[ac-hj-np-z02-9]{11,71}|[13][a-km-zA-HJ-NP-Z1-9]{25,34})\\b")

  private fun luhn(d: String): Boolean {
    var sum = 0
    d.reversed().forEachIndexed { i, ch ->
      var n = ch - '0'
      if (i % 2 == 1) { n *= 2; if (n > 9) n -= 9 }
      sum += n
    }
    return sum % 10 == 0
  }

  /** Carte bancaire : 4 groupes de 4 chiffres, ou 13 a 19 chiffres au Luhn valide. */
  private fun card(t: String): Boolean = Regex("(?<!\\d)\\d{4}([ -])\\d{4}\\1\\d{4}\\1\\d{4}(?!\\d)").containsMatchIn(t) ||
    Regex("(?<!\\d)(?:\\d[ -]?){12,18}\\d(?!\\d)").findAll(t).any { m ->
      val d = m.value.filter { it.isDigit() }
      d.length in 13..19 && luhn(d) && !d.startsWith("0")
    }

  fun payment(t: String): Boolean = ibans(t).isNotEmpty() || card(t) || CRYPTO.containsMatchIn(t)

  /**
   * Les coordonnees de paiement trouvees dans le texte, telles quelles : la carte de confirmation les montre EN ENTIER,
   * meme placees en fin d'un long texte que le resume tronque a 120 caracteres.
   */
  fun paymentParts(t: String): List<String> {
    val iban = ibans(t).asSequence()
    val cards = Regex("(?<!\\d)\\d{4}([ -])\\d{4}\\1\\d{4}\\1\\d{4}(?!\\d)").findAll(t).map { it.value } +
      Regex("(?<!\\d)(?:\\d[ -]?){12,18}\\d(?!\\d)").findAll(t).map { it.value }.filter { v ->
        val d = v.filter { it.isDigit() }; d.length in 13..19 && luhn(d) && !d.startsWith("0") }
    val all = (iban + cards + CRYPTO.findAll(t).map { it.value }).map { it.trim() }.distinct().toList()
    // les chiffres d'un IBAN ou d'une adresse 0x… ressemblent a une carte : un morceau d'une coordonnee n'en est pas une 2e
    return all.filter { p -> all.none { it != p && it.contains(p) } }
  }
}
