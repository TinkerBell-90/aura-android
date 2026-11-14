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
}
