package com.example.swapfashion;

import android.content.Context;

import com.example.swapfashion.SupabaseClient.Callback;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.util.List;

/**
 * BACKEND: every question the app asks your Supabase database lives here.
 * Screens never build URLs themselves, they just call these methods.
 */
public class Repository {

    private static final Type LIST_PROFILE = new TypeToken<List<Models.Profile>>() { }.getType();
    private static final Type LIST_ITEM    = new TypeToken<List<Models.Item>>() { }.getType();
    private static final Type LIST_CART    = new TypeToken<List<Models.CartRow>>() { }.getType();
    private static final Type LIST_NOTIF   = new TypeToken<List<Models.Notif>>() { }.getType();
    private static final Type LIST_CONV    = new TypeToken<List<Models.Conversation>>() { }.getType();
    private static final Type LIST_MSG     = new TypeToken<List<Models.Message>>() { }.getType();
    private static final Type LIST_CATEGORY = new TypeToken<List<Models.Category>>() { }.getType();
    private static final Type LIST_BID     = new TypeToken<List<Models.Bid>>() { }.getType();
    private static final Type LIST_FEEDBACK = new TypeToken<List<Models.Feedback>>() { }.getType();
    private static final Type LIST_ORDER   = new TypeToken<List<Models.OrderRow>>() { }.getType();

    // "*" = all item columns, plus the owner's name and rating from the profiles table
    private static final String ITEM_SELECT = "*,profiles!owner_id(full_name,rating,bio)";

    private final SupabaseClient c;
    private final Gson gson = new Gson();

    public Repository(Context ctx) { c = SupabaseClient.get(ctx); }

    public String myId() { return c.userId(); }

    // ---------------- PROFILE ----------------
    public void getMyProfile(Callback<Models.Profile> cb) {
        c.run(() -> {
            String r = c.request("GET", "/rest/v1/profiles?select=*&id=eq." + myId(), null, null);
            List<Models.Profile> list = gson.fromJson(r, LIST_PROFILE);
            return list.isEmpty() ? null : list.get(0);
        }, cb);
    }

    public void getProfile(String userId, Callback<Models.Profile> cb) {
        c.run(() -> {
            String r = c.request("GET", "/rest/v1/profiles?select=*&id=eq." + userId, null, null);
            List<Models.Profile> list = gson.fromJson(r, LIST_PROFILE);
            return list.isEmpty() ? null : list.get(0);
        }, cb);
    }

    /** Edit my own name, student number and bio. */
    public void updateMyProfile(String fullName, String studentNo, String bio, Callback<Void> cb) {
        c.run(() -> {
            JsonObject o = new JsonObject();
            o.addProperty("full_name", fullName);
            o.addProperty("student_no", studentNo);
            o.addProperty("bio", bio);
            c.request("PATCH", "/rest/v1/profiles?id=eq." + myId(), o.toString(), "return=minimal");
            return null;
        }, cb);
    }

    // ---------------- ITEMS ----------------
    /** category: "formal", "casual", "cosplay", "sports" or "all".  query: search text or null. */
    public void getItems(String category, String query, Callback<List<Models.Item>> cb) {
        c.run(() -> {
            StringBuilder p = new StringBuilder("/rest/v1/items?select=" + ITEM_SELECT
                    + "&status=eq.available&approval=eq.approved&order=created_at.desc&limit=60");
            if (category != null && !category.equals("all")) p.append("&category=eq.").append(category);
            if (query != null && !query.trim().isEmpty()) {
                p.append("&name=ilike.*").append(enc(query.trim())).append("*");
            }
            return (List<Models.Item>) gson.fromJson(c.request("GET", p.toString(), null, null), LIST_ITEM);
        }, cb);
    }

    public void getItem(String id, Callback<Models.Item> cb) {
        c.run(() -> {
            String r = c.request("GET", "/rest/v1/items?select=" + ITEM_SELECT + "&id=eq." + id, null, null);
            List<Models.Item> list = gson.fromJson(r, LIST_ITEM);
            if (list.isEmpty()) throw new Exception("Item not found");
            return list.get(0);
        }, cb);
    }

