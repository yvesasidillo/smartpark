"SmartPark" is a technology company developing an intelligent parking management system for
urban areas. The company is aiming to optimize the use of parking spaces and facilitate easy
navigation for drivers.

# SmartPark API
This is the backend for that system. With it we can register parking lots and vehicles, check cars in and
out, see how many spaces are free, and the API works out what each stay costs. If a car is left in a
lot for more than 15 minutes, a background job checks it out on its own.

## Tech stack
Spring Boot 3.5 app on Java 17, with Spring Security (JWT) in front and an in-memory H2
database behind. No external database or other services to set up.

## Running it
We need either JDK 17+ or Docker. Maven is already in the wrapper (`mvnw`) which automatically downloads.

in terminal
```
mvnw.cmd spring-boot:run      # Windows
docker compose up --build     # Docker
```

Application start on default http://localhost:8080. Give the first Docker build a few minutes, since it has to pull
every dependency.

## Tests
in terminal
```
mvnw.cmd verify
```

That runs everything: unit tests (`*Test`) and the integration tests (`*IT`), which start the
whole app against H2. `./mvnw test` only runs the unit tests, so we use `verify` when we want the real
answer.

Nothing in the tests waits on a real clock. Time comes from an injected `Clock`, so the
"parked for 16 minutes" tests uses simulation.

## Logging in
Every endpoint except login needs a token. Log in as `admin` / `admin123`, then send the token as
`Authorization: Bearer <token>`. Tokens last an hour.

These are test defaults only. We can override them, and the JWT secret, with the environment
variables `SMARTPARK_AUTH_USERNAME`, `SMARTPARK_AUTH_PASSWORD`, and `SMARTPARK_JWT_SECRET`.

## Endpoints
| Method | Path | Body | Returns |
|---|---|---|---|
| POST | `/api/auth/login` | `{username, password}` | 200 `{token, tokenType, expiresIn}` |
| POST | `/api/lots` | `{lotId, location, capacity, costPerMinute}` | 201 the lot |
| GET | `/api/lots/{lotId}` | | 200 the lot |
| GET | `/api/lots/{lotId}/availability` | | 200 `{lotId, capacity, occupiedSpaces, availableSpaces}` |
| GET | `/api/lots/{lotId}/vehicles` | | 200 cars parked there right now |
| POST | `/api/vehicles` | `{licensePlate, type, ownerName}` | 201 the vehicle |
| GET | `/api/vehicles/{licensePlate}` | | 200 the vehicle |
| POST | `/api/parking/check-in` | `{licensePlate, lotId}` | 201 the session |
| POST | `/api/parking/check-out` | `{licensePlate}` | 200 the session, with `minutesParked` and `cost` |

## Some rules worth knowing:
- All text we send is trimmed and stored upper-case, so `lot-a` and `LOT-A` are the same lot, `abc-1234` and `ABC-1234` are the same car, and names come back in capitals.
  Letters, digits and dashes only, up to 20 characters.
- `type` is `CAR`, `MOTORCYCLE` or `TRUCK` (any case). Owner names are letters and spaces.
- A car can only be parked in one lot at a time, which is why check-out only needs the plate.
- We charge for every started minute, with a 1-minute minimum: 61 seconds costs 2 minutes. The
  vehicle type doesn't change the price.

When something goes wrong we get a 400 (bad input), 401 (no or bad token), 404 (lot or car not
found) or 409 (lot full, car already parked, car not parked, duplicate). They all look like this:

```json
{ "timestamp": "...", "status": 409, "error": "Conflict",
  "message": "Parking lot LOT-C is full", "path": "/api/parking/check-in" }
```

Validation errors add a `details` object that tells us which field was wrong.

## Trying it out
The app starts with some data already loaded, so we can go straight to checking cars in:

- **Lots:** LOT-A (MAKATI, 5 spaces, 2.00/min), LOT-B (BGC, 3, 1.50/min) and LOT-C (ORTIGAS, 1
  space, 3.00/min). LOT-C is tiny on purpose, so we can see the "lot full" error with two cars.
- **Cars:** ABC-1234 (car), MOTO-77 (motorcycle), TRK-9001 (truck), XYZ-5678 (car).

Everything is in memory, so a restart puts it all back to this.

### With Swagger
Open http://localhost:8080/swagger-ui.html while the app is running.

1. Open **POST /api/auth/login**, click **Try it out**, send `{"username":"admin","password":"admin123"}`
   and copy the `token` from the response.
