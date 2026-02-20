package ma.aui.ghali;

import java.util.LinkedList;
import java.util.Queue;

public class Client {

    Queue<String> messageQueue;
    String username;

    public Client(String username){
        this.messageQueue = new LinkedList<>();
        this.username = username;
    }
}
