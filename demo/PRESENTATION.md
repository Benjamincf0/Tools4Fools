# Four-minute demo: discounts and reviews

## Before presenting

- Run `node demo/start.mjs` on the presentation laptop on the day of the demo. Wait for all three tabs to open and finish loading.
- The **manager / Discounts** tab is for Yaroslav; the **customer / Reviews** tab is for Hamza. The **employee / Rentals** tab is also ready with a rental awaiting pickup. All three use separate local browser sessions and the same seeded database. Keep the addresses exactly as printed.
- Confirm the manager tab shows an active 10% bulk discount, and the customer tab shows the cordless drill and an enabled review form. Do not submit the customer's review before presenting unless you restart the demo for fresh data.
- The preloaded customer has picked up a drill, so the app permits that account to leave a review. Prices and payments in the demo are simulated.

## Yaroslav — discounts (0:00–2:00)

- **0:00–0:20:** Introduce Tools4Fools and point out that you are signed in as a manager on the Discounts page.
- **0:20–0:55:** Show the active 10% discount. Explain its bulk-rental rule, threshold of two tools, eligible cordless drill, and dates.
- **0:55–1:40:** Select New discount and demonstrate the available rule, amount, applicable tool and date fields. Create a second discount only if the rehearsal confirms you have time; otherwise show the fields and return to the list.
- **1:40–2:00:** Point out the active, scheduled and ended tabs, then hand over to Hamza.

## Hamza — reviews (2:00–4:00)

- **2:00–2:20:** Switch to the already signed-in customer tab. Introduce the cordless drill and scroll to Reviews.
- **2:20–2:40:** Explain that this customer previously rented and picked up the tool, making them eligible to review it.
- **2:40–3:15:** Choose a star rating, enter a short comment such as “Easy to use and worked well,” and select Leave review. Show the new review and updated average.
- **3:15–3:40:** Change the rating or comment and select Update review. Point out the option to delete it.
- **3:40–4:00:** Summarize: the manager controls discounts; eligible customers can review tools they have rented.

To rehearse again from a clean state, stop the demo with Ctrl+C and rerun `node demo/start.mjs`. Each run creates a fresh local demo database and new browser storage; earlier demo databases remain until deliberately removed.
