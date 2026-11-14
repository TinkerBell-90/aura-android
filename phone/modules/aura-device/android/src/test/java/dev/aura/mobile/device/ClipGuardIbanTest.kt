package dev.aura.mobile.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Revue nocturne du 08/11 : IBAN en minuscules ou colle, code pays ISO + longueur + cle mod 97 exiges. */
class ClipGuardIbanTest {
  private val fr = "FR7630006000011234567890189"

  @Test fun iban_en_majuscules_colle_ou_espace() {
    assertTrue(ClipGuard.payment(fr))
    assertTrue(ClipGuard.payment("FR76 3000 6000 0112 3456 7890 189"))
    assertTrue(ClipGuard.payment("IBAN:" + fr))
  }

  @Test fun iban_en_minuscules_colle_en_tete() {
    assertTrue(ClipGuard.payment(fr.lowercase()))
    assertTrue(ClipGuard.payment("fr76 3000 6000 0112 3456 7890 189"))
    assertTrue(ClipGuard.payment("Fr" + fr.substring(2)))
    assertTrue(ClipGuard.payment("de89370400440532013000"))
    assertTrue(ClipGuard.payment("GB82 WEST 1234 5698 7654 32"))
  }

  @Test fun iban_en_fin_de_texte_ou_suivi_de_mots() {
    assertTrue(ClipGuard.payment("Merci de virer sur " + fr.lowercase() + " avant jeudi"))
    assertEquals(listOf("FR76 3000 6000 0112 3456 7890 189"),
      ClipGuard.paymentParts("fr: FR76 3000 6000 0112 3456 7890 189 merci beaucoup"))
  }

  @Test fun cle_invalide_n_est_pas_un_iban() {
    assertFalse(ClipGuard.payment("FR7630006000011234567890188"))
    assertFalse(ClipGuard.payment("de89370400440532013001"))
  }

  @Test fun code_pays_inconnu_ou_longueur_fausse() {
    assertFalse(ClipGuard.payment("ZZ89370400440532013000"))
    assertFalse(ClipGuard.payment("DE8937040044053201300"))
  }

  @Test fun hachage_hexadecimal_n_est_pas_un_paiement() {
    assertFalse(ClipGuard.payment("ab12" + "c0ffee0123456789abcdef0123"))
    assertFalse(ClipGuard.payment("be12 3456 789a bcde"))
    assertFalse(ClipGuard.payment("d41d8cd98f00b204e9800998ecf8427e"))
    assertFalse(ClipGuard.payment("da39a3ee5e6b4b0d3255bfef95601890afd80709"))
  }

  @Test fun somme_de_controle_connue() {
    assertTrue(ClipGuard.ibanChecksum("DE89370400440532013000"))
    assertTrue(ClipGuard.ibanChecksum("GB82WEST12345698765432"))
    assertFalse(ClipGuard.ibanChecksum("DE89"))
    assertFalse(ClipGuard.ibanChecksum("de89370400440532013000"))
  }

  @Test fun un_faux_candidat_n_avale_pas_le_vrai_iban_qui_le_suit() {
    val t = "Facture FA24 0012 virement " + fr
    assertTrue(ClipGuard.payment(t))
    assertEquals(listOf(fr), ClipGuard.paymentParts(t))
    assertTrue(ClipGuard.payment("ID12 abcd efgh ijkl mnop " + fr.lowercase()))
  }

  @Test fun table_des_longueurs_bornee() {
    for ((code, len) in ClipGuard.ibanLengths) {
      assertTrue(code, Regex("[A-Z]{2}").matches(code))
      assertTrue(code, len in 15..33)
    }
    assertTrue(ClipGuard.ibanLengths.size >= 105)
  }

  // la cle mod 97 est EXIGEE (decision de la tache d1f17a84d0) : « be12 3456 789a bcde » a un pays et une longueur valides
  // (BE, 16) et ne reste un non-paiement que par sa cle
  @Test fun pays_et_longueur_valides_mais_cle_fausse_ne_comptent_pas() {
    assertFalse(ClipGuard.payment("be12 3456 789a bcde"))
  }

  @Test fun iban_marocain_valide_demande_l_accord() {
    assertTrue(ClipGuard.ibanChecksum("MA29011519000001205000934221"))
    assertTrue(ClipGuard.payment("MA29 0115 1900 0001 2050 0093 4221"))
  }
}
