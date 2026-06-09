module lk.ijse.bidauctionchatapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.base;


    opens lk.ijse.bidauctionchatapp to javafx.fxml;
    exports lk.ijse.bidauctionchatapp;
}