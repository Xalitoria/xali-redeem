package mc.xalitoria.redeem.paper.external

import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.moveTo
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** The menus this plugin keeps in its own folder for XaliMenu to read, as the namespace `xaliredeem`, apart from the server. */
object ShippedMenus {
    const val NAMESPACE = "xaliredeem"

    /** The names of the menus, each `xaliredeem:<name>`: the namespace says whose they are, so no name repeats it. */
    val NAMES = listOf("vouchers")

    /** The id of the shipped menu [name]. */
    fun id(name: String): String = "$NAMESPACE:$name"

    /** What an earlier version called the files it wrote into XaliMenu's own folder, and the shipped menu each was. */
    private val EARLIER = mapOf("redeem" to "vouchers")

    /**
     * The name of the shipped menu that [name] stands for in a config: `xaliredeem:<name>` and `<name>` are that menu, and so is the name an
     * earlier version wrote into the config as its default, so a config that is already written keeps working.
     */
    fun current(name: String): String = name.removePrefix("$NAMESPACE:").let { EARLIER[it] ?: it }

    /** Renames `<name>.conf` in [folder] to `<name>.conf.bak`, replacing an earlier backup; false if there is no such file. XaliMenu does not read a `.bak`. */
    @Synchronized
    fun backUp(folder: Path, name: String): Boolean {
        val file = folder.resolve("$name.conf")
        if (!file.exists()) return false
        file.moveTo(folder.resolve("$name.conf.bak"), overwrite = true)
        return true
    }

    /**
     * Writes each of [menus] (a menu's name and its text) as `<name>.conf` into [folder] where there is no such file. A file that is there is the
     * admin's and is left as it is, unless [replace] (the admin asked for a reset): then it is written again where it differs. A file that is replaced
     * is kept beside the new one, see [backUp]. One call at a time, so that two resets can't make the shipped menu the backup.
     * Returns the names written.
     */
    @Synchronized
    fun write(folder: Path, menus: Map<String, String>, replace: Boolean = false): List<String> {
        folder.createDirectories()
        val written = ArrayList<String>()
        for ([name, text] in menus) {
            val file = folder.resolve("$name.conf")
            if (file.exists() && (!replace || file.readText(Charsets.UTF_8) == text)) continue
            put(folder, name, text)
            written.add(name)
        }
        return written
    }

    /** Writes [text] as `<name>.conf`, setting aside a file that is there. It is written in full first, so that a write that fails leaves the old file where it was. */
    private fun put(folder: Path, name: String, text: String) {
        val staged = folder.resolve("$name.conf.tmp")
        try {
            staged.writeText(text, Charsets.UTF_8)
            backUp(folder, name)
            staged.moveTo(folder.resolve("$name.conf"), overwrite = true)
        } finally {
            staged.deleteIfExists()
        }
    }

    /** A file in XaliMenu's own folder that an earlier version wrote: its [file] name, the menu it was ([menu]), and whether it is an [oldDefault] XaliMenu cannot draw. */
    data class Leftover(val file: String, val menu: String, val oldDefault: Boolean)

    /**
     * The files in XaliMenu's own menus folder, [xaliMenuMenus], that an earlier version of this plugin wrote there, with whether each is an old default that
     * XaliMenu cannot draw (it has the `layout` and `legend` that `matrix` replaced). The menus are now the plugin's own. These files are the server's (it may
     * have changed them), so they are told and not deleted.
     */
    fun leftovers(xaliMenuMenus: Path): List<Leftover> = EARLIER.mapNotNull { [file, menu] ->
        val path = xaliMenuMenus.resolve("$file.conf")
        if (!path.exists()) return@mapNotNull null
        val text = runCatching { path.readText(Charsets.UTF_8) }.getOrDefault("")
        Leftover(file, menu, OLD_LAYOUT.containsMatchIn(text))
    }

    private val OLD_LAYOUT = Regex("(?m)^(layout|legend)\\b")
}