    /** Delete one of MY items (the database only lets the owner do this). */
    public void deleteItem(String itemId, Callback<Void> cb) {
        c.run(() -> {
            c.request("DELETE", "/rest/v1/items?id=eq." + itemId + "&owner_id=eq." + myId(), null, "return=minimal");
            return null;
        }, cb);
    }

    public void getMyItems(Callback<List<Models.Item>> cb) {
        c.run(() -> (List<Models.Item>) gson.fromJson(
                c.request("GET", "/rest/v1/items?select=*&status=eq.available&owner_id=eq." + myId()
                        + "&order=created_at.desc", null, null), LIST_ITEM), cb);
    }

    /** Uploads the photo (if any) and then inserts the new listing. */
    public void createItem(String name, String category, String size, boolean allowSwap, boolean allowBuy, boolean allowBid, Double price,
                           String description, byte[] imageBytes, String mime, String ext,
                           Callback<Void> cb) {
        c.run(() -> {
            String imageUrl = null;
            if (imageBytes != null) {
                String path = myId() + "/" + java.util.UUID.randomUUID() + "." + ext;
                imageUrl = c.uploadImage(imageBytes, mime, path);
            }
            JsonObject o = new JsonObject();
            o.addProperty("owner_id", myId());
            o.addProperty("name", name);
            o.addProperty("category", category);
            o.addProperty("size", size);
            o.addProperty("listing_type", (allowBuy || allowBid) ? "buy" : "swap");
            o.addProperty("allow_swap", allowSwap);
            o.addProperty("allow_buy", allowBuy);
            o.addProperty("allow_bid", allowBid);
            if (price != null) o.addProperty("price", price);
            if (description != null && !description.isEmpty()) o.addProperty("description", description);
            if (imageUrl != null) o.addProperty("image_url", imageUrl);
            c.request("POST", "/rest/v1/items", o.toString(), "return=minimal");
            return null;
        }, cb);
    }

    // ---------------- CART ----------------
    public void addToCart(String itemId, Callback<Void> cb) {
        c.run(() -> {
            JsonObject o = new JsonObject();
            o.addProperty("user_id", myId());
            o.addProperty("item_id", itemId);
            // ignore-duplicates: adding the same item twice does nothing
            c.request("POST", "/rest/v1/cart_items?on_conflict=user_id,item_id", o.toString(),
                    "resolution=ignore-duplicates,return=minimal");
            return null;
        }, cb);
    }

    public void getCart(Callback<List<Models.CartRow>> cb) {
        c.run(() -> (List<Models.CartRow>) gson.fromJson(
                c.request("GET", "/rest/v1/cart_items?select=id,item_id,items(" + ITEM_SELECT + ")&user_id=eq."
                        + myId() + "&order=created_at.asc", null, null), LIST_CART), cb);
    }

    public void getCartCount(Callback<Integer> cb) {
        c.run(() -> {
            String r = c.request("GET", "/rest/v1/cart_items?select=id&user_id=eq." + myId(), null, null);
            return gson.fromJson(r, JsonArray.class).size();
        }, cb);
    }

    public void removeFromCart(String cartRowId, Callback<Void> cb) {
        c.run(() -> {
            c.request("DELETE", "/rest/v1/cart_items?id=eq." + cartRowId, null, null);
            return null;
        }, cb);
    }

    public void clearCart(Callback<Void> cb) {
        c.run(() -> {
            c.request("DELETE", "/rest/v1/cart_items?user_id=eq." + myId(), null, null);
            return null;
        }, cb);
    }

    // ---------------- CHECKOUT ----------------
    /** Calls the place_order() function you created in the SQL script. */
    public void placeOrder(List<String> itemIds, List<String> offeredIds, String mode,
                           String dateIso, String time, Callback<Integer> cb) {
        c.run(() -> {
            JsonObject o = new JsonObject();
            o.add("p_item_ids", toJsonArray(itemIds));
            o.add("p_offered_ids", toJsonArray(offeredIds));
            o.addProperty("p_mode", mode);
            o.addProperty("p_date", dateIso);
            o.addProperty("p_time", time);
            String r = c.request("POST", "/rest/v1/rpc/place_order", o.toString(), null);
            return Integer.parseInt(r.trim());
        }, cb);
    }

