package dev.aura.mobile.device

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class OutboxLogicTest {
  private fun e(i: Int) = JSONObject().put("type", "action").put("n", i)

  @Test fun la_file_est_bornee_et_les_plus_anciens_tombent() {
    var q = JSONArray()
    for (i in 1..(OutboxLogic.MAX + 5)) q = OutboxLogic.append(q, e(i))
    assertEquals(OutboxLogic.MAX, q.length())
    assertEquals(6, q.getJSONObject(0).getInt("n"))
    assertEquals(OutboxLogic.MAX + 5, q.getJSONObject(q.length() - 1).getInt("n"))
  }

  @Test fun une_file_corrompue_ou_absente_repart_vide() {
    assertEquals(0, OutboxLogic.parse(null).length())
    assertEquals(0, OutboxLogic.parse("pas du json").length())
    assertEquals(0, OutboxLogic.parse("{\"a\":1}").length())
    assertEquals(0, OutboxLogic.parse("[]").length())
  }

  @Test fun relecture_apres_ecriture_garde_l_ordre() {
    var q = OutboxLogic.parse("[]")
    q = OutboxLogic.append(q, e(1)); q = OutboxLogic.append(q, e(2))
    val back = OutboxLogic.items(OutboxLogic.parse(q.toString()))
    assertEquals(listOf(1, 2), back.map { it.getInt("n") })
  }

  @Test fun une_entree_qui_n_est_pas_un_objet_est_ignoree() {
    assertEquals(listOf(7), OutboxLogic.items(OutboxLogic.parse("[3, \"x\", {\"n\":7}]")).map { it.getInt("n") })
  }
}
