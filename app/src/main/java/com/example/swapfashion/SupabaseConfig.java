package com.example.swapfashion;

/** Your Supabase project settings. Copied from the app.js of your web version. */
public class SupabaseConfig {

    // Supabase dashboard > Project Settings > API > "Project URL"
    public static final String URL = "https://mqaudccpacvklghpkfwv.supabase.co";

    // Supabase dashboard > Project Settings > API > "anon" / "publishable" key.
    // It is safe to put in an app because Row Level Security protects the data.
    // NEVER put the "service_role" / "secret" key in the app.
    public static final String ANON_KEY = "sb_publishable_DTeZUgVjLYuwqn6rBtbamQ_QRETu_Pz";

    // Name of the Storage bucket created by the SQL script (item photos)
    public static final String BUCKET = "item-images";

    // Only needed for the optional "Sign in with Google" part (Part 12).
    // This is the *Web application* OAuth client ID from Google Cloud Console.
    public static final String WEB_CLIENT_ID = "444991159606-botttmmgjoa91thjj0tovshj8o957ko2.apps.googleusercontent.com";
}