    // ---------------- NOTIFICATIONS ----------------
    public void getNotifications(Callback<List<Models.Notif>> cb) {
        c.run(() -> (List<Models.Notif>) gson.fromJson(
                c.request("GET", "/rest/v1/notifications?select=*&user_id=eq." + myId()
                        + "&order=created_at.desc&limit=60", null, null), LIST_NOTIF), cb);
    }

    public void markNotificationRead(String id, Callback<Void> cb) {
        c.run(() -> {
            c.request("PATCH", "/rest/v1/notifications?id=eq." + id, "{\"is_read\":true}", "return=minimal");
            return null;
        }, cb);
    }

    public void markAllNotificationsRead(Callback<Void> cb) {
        c.run(() -> {
            c.request("PATCH", "/rest/v1/notifications?user_id=eq." + myId() + "&is_read=eq.false",
                    "{\"is_read\":true}", "return=minimal");
            return null;
        }, cb);
    }

    public void getUnreadNotificationCount(Callback<Integer> cb) {
        c.run(() -> {
            String r = c.request("GET", "/rest/v1/notifications?select=id&is_read=eq.false&user_id=eq."
                    + myId(), null, null);
            return gson.fromJson(r, JsonArray.class).size();
        }, cb);
    }

    // ---------------- INBOX & CHAT ----------------
    public void getConversations(Callback<List<Models.Conversation>> cb) {
        c.run(() -> (List<Models.Conversation>) gson.fromJson(
                c.request("GET", "/rest/v1/conversations?select=*,p1:profiles!user_one(full_name),"
                        + "p2:profiles!user_two(full_name)&order=last_message_at.desc", null, null), LIST_CONV), cb);
    }

    /** Finds the chat with this student or creates it. Returns the conversation id. */
    public void openConversation(String otherUserId, String tag, Callback<String> cb) {
        c.run(() -> {
            JsonObject o = new JsonObject();
            o.addProperty("p_other", otherUserId);
            o.addProperty("p_tag", tag);
            String r = c.request("POST", "/rest/v1/rpc/get_or_create_conversation", o.toString(), null);
            return gson.fromJson(r, String.class);
        }, cb);
    }

    public void getMessages(String conversationId, Callback<List<Models.Message>> cb) {
        c.run(() -> (List<Models.Message>) gson.fromJson(
                c.request("GET", "/rest/v1/messages?select=*&conversation_id=eq." + conversationId
                        + "&order=created_at.asc", null, null), LIST_MSG), cb);
    }

    public void sendMessage(String conversationId, String text, Callback<Void> cb) {
        c.run(() -> {
            JsonObject o = new JsonObject();
            o.addProperty("conversation_id", conversationId);
            o.addProperty("sender_id", myId());
            o.addProperty("body", text);
            c.request("POST", "/rest/v1/messages", o.toString(), "return=minimal");
            return null;
        }, cb);
    }

    // ---------------- PROFILE STATS ----------------
    public void getMyOrders(Callback<List<Models.OrderRow>> cb) {
        c.run(() -> (List<Models.OrderRow>) gson.fromJson(
                c.request("GET", "/rest/v1/orders?select=mode,status&buyer_id=eq." + myId(), null, null),
                LIST_ORDER), cb);
    }

    // ---------------- ORDERS LIST + ACTIONS ----------------
    private static final Type LIST_ORDER_FULL = new TypeToken<List<Models.Order>>() { }.getType();