2. Click **Authorize** at the top, paste the token and confirm. Every call now sends it.
3. Pick any endpoint, **Try it out**, fill in the body and **Execute**.

### With the Angular tester
Needs Node 20.19+ (or 22.12+, or 24+).

1. Start the API as above, so it is listening on port 8080.
2. `cd smartpark-ui`
3. `npm install`
4. `npm start`
5. Open http://localhost:4200, click **Login**, then try the lots, vehicles and parking forms.

### With Postman
Import `postman/SmartPark.postman_collection.json` and hit **Run collection**. The Login request
saves the token for us, and every request checks its own status code, including the 409 on LOT-C.
It creates a vehicle and a lot as it goes, so run it on a freshly started app. Running it twice
will fail on "already exists".

### With curl (bash)
```bash
BASE=http://localhost:8080

TOKEN=$(curl -s -X POST $BASE/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}' | sed -E 's/.*"token":"([^"]+)".*/\1/')

# park ABC-1234 in LOT-A
curl -s -X POST $BASE/api/parking/check-in -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"licensePlate":"ABC-1234","lotId":"LOT-A"}'

# LOT-A should now show 1 taken, 4 free, with ABC-1234 in the list
curl -s $BASE/api/lots/LOT-A/availability -H "Authorization: Bearer $TOKEN"
curl -s $BASE/api/lots/LOT-A/vehicles -H "Authorization: Bearer $TOKEN"

# leave, and see what it cost
curl -s -X POST $BASE/api/parking/check-out -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"licensePlate":"ABC-1234"}'

# register our own car
curl -s -X POST $BASE/api/vehicles -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"licensePlate":"NEW-0001","type":"CAR","ownerName":"Pedro Penduko"}'

# fill LOT-C, then try to squeeze a second car in (409)
curl -s -X POST $BASE/api/parking/check-in -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"licensePlate":"XYZ-5678","lotId":"LOT-C"}'
curl -s -X POST $BASE/api/parking/check-in -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"licensePlate":"MOTO-77","lotId":"LOT-C"}'
```

## The 15-minute rule
A job runs every 60 seconds and checks out any car that's been parked for more than 15 minutes.
The car still gets charged, and its session ends up as `AUTO_CHECKED_OUT` instead of `CHECKED_OUT`.
Because the job runs once a minute, a car actually leaves somewhere between 15 and 16 minutes after
it arrived.

We can change it with `smartpark.auto-checkout.max-minutes` (15), `smartpark.auto-checkout.interval-ms`
(60000), or switch it off with `smartpark.auto-checkout.enabled=false`. If we don't want to wait 15
minutes to see it happen:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--smartpark.auto-checkout.max-minutes=1 --smartpark.auto-checkout.interval-ms=10000"
```

Check a car in, wait a minute or so, and we'll see `Auto-checked-out ...` in the log.

## Database checking
While the app is running, open http://localhost:8080/h2-console and connect with JDBC URL
`jdbc:h2:mem:smartpark`, user `sa`, and no password.

This only works when we run the app with `mvnw.cmd spring-boot:run`. Under Docker the page opens
but refuses to connect, because H2 only allows connections from the same machine and the container
sees us as a remote client. We leave it that way on purpose: opening the console to remote clients
is a security risk.

If we do want the console under Docker, change the `smartpark` service in `docker-compose.yml`:

```yaml
    ports:
      - "127.0.0.1:8080:8080"                             # only this PC can reach the app
    environment:
      SPRING_H2_CONSOLE_SETTINGS_WEBALLOWOTHERS: "true"   # let H2 accept Docker's network
```

Then run `docker compose up --build` again. We need both lines. The second one on its own would let
anyone on the same network open the console, and from there run code inside the container.

## Decisions/Limitations
The brief left a few things open, so here's what I went with:

1. A car has to be registered before it can check in.
2. Check-out only takes the plate, since a car can't be in two lots at once.
3. Every started minute is charged, minimum 1. Price is minutes × the lot's rate, the same for every vehicle type.
4. Cars removed by the 15-minute job are still charged.
5. We can't change a lot's capacity or price after creating it. //To follow
6. All text input is case-insensitive and stored in capitals.
7. Everything lives in memory and is gone after a restart.
8. No UI //To follow with angular

## CI
Every push runs `./mvnw verify` on GitHub Actions (pull requests into `main`/`master` too), then
makes sure the Docker image still builds. Test reports and the built jar are attached to each run
under **Artifacts**.
