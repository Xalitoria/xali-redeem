import mc.xalitoria.redeem.paper.external.ShippedMenus
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShippedMenusTest {
    private val root: Path = Files.createTempDirectory("shipped-menus")
    private val own = root.resolve("plugin/menus")
    private val shared = root.resolve("XaliMenu/menus").also { it.createDirectories() }

    @AfterTest
    fun clean() {
        root.toFile().deleteRecursively()
    }

    @Test
    fun `a missing menu is written and one that is there is left alone`() {
        val first = mapOf("a" to "title = \"A\"\n", "b" to "title = \"B\"\n")
        assertEquals(listOf("a", "b"), ShippedMenus.write(own, first))
        assertEquals(emptyList(), shared.toFile().list()!!.toList(), "nothing goes into the server's menus folder")
        own.resolve("a.conf").writeText("title = \"mine\"\n")
        val updated = mapOf("a" to "title = \"A2\"\n", "b" to "title = \"B2\"\n")
        assertEquals(emptyList(), ShippedMenus.write(own, updated), "neither an edit nor an update of the plugin replaces a file that is there")
        assertEquals("title = \"mine\"\n", own.resolve("a.conf").readText())
        assertEquals("title = \"B\"\n", own.resolve("b.conf").readText())
        own.resolve("b.conf").toFile().delete()
        assertEquals(listOf("b"), ShippedMenus.write(own, updated), "a menu that was deleted is written again")
    }

    @Test
    fun `a reset writes the shipped menu and keeps what was there as a backup`() {
        val shipped = mapOf("a" to "title = \"A\"\n", "b" to "title = \"B\"\n")
        ShippedMenus.write(own, shipped)
        own.resolve("a.conf").writeText("title = \"mine\"\n")
        assertEquals(listOf("a"), ShippedMenus.write(own, shipped, replace = true))
        assertEquals("title = \"A\"\n", own.resolve("a.conf").readText())
        assertEquals("title = \"mine\"\n", own.resolve("a.conf.bak").readText())
        assertEquals(setOf("a.conf", "a.conf.bak", "b.conf"), own.toFile().list()!!.toSet(), "a menu that is the shipped one is not touched")
        assertEquals(emptyList(), ShippedMenus.write(own, shipped, replace = true))
        assertEquals("title = \"mine\"\n", own.resolve("a.conf.bak").readText(), "a reset that changes nothing keeps the backup")
        own.resolve("a.conf").writeText("title = \"later\"\n")
        ShippedMenus.write(own, shipped, replace = true)
        assertEquals("title = \"later\"\n", own.resolve("a.conf.bak").readText())
    }

    @Test
    fun `a reset that cannot write leaves the old file where it was`() {
        ShippedMenus.write(own, mapOf("a" to "title = \"A\"\n"))
        own.resolve("a.conf").writeText("title = \"mine\"\n")
        // Nothing can be written where a folder is.
        own.resolve("a.conf.tmp").createDirectories()
        assertTrue(runCatching { ShippedMenus.write(own, mapOf("a" to "title = \"A\"\n"), replace = true) }.isFailure)
        assertEquals("title = \"mine\"\n", own.resolve("a.conf").readText())
        assertFalse(Files.exists(own.resolve("a.conf.bak")))
    }

    @Test
    fun `the menus have no name that repeats the namespace`() {
        assertEquals(listOf("vouchers"), ShippedMenus.NAMES)
        assertEquals("xaliredeem:vouchers", ShippedMenus.id("vouchers"))
    }

    @Test
    fun `a config that names a menu the old way still finds it`() {
        assertEquals("vouchers", ShippedMenus.current("redeem"))
        assertEquals("vouchers", ShippedMenus.current("xaliredeem:vouchers"))
        assertEquals("my-menu", ShippedMenus.current("my-menu"), "a menu of the server's own is not renamed")
    }

    @Test
    fun `what an earlier version wrote into the server's folder is told and an old default is marked`() {
        shared.resolve("redeem.conf").writeText("title = \"old\"\nlayout = [\"#########\"]\nlegend { \"#\" = border }\n")
        shared.resolve("unrelated.conf").writeText("title = \"x\"\n")
        assertEquals(listOf(ShippedMenus.Leftover("redeem", "vouchers", true)), ShippedMenus.leftovers(shared))
        shared.resolve("redeem.conf").writeText("title = \"mine\"\nsize = 9\n")
        assertEquals(listOf(ShippedMenus.Leftover("redeem", "vouchers", false)), ShippedMenus.leftovers(shared))
    }

    @Test
    fun `nothing is told when the server's folder has no such file`() {
        assertEquals(emptyList(), ShippedMenus.leftovers(shared))
    }

    @Test
    fun `every menu is in the jar draws its border with a matrix and only opens menus that exist`() {
        for (name in ShippedMenus.NAMES) {
            val text = requireNotNull(ShippedMenus::class.java.getResourceAsStream("/menu/$name.conf")) { "$name.conf is not a resource" }.use { String(it.readAllBytes()) }
            assertFalse(Regex("(?m)^(layout|legend)\\b").containsMatchIn(text), "$name.conf has a menu-level layout or legend: XaliMenu ignores them")
            for (target in Regex("menu = \"xaliredeem:([a-z0-9-]+)\"").findAll(text).map { it.groupValues[1] })
                assertTrue(target in ShippedMenus.NAMES, "$name.conf opens xaliredeem:$target, which is not shipped")
        }
    }
}
