# LOKANDA Hotel Management System — Console

This project includes a console-based interface for managing the LOKANDA hotel reservation system.

## Run the application

In IntelliJ IDEA:

1. Open the project.
2. Open `src/main/java/com/lokanda/hotel/ConsoleMain.java`.
3. Run `ConsoleMain`.

The main class package is:

```java
package com.lokanda.hotel;
```

The fully qualified main class name is:

```text
com.lokanda.hotel.ConsoleMain
```

Make sure the MySQL server is running and the `hotel_reservation` database has been created using the SQL script in the project.

## Login

Use the credentials configured in the project. The current console login defaults are:

- Username: `admin`
- Password: `admin123`

## Console commands

- `cls` or `clear`: clear the screen where the terminal supports it. In IntelliJ's Run output pane, the application uses a visual scrolling fallback because that pane does not provide a native terminal buffer.
- `help`: display the available console commands.

For a true screen clear on Windows, run the application from Windows Terminal or Command Prompt instead of IntelliJ's Run output pane.

## Main features

The console provides access to:

- Booking management
- Guest management
- Room management
- Offer management
- Payment management
- Feedback management
- Receptionist management
- Database connection testing

## Package layout

The application entry point is `ConsoleMain` in `com.lokanda.hotel`.

Other application classes are organized under the `com.lokanda.hotel` package and its subpackages, including:

- `console`: console menu navigation and screen handling
- `console.core`: shared terminal UI, input parsing, and screen helpers
- `console.screens`: booking, guest, room, offer, payment, feedback, and receptionist screens
- `model`: domain models and validation
- `DAO`: database access objects
- `service`: application services

The exact contents of each package may vary as the project develops.
