# Swap Fashion

A student clothes **swap / buy / bid** marketplace for University of the East (UE) Caloocan students.
Android app (Java) with a Supabase backend.

> Status: working properly, open for improvement.

## Features

**Students**
- Sign up / sign in with a UE e-mail (`@ue.edu.ph`) or Google
- Post items with a photo, category, size and one or more modes: **Swap**, **Buy**, **Bid**
- Auction bidding with hidden amounts, a countdown, and the highest bid wins
- Cart, orders (To Pay, To Meet, Completed, Offered...) with cancel
- Buyer and seller chat, tappable notifications
- Profile with bio, My Items, My Bids, feedback form
- Add your own category

**Admin**
- Admin-only login (restricted to approved e-mails)
- Dashboard with manage users (ban / unban), remove listings, manage categories
- Read student feedback

## Tech

| Part    | Used |
|---------|------|
| App     | Java, XML layouts, Material 3, RecyclerView |
| Network | OkHttp, Gson, Glide (images) |
| Backend | Supabase (Auth, PostgREST, Storage, Row Level Security) |
| Min SDK | 26 (Android 8.0) |

## Security notes
- Never put the Supabase **service_role / secret** key in the app. Only the publishable key.
- Data access is protected by Row Level Security in the database.
- Create your admin accounts yourself and use strong passwords.
  
## Team
Built as a school project for UE Caloocan by:
- Jennilie Adame
- Ashley Astor
- Kim Patrick Ayag
