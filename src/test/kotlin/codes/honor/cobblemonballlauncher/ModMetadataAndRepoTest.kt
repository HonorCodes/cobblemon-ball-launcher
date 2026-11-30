package codes.honor.cobblemonballlauncher

import com.google.gson.JsonParser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.tomlj.Toml
import java.nio.file.Files
import java.nio.file.Path

class ModMetadataAndRepoTest {
    @Test
    fun `generated neoforge mods toml has expected metadata and dependencies`() {
        val tomlPath = Path.of("build/generated/sources/modMetadata/META-INF/neoforge.mods.toml")
        assertTrue(Files.isRegularFile(tomlPath), "Expected generated neoforge.mods.toml at $tomlPath")

        val parsed = Toml.parse(tomlPath)
        assertTrue(parsed.errors().isEmpty(), "TOML parse errors: ${parsed.errors()}")
        assertEquals("kotlinforforge", parsed.getString("modLoader"))
        assertEquals("MPL-2.0", parsed.getString("license"))

        val mods = parsed.getArrayOrEmpty("mods")
        assertEquals(1, mods.size())
        val mod = mods.getTable(0)
        assertEquals("cobblemon_ball_launcher", mod.getString("modId"))
        assertEquals("Cobblemon Ball Launcher", mod.getString("displayName"))
        assertEquals("logo.png", mod.getString("logoFile"))
        assertEquals(false, mod.getBoolean("logoBlur"))

        val deps = parsed.getArrayOrEmpty("dependencies.cobblemon_ball_launcher")
        val depIds = (0 until deps.size()).map { deps.getTable(it).getString("modId") }.toSet()
        assertTrue(depIds.containsAll(listOf("neoforge", "minecraft", "kotlinforforge", "cobblemon")))
        assertTrue(depIds.containsAll(listOf("apothic_attributes", "apothic_enchanting", "apotheosis", "supplementaries")))
    }

    @Test
    fun `all json resources parse cleanly and repository files meet standards`() {
        val resourceRoot = Path.of("src/main/resources")
        Files.walk(resourceRoot).use { stream ->
            stream
                .filter { Files.isRegularFile(it) && it.toString().endsWith(".json") }
                .forEach { jsonFile ->
                    val parsed = JsonParser.parseString(Files.readString(jsonFile))
                    assertFalse(parsed.isJsonNull, "Invalid JSON in $jsonFile")
                }
        }

        assertTrue(Files.isExecutable(Path.of("gradlew")), "gradlew must be executable for GitHub Actions")
        assertTrue(Files.isRegularFile(Path.of("LICENSE")))
        assertTrue(Files.isRegularFile(Path.of("CREDITS.md")))
        assertTrue(Files.isRegularFile(Path.of("README.md")))
        assertTrue(Files.isRegularFile(Path.of("ARCHITECTURE.md")))
        assertTrue(Files.isRegularFile(Path.of(".github/dependabot.yml")))
        assertTrue(Files.isRegularFile(Path.of(".github/workflows/build.yml")))
        assertTrue(Files.isRegularFile(Path.of(".github/workflows/security.yml")))
        assertTrue(Files.isRegularFile(Path.of(".github/workflows/release.yml")))

        val readme = Files.readString(Path.of("README.md"))
        assertTrue(readme.contains("Cobblemon Ball Launcher is an unofficial addon."))
    }
}
