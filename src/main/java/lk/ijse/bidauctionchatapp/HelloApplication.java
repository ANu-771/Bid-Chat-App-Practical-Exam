package lk.ijse.bidauctionchatapp;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;


public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        new Thread(() -> Server.main(new String[0]), "auction-server-console").start();

        FXMLLoader clientLoader = new FXMLLoader(HelloApplication.class.getResource("client.fxml"));
        Scene clientScene = new Scene(clientLoader.load(), 500, 300);
        Stage clientStage = new Stage();
        clientStage.setTitle("Client 1 - Auction");
        clientStage.setScene(clientScene);
        clientStage.show();

        FXMLLoader client2Loader = new FXMLLoader(HelloApplication.class.getResource("client2.fxml"));
        Scene client2Scene = new Scene(client2Loader.load(), 500, 300);
        Stage client2Stage = new Stage();
        client2Stage.setTitle("Client 2 - Auction");
        client2Stage.setScene(client2Scene);
        client2Stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}



