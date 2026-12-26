# 💬 Chat App

<p>
  <img alt="Java 21+" src="https://img.shields.io/badge/Java-21+-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white">
  <img alt="JavaFX" src="https://img.shields.io/badge/desktop_app-JavaFX-2456D6?style=for-the-badge">
  <img alt="License: MIT" src="https://img.shields.io/badge/license-MIT-3FB950?style=for-the-badge">
</p>

A small desktop app where two people write to each other. One person starts the chat, the other one joins.

### 🔗 [Try the live demo](https://chat-app-gui-one-to-one.vercel.app)

It runs in your browser, nothing to install. You play both people, and only you can see your chat. It works best on a computer, and the first start can take up to a minute. The free demo starts fresh after 5 to 10 minutes.

## 📸 Screenshots

![Two chat windows next to each other with messages](screenshots/chat.png)

When somebody leaves, the other person sees it, and somebody can join again:

![One window waits for the other person, the other window shows the first screen](screenshots/start.png)

## ✨ What it does

- 💬 Messages arrive right away, yours in blue and the other person's in white
- 👋 Shows when the other person leaves, then waits for the next one
- 💻 Works on one computer, or on two in the same network
- 🧯 Tells you in plain words when something is wrong, like a wrong address

## 🚀 Run it on your computer

You need [Java 21 or newer](https://adoptium.net). Everything else is downloaded the first time.

```bash
git clone https://github.com/abdullahaljubayer-101/chat-app-gui-one-to-one.git
cd chat-app-gui-one-to-one
./mvnw javafx:run
```

On Windows, use `mvnw.cmd javafx:run` for the last line.

Press **Start and wait**. Then open a second terminal in the same folder, run the last line again and press **Join**.

### On two computers

Both computers must be in the same network. The waiting window shows its address. Type that address on the other computer and press **Join**. A firewall may ask you to allow Java.

> [!NOTE]
> Messages are not encrypted, so only use it on a network you trust.

## 📂 What's inside

```text
chat-app-gui-one-to-one/
├── src/main/
│   ├── java/chat/
│   │   ├── Main.java              # starts the app and changes the screen
│   │   ├── StartController.java   # the first screen
│   │   ├── ChatController.java    # the chat screen
│   │   └── Connection.java        # sends and receives the messages
│   └── resources/chat/            # how the screens look
├── web/                           # puts the same app on a web page
└── screenshots/
```

## 🧠 What I practiced

- Sending messages between two windows with sockets
- Doing slow work in the background, so the window never freezes
- Keeping the connection apart from the screens

The live demo runs the real app on a small server and shows it in the browser with [noVNC](https://novnc.com).

## 🔗 My other chat apps

- [Terminal Chat for Two](https://github.com/abdullahaljubayer-101/chat-app-terminal-one-to-one): the first version, for two people in the terminal
- [Terminal Group Chat](https://github.com/abdullahaljubayer-101/chat-app-terminal-group-chat): for many people in the terminal

## 📄 License

[MIT](LICENSE). You are free to use, change and share this code.

---

Made by **Abdullah Al Jubayer** · [GitHub](https://github.com/abdullahaljubayer-101) · [Portfolio](https://abdullahaljubayer.com)
