# ChatAPP Server

## Description

ChatAPP is a Java NIO–based multi-client chat server using a selector-driven, non-blocking architecture.  
It allows multiple clients to connect concurrently, exchange messages, and receive join/leave notifications.  
The server port is provided at launch time via command-line arguments.

---

## Features

- Non-blocking server using Java NIO
- Multiple concurrent clients
- Username-based chat
- Read-only (anonymous) mode
- Join / leave notifications
- List connected users command
- Single-threaded selector loop

---

## Run the Server

Build the project:

mvn clean package

Run the server (custom port):

java -jar ChatAPP-1.0-SNAPSHOT.jar <PORT_NUMBER>

If no port is provided, the default port is used.

---

## Connection Protocol

On connection, the client must immediately send one of the following:

Normal user:
username:your_name

Read-only user:
readonly:anything

---

## Commands

List all connected users:
allUsers

---

## Project Entry Point

Main class:
ma.aui.ghali.Main

---

## Build Requirements

- Java 25
- Maven 3.9+
- JavaFX 25
- UTF-8 encoding

---

## Notes

- Communication is TCP stream-based
- No authentication or encryption
- Intended for educational use

---

## Author

Ghali Benkirane  
Al Akhawayn University in Ifrane (AUI)