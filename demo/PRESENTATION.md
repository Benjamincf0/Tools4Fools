# Four-minute demo

## Before presenting

- Run the setup in `demo/README.md` on the presentation laptop on the day of the demo.
- Check that both servers are running. Use `demo_manager`, `demo_customer` and `demo_employee`; the shared local demo password is `DemoPass321!`.
- Confirm an upcoming workshop has available seats and that the employee can see the prepared rental under Awaiting pickup. Do not process it before presenting unless you reset the demo database.
- Use separate browser profiles or log out between roles. Payments are simulated.

## Yaroslav — manager (0:00–2:00)

- **0:00–0:20:** Introduce the hardware store system and log in as `demo_manager`.
- **0:20–1:00:** Open Inventory. Show the preloaded cordless drill type and physical tools. Explain that the type describes the product and rate while each tool has its own serial number. If time permits, add another type.
- **1:00–1:35:** Open Manage workshops. Show the prepared workshop and its instructor, date, price and capacity. If there is time, schedule another workshop with a non-overlapping instructor time at least two days away.
- **1:35–1:55:** Open Employees and show where a manager creates an employee account.
- **1:55–2:00:** Hand over: “Now we’ll see the customer and employee flows.”

## Hamza — customer and employee (2:00–4:00)

- **2:00–2:15:** Log out and log in as `demo_customer`. Mention signup is available from the header.
- **2:15–2:40:** Open Tools → Power Tools → Cordless drill. Choose today and tomorrow, add one to the cart and open it. One drill is already reserved for the prepared employee rental; two remain for the customer demo.
- **2:40–3:00:** Open Workshops, select the prepared future workshop and register. Use a customer who has not already registered.
- **3:00–3:15:** Log out and log in as `demo_employee`.
- **3:15–3:40:** Open Rentals → Awaiting pickup, find the prepared rental, open Record checkout, and record pickup.
- **3:40–4:00:** Open the checked-out rental, process its return, and show the tool awaiting inspection if time permits.

The prepared rental belongs to the same demo customer and is separate from the cart. The customer checkout button creates another rental if you choose to demonstrate it; use that instead of the workshop if the team prefers to emphasize the complete rental path.
