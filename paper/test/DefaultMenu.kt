import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DefaultMenu {
    private val text = requireNotNull(DefaultMenu::class.java.getResourceAsStream("/menu/redeem.conf")) { "redeem.conf is not a resource" }
        .use { String(it.readAllBytes()) }

    @Test
    fun `the menu draws its border with a matrix`() {
        // XaliMenu 0.4 replaced the menu-level `layout` and `legend` with `matrix { cells, map }`; it ignores the old keys, so a border drawn with them has no slot.
        assertFalse(Regex("(?m)^(layout|legend)\\b").containsMatchIn(text), "redeem.conf has a menu-level layout or legend")
        assertTrue(Regex("(?m)^matrix\\s*\\{").containsMatchIn(text), "redeem.conf has no matrix")
    }
}
