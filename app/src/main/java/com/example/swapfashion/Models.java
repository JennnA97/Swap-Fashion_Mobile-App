package com.example.swapfashion;

import java.text.DecimalFormat;

/**
 * DATA MODELS. Each class matches one table (or a join) in Supabase.
 * The field names are EXACTLY the column names, so Gson fills them automatically.
 */
public class Models {

    public static class Profile {
        public String id;
        public String email;
        public String full_name;
        public String student_no;
        public String avatar_url;
        public Double rating;
        public boolean is_banned;
        public String bio;

        public String displayName() {
            return full_name != null && !full_name.trim().isEmpty() ? full_name : "Warrior";
        }
        public String ratingText() {
            return rating == null ? "5.0" : String.format(java.util.Locale.US, "%.1f", rating);
        }
    }

    public static class Item {
        public String id;
        public String owner_id;
        public String name;
        public String category;
        public String size;
        public String listing_type;   // "swap" or "buy" (kept in sync by the database)
        public boolean allow_swap;
        public boolean allow_buy;
        public boolean allow_bid;
        public String won_by;         // winner of the auction, if any
        public Double price;
        public String description;
        public String image_url;
        public String status;
        public String approval;       // pending / approved / removed
        public Profile profiles;      // the owner (joined from the profiles table)

        public boolean canSwap() { return allow_swap; }
        public boolean canBuy()  { return allow_buy; }
        public boolean canBid()  { return allow_bid; }
        /** has a price (Buy or Bid) */
        public boolean isBuy()   { return allow_buy || allow_bid; }

        /** "Swap · Buy · Bid" - only the modes this listing allows */
        public String modesText() {
            java.util.List<String> m = new java.util.ArrayList<>();
            if (allow_swap) m.add("Swap");
            if (allow_buy) m.add("Buy");
            if (allow_bid) m.add("Bid");
            return m.isEmpty() ? "Swap" : android.text.TextUtils.join(" · ", m);
        }

        public String priceText() {
            return isBuy() && price != null ? peso(price) : "Open to swap";
        }
        public String categoryLabel() {
            if (category == null || category.isEmpty()) return "";
            return category.substring(0, 1).toUpperCase() + category.substring(1);
        }
        public String metaText() { return categoryLabel() + " · Size " + size; }
    }

    /** One row of the cart table, with its item joined in. */
    public static class CartRow {
        public String id;
        public String item_id;
        public Item items;
    }

    public static class Notif {
        public String id;
        public String type;           // "swap" or "purchase"
        public String title;
        public String body;
        public boolean is_read;
        public String created_at;
        public String related_user;   // the other student this is about (may be null)
        public String item_id;        // the item this is about (may be null)
    }

    public static class Conversation {
        public String id;
        public String user_one;
        public String user_two;
        public String tag;            // "Purchase" or "Swap"
        public String last_message;
        public String last_message_at;
        public Profile p1;            // profile of user_one
        public Profile p2;            // profile of user_two

        public boolean otherIsOne(String myId) { return !myId.equals(user_one); }
        public String otherId(String myId)     { return otherIsOne(myId) ? user_one : user_two; }
        public String otherName(String myId) {
            Profile p = otherIsOne(myId) ? p1 : p2;
            return p != null ? p.displayName() : "Student";
        }
    }

    public static class Message {
        public String id;
        public String conversation_id;
        public String sender_id;
        public String body;
        public String created_at;
    }

    public static class OrderRow {
        public String mode;           // "purchase" or "swap"
        public String status;         // pending / accepted / declined / completed
    }

    // ---------- helper ----------
    public static class Bid {
        public String id;
        public String item_id;
        public String bidder_id;
        public String seller_id;
        public double amount;
        public String status;          // pending / accepted / declined
        public String created_at;
        public Item items;             // the item (joined)
        public Profile bidder;         // who bid (joined)
    }

    /** What anybody may know about an auction. Never contains amounts of other people. */
    public static class BidInfo {
        public int bid_count;
        public String ends_at;          // ISO time, null = no auction
        public boolean ended;
        public Double my_top;           // my own highest bid (null if none)
        public java.util.List<Recent> recent;
        public static class Recent { public String name; public String at; }
    }

    public static class Category {
        public String name;            // short code, e.g. "formal"
        public String label;           // shown to people, e.g. "Formal"

        public String emoji() {
            switch (name == null ? "" : name) {
                case "formal":  return "\uD83D\uDC54";
                case "casual":  return "\uD83D\uDC55";
                case "cosplay": return "\uD83C\uDFAD";
                case "sports":  return "\uD83C\uDFC0";
                default:        return "\uD83C\uDFF7";
            }
        }

        public static java.util.List<Category> defaults() {
            java.util.List<Category> l = new java.util.ArrayList<>();
            String[][] d = {{"formal", "Formal"}, {"casual", "Casual"}, {"cosplay", "Cosplay"}, {"sports", "Sports"}};
            for (String[] x : d) { Category c = new Category(); c.name = x[0]; c.label = x[1]; l.add(c); }
            return l;
        }
    }

    // ---------- orders (My Purchases / My Swaps) ----------
    public static class Order {
        public String id;
        public String buyer_id;
        public String seller_id;
        public String mode;            // purchase / swap
        public String status;          // pending / accepted / declined / completed / cancelled
        public String created_at;
        public java.util.List<OrderLine> order_items;
        public Profile buyer;
        public Profile seller;

        /** The words used on the profile screen */
        public String statusLabel() {
            boolean swap = "swap".equals(mode);
            switch (status == null ? "" : status) {
                case "pending":   return swap ? "Offered" : "To Pay";
                case "accepted":  return "To Meet";
                case "declined":  return "Declined";
                case "completed": return "Completed";
                case "cancelled": return "Cancelled";
                default:          return String.valueOf(status);
            }
        }
    }

    public static class OrderLine {
        public String role;            // requested / offered
        public Double price;
        public Item items;
    }

    public static class Feedback {
        public String id;
        public String category;        // bug / suggestion / complaint / other
        public Integer rating;         // 1-5 stars (may be null)
        public String message;
        public String created_at;
        public Profile profiles;       // who sent it (joined)
    }

    public static String peso(double amount) {
        return "₱" + new DecimalFormat("#,##0.##").format(amount);
    }
}
