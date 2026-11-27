package com.example.swapfashion;

import android.content.Context;
import android.content.Intent;

/** One place that opens a chat with any student: looks up the name, opens/creates the conversation, starts ChatActivity. */
public class ChatLauncher {

    public static void open(Context ctx, Repository repo, String otherUserId, String tag) {
        repo.getProfile(otherUserId, Ui.ok(ctx, p -> {
            final String name = p != null ? p.displayName() : "Student";
            repo.openConversation(otherUserId, tag, Ui.ok(ctx, convId -> {
                Intent i = new Intent(ctx, ChatActivity.class);
                i.putExtra("conv_id", convId);
                i.putExtra("name", name);
                ctx.startActivity(i);
            }));
        }));
    }
}
