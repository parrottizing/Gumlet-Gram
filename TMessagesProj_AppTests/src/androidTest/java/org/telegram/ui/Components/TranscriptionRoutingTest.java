package org.telegram.ui.Components;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.telegram.ui.Components.TranscribeButton.prefersLocalTranscription;

public class TranscriptionRoutingTest {
    @Test public void freeAccountsUseConfiguredProviderBeforeAutomaticLocalMode() {
        assertFalse(prefersLocalTranscription(false, false, true, true));
        assertTrue(prefersLocalTranscription(false, false, true, false));
    }

    @Test public void premiumAccountsKeepTheirSelection() {
        assertTrue(prefersLocalTranscription(false, true, true, true));
        assertFalse(prefersLocalTranscription(false, true, false, true));
    }

    @Test public void secretChatsStayOnDevice() {
        assertTrue(prefersLocalTranscription(true, false, true, true));
        assertTrue(prefersLocalTranscription(true, true, false, true));
    }
}
