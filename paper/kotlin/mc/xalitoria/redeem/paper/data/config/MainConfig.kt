package mc.xalitoria.redeem.paper.data.config

import com.charleskorn.kaml.YamlComment
import com.xalitoria.util.config.DatabaseConfig
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Root `config.yml` model for XaliRedeem. */
@Serializable
data class MainConfig(
    val debug: Boolean = false,
    val language: String = "en-us",
    @YamlComment(
        "The voucher menu. It is an XaliMenu menu, so it needs XaliMenu; without it (or with this off) /redeem lists the vouchers in",
        "chat, where each one can be clicked to redeem it, and everything else works the same.",
    )
    val menu: Menu = Menu(),
    @YamlComment("Lines per page of /redeem list.")
    @SerialName("per-page")
    val perPage: Int = 8,
    val database: DatabaseConfig = DatabaseConfig(
        tablePrefix = "xaliredeem_",
        sqlite = DatabaseConfig.Sqlite("xaliredeem.db"),
        remote = DatabaseConfig.Remote(database = "xaliredeem"),
    ),
) {
    /** XaliMenu voucher-menu settings. */
    @Serializable
    data class Menu(
        @YamlComment("Use XaliMenu for the voucher menu. Turning this on while the server runs needs /xmenu reload to read the menu.")
        val enabled: Boolean = true,
        @YamlComment("The menu /redeem opens: an id such as xaliredeem:vouchers, or the name of a menu of your own in plugins/XaliMenu/menus.")
        val name: String = "xaliredeem:vouchers",
        @YamlComment(
            "Writes the shipped menu when it is missing from plugins/XaliRedeem/menus (XaliMenu reads it as xaliredeem:vouchers). A file that is there is never changed:",
            "edit it and run /xmenu reload. /xaliredeem admin menus reset puts the shipped one back and keeps yours as .conf.bak. It lists the vouchers a page at a time; its item is the template of each voucher.",
        )
        @SerialName("write-menu")
        val writeMenu: Boolean = true,
    )

    fun validate() {
        require(perPage >= 1) { "per-page must be at least 1" }
        require(menu.name.isNotBlank() && menu.name.none { it.isWhitespace() }) {
            "menu.name must be a menu's id or name, without spaces"
        }
    }
}
