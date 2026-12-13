package com.tool.decluttr

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Locks the start-destination contract of the nav host.
 *
 * When activity_main.xml declares app:navGraph, NavHostFragment inflates that
 * graph as soon as the layout is inflated, which creates nav_graph.xml's own
 * start destination - the onboarding screen and its WebView - before MainActivity
 * has decided who is signed in. MainActivity then replaces the graph and the
 * throwaway destination is discarded, but Chromium has already started loading.
 * That is what produced the ~1.3s first frame on a signed-in cold launch.
 *
 * MainActivity is the only component that knows the signed-in state, so it must
 * be the only thing that sets the graph.
 */
class MainActivityNavHostTest {

    @Test
    fun `nav host does not inflate a destination before MainActivity picks one`() {
        val layout = readResource("layout/activity_main.xml")
        val markup = layout.replace(Regex("<!--.*?-->", setOf(RegexOption.DOT_MATCHES_ALL)), "")

        assertTrue(
            "activity_main.xml must keep inflating the NavHostFragment",
            markup.contains("androidx.navigation.fragment.NavHostFragment")
        )
        assertFalse(
            "activity_main.xml must not set app:navGraph; NavHostFragment would inflate the " +
                "onboarding destination before the signed-in state is known",
            markup.contains("app:navGraph")
        )
    }

    private fun readResource(path: String): String {
        val candidates = listOf(
            File("src/main/res/$path"),
            File("app/src/main/res/$path")
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("Could not find res/$path from ${File(".").absolutePath}")
        return file.readText()
    }
}
