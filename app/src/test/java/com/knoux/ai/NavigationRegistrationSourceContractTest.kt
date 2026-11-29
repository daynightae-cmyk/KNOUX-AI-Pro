package com.knoux.ai

import com.knoux.ai.ui.v2.CleanTools
import com.knoux.ai.ui.v2.SectionHub
import com.knoux.ai.ui.v2.SectionTools
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Enumerates source registrations plus real catalog routes; does not run Android navigation. */
class NavigationRegistrationSourceContractTest {
    @Test
    fun everyStaticAndDynamicNavigationRouteIsRegisteredExactlyOnce() {
        val source = mainActivitySource()
        val constants = Regex("private const val (\\w+) = \"([^\"]+)\"")
            .findAll(source).associate { it.groupValues[1] to it.groupValues[2] }
        val dynamicRoutes = mapOf(
            "cleanRoute" to CleanTools.routes,
            "hubRoute" to SectionHub.routes,
            "toolRoute" to sectionToolNavigationRoutes(),
        )
        val expressions = Regex("composable\\(([^)]+)\\)")
            .findAll(source).map { it.groupValues[1].trim() }.toList()
        dynamicRoutes.keys.forEach { variable ->
            assertEquals("Dynamic registration $variable", 1, expressions.count { it == variable })
        }
        assertTrue(source.contains("CleanTools.routes.forEach { cleanRoute ->"))
        assertTrue(source.contains("SectionHub.routes.forEach { hubRoute ->"))
        assertTrue(source.contains("sectionToolNavigationRoutes().forEach { toolRoute ->"))

        val registered = expressions.flatMap { expression ->
            when {
                expression.startsWith("\"") && expression.endsWith("\"") ->
                    listOf(expression.removeSurrounding("\""))
                expression in constants -> listOf(constants.getValue(expression))
                expression in dynamicRoutes -> dynamicRoutes.getValue(expression)
                else -> error("Unaccounted navigation registration: $expression")
            }
        }
        val duplicates = registered.groupingBy { it }.eachCount().filterValues { it != 1 }
        assertTrue("Duplicate registrations: $duplicates", duplicates.isEmpty())
        val catalogRoutes = CleanTools.routes + SectionHub.routes + SectionTools.defs.map { it.route }
        catalogRoutes.forEach { route ->
            assertEquals("Catalog route $route", 1, registered.count { it == route })
        }
    }

    @Test
    fun dedicatedBatteryRecommendationAndEcosystemScreensAreExcludedFromGenericRegistration() {
        val dedicated = setOf(
            "bat-readings", "ai-recommendations",
            "developer-info", "google-services", "advanced-security", "backup-restore",
        )
        assertEquals(
            SectionTools.defs.map { it.route }.filterNot { it in dedicated },
            sectionToolNavigationRoutes(),
        )
        val source = mainActivitySource()
        assertTrue(destinationBody(source, "bat-readings").contains("V2BatteryReadingsScreen("))
        assertTrue(destinationBody(source, "ai-recommendations").contains("V2AiRecommendationsScreen("))
        assertFalse(source.contains("composable(\"res-sources\")"))
        assertTrue("res-sources" in sectionToolNavigationRoutes())
    }

    @Test
    fun directDuplicateGroupLinksUseLiveDuplicatesScreenWithoutMockOrDetailLoop() {
        val source = mainActivitySource()
        val body = destinationBody(source, "duplicate-group")
        assertTrue(body.contains("V2DuplicatesScreen("))
        assertTrue(body.contains("onBack = goBack"))
        assertTrue(body.contains("onOpenDetail = {}"))
        assertTrue(body.contains("onPro = { open(ROUTE_PRO) }"))
        assertFalse(source.contains("V2DuplicateGroupScreen"))
    }

    @Test
    fun homeReferenceTilesAllNavigateToRegisteredRoutes() {
        val home = appContractFile("src/main/java/com/knoux/ai/ui/v2/HomeV2.kt").readText()
        val source = mainActivitySource()
        val constants = Regex("private const val (\\w+) = \"([^\"]+)\"")
            .findAll(source).associate { it.groupValues[1] to it.groupValues[2] }
        val registered = Regex("composable\\(([^)]+)\\)")
            .findAll(source).map { it.groupValues[1].trim() }
            .flatMap { expression ->
                when {
                    expression.startsWith("\"") && expression.endsWith("\"") ->
                        listOf(expression.removeSurrounding("\""))
                    expression in constants -> listOf(constants.getValue(expression))
                    expression == "hubRoute" -> SectionHub.routes
                    expression == "cleanRoute" -> CleanTools.routes
                    expression == "toolRoute" -> sectionToolNavigationRoutes()
                    else -> emptyList()
                }
            }.toSet()
        // Every RefTile(...) declaration carries its destination as the 2nd
        // argument, and the row renderer navigates with onNavigate(tile.route).
        val cards = Regex("RefTile\\(\"[^\"]+\", \"([^\"]+)\"")
            .findAll(home).map { it.groupValues[1] }.toList()
        // PHOENIX (29 Nov): the approved Home is the donor artboard — three
        // rows of five tiles, right to left, with the ecosystem row (Google,
        // Microsoft, cloud/mail, backup, developer studio) on the bottom.
        assertEquals("Approved Home must carry exactly 15 service tiles", 15, cards.size)
        cards.forEach { route ->
            assertTrue("Home tile route not registered: $route", route in registered)
        }
        // The approved row order, right tile first per row.
        assertEquals(
            listOf(
                "duplicates", "residue", "privacy", "appmanager", "battery",
                "smartclean", "storage", "deepscan", "reports", "ai",
                "google-storage", "microsoft-storage",
                "cloud-cleaner", "backup-restore", "developer-studio",
            ),
            cards,
        )
    }

    private fun mainActivitySource() = appContractFile("src/main/java/com/knoux/ai/MainActivity.kt").readText()

    private fun destinationBody(source: String, route: String): String {
        val marker = "composable(\"$route\") {"
        assertTrue("Missing dedicated registration: $route", source.contains(marker))
        return source.substringAfter(marker).substringBefore("composable(")
    }
}
