package ma.aui.ghali;

public class Main {

    private static final int DEFAULT_PORT = 50000;

    public static void main(String[] args) {
        int port = DEFAULT_PORT;

        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port number. Using default port " + DEFAULT_PORT);
            }
        }

        System.out.println("Starting server on port " + port);
        new Server(port);
    }
}
