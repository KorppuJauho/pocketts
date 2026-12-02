package io.github.korppujauho.pocketts

import io.github.korppujauho.pocketts.proto.Commands
import org.junit.Assert.assertEquals
import org.junit.Test

/** A server's refusal in the debug log names the missing permission and what it answered (issue #178). */
class RefusalLogTest {
    @Test
    fun permissionAndReturnCode() {
        val refused = Commands.parse("""error id=2568 msg=insufficient\sclient\spermissions failed_permid=145 return_code=join-3""")
        assertEquals(" (permission 145, answering join-3)", Session.permission(refused))
    }

    @Test
    fun nothingWhenTheServerDoesntSay() {
        assertEquals("", Session.permission(Commands.parse("""error id=768 msg=invalid\schannelID""")))
    }
}
