package com.example

import com.example.data.model.PlayerProfile
import com.example.maps.WorldCatalog
import com.example.navigation.LifeVistaRoutes
import com.example.navigation.PrimaryDestination
import com.example.simulation.SimulationCatalog
import com.example.ui.screens.VirtualPhoneApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun worldCatalog_includesAttockAndIslamabadWithValidCoordinates() {
    val attock = WorldCatalog.findCityConfig("Attock")
    val islamabad = WorldCatalog.findCityConfig("Islamabad")
    assertEquals("Attock", attock.city)
    assertEquals("Islamabad", islamabad.city)
    assertTrue(WorldCatalog.curatedPlaces.any { it.city == "Attock" })
    assertTrue(WorldCatalog.curatedPlaces.any { it.city == "Islamabad" })
    assertTrue(WorldCatalog.curatedPlaces.all { it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0 })
  }

  @Test
  fun simulationCatalog_providesInterviewQuestionsAndCourses() {
    assertTrue(SimulationCatalog.jobs.isNotEmpty())
    SimulationCatalog.jobs.forEach { job ->
      val questions = SimulationCatalog.questionsForCategory(job.category)
      assertEquals(3, questions.size)
      assertTrue(questions.all { it.options.size >= 3 })
    }
    assertTrue(SimulationCatalog.courses.isNotEmpty())
  }

  @Test
  fun playerProfile_toCreateMap_clampsRangesSafely() {
    val profile = PlayerProfile(
      userId = "uid_test_1",
      characterName = "Amina Tariq",
      health = 140L,
      energy = -5L,
      cashBalance = -100L
    )
    val map = profile.toCreateMap()
    assertEquals(100L, map["health"])
    assertEquals(0L, map["energy"])
    assertEquals(0L, map["cashBalance"])
  }

  @Test
  fun navigation_definesFivePrimaryDestinations() {
    val labels = PrimaryDestination.entries.map { it.label }
    assertEquals(listOf("Home", "World", "Life", "Family", "Phone"), labels)
    assertEquals(5, PrimaryDestination.entries.map { it.baseRoute }.toSet().size)
    assertEquals("life?tab=1", LifeVistaRoutes.lifeRoute(1))
    assertEquals("phone?app=BANKING", LifeVistaRoutes.phoneRoute(VirtualPhoneApp.BANKING))
  }
}
