# Vehicle Rental System (JavaFX) — Premium + Login + Roles (Admin/Customer)

## Run
Open a terminal inside this folder (where pom.xml exists), then run:
    mvn clean javafx:run

## Demo login rule
- If username = admin  -> role = ADMIN
- Otherwise            -> role = CUSTOMER
(Password is not required; you can add it later if you want.)

## Features
### Customer
- Browse ONLY available vehicles
- Request rent (creates a PENDING request)
- View "My Requests"
- Cancel own PENDING requests

### Admin
- View all vehicles + Add vehicles
- Approve / Reject customer requests
- Return vehicles (close approved rentals)

## Folder structure (correct Maven)
- pom.xml
- src/main/java/...
- src/main/resources/styles.css
