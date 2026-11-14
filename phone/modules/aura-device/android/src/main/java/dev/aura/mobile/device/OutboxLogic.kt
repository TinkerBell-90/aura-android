package dev.aura.mobile.device

import org.json.JSONArray
import org.json.JSONObject

/** File hors ligne de BridgeClient (actions des boutons de notification), en logique pure testee en JVM (OutboxLogicTest). */
object OutboxLogic {
  const val MAX = 20

  /** Relit la file stockee ; un contenu absent ou corrompu donne une file vide, jamais une exception. */
  fun parse(raw: String?): JSONArray = try { JSONArray(raw ?: "[]") } catch (e: Exception) { JSONArray() }

  /** Ajoute `obj` en fin de file ; au-dela de MAX, les plus anciens tombent (la neuve est toujours gardee). */
  fun append(q: JSONArray, obj: JSONObject): JSONArray {
    q.put(obj)
    while (q.length() > MAX) q.remove(0)
    return q
  }

  /** Les objets lisibles de la file, dans l'ordre (une entree qui n'est pas un objet est ignoree). */
  fun items(q: JSONArray): List<JSONObject> = (0 until q.length()).mapNotNull { q.optJSONObject(it) }
}
