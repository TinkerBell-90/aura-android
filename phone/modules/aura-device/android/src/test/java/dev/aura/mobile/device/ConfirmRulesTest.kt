package dev.aura.mobile.device

import org.junit.Assert.assertEquals
import org.junit.Test

class ConfirmRulesTest {
  private val deadline = 100_000L

  @Test fun refus_de_la_montre_pres_de_l_echeance_vaut_timeout() {
    assertEquals("timeout", ConfirmRules.finalOutcome("watch", "refused", deadline - 1500, deadline))
    assertEquals("timeout", ConfirmRules.finalOutcome("watch", "refused", deadline - 10, deadline))
    assertEquals("timeout", ConfirmRules.finalOutcome("watch", "refused", deadline + 5000, deadline))
  }

  @Test fun refus_de_la_montre_loin_de_l_echeance_reste_un_refus() {
    assertEquals("refused", ConfirmRules.finalOutcome("watch", "refused", deadline - 1501, deadline))
    assertEquals("refused", ConfirmRules.finalOutcome("watch", "refused", 0, deadline))
  }

  @Test fun les_autres_sources_et_issues_ne_changent_pas() {
    assertEquals("refused", ConfirmRules.finalOutcome("notif", "refused", deadline - 10, deadline))
    assertEquals("refused", ConfirmRules.finalOutcome("phone", "refused", deadline, deadline))
    assertEquals("accepted", ConfirmRules.finalOutcome("watch", "accepted", deadline - 10, deadline))
    assertEquals("cancelled", ConfirmRules.finalOutcome("watch", "cancelled", deadline, deadline))
  }
}
