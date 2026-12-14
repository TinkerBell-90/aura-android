package dev.aura.mobile.device

import org.json.JSONObject
import java.time.LocalDateTime
import java.time.LocalTime

/*
 * Heures de travail du mode voix « auto » (`work_hours` de /aura/settings). Logique pure, testée en JVM
 * (WorkHoursLogicTest). Miroir de VoiceModeLogic.isWorkTime de la montre : une plage de nuit (22:00 -> 06:00) est
 * gérée des deux côtés, sinon le téléphone envoie un MP3 que la montre, « en travail », ne joue pas.
 */
object WorkHoursLogic {
  fun inWorkHours(wh: JSONObject?, now: LocalDateTime): Boolean {
    if (wh == null) return false
    val days = wh.optJSONArray("days") ?: return false
    val today = now.dayOfWeek.value
    if ((0 until days.length()).none { days.optInt(it) == today }) return false
    val start = parseTime(wh.optString("start", "08:30")) ?: return false
    val end = parseTime(wh.optString("end", "17:30")) ?: return false
    val t = now.toLocalTime()
    return if (start <= end) t >= start && t < end else t >= start || t < end
  }

  /** Comme la montre : « 8:30 » accepté, toute autre forme = null. */
  fun parseTime(value: String): LocalTime? = runCatching {
    val (h, m) = value.trim().split(":").map { it.toInt() }
    LocalTime.of(h, m)
  }.getOrNull()
}
