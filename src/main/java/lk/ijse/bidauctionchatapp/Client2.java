package lk.ijse.bidauctionchatapp;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;

public class Client2 {

    private static final String AUCTION_ITEM_NAME = "Vintage Watch";
    private static final int STARTING_PRICE = 5000;
    private static final String CLIENT_USERNAME = "Nimal";

    @FXML
    private TextArea chatArea;
    @FXML
    private TextField messageField;
    @FXML
    private Button sendButton;
    @FXML
    private Button disconnectButton;

    private Socket socket;
    private DataInputStream dataInputStream;
    private DataOutputStream dataOutputStream;
    private boolean isConnected = false;
    String clientName = CLIENT_USERNAME;
    private int currentHighestBid = STARTING_PRICE;
    private String currentHighestBidder = "No bids yet";


    @FXML
    public void initialize() {
        sendButton.setDisable(true);
        messageField.setDisable(true);
        messageField.setOnAction(event -> sendMessage(null));
        connectToServer();
    }

    private void connectToServer() {
        new Thread(() -> {
            try {
                socket = new Socket("127.0.0.1", 6000);
                dataOutputStream = new DataOutputStream(socket.getOutputStream());
                dataInputStream = new DataInputStream(socket.getInputStream());

                dataOutputStream.writeUTF(clientName);
                dataOutputStream.flush();

                clientName = dataInputStream.readUTF();
                javafx.application.Platform.runLater(() -> {
                    chatArea.appendText(clientName + "\n");
                    chatArea.appendText(" Connected to auction server!\n");
                    chatArea.appendText("---------------------------\n");
                    chatArea.appendText(" Item: " + AUCTION_ITEM_NAME + " | Starting price: " + STARTING_PRICE + " \n");
                    chatArea.appendText(" Current highest bid: " + currentHighestBid + " by " + currentHighestBidder + "\n");
                    chatArea.appendText("----------------------------\n");
                    sendButton.setDisable(false);
                    messageField.setDisable(false);
                });

                isConnected = true;

                while (isConnected) {
                    String message = dataInputStream.readUTF();
                    javafx.application.Platform.runLater(() -> {
                        if (message.startsWith("AUCTION_START|")) {
                            handleAuctionStart(message);
                            sendButton.setDisable(false);
                            messageField.setDisable(false);
                        } else if (message.startsWith("AUCTION_UPDATE|")) {
                            handleAuctionUpdate(message);
                        } else if (message.startsWith("BID_ACCEPTED|")) {
                            handleBidAccepted(message);
                        } else if (message.startsWith("BID_REJECTED|")) {
                            chatArea.appendText("ERROR: " + message.substring("BID_REJECTED|".length()) + "\n");
                            messageField.clear();
                            sendButton.setDisable(false);
                            messageField.setDisable(false);
                        } else if (message.startsWith("AUCTION_END|")) {
                            handleAuctionEnd(message);
                        } else {
                            chatArea.appendText(message + "\n");
                        }
                    });
                }

            } catch (IOException e) {
                javafx.application.Platform.runLater(() -> {
                    chatArea.appendText("! Error: " + e.getMessage() + "\n");
                    reconnect();
                });
            }
        }).start();
    }

    private void handleAuctionStart(String message) {
        String[] parts = message.split("\\|", 5);
        if (parts.length >= 5) {
            currentHighestBid = Integer.parseInt(parts[3]);
            currentHighestBidder = parts[4];
            chatArea.appendText(" Auction started for " + AUCTION_ITEM_NAME + "\n");
            chatArea.appendText(" Starting price: " + STARTING_PRICE + "\n");
            chatArea.appendText(" Current highest bid: " + currentHighestBid + " by " + currentHighestBidder + "\n");
        }
    }

    private void handleAuctionUpdate(String message) {
        String[] parts = message.split("\\|", 4);
        if (parts.length >= 4) {
            currentHighestBid = Integer.parseInt(parts[2]);
            currentHighestBidder = parts[3];
            chatArea.appendText(" Auction update: " + AUCTION_ITEM_NAME + " highest bid is " + currentHighestBid + " by " + currentHighestBidder + "\n");
        }
    }

    private void handleBidAccepted(String message) {
        String[] parts = message.split("\\|", 3);
        if (parts.length >= 3) {
            chatArea.appendText(" Your bid was accepted: " + parts[2] + "\n");
            try {
                currentHighestBid = Integer.parseInt(parts[2]);
                currentHighestBidder = parts[1];
            } catch (NumberFormatException ignored) {
            }
        }
    }

    private void handleAuctionEnd(String message) {
        String[] parts = message.split("\\|", 3);
        if (parts.length >= 3) {
            String winner = parts[1];
            String amount = parts[2];
            chatArea.appendText("AUCTION ENDED. Winner: " + winner + " with " + amount + "\n");
            sendButton.setDisable(true);
            messageField.setDisable(true);
            disconnectButton.setDisable(false);
        }
    }

    private void reconnect() {
        new Thread(() -> {
            try {
                Thread.sleep(3000);
                javafx.application.Platform.runLater(this::connectToServer);
            } catch (InterruptedException ex) {
                ex.printStackTrace();
            }
        }).start();
    }


    @FXML
    void sendMessage(ActionEvent event) {
        String message = messageField.getText().trim();
        if (!message.isEmpty() && dataOutputStream != null && isConnected) {
            try {
                Integer.parseInt(message);
                dataOutputStream.writeUTF(message);
                dataOutputStream.flush();

                chatArea.appendText(clientName + " bid: " + message + "\n");

                messageField.clear();
            } catch (NumberFormatException e) {
                chatArea.appendText("! Enter a valid number bid\n");
            } catch (IOException e) {
                chatArea.appendText("! Failed to send bid\n");
            }
        }
    }

    @FXML
    void handleDisconnect(ActionEvent event) {
        try {
            isConnected = false;
            if (dataInputStream != null) dataInputStream.close();
            if (dataOutputStream != null) dataOutputStream.close();
            if (socket != null) socket.close();
        } catch (IOException ignored) {
        }
        javafx.application.Platform.runLater(() -> {
            chatArea.appendText("Disconnected from auction.\n");
            sendButton.setDisable(true);
            messageField.setDisable(true);
            disconnectButton.setDisable(true);
        });
    }
}












