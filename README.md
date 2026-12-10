# CollabCanvas

CollabCanvas is a JavaFX desktop drawing app. Clients connected to the same server can draw circles, rectangles, and lines, then move, recolor, or delete them. The server keeps the board in memory until it stops.

## Run locally

Use JDK 23 or newer. Run the commands from the project directory. On Windows, use `mvnw.cmd` in place of `./mvnw`.

Build the project and run its tests, then start the server.

```sh
./mvnw verify
java -cp target/classes server.CanvasServer
```

In another terminal, launch the desktop app. Register a local account, sign in, and open a second client to share the board.

```sh
./mvnw javafx:run
```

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
