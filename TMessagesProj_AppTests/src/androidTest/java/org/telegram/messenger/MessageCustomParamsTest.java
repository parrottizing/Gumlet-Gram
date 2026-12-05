package org.telegram.messenger;

import org.junit.Test;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class MessageCustomParamsTest {
    @Test
    public void readsGumletGramVersionOne() throws Exception {
        NativeByteBuffer buffer = new NativeByteBuffer(44);
        try {
            buffer.writeInt32(1);
            buffer.writeInt32((1 << 15) | (1 << 16) | (1 << 17) | (1 << 18));
            buffer.writeBool(false);
            buffer.writeBool(false);
            buffer.writeBool(false);
            buffer.writeInt64(0);
            buffer.writeBool(false);
            buffer.writeInt64(42L);
            buffer.writeInt32(3);
            buffer.position(0);

            TLRPC.Message restored = new TLRPC.TL_message();
            MessageCustomParamsHelper.readLocalParams(restored, buffer);
            assertGumletMetadata(restored);
            assertFalse(restored.voiceTranscriptionLocal);
            assertNull(restored.voiceTranscriptionWords);
        } finally {
            buffer.reuse();
        }
    }

    @Test
    public void roundTripsGumletMetadataAndLocalTranscription() {
        TLRPC.Message original = new TLRPC.TL_message();
        original.imageAdCheckedId = 42L;
        original.imageAdAdvertisement = true;
        original.imageAdCheckVersion = 3;
        original.forwardedWithoutAuthor = true;
        original.voiceTranscriptionLocal = true;
        original.voiceTranscriptionWords = new int[] {2, 10, 20};

        NativeByteBuffer buffer = MessageCustomParamsHelper.writeLocalParams(original);
        try {
            buffer.position(0);
            TLRPC.Message restored = new TLRPC.TL_message();
            MessageCustomParamsHelper.readLocalParams(restored, buffer);
            assertGumletMetadata(restored);
            assertTrue(restored.voiceTranscriptionLocal);
            assertArrayEquals(original.voiceTranscriptionWords, restored.voiceTranscriptionWords);
        } finally {
            buffer.reuse();
        }
    }

    private static void assertGumletMetadata(TLRPC.Message message) {
        assertEquals(42L, message.imageAdCheckedId);
        assertEquals(3, message.imageAdCheckVersion);
        assertTrue(message.imageAdAdvertisement);
        assertTrue(message.forwardedWithoutAuthor);
    }
}
