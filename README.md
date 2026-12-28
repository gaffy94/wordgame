# wordgame
Fun Word Game with References to Popular Terms You need to know about during this Corona Virus Epidemic

## Scored timed attempts

Serve the application over HTTPS and open the same-origin page at `/`. Configure
TLS on the servlet container or use a trusted TLS proxy that reports secure
requests to Spring. Provision each player's email and BCrypt password hash in
`users.email` and `users.password_hash`. Accounts without a hash cannot sign in.
The former automatic account creation flow is disabled.

POST form fields `username` (email) and `password` to `/login`. The browser
manages a Secure, HttpOnly session cookie. Sessions are local to the servlet
container and expire at 30 minutes idle or on logout. Use sticky sessions
when running multiple instances.

POST JSON `{"mode":"EASY"}` to `/api/anagram/attempts`. Supported modes are
EASY, MEDIUM and HARD. A 200 response contains the attempt ID, player ID,
mode, startedAt and expiresAt. Times and the X-Server-Time header use Unix
milliseconds. Starts reuse an active attempt for the same account and mode
until its 120 seconds elapse. A 401 requires sign-in. Retry a 503 with the
same mode. The browser only starts its display timer after a successful start.

Run the Java tests with Maven and the browser logic tests with
`node --test src/test/js/game.test.js`.
