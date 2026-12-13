package dev.aura.mobile.device

import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class WorkHoursLogicTest {
  // 2026-12-14 = lundi (1)
  private fun at(h: Int, m: Int = 0) = LocalDateTime.of(2026, 12, 14, h, m)
  private fun wh(start: String, end: String, days: String = "[1,2,3,4,5]") =
    JSONObject("""{"days":$days,"start":"$start","end":"$end"}""")

  @Test fun plage_de_jour() {
    val w = wh("08:30", "17:30")
    assertTrue(WorkHoursLogic.inWorkHours(w, at(8, 30)))
    assertTrue(WorkHoursLogic.inWorkHours(w, at(12)))
    assertFalse(WorkHoursLogic.inWorkHours(w, at(17, 30)))
    assertFalse(WorkHoursLogic.inWorkHours(w, at(7)))
  }

  @Test fun plage_de_nuit_comme_la_montre() {
    val w = wh("22:00", "06:00")
    assertTrue(WorkHoursLogic.inWorkHours(w, at(23)))
    assertTrue(WorkHoursLogic.inWorkHours(w, at(3)))
    assertFalse(WorkHoursLogic.inWorkHours(w, at(12)))
    assertFalse(WorkHoursLogic.inWorkHours(w, at(6)))
  }

  @Test fun jour_non_coche_heure_invalide_ou_absent() {
    assertFalse(WorkHoursLogic.inWorkHours(wh("08:30", "17:30", "[6,7]"), at(12)))
    assertFalse(WorkHoursLogic.inWorkHours(wh("matin", "17:30"), at(12)))
    assertFalse(WorkHoursLogic.inWorkHours(null, at(12)))
    assertTrue(WorkHoursLogic.inWorkHours(wh("8:30", "17:30"), at(9)))
  }
}
