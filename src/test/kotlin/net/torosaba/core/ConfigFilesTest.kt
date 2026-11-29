package net.torosaba.core

import net.torosaba.core.module.worldborder.BorderData
import net.torosaba.core.module.worldborder.BorderSettings
import org.bukkit.configuration.file.YamlConfiguration
import java.io.File
import java.nio.file.Files
import java.util.logging.Logger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConfigFilesTest {
    private fun tempConfig(content: String): File {
        val dir = Files.createTempDirectory("config-files-test").toFile()
        val file = File(dir, "config.yml")
        file.writeText(content)
        return file
    }

    private fun load(file: File): YamlConfiguration = YamlConfiguration.loadConfiguration(file)

    @Test
    fun `単一キーの差し替えで他のキーへのディスク編集が保持される`() {
        // Report モジュールの blockedReports 保存と同じ形
        val file = tempConfig("webhook-url: 'http://example.invalid/before'\nblockedReports: []\n")
        // 稼働中にディスク側で webhook-url が編集された
        val edited = load(file)
        edited.set("webhook-url", "http://example.invalid/after")
        edited.save(file)

        ConfigFiles.update(file) { it.set("blockedReports", listOf("TargetPlayer")) }

        val result = load(file)
        assertEquals(listOf("TargetPlayer"), result.getStringList("blockedReports"))
        assertEquals("http://example.invalid/after", result.getString("webhook-url"))
    }

    @Test
    fun `ファイルが無ければ作られる`() {
        val dir = Files.createTempDirectory("config-files-test").toFile()
        val file = File(dir, "sub/config.yml")
        ConfigFiles.update(file) { it.set("blockedReports", listOf("A")) }
        assertTrue(file.isFile)
        assertEquals(listOf("A"), load(file).getStringList("blockedReports"))
    }

    @Test
    fun `WorldBorder の保存で使わないキーと未知のキーへのディスク編集が保持される`() {
        val file = tempConfig(
            "cfg-version: 12\n" +
                "message: '&cYou have reached the edge of this world.'\n" +
                "fill-autosave-frequency: 42\n" +
                "custom-operator-key: keep-me\n" +
                "worlds:\n" +
                "  world_a:\n" +
                "    x: 0.0\n" +
                "    z: 0.0\n" +
                "    radiusX: 100\n" +
                "    radiusZ: 100\n" +
                "    wrapping: false\n",
        )
        val settings = BorderSettings()
        settings.load(load(file), Logger.getLogger("test"))
        // 稼働中にディスク側で、モジュールが使わないキーが編集された
        val edited = load(file)
        edited.set("fill-autosave-frequency", 99)
        edited.set("custom-operator-key", "edited-while-running")
        edited.save(file)
        // コマンドで新しい境界が追加された
        settings.borders["world_b"] = BorderData(x = 10.0, z = -5.0, radiusX = 50, radiusZ = 60)

        ConfigFiles.update(file) { settings.writeTo(it) }

        val result = load(file)
        assertEquals(99, result.getInt("fill-autosave-frequency"))
        assertEquals("edited-while-running", result.getString("custom-operator-key"))
        assertEquals(50, result.getInt("worlds.world_b.radiusX"))
        assertEquals(100, result.getInt("worlds.world_a.radiusX"))
    }
}