    /** asSeller=false -> orders I made. asSeller=true -> orders other students made on MY items. */
    public void getOrders(boolean asSeller, Callback<List<Models.Order>> cb) {
        c.run(() -> {
            String col = asSeller ? "seller_id" : "buyer_id";
            String path = "/rest/v1/orders?select=*,order_items(role,price,items(*)),"
                    + "buyer:profiles!buyer_id(full_name),seller:profiles!seller_id(full_name)"
                    + "&" + col + "=eq." + myId() + "&order=created_at.desc";
            return (List<Models.Order>) gson.fromJson(c.request("GET", path, null, null), LIST_ORDER_FULL);
        }, cb);
    }

    /** action: cancel | accept | decline | complete  (runs order_action from 06_orders_actions.sql) */
    public void orderAction(String orderId, String action, Callback<Void> cb) {
        c.run(() -> {
            JsonObject o = new JsonObject();
            o.addProperty("p_order_id", orderId);
            o.addProperty("p_action", action);
            c.request("POST", "/rest/v1/rpc/order_action", o.toString(), null);
            return null;
        }, cb);
    }

    // ---------------- helpers ----------------
    private static String enc(String s) throws Exception {
        return URLEncoder.encode(s, "UTF-8").replace("+", "%20");
    }

    // ---------------- BIDDING ----------------
    public void placeBid(String itemId, double amount, Callback<Void> cb) {
        c.run(() -> {
            JsonObject o = new JsonObject();
            o.addProperty("p_item_id", itemId);
            o.addProperty("p_amount", amount);
            c.request("POST", "/rest/v1/rpc/place_bid", o.toString(), null);
            return null;
        }, cb);
    }

    public void getBidInfo(String itemId, Callback<Models.BidInfo> cb) {
        c.run(() -> {
            JsonObject o = new JsonObject();
            o.addProperty("p_item_id", itemId);
            // closes any finished auctions first (winner's item goes to their cart)
            try { c.request("POST", "/rest/v1/rpc/finalize_auctions", "{}", null); } catch (Exception ignored) { }
            return gson.fromJson(c.request("POST", "/rest/v1/rpc/bid_info", o.toString(), null), Models.BidInfo.class);
        }, cb);
    }

    public void finalizeAuctions(Callback<Void> cb) {
        c.run(() -> { c.request("POST", "/rest/v1/rpc/finalize_auctions", "{}", null); return null; }, cb);
    }

    /** received = true: bids on MY items (I am the seller). false: bids I placed. */
    public void getBids(boolean received, Callback<List<Models.Bid>> cb) {
        String who = received ? "seller_id" : "bidder_id";
        c.run(() -> (List<Models.Bid>) gson.fromJson(
                c.request("GET", "/rest/v1/bids?select=*,items(name,size,price),bidder:profiles!bidder_id(full_name,email)&"
                        + who + "=eq." + myId() + "&order=created_at.desc", null, null), LIST_BID), cb);
    }

    // ---------------- ADMIN DASHBOARD ----------------
    /** @return {users, items, pending, feedback}. Only works for the admin e-mail. */
    public void adminStats(Callback<int[]> cb) {
        c.run(() -> {
            JsonObject o = com.google.gson.JsonParser.parseString(
                    c.request("POST", "/rest/v1/rpc/admin_stats", "{}", null)).getAsJsonObject();
            return new int[]{o.get("users").getAsInt(), o.get("items").getAsInt(),
                    o.get("pending").getAsInt(), o.get("feedback").getAsInt()};
        }, cb);
    }

    public void adminGetUsers(Callback<List<Models.Profile>> cb) {
        c.run(() -> (List<Models.Profile>) gson.fromJson(
                c.request("GET", "/rest/v1/profiles?select=*&order=created_at.desc&limit=300", null, null), LIST_PROFILE), cb);
    }

    public void adminSetBanned(String userId, boolean banned, Callback<Void> cb) {
        c.run(() -> {
            c.request("PATCH", "/rest/v1/profiles?id=eq." + userId,
                    "{\"is_banned\":" + banned + "}", "return=minimal");
            return null;
        }, cb);
    }

