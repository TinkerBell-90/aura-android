package dev.aura.mobile.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId

class HudWatchTest {
  private val now = 1_792_660_000L
  private val paris = ZoneId.of("Europe/Paris")

  @Test fun etatDuTelephone19Lu() {
    val json = """{"pause":{"mode":"off"},"confirms":0,"bridge":"online","updated":1,
      "hud":{"n":14,"graves":1,"todo":3,"rdv":"14:00 · Client exemple","rdv_ts":1792670400,"at":${now - 60}}}"""
    val s = Protocol.json.decodeFromString(AuraStatus.serializer(), json)
    val m = HudWatch.model(s, now, paris)
    assertEquals("14 alertes · 1 grave", m.headline)
    assertEquals(HudWatch.Level.GRAVE, m.level)
    assertEquals("⚠14", m.shortText)
    assertEquals("14:00", m.title)
    assertEquals("3 à traiter", m.todo)
  }

  @Test fun heureDuTitreVientDeRdvTsPuisDuTexteEnRepli() {
    // revue du 02/12 : rdv_ts etait emis et jamais lu, l'heure etait relue par regex dans le texte (qui, « En cours → 11:00 », donne la FIN)
    val encours = AuraStatus(hud = HudBrief(rdv = "En cours → 11:00 · Point", rdvTs = 1_792_670_400L, at = now))
    assertEquals("14:00", HudWatch.model(encours, now, paris).title)
    assertEquals("12:00", HudWatch.model(encours, now, ZoneId.of("UTC")).title)
    val ancien = AuraStatus(hud = HudBrief(rdv = "Demain 08:30 · Point", at = now))  // telephone d'avant : pas de rdv_ts
    assertEquals("08:30", HudWatch.model(ancien, now, paris).title)
    assertEquals("HUD", HudWatch.model(AuraStatus(hud = HudBrief(at = now)), now, paris).title)
  }

  @Test fun telephoneAncienSansHud() {
    val s = Protocol.json.decodeFromString(AuraStatus.serializer(), """{"bridge":"online","updated":1}""")
    assertNull(s.hud)
    assertEquals(HudWatch.Level.UNKNOWN, HudWatch.model(s, now).level)
  }

  @Test fun hudVieuxEtCalme() {
    val vieux = AuraStatus(hud = HudBrief(n = 2, at = now - 25 * 60))
    assertEquals("PC injoignable", HudWatch.model(vieux, now).headline)
    assertEquals("?", HudWatch.model(vieux, now).shortText)
    val calme = AuraStatus(hud = HudBrief(at = now))
    assertEquals("Rien à signaler", HudWatch.model(calme, now).headline)
    assertEquals("Aucun rendez-vous", HudWatch.model(calme, now).rdv)
    assertEquals("HUD", HudWatch.model(calme, now).title)
  }

  @Test fun hudPerimeNeGardePasRendezVousNiCompteur() {
    val vieux = AuraStatus(hud = HudBrief(n = 2, todo = 4, rdv = "14:00 · Client exemple", rdvTs = 1, at = now - 25 * 60))
    val m = HudWatch.model(vieux, now)
    assertEquals("PC injoignable", m.headline)
    assertEquals("Rendez-vous inconnu", m.rdv)
    assertEquals("À traiter : inconnu", m.todo)
    assertEquals("HUD", m.title)
    assertEquals(HudWatch.Level.UNKNOWN, m.level)
    assertEquals("PC injoignable. Rendez-vous inconnu. À traiter : inconnu", m.description)
  }

  @Test fun gravesAvecCompteurNulNeDitPasRienASignaler() {
    val m = HudWatch.model(AuraStatus(hud = HudBrief(n = 0, graves = 2, at = now)), now)
    assertEquals("2 alertes · 2 graves", m.headline)
    assertEquals(HudWatch.Level.GRAVE, m.level)
    assertEquals("⚠2", m.shortText)
  }
}
