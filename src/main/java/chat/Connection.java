package chat;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

// The connection between the two people. It works in its own thread, so the window never freezes.
public class Connection implements Closeable {

    // These methods are called from the connection's thread.
    public interface Listener {
        void onWaiting(String text);

        void onConnected();

        void onLeft();

        void onMessage(String text);

        void onFailed(String problem);
    }

    // Both sides send this first. It tells them that the other one is really there.
    private static final String HELLO = "HELLO";
    private static final int HELLO_TIMEOUT = 5000;
    private static final int CONNECT_TIMEOUT = 5000;

    private final Listener listener;

    private volatile boolean isClosed;
    private volatile ServerSocket server;
    private volatile Socket socket;
    private volatile PrintWriter writer;

    private Connection(Listener listener) {
        this.listener = listener;
    }

    public static Connection waitForOther(int port, Listener listener) {
        Connection connection = new Connection(listener);
        connection.runInBackground(() -> connection.runServer(port));
        return connection;
    }

    public static Connection join(String address, int port, Listener listener) {
        Connection connection = new Connection(listener);
        connection.runInBackground(() -> connection.runClient(address, port));
        return connection;
    }

    private void runInBackground(Runnable work) {
        Thread thread = new Thread(work, "connection");
        thread.setDaemon(true);
        thread.start();
    }

    private void runServer(int port) {
        try (ServerSocket newServer = new ServerSocket(port)) {
            server = newServer;
            String waiting = "Waiting for the other person..." + ownAddress();

            // This chat is only for two. A third person waits here until the other one leaves.
            while (!isClosed) {
                listener.onWaiting(waiting);
                Socket newSocket = newServer.accept();

                // Whoever connects must say hello in time, so nobody can block the chat.
                newSocket.setSoTimeout(HELLO_TIMEOUT);
                talk(newSocket);
            }
        } catch (IOException e) {
            if (!isClosed)
                listener.onFailed("Could not start. Is another chat already open on this computer?");
        }
    }

    private void runClient(String address, int port) {
        listener.onWaiting("Connecting...");

        try {
            Socket newSocket = new Socket();
            socket = newSocket;
            newSocket.connect(new InetSocketAddress(address, port), CONNECT_TIMEOUT);
        } catch (IOException | IllegalArgumentException e) {
            if (!isClosed)
                listener.onFailed("Could not find a chat there. Did the other person start one?");
            return;
        }

        listener.onWaiting("Waiting for the other person...");

        if (!talk(socket) && !isClosed)
            listener.onFailed("The other person left before you could join.");
    }

    // Passes on the messages until the other person leaves. Gives false when they left before the chat began.
    private boolean talk(Socket newSocket) {
        socket = newSocket;

        try (newSocket;
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(newSocket.getInputStream(), StandardCharsets.UTF_8))) {
            PrintWriter newWriter = new PrintWriter(newSocket.getOutputStream(), true, StandardCharsets.UTF_8);
            newWriter.println(HELLO);

            if (isClosed || !HELLO.equals(reader.readLine()))
                return false;

            newSocket.setSoTimeout(0);
            writer = newWriter;
            listener.onConnected();
            String text;

            while ((text = reader.readLine()) != null)
                listener.onMessage(text);
        } catch (IOException e) {
            // The connection broke, which is the same as leaving.
        }

        if (writer == null)
            return false;

        writer = null;

        if (!isClosed)
            listener.onLeft();

        return true;
    }

    // Gives false when nobody is connected.
    public boolean send(String text) {
        PrintWriter current = writer;

        if (current == null)
            return false;

        current.println(text);

        return !current.checkError();
    }

    // The address that another computer on the same Wi-Fi can use. This asks the computer
    // which connection it would take to the internet. Nothing is really sent.
    private static String ownAddress() {
        try (DatagramSocket probe = new DatagramSocket()) {
            probe.connect(new InetSocketAddress("8.8.8.8", 53));
            InetAddress address = probe.getLocalAddress();

            if (address.isSiteLocalAddress())
                return "\nOn another computer, they can join with " + address.getHostAddress();
        } catch (IOException | RuntimeException e) {
            // No network, so nobody else could join anyway.
        }

        return "";
    }

    @Override
    public void close() {
        isClosed = true;

        try {
            if (server != null)
                server.close();
            if (socket != null)
                socket.close();
        } catch (IOException e) {
            System.err.println("Could not close the connection: " + e.getMessage());
        }
    }
}