    /** approval = "pending", "approved" or "removed" */
    public void adminGetItems(String approval, Callback<List<Models.Item>> cb) {
        c.run(() -> (List<Models.Item>) gson.fromJson(
                c.request("GET", "/rest/v1/items?select=" + ITEM_SELECT + "&approval=eq." + approval
                        + "&order=created_at.desc&limit=200", null, null), LIST_ITEM), cb);
    }

    public void adminSetApproval(String itemId, String approval, Callback<Void> cb) {
        c.run(() -> {
            c.request("PATCH", "/rest/v1/items?id=eq." + itemId,
                    "{\"approval\":\"" + approval + "\"}", "return=minimal");
            return null;
        }, cb);
    }

    public void getCategories(Callback<List<Models.Category>> cb) {
        c.run(() -> (List<Models.Category>) gson.fromJson(
                c.request("GET", "/rest/v1/categories?select=*&order=label.asc", null, null), LIST_CATEGORY), cb);
    }

    /** Any student: add a category (if it already exists nothing changes). Returns the category. */
    public void addCategory(String label, Callback<Models.Category> cb) {
        c.run(() -> {
            String clean = label.trim();
            String code = clean.toLowerCase().replaceAll("[^a-z0-9]", "");
            if (code.length() < 2 || clean.length() > 30) throw new Exception("Use 2-30 letters or numbers");
            JsonObject o = new JsonObject();
            o.addProperty("name", code);
            o.addProperty("label", clean.substring(0, 1).toUpperCase() + clean.substring(1));
            c.request("POST", "/rest/v1/categories?on_conflict=name", o.toString(), "resolution=ignore-duplicates,return=minimal");
            Models.Category cat = new Models.Category();
            cat.name = code;
            cat.label = o.get("label").getAsString();
            return cat;
        }, cb);
    }

    public void adminAddCategory(String label, Callback<Void> cb) {
        c.run(() -> {
            JsonObject o = new JsonObject();
            o.addProperty("name", label.toLowerCase().replaceAll("[^a-z0-9]", ""));
            o.addProperty("label", label);
            c.request("POST", "/rest/v1/categories", o.toString(), "return=minimal");
            return null;
        }, cb);
    }

    public void adminDeleteCategory(String name, Callback<Void> cb) {
        c.run(() -> {
            try {
                c.request("DELETE", "/rest/v1/categories?name=eq." + URLEncoder.encode(name, "UTF-8"), null, "return=minimal");
            } catch (java.io.IOException e) {
                throw new java.io.IOException("This category still has items. Remove or move them first.");
            }
            return null;
        }, cb);
    }

    // ---------------- FEEDBACK ----------------
    public void sendFeedback(String category, int rating, String message, Callback<Void> cb) {
        c.run(() -> {
            JsonObject o = new JsonObject();
            o.addProperty("user_id", myId());
            o.addProperty("category", category);
            if (rating > 0) o.addProperty("rating", rating);
            o.addProperty("message", message);
            c.request("POST", "/rest/v1/feedback", o.toString(), "return=minimal");
            return null;
        }, cb);
    }

    /** true only if the signed-in e-mail is listed in the admins table. */
    public void isAdmin(Callback<Boolean> cb) {
        c.run(() -> Boolean.parseBoolean(
                c.request("POST", "/rest/v1/rpc/is_admin", "{}", null).trim()), cb);
    }

    /** Admin only: the database refuses this for everybody else. */
    public void getAllFeedback(Callback<List<Models.Feedback>> cb) {
        c.run(() -> (List<Models.Feedback>) gson.fromJson(
                c.request("GET", "/rest/v1/feedback?select=*,profiles(full_name,email)&order=created_at.desc&limit=200",
                        null, null), LIST_FEEDBACK), cb);
    }

    public void deleteFeedback(String id, Callback<Void> cb) {
        c.run(() -> {
            c.request("DELETE", "/rest/v1/feedback?id=eq." + id, null, "return=minimal");
            return null;
        }, cb);
    }

    private static JsonArray toJsonArray(List<String> list) {
        JsonArray a = new JsonArray();
        if (list != null) for (String s : list) a.add(s);
        return a;
    }
}
