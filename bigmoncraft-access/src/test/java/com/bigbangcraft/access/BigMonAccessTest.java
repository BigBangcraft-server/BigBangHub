package com.bigbangcraft.access;

import net.kyori.adventure.text.event.ClickEvent;
import org.junit.jupiter.api.Test;

import static com.bigbangcraft.access.BigMonAccess.Decision.*;
import static org.junit.jupiter.api.Assertions.*;

class BigMonAccessTest {
    private final BigMonAccess.Session session = new BigMonAccess.Session();
    private static final long SECOND = 1_000_000_000L;

    @Test void missingAdvertisementAndMenuRetriesNeverTransfer() {
        session.confirm(0);
        assertEquals(UNKNOWN, session.attempt(true, 0));
        assertEquals(WAIT, session.attempt(true, SECOND));
        assertEquals(UNKNOWN, session.attempt(true, 10 * SECOND));
        session.confirm(11 * SECOND);
        assertEquals(ALLOW, session.attempt(true, 11 * SECOND));
        assertEquals(UNKNOWN, session.attempt(true, 12 * SECOND));
    }

    @Test void timeoutAndAbortedCommandDoNotAuthorizeFutureTransfers() {
        session.attempt(true, 0);
        session.confirm(SECOND);
        assertEquals(UNKNOWN, session.attempt(true, 6 * SECOND));
        session.confirm(70 * SECOND);
        assertEquals(UNKNOWN, session.attempt(true, 70 * SECOND));
    }

    @Test void lateRegistrationAndReconnection() {
        assertEquals(UNKNOWN, session.attempt(true, 0));
        session.battle = true;
        assertEquals(ALLOW, session.attempt(true, SECOND));
        assertEquals(ALLOW, session.attempt(true, 2 * SECOND));
        assertEquals(UNKNOWN, new BigMonAccess.Session().attempt(true, 3 * SECOND));
        session.battle = false;
        assertEquals(UNKNOWN, session.attempt(true, 4 * SECOND));
    }

    @Test void incompatibleProtocolCannotBeConfirmed() {
        session.battle = true;
        assertEquals(VERSION, session.attempt(false, 0));
        session.confirm(6 * SECOND);
        assertEquals(VERSION, session.attempt(false, 6 * SECOND));
    }

    @Test void guideActions() {
        var guide = BigMonAccess.guide(UNKNOWN);
        assertTrue(guide.children().stream().anyMatch(c ->
                ClickEvent.openUrl("https://bigbangcraft.com.br/jogar").equals(c.clickEvent())));
        var retry = ClickEvent.runCommand("/server bigmoncraft");
        assertTrue(guide.children().stream().anyMatch(c -> retry.equals(c.clickEvent())));
        assertFalse(BigMonAccess.guide(VERSION).children().stream().anyMatch(c -> retry.equals(c.clickEvent())));
    }
}
