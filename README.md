# CollabCanvas

CollabCanvas is a JavaFX desktop app for drawing on a shared board. A TCP server relays edits between clients. Draw circles, rectangles, and lines, or select **Pen** to draw freehand. To add a label in the selected color, choose **Text**, click the board, enter the label, and choose **Add**. Board items can be moved or recolored, and only their authors can delete them. The server keeps the board in memory until it stops.

## Requirements

- JDK 23 or newer and a desktop environment.
- An internet connection on the first run so the Maven Wrapper can download Maven and the JavaFX dependencies.

## Run locally

Run the commands from the directory containing `pom.xml`. On Windows, use `.\mvnw.cmd` in place of `./mvnw` and `mkdir .collabcanvas` to create the directory.

Set up a TLS certificate the first time you run the project. Choose a password for the server key store. Use `changeit` when prompted to create the client trust store, which contains only the public certificate.

```sh
mkdir -p .collabcanvas
keytool -genkeypair -alias collabcanvas -keyalg EC -dname "CN=localhost" -ext "SAN=dns:localhost,ip:127.0.0.1" -validity 365 -storetype PKCS12 -keystore .collabcanvas/server.p12
keytool -exportcert -alias collabcanvas -keystore .collabcanvas/server.p12 -file .collabcanvas/server.cer
keytool -importcert -alias collabcanvas -file .collabcanvas/server.cer -storetype PKCS12 -keystore .collabcanvas/trust.p12
```

In one terminal, build the project and start the server. Replace `YOUR_KEYSTORE_PASSWORD` with the server key store password. Leave the server running while you use the client.

```sh
./mvnw verify
java -Djavax.net.ssl.keyStore=.collabcanvas/server.p12 -Djavax.net.ssl.keyStorePassword=YOUR_KEYSTORE_PASSWORD -cp target/classes server.CanvasServer
```

In another terminal, launch the desktop app. Use **Create an account** to register on the server, then sign in. To try the shared board, run the client command again in a third terminal and sign in with a different account. Each account can delete the shapes it drew.

```sh
./mvnw javafx:run
```

Resize the window to scale the whole board. Each client can use a different window size and still draw and point at the same board positions.

Press **Ctrl+C** in the server terminal to stop it.

The server listens on loopback port 8080 by default. For LAN use, include the server's LAN address or hostname in the certificate's `SAN`, and import that public certificate into the trust store on each client. Use the same host value in the client command as in the certificate. Keep the server's private key store on the server.

```sh
java -Djavax.net.ssl.keyStore=.collabcanvas/server.p12 -Djavax.net.ssl.keyStorePassword=YOUR_KEYSTORE_PASSWORD -cp target/classes server.CanvasServer 8080 192.168.1.12
./mvnw -Dcanvas.host=192.168.1.12 -Dcanvas.port=8080 javafx:run
```

The server stores accounts in `.collabcanvas/server-users.txt`. Accounts from earlier local-only versions need to be registered on the server. To use a client trust store at a different path, pass `-Dcanvas.trustStore=/path/to/trust.p12` to Maven.

## Code layout

- `model` defines shapes, edit commands, and ordered board state without JavaFX or sockets.
- `protocol` encodes and validates commands. The server sends a snapshot before live edits.
- `server` applies commands to the shared board and broadcasts accepted updates in order.
- `auth` provides the server account store and password verification.
- `client` owns the JavaFX UI and the TLS connection.
