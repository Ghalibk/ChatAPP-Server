package ma.aui.ghali;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.StandardSocketOptions;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.util.*;

public class Server {

    public static final Map<SocketChannel ,Client> clients = new HashMap<>();
    private final ByteBuffer tBuffer = ByteBuffer.allocate(1024 * 1024);

    public Server(int server_port){
        try(Selector selector = Selector.open();
            ServerSocketChannel server = ServerSocketChannel.open()){
            if(selector.isOpen() && server.isOpen()){
                server.configureBlocking(false);
                server.setOption(StandardSocketOptions.SO_RCVBUF, 256 * 1024);
                server.setOption(StandardSocketOptions.SO_REUSEADDR, true);
                server.bind(new InetSocketAddress(server_port));
                server.register(selector, SelectionKey.OP_ACCEPT);
                System.out.println("Waiting for clients ...");
                while (true) {
                    // waiting for events
                    selector.select();

                    // the selected keys have something to be processed
                    Iterator itkeys = selector.selectedKeys().iterator();

                    while (itkeys.hasNext()) {
                        SelectionKey selkey = (SelectionKey) itkeys.next();

                        // avoid processing the same key twice
                        itkeys.remove();

                        if (!selkey.isValid()) {
                            continue;
                        }

                        if (selkey.isAcceptable()) {
                            acceptOperation(selkey, selector);
                        } else if (selkey.isReadable()) {
                            readOperation(selkey);
                        } else if (selkey.isWritable()) {
                            writeOperation(selkey);
                        }
                    }
                }
            }else {
                System.out.println("Cannot open the selector/channel");
            }
        }catch (Exception e){
            e.printStackTrace();
        }
    }

    // isAcceptable = true
    private void acceptOperation(SelectionKey selkey, Selector selector) throws IOException {

        ServerSocketChannel serverSC = (ServerSocketChannel) selkey.channel();
        SocketChannel acceptSC = serverSC.accept();
        acceptSC.configureBlocking(false);

        System.out.println("New connection: " + acceptSC.getRemoteAddress());

        // send a welcome message
        String username = readString(acceptSC, selkey);
        if (username.startsWith("username:")) {
            username = username.substring("username:".length());
        }else if(username.startsWith("readonly:")){
            username = "readonly";
        }

        // register the channel with this selector to support more I/O
        Client client = new Client(username);
        clients.put(acceptSC, client);
        for (Map.Entry<SocketChannel, Client> entry : clients.entrySet()) {
            SelectionKey key = entry.getKey().keyFor(selkey.selector());
            if (key != null && key.isValid()) {
                key.interestOps(SelectionKey.OP_WRITE);
            }
            if(username.equalsIgnoreCase("readonly")){
                entry.getValue().messageQueue.add("#" + clients.size() + "#An anonymous user joined the chat in Read Only mode.\n");
            }else{
                entry.getValue().messageQueue.add("#" + clients.size() + "#" + username + " joined the chat.\n");
            }

        }
        if(username.equalsIgnoreCase("readonly")){
            System.out.println("An anonymous user joined the chat in Read Only mode.");
        }else{
            System.out.println(username + " joined the chat.");
        }
        acceptSC.register(selector, SelectionKey.OP_WRITE);
    }

    public String readString(SocketChannel socketC, SelectionKey selKey) {
        try {
            while (true) {
                tBuffer.clear();

                int byteRead = socketC.read(tBuffer);

                // connection closed
                if (byteRead == -1) {
                    String username = clients.get(socketC).username;
                    clients.remove(socketC);
                    System.out.println("Connection was closed by: " + socketC.getRemoteAddress());
                    socketC.close();
                    selKey.cancel();
                    for (Map.Entry<SocketChannel, Client> entry : clients.entrySet()) {
                        SelectionKey key = entry.getKey().keyFor(selKey.selector());
                        if (key != null && key.isValid()) {
                            key.interestOps(SelectionKey.OP_WRITE);
                        }
                        if(username.equalsIgnoreCase("readonly")){
                            entry.getValue().messageQueue.add("#" + clients.size() + "#An anonymous user left the chat.\n");
                        }else {
                            entry.getValue().messageQueue.add("#" + clients.size() + "#" + username + " left the chat.\n");
                        }
                    }
                    if(username.equalsIgnoreCase("readonly")){
                        System.out.println("An anonymous user left the chat.");
                    }else {
                        System.out.println(username + " left the chat.");
                    }
                    return null;
                }

                // ✅ WAIT UNTIL DATA ARRIVES
                if (byteRead == 0) {
                    // yield CPU, do NOT spin aggressively
                    Thread.yield();
                    continue;
                }

                // ✅ DATA RECEIVED
                byte[] byteData = new byte[byteRead];
                System.arraycopy(tBuffer.array(), 0, byteData, 0, byteRead);
                return new String(byteData, "UTF-8");
            }
        } catch (IOException ex) {
            ex.printStackTrace();
            return null;
        }
    }


    // isReadable = true
    private void readOperation(SelectionKey selkey) {
        SocketChannel socketC = (SocketChannel) selkey.channel();

        String message = readString(socketC, selkey);
        if(message != null){
            if(message.equalsIgnoreCase("allUsers")){
                if (selkey != null && selkey.isValid()) {
                    selkey.interestOps(SelectionKey.OP_WRITE);
                }
                StringBuilder builder = new StringBuilder();
                int i = 0;
                for(Client client : clients.values()){
                    i++;
                    String username = client.username;
                    if(username.equalsIgnoreCase("readonly")){
                        username = "anonymous user";
                    }
                    if(i == clients.size()){
                        builder.append(username + ".");
                    }else{
                        builder.append(username + " - ");
                    }
                }
                clients.get(socketC).messageQueue.add(builder + "\n");
            }else{
                for (Map.Entry<SocketChannel, Client> entry : clients.entrySet()) {
                    if (entry.getKey() != socketC) {
                        SelectionKey key = entry.getKey().keyFor(selkey.selector());
                        if (key != null && key.isValid()) {
                            key.interestOps(SelectionKey.OP_WRITE);
                        }
                        entry.getValue().messageQueue.add(clients.get(socketC).username + ": " + message + "\n");
                    }
                }
            }
            System.out.println(clients.get(socketC).username + ":" + message);
        }
    }

    // isWritable = true
    private void writeOperation(SelectionKey selkey) throws IOException {

        SocketChannel socketC = (SocketChannel) selkey.channel();
        Client client = clients.get(socketC);

        Queue<String> queue = client.messageQueue;

        while (!queue.isEmpty()) {
            String message = queue.peek(); // DO NOT remove yet
            ByteBuffer buffer = ByteBuffer.wrap(message.getBytes("UTF-8"));

            socketC.write(buffer);

            // If not fully written, try again later
            if (buffer.hasRemaining()) {
                return; // socket buffer full
            }

            // Message fully sent → remove it
            queue.poll();
        }

        // No more messages → stop writing, go back to reading
        selkey.interestOps(SelectionKey.OP_READ);
    }
}
