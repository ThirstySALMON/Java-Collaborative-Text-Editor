# CollabTE — Collaborative Text Editor

A real-time collaborative text editor, similar in spirit to Google Docs but for
plain text. Several people join the same session with a short code and type in the
same document together, and everyone sees the changes as they happen.

Built for CMPS211 (Advanced Programming Techniques).

## How it works

The tricky part of collaborative editing is keeping everyone's copy of the document
the same while they all type at once. We handle this with a CRDT (Conflict-free
Replicated Data Type) instead of a central lock.

The document is stored as a tree of characters (an RGA-style structure). Every
character is a node that knows who created it (user id + timestamp) and which
character it sits after. Because each edit carries that identity, two people can
insert or delete at the same spot and every client still ends up with the same
text. Deletes just flip a "visible" flag off, which is also what makes undo/redo
easy: you flip it back on instead of re-inserting.

Clients don't talk to each other directly. Each one sends its operations to a
Spring Boot server over WebSockets (STOMP), and the server fans them out to the
other people in the session. The server also keeps the list of operations so
someone who joins late can replay them and catch up.

```
  JavaFX client            JavaFX client
   (CRDT tree)              (CRDT tree)
        \                      /
         \   WebSocket/STOMP  /
          \    :8081/ws      /
          Spring Boot server
      (sessions + relays edits)
```

### Two parts

| Folder | What it is |
|--------|-----------|
| `CollabTE_Server` | Spring Boot WebSocket server. Hands out session codes and relays edits. |
| `UserClientFX` | JavaFX desktop client. Create/join a session and edit. |

## Features

- Create a session (you get an editor code and a viewer code) or join one with a code.
- Live editing: insert, delete, paste, newlines, all synced between clients.
- Undo / redo (Ctrl+Z, Ctrl+Y or Ctrl+Shift+Z) that stays consistent across clients.
- Editor vs viewer roles. Viewers can watch but not type.
- Import a `.txt` file to start from, export the document back to `.txt`.
- Live list of who is in the session.

## What you need

- JDK 24 (the server compiles against 24, the client against 23, so 24 covers both).
- IntelliJ IDEA, or just the Maven wrapper that ships with each module.
- Internet the first time you build, so Maven can pull dependencies. JavaFX comes in
  through Maven, there is no separate SDK to install.

## Running it

Start the server first, then one or more clients.

### From the command line

Server (terminal 1):

```bash
cd CollabTE_Server
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Wait until the log says `Started CollabTE_Server`. It listens on port 8081.

Client (terminal 2, and another terminal for a second user, etc.):

```bash
cd UserClientFX
./mvnw clean javafx:run        # Windows: mvnw.cmd clean javafx:run
```

### From IntelliJ

1. Open the root folder. If only one module loads, import the other one too
   (File > New > Module from Existing Sources, pick the other `pom.xml`).
2. Run `CollabTE_Server.java` (the green arrow on `main`).
3. For the client, open the Maven panel and run
   `UserClientFX > Plugins > javafx > javafx:run`. Running the bare main class can
   throw "JavaFX runtime components are missing"; `javafx:run` sets the modules up
   for you.
4. Run the client a second time to open another window and join the same session.

## Running across a local network (e.g. two laptops)

The server already binds to all interfaces (`server.address=0.0.0.0` in
`application.properties`), so other machines on the same Wi-Fi/LAN can reach it. You
just have to tell the clients where the server is.

1. On the **server machine**, start the server and find its LAN IP:
   - macOS: `ipconfig getifaddr en0`
   - Linux: `hostname -I`
   - Windows: `ipconfig` (look for the IPv4 Address)

   Say it comes back as `192.168.1.20`.

2. Make sure both machines are on the same network and the firewall allows port 8081.

3. On each **client machine**, point the client at that IP. No code change needed,
   pass it in:

   ```bash
   cd UserClientFX
   ./mvnw clean javafx:run -Dcollabte.server=192.168.1.20:8081
   ```

   or use an environment variable instead:

   ```bash
   COLLABTE_SERVER=192.168.1.20:8081 ./mvnw clean javafx:run
   ```

   With nothing set it falls back to `localhost:8081`, which is what you want when the
   server and client run on the same machine.

## Configuration

Server side, in `CollabTE_Server/src/main/resources/application.properties`:

```properties
server.address=0.0.0.0
server.port=8081
```

If you change the port, pass the new one to the client the same way
(`-Dcollabte.server=host:port`).

## Troubleshooting

- **Client won't connect.** Start the server first, check it is on port 8081, and on
  a LAN double-check the IP and the firewall.
- **"JavaFX runtime components are missing".** Launch the client with `javafx:run`
  rather than the plain main class.
- **Maven fails to download.** Check your connection/proxy, then reload the Maven
  projects.
- **Wrong JDK.** Set the project SDK to JDK 24.

## Team

- Ibrahim Hesham Ibrahim — 1230149
- Dani Fadi Farouk — 1230181
- Amir Diaa El din — 1230162
- Rafeek Ehab El amir — 1230296
