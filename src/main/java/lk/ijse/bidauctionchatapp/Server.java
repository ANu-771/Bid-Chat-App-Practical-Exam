package lk.ijse.bidauctionchatapp;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Server {

    private static final int PORT = 6000;
    private static final String AUCTION_ITEM_NAME = "Vintage Watch";
    private static final int STARTING_PRICE = 5000;

    private final List<ClientHandler> clients = Collections.synchronizedList(new ArrayList<>());
    private final Object auctionLock = new Object();

    private volatile boolean isRunning = true;
    private volatile boolean auctionOpen = true;
    private ServerSocket serverSocket;
    private int clientId = 1;
    private int currentHighestBid = STARTING_PRICE;
    private String currentHighestBidder = "No bids yet";

    public static void main(String[] args) {
        new Server().start();
    }
    private void start() {
        log("Auction Server Started - port " + PORT);
        log("Item : " + AUCTION_ITEM_NAME + " | Starting price: LKR " + STARTING_PRICE);
        startConsoleCommandListener();

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            this.serverSocket = serverSocket;

            while (isRunning) {
                Socket clientSocket = serverSocket.accept();
                ClientHandler clientHandler = new ClientHandler(clientSocket, clientId++);
                clients.add(clientHandler);
                new Thread(clientHandler, "client-handler-" + clientHandler.getClientName()).start();
            }
        } catch (IOException e) {
            if (isRunning) {
                log("SERVER ERROR: " + e.getMessage());
            }
        }
    }

    private void startConsoleCommandListener() {
        Thread consoleThread = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in))) {
                while (isRunning) {
                    String line = reader.readLine();
                    if (line == null) {
                        break;
                    }

                    String command = line.trim();
                    if (command.equalsIgnoreCase("end") || command.equalsIgnoreCase("close")) {
                        closeAuction();
                        break;
                    }
                }
            } catch (IOException e) {
                log("CONSOLE ERROR: " + e.getMessage());
            }
        }, "auction-console");
        consoleThread.setDaemon(true);
        consoleThread.start();
    }

    private void closeAuction() {
        synchronized (auctionLock) {
            if (!auctionOpen) {
                return;
            }
            auctionOpen = false;
        }

        log("Auction close winner called " + currentHighestBidder + " + " + currentHighestBid);
        broadcastToAll("AUCTION_END|" + currentHighestBidder + "|" + currentHighestBid, null);
        shutdownServer();
    }

    private void shutdownServer() {
        isRunning = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
        }

        synchronized (clients) {
            for (ClientHandler client : clients) {
                client.closeQuietly();
            }
            clients.clear();
        }
    }

    private void handleClientConnected(String clientName) {
        log("client Connected: name(" + clientName + ")");
        log("client Connected: name");
    }

    private void handleBid(String bidText, ClientHandler bidder) {
        int bidAmount;

        try {
            bidAmount = Integer.parseInt(bidText);
        } catch (NumberFormatException e) {
            bidder.sendMessage("BID_REJECTED|Please enter a valid number.");
            log("BID REJECTED - " + bidder.getClientName() + ": " + bidText);
            return;
        }

        synchronized (auctionLock) {
            if (!auctionOpen) {
                bidder.sendMessage("BID_REJECTED|Auction already closed.");
                log("BID REJECTED - " + bidder.getClientName() + ": " + bidAmount);
                return;
            }

            if (bidAmount >= currentHighestBid) {
                currentHighestBid = bidAmount;
                currentHighestBidder = bidder.getClientName();

                bidder.sendMessage("BID_ACCEPTED|" + bidder.getClientName() + "|" + bidAmount);
                broadcastToAll("AUCTION_UPDATE|" + AUCTION_ITEM_NAME + "|" + currentHighestBid + "|" + currentHighestBidder, null);
                log("BID ACCEPTED - " + bidder.getClientName() + ": " + bidAmount);
                return;
            }
        }

        bidder.sendMessage("BID_REJECTED|Your bid must be at least " + currentHighestBid + ".");
        log("BID REJECTED - " + bidder.getClientName() + ": " + bidAmount);
    }

    private void broadcastToAll(String message, ClientHandler sender) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                if (client != sender) {
                    client.sendMessage(message);
                }
            }
        }
    }

    private void removeClient(ClientHandler clientHandler) {
        clients.remove(clientHandler);
    }

    private void log(String message) {
        System.out.println(message);
    }

    private class ClientHandler implements Runnable {
        private final Socket socket;
        private final DataInputStream input;
        private final DataOutputStream output;
        private final String clientName;

        ClientHandler(Socket socket, int id) throws IOException {
            this.socket = socket;
            this.input = new DataInputStream(socket.getInputStream());
            this.output = new DataOutputStream(socket.getOutputStream());

            String requestedName = input.readUTF().trim();
            if (requestedName.isEmpty()) {
                requestedName = "Client" + id;
            }
            this.clientName = requestedName;
        }

        String getClientName() {
            return clientName;
        }

        @Override
        public void run() {
            try {
                output.writeUTF("You are " + clientName + "!");
                output.flush();

                handleClientConnected(clientName);
                sendAuctionSnapshot();
                broadcastToAll(clientName + " joined the auction!", this);

                while (isRunning) {
                    String message = input.readUTF();
                    handleBid(message, this);
                }
            } catch (IOException e) {
                if (isRunning) {
                    log("client Disconnected: name(" + clientName + ")");
                }
            } finally {
                removeClient(this);
                closeQuietly();
            }
        }

        private void sendAuctionSnapshot() {
            sendMessage("AUCTION_START|" + AUCTION_ITEM_NAME + "|" + STARTING_PRICE + "|" + currentHighestBid + "|" + currentHighestBidder);
        }

        void sendMessage(String message) {
            try {
                output.writeUTF(message);
                output.flush();
            } catch (IOException ignored) {
            }
        }

        void closeQuietly() {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }
}
