# System and browser test results

Run: 2026-12-16T15:40:46.379Z against http://localhost:8080/api and http://localhost:5173. Lockout config: N=5, T=1 min.

| ID | Title | Status |
|---|---|---|
| ST-01 | End-to-end: sign up, log in, master data, booking to CONDUCTED, expense, dashboard | PASS |
| ST-02 | Cancel-day for one guide and date, then the paged and sorted list reflects it | PASS |
| ST-03 | Every Postman request for sections 1-8 with no token, an expired token and a forged token gets 401 | PASS |
| FT-49 | (SF50) clear messages on invalid sign-up and login forms; each page links to the other | PASS |
| IT-10 | (SF45, SF49, SF50) pages <-> auth endpoints: sign up, log in, token stored, dashboard shown | PASS |
| FT-48 | (SF49) log out from the dashboard: token removed, user on login page; reload stays logged out | PASS |
| ST-04 | (SF47, SF51) lockout from the login page: N=5 wrong passwords, then the correct one; allowed after T=1 min | PASS |
| ST-05 | (SF49, SF50 usability) a new user signs up, logs in, uses the dashboard and logs out | PASS |
| ST-06 | Performance under load | NOT RUN |
| ST-07 | Browser and device compatibility | NOT RUN |

## ST-01 PASS

- PASS: sign up (HTTP 201)
- PASS: log in returns a token (HTTP 200)
- PASS: create language
- PASS: create vehicle
- PASS: create guide with the vehicle and the language (Tour guide saved successfully)
- PASS: guide linked to vehicle and language
- PASS: create tourist
- PASS: book a tour (Tour booking saved successfully)
- PASS: new booking is BOOKED
- PASS: BOOKED -> PAID
- PASS: PAID -> CONDUCTED
- PASS: record an expense (Tour expense saved successfully)
- PASS: expense appears under the passport
- PASS: dashboard totalBookings +1 (0 -> 1)
- PASS: dashboard conducted +1
- PASS: dashboard expense total +75,000

## ST-02 PASS

- PASS: G1 booking 1 on day D
- PASS: G1 booking on day D+1
- PASS: G2 booking on day D
- PASS: cancel-day accepted (1 tour bookings cancelled)
- PASS: G1's booking on D is CANCELLED ({"a":"CANCELLED","d":"BOOKED","e":"BOOKED"})
- PASS: G1's booking on D+1 is untouched
- PASS: G2's booking on D is untouched
- PASS: paged list is sorted by date, descending
- PASS: paged list shows the cancelled booking as CANCELLED
- Note: The report asks for 3 G1 bookings on day D. The API accepts only one: bookings 2 and 3 got HTTP 409 / 409 ("Tour guide is already booked on that date"). That rule is not in the SRS. The test continues with 1 G1 booking on D.

## ST-03 PASS

- PASS: control: a token signed with the real secret is accepted, so the expired and forged tokens below differ only in expiry or signature
- PASS: 50 Postman entries found (entries without a URL are skipped)
- PASS: 147 calls (49 requests with a URL x 3 tokens) all returned 401 with the JSON error body
- PASS: no data changed ({"languages":1,"vehicles":1,"tourists":2,"tour-guides":3,"tour-bookings":4,"tour-expenses":1})

## FT-49 PASS

- PASS: empty sign-up form: a message next to each of the 4 fields (Full name is required | Email is required | Password is required | Please confirm your password)
- PASS: invalid email message (Email address is not valid | Password must be at least 8 characters and include a letter and a number | Passwords do not match)
- PASS: weak password message
- PASS: confirmation mismatch message
- PASS: server message for a registered email is shown (An account with that email already exists)
- PASS: sign-up page links to the login page
- PASS: link opens the login page
- PASS: empty login form: a message for email and password (Email is required | Password is required)
- PASS: wrong credentials: generic message shown (Invalid email or password)
- PASS: user stays on the login page
- PASS: login page links to the sign-up page
- PASS: link opens the sign-up page

## IT-10 PASS

- PASS: sign-up confirmed and user sent to login (Account created successfully. You can now log in.)
- PASS: valid login opens the dashboard
- PASS: token and expiry stored in the browser

## FT-48 PASS

- PASS: user sent to the login page
- PASS: token removed from client storage
- PASS: opening /dashboard again redirects to login
- Note: OBS: the "You have been logged out." notice is not shown. ProtectedRoute redirects to /login first and its redirect replaces the navigation state that carries the notice. The SRS does not require a notice, so this is not a FAIL.

## ST-04 PASS

- PASS: attempts 1-4: same generic message (Invalid email or password | Invalid email or password | Invalid email or password | Invalid email or password)
- PASS: attempt 5: account blocked (Too many failed login attempts. Try again in 1 minute(s).)
- PASS: correct password refused while blocked (Too many failed login attempts. Try again in 1 minute(s).)
- PASS: after T the correct password logs in (navigated to /dashboard)

## ST-05 PASS

- PASS: opening the site while logged out shows the login page
- PASS: signed up and returned to login with a confirmation
- PASS: logged in and reached the dashboard
- PASS: navigation to bookings works
- PASS: bookings page loads without an error message
- PASS: navigation to tourists works
- PASS: tourists page loads without an error message
- PASS: navigation to guides works
- PASS: guides page loads without an error message
- PASS: logged out and returned to the login page
- Note: Usability judged against the SRS wording only (clear messages, working links, logout). This is a scripted walkthrough, not an observed user session.

## ST-06 NOT RUN

- Note: No target or workload in the SRS.

## ST-07 NOT RUN

- Note: No browser or device matrix in the SRS. Only headless Chrome on macOS was used.
