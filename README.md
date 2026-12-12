# CollabCanvas

CollabCanvas is a JavaFX desktop app for drawing on a shared board. A TCP server relays edits between clients. Draw circles, rectangles, and lines, then move, recolor, or delete them. The server keeps the board in memory until it stops.

## Requirements

- JDK 23 or newer and a desktop environment.
- An internet connection on the first run so the Maven Wrapper can download Maven and the JavaFX dependencies.

## Run locally

Run the commands from the directory containing `pom.xml`. On Windows, use `.\mvnw.cmd` in place of `./mvnw`.

In one terminal, build the project and run its tests, then start the server. Leave it running while you use the client.

```sh
./mvnw verify
java -cp target/classes server.CanvasServer
```

In another terminal, launch the desktop app. Register a local account and sign in. To try the shared board, run the client command again in a third terminal and sign in there too.

```sh
./mvnw javafx:run
```

Press **Ctrl+C** in the server terminal to stop it.

The server listens on loopback port 8080 by default. To collaborate on a trusted LAN, pass a LAN bind address to the server and point both clients at it. Use the same version of CollabCanvas on the server and clients.

```sh
java -cp target/classes server.CanvasServer 8080 192.168.1.12
./mvnw -Dcanvas.host=192.168.1.12 -Dcanvas.port=8080 javafx:run
```

The account store is local to the desktop app. The canvas server accepts connections without a server-side sign-in. Registration and password upgrades write to `.collabcanvas/users.txt`. A new account store imports existing records from the original `users.txt`, and each legacy password hash is upgraded on successful sign-in.

## Code layout

- `model` defines shapes, edit commands, and ordered board state without JavaFX or sockets.
- `protocol` encodes and validates commands. The server sends a snapshot before live edits.
- `server` applies commands to the shared board and broadcasts accepted updates in order.
- `client` owns the JavaFX UI and the socket connection. `client.auth` handles local accounts.
