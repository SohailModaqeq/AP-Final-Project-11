# CollabCanvas

CollabCanvas is a JavaFX desktop app for drawing on a shared board. A TCP server relays drawing updates to connected clients and keeps the board in memory until the server stops. The drawing toolbar includes circles, rectangles, and lines, with tools for drawing, moving, recoloring, and deleting shapes.

## Requirements

- JDK 23 or newer and a desktop environment.
- An internet connection on the first run so the Maven Wrapper can download Maven and the JavaFX dependencies.

## Run locally

Run both commands from the directory containing `pom.xml`. On Windows, replace `bash mvnw` with `.\mvnw.cmd`.

1. Start the server in one terminal and leave it running.

   ```sh
   bash mvnw -Djavafx.mainClass=server.CanvasServer javafx:run@server
   ```

2. Open the desktop client in a second terminal.

   ```sh
   bash mvnw -Djavafx.mainClass=client.Main javafx:run@client
   ```

3. Use the registration link on the login screen to create a local account, then sign in. To try the shared board, run the client command again in a third terminal. Sign in to both clients before drawing a shape in one of the windows.

The client connects to `localhost:8080`. The two commands select the entry points explicitly because the default Maven launcher points to a placeholder class.

## Current limitations

This version is intended for local demos. Use a throwaway password because registration writes to the tracked `users.txt` file and the login screen has a password verification bug. Move and recolor updates and the initial state for late joiners have known synchronization issues. To stop the server, press **Ctrl+C** in its terminal.
