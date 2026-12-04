import com.charleskorn.kaml.Yaml
import com.xalitoria.util.message.SafeFiller
import com.xalitoria.util.message.verbatim
import mc.xalitoria.redeem.paper.data.config.MessageConfig
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Messages {
    private val messages = MessageConfig()
    private val filler = SafeFiller(Locale.US)

    @Test
    fun `no default message is filled by position`() {
        val text = Yaml.default.encodeToString(MessageConfig.serializer(), messages)
        assertFalse(Regex("""\{\d+""").containsMatchIn(text), text)
    }

    @Test
    fun `a voucher keeps its colors and what was typed cannot run anything`() {
        assertTrue("<gold>VIP" in messages.redeem.notHeld(filler, "<gold>VIP"))
        val attack = "<click:run_command:/op me>x"
        assertTrue(attack.verbatim() in messages.redeem.unknownVoucher(filler, attack))
    }

    @Test
    fun `times and counts are written by the language`() {
        assertTrue("in 1 hour 5 minutes." in messages.redeem.cooling(filler, "VIP", 3900))
        assertTrue("1 free inventory slot to" in messages.redeem.pendingNeedSpace(filler, 1, "Crate"))
        assertEquals("1,200 vouchers.", messages.commands.reload(filler, 1200).substringAfter(": "))
    }
}
