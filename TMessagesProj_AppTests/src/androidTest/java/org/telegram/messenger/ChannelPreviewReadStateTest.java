package org.telegram.messenger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import androidx.collection.LongSparseArray;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ChatActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.FutureTask;

@RunWith(AndroidJUnit4.class)
public class ChannelPreviewReadStateTest {
    private static final long CHANNEL_ID = 900_000_000_501L;

    @Test
    public void staleSnapshotCannotRestoreReadPostsOrHideNewUnreadPosts() throws Exception {
        withReadBoundary(controller -> {
            MessageObject readPost = post(10, false);
            MessageObject newPost = post(11, false);
            MessageObject outgoingPost = post(9, true);
            TLRPC.Dialog dialog = new TLRPC.TL_dialog();
            dialog.flags = 1;
            dialog.id = -CHANNEL_ID;
            dialog.top_message = 11;
            dialog.read_inbox_max_id = 9;
            dialog.unread_count = 2;
            dialog.unread_mark = true;
            LongSparseArray<TLRPC.Dialog> dialogs = new LongSparseArray<>();
            dialogs.put(dialog.id, dialog);
            LongSparseArray<ArrayList<MessageObject>> previews = new LongSparseArray<>();
            previews.put(dialog.id, new ArrayList<>(Arrays.asList(newPost, readPost, outgoingPost)));

            boolean[] published = {false};
            controller.prepareDialogPreviews(dialogs, previews, () -> published[0] = true);
            assertTrue(published[0]);
            assertEquals(10, dialog.read_inbox_max_id);
            assertEquals(1, dialog.unread_count);
            assertFalse(readPost.isUnread());
            assertTrue(newPost.isUnread());
            assertTrue(outgoingPost.isUnread());

            controller.dialogs_read_inbox_max.put(dialog.id, 11);
            controller.prepareDialogPreviews(dialogs, previews, () -> {});
            assertEquals(0, dialog.unread_count);
            assertFalse(newPost.isUnread());
            assertTrue(dialog.unread_mark);
        });
    }

    @Test
    public void publicationOfDelayedPostUsesCurrentReadBoundary() throws Exception {
        withReadBoundary(controller -> {
            MessageObject readPost = post(10, false);
            MessageObject newPost = post(11, false);
            controller.updateInterfaceWithMessages(-CHANNEL_ID,
                    new ArrayList<>(Arrays.asList(readPost, newPost)), ChatActivity.MODE_DEFAULT);
            assertFalse(readPost.isUnread());
            assertTrue(newPost.isUnread());
        });
    }

    private static MessageObject post(int id, boolean outgoing) {
        TLRPC.TL_message message = new TLRPC.TL_message();
        message.id = id;
        message.peer_id = new TLRPC.TL_peerChannel();
        message.peer_id.channel_id = CHANNEL_ID;
        message.post = true;
        message.out = outgoing;
        message.unread = true;
        message.message = "Channel post";
        return new MessageObject(UserConfig.selectedAccount, message, false, false);
    }

    private static void withReadBoundary(Utilities.Callback<MessagesController> test) throws Exception {
        FutureTask<Void> testOnUi = new FutureTask<>(() -> {
            ApplicationLoader.postInitApplication();
            int account = UserConfig.selectedAccount;
            MessagesController controller = MessagesController.getInstance(account);
            Integer previousReadMax = controller.dialogs_read_inbox_max.put(-CHANNEL_ID, 10);
            SharedPreferences settings = MessagesController.getMainSettings(account);
            String key = "channel_summary_start_" + -CHANNEL_ID;
            Integer previousBaseline = settings.contains(key) ? settings.getInt(key, 0) : null;
            try {
                test.run(controller);
            } finally {
                if (previousReadMax == null) controller.dialogs_read_inbox_max.remove(-CHANNEL_ID);
                else controller.dialogs_read_inbox_max.put(-CHANNEL_ID, previousReadMax);
                if (previousBaseline == null) settings.edit().remove(key).apply();
                else settings.edit().putInt(key, previousBaseline).apply();
            }
            return null;
        });
        InstrumentationRegistry.getInstrumentation().runOnMainSync(testOnUi);
        testOnUi.get();
    }
}
