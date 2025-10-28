import javafx.application.Application;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.converter.DoubleStringConverter;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

public class VehicleRentalApplication extends Application {

    private final ObservableList<Vehicle> vehicleList = FXCollections.observableArrayList();
    private final ObservableList<RentRecord> rentList = FXCollections.observableArrayList();

    private ComboBox<Vehicle> rentVehicleCombo;
    private ComboBox<RentRecord> returnRecordCombo;
    private ListView<String> rentedListView;
    private ComboBox<Vehicle> availableVehiclesCombo;
    private ComboBox<RentRecord> rentedVehiclesCombo;
    private Label summaryLabel;

    private final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public void start(Stage primaryStage) {
        DatabaseManager.initializeDatabase();

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        tabs.getTabs().addAll(
                new Tab("Vehicle Management", createVehicleManagementPane()),
                new Tab("Rent Vehicle", createRentPane()),
                new Tab("Return Vehicle", createReturnPane()),
                new Tab("Dashboard", createDashboardPane())
        );

        Scene scene = new Scene(tabs, 1000, 650);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());

        primaryStage.setTitle("Vehicle Rental App");
        primaryStage.setScene(scene);
        primaryStage.show();
        refreshAllData();
    }

    private BorderPane createDashboardPane() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(12));
        root.getStyleClass().add("dashboard-pane");

        Label header = new Label("Dashboard");
        header.getStyleClass().add("header-label");
        HBox top = new HBox(header);
        top.getStyleClass().add("header-box");
        top.setAlignment(Pos.CENTER);
        root.setTop(top);

        VBox dashboardContent = new VBox(20);
        dashboardContent.setPadding(new Insets(20));
        dashboardContent.setAlignment(Pos.TOP_CENTER);

        summaryLabel = new Label();
        summaryLabel.setStyle("-fx-font-size: 18px; -fx-text-alignment: center;");

        availableVehiclesCombo = new ComboBox<>();
        availableVehiclesCombo.setPromptText("View Available Vehicles");
        availableVehiclesCombo.setMaxWidth(Double.MAX_VALUE);
        configureVehicleComboBox(availableVehiclesCombo);

        rentedVehiclesCombo = new ComboBox<>();
        rentedVehiclesCombo.setPromptText("View Currently Rented Vehicles");
        rentedVehiclesCombo.setMaxWidth(Double.MAX_VALUE);
        configureRentRecordComboBox(rentedVehiclesCombo);

        dashboardContent.getChildren().addAll(summaryLabel, availableVehiclesCombo, rentedVehiclesCombo);
        root.setCenter(dashboardContent);

        return root;
    }

    private void configureVehicleComboBox(ComboBox<Vehicle> combo) {
        combo.setCellFactory(param -> new ListCell<>() {
            private final GridPane grid = new GridPane();
            private final Label idLabel = new Label();
            private final Label modelLabel = new Label();
            private final Label priceLabel = new Label();
            {
                grid.setHgap(10);
                grid.add(idLabel, 0, 0); grid.add(modelLabel, 1, 0); grid.add(priceLabel, 2, 0);
                ColumnConstraints c1=new ColumnConstraints(); c1.setPercentWidth(20);
                ColumnConstraints c2=new ColumnConstraints(); c2.setPercentWidth(50);
                ColumnConstraints c3=new ColumnConstraints(); c3.setPercentWidth(30);
                grid.getColumnConstraints().addAll(c1, c2, c3);
            }
            @Override
            protected void updateItem(Vehicle item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); } else {
                    idLabel.setText(item.getId());
                    modelLabel.setText(item.getType() + " - " + item.getModel());
                    priceLabel.setText(String.format("₹%.2f/hr", item.getPricePerHour()));
                    setGraphic(grid);
                }
            }
        });
        combo.setButtonCell(combo.getCellFactory().call(null));
    }

    private void configureRentRecordComboBox(ComboBox<RentRecord> combo) {
        combo.setCellFactory(param -> new ListCell<>() {
            private final GridPane grid = new GridPane();
            private final Label vehicleLabel = new Label();
            private final Label customerLabel = new Label();
            private final Label timeLabel = new Label();
            {
                grid.setHgap(10);
                grid.add(vehicleLabel, 0, 0); grid.add(customerLabel, 1, 0); grid.add(timeLabel, 2, 0);
                ColumnConstraints c1=new ColumnConstraints(); c1.setPercentWidth(30);
                ColumnConstraints c2=new ColumnConstraints(); c2.setPercentWidth(40);
                ColumnConstraints c3=new ColumnConstraints(); c3.setPercentWidth(30);
                grid.getColumnConstraints().addAll(c1, c2, c3);
            }
            @Override
            protected void updateItem(RentRecord item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); } else {
                    vehicleLabel.setText(item.getVehicle().getId() + ": " + item.getVehicle().getModel());
                    customerLabel.setText("Rented by: " + item.getCustomerName());
                    timeLabel.setText(item.getStartTime().format(DateTimeFormatter.ofPattern("dd-MMM HH:mm")));
                    setGraphic(grid);
                }
            }
        });
        combo.setButtonCell(combo.getCellFactory().call(null));
    }

    private void refreshAllData() {
        vehicleList.setAll(DatabaseManager.getAllVehicles());
        rentList.setAll(DatabaseManager.getActiveRentals());
        refreshRentVehicleCombo();
        refreshReturnCombo();
        updateRentedListView();
        updateDashboard();
    }

    private void updateDashboard() {
        long total = vehicleList.size();
        long rented = rentList.size();
        long available = total - rented;
        summaryLabel.setText(String.format("Total Vehicles: %d   |   Available: %d   |   Rented: %d", total, available, rented));
        availableVehiclesCombo.setItems(vehicleList.stream().filter(Vehicle::isAvailable).collect(Collectors.toCollection(FXCollections::observableArrayList)));
        rentedVehiclesCombo.setItems(rentList);
    }

    private BorderPane createVehicleManagementPane() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(12));
        root.getStyleClass().add("vehicle-management-pane");
        Label header = new Label("Vehicle Management");
        header.getStyleClass().add("header-label");
        HBox top = new HBox(header);
        top.getStyleClass().add("header-box");
        top.setAlignment(Pos.CENTER);
        root.setTop(top);
        TableView<Vehicle> vehicleTable = new TableView<>(vehicleList);
        vehicleTable.setEditable(true);
        vehicleTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TableColumn<Vehicle, String> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        TableColumn<Vehicle, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(new PropertyValueFactory<>("type"));
        TableColumn<Vehicle, String> modelCol = new TableColumn<>("Model");
        modelCol.setCellValueFactory(new PropertyValueFactory<>("model"));
        TableColumn<Vehicle, Double> priceCol = new TableColumn<>("Price/Hour (₹)");
        priceCol.setCellValueFactory(new PropertyValueFactory<>("pricePerHour"));
        TableColumn<Vehicle, Boolean> availCol = new TableColumn<>("Available");
        availCol.setCellValueFactory(new PropertyValueFactory<>("available"));
        availCol.setCellFactory(CheckBoxTableCell.forTableColumn(availCol));
        availCol.setEditable(false);
        vehicleTable.getColumns().addAll(idCol, typeCol, modelCol, priceCol, availCol);
        root.setCenter(vehicleTable);
        GridPane form = new GridPane();
        form.setHgap(10); form.setVgap(8); form.setPadding(new Insets(15));
        TextField idField = new TextField(); idField.setPromptText("ID (e.g., V010)");
        TextField typeField = new TextField(); typeField.setPromptText("Type (Car/Bike)");
        TextField modelField = new TextField(); modelField.setPromptText("Model (e.g., Swift)");
        TextField priceField = new TextField(); priceField.setPromptText("Price per hour");
        Button addBtn = new Button("Add Vehicle");
        Button removeBtn = new Button("Remove Selected");
        form.add(new Label("ID:"), 0, 0); form.add(idField, 1, 0);
        form.add(new Label("Type:"), 2, 0); form.add(typeField, 3, 0);
        form.add(new Label("Model:"), 0, 1); form.add(modelField, 1, 1);
        form.add(new Label("Price/hr (₹):"), 2, 1); form.add(priceField, 3, 1);
        HBox btnBox = new HBox(10, addBtn, removeBtn);
        btnBox.setAlignment(Pos.CENTER_LEFT);
        form.add(btnBox, 0, 2, 4, 1);
        addBtn.setOnAction(e -> {
            try { DatabaseManager.addVehicle(new Vehicle(idField.getText(), typeField.getText(), modelField.getText(), Double.parseDouble(priceField.getText())));
                idField.clear(); typeField.clear(); modelField.clear(); priceField.clear(); refreshAllData(); } catch (Exception ex) { showAlert(Alert.AlertType.ERROR, "Invalid Data", "Please check all fields."); }
        });
        removeBtn.setOnAction(e -> {
            Vehicle sel = vehicleTable.getSelectionModel().getSelectedItem();
            if (sel != null && sel.isAvailable()) { DatabaseManager.removeVehicle(sel.getId()); refreshAllData(); } else { showAlert(Alert.AlertType.WARNING, "Cannot Remove", "Select an available vehicle to remove."); }
        });
        root.setBottom(form);
        return root;
    }

    private BorderPane createRentPane() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(12));
        root.getStyleClass().add("rent-pane");
        Label header = new Label("Rent a Vehicle");
        header.getStyleClass().add("header-label");
        HBox top = new HBox(header);
        top.getStyleClass().add("header-box");
        top.setAlignment(Pos.CENTER);
        root.setTop(top);
        GridPane form = new GridPane();
        form.setHgap(12); form.setVgap(12); form.setPadding(new Insets(15));
        rentVehicleCombo = new ComboBox<>(); rentVehicleCombo.setPromptText("Select available vehicle");
        TextField custNameField = new TextField(); custNameField.setPromptText("Customer Full Name");
        TextField licenseField = new TextField(); licenseField.setPromptText("License Number");
        TextField securityField = new TextField(); securityField.setPromptText("Security ID");
        DatePicker startDatePicker = new DatePicker(LocalDate.now());
        Spinner<Integer> startHour = new Spinner<>(0, 23, LocalTime.now().getHour());
        Spinner<Integer> startMinute = new Spinner<>(0, 59, LocalTime.now().getMinute());
        Button rentBtn = new Button("Confirm Rent");
        rentedListView = new ListView<>();
        form.add(new Label("Vehicle:"), 0, 0); form.add(rentVehicleCombo, 1, 0, 3, 1);
        form.add(new Label("Customer Name:"), 0, 1); form.add(custNameField, 1, 1, 3, 1);
        form.add(new Label("License No:"), 0, 2); form.add(licenseField, 1, 2);
        form.add(new Label("Security ID:"), 2, 2); form.add(securityField, 3, 2);
        form.add(new Label("Start Date:"), 0, 3); form.add(startDatePicker, 1, 3);
        form.add(new Label("Time:"), 2, 3); form.add(new HBox(5, startHour, new Label(":"), startMinute), 3, 3);
        form.add(rentBtn, 1, 4);
        form.add(new Label("Currently Rented:"), 0, 5); form.add(rentedListView, 0, 6, 4, 1);
        rentBtn.setOnAction(e -> {
            Vehicle v = rentVehicleCombo.getValue();
            if (v != null && !custNameField.getText().isBlank()) {
                DatabaseManager.addRentRecord(new RentRecord(0, custNameField.getText(), licenseField.getText(), securityField.getText(), v, LocalDateTime.of(startDatePicker.getValue(), LocalTime.of(startHour.getValue(), startMinute.getValue()))));
                custNameField.clear(); licenseField.clear(); securityField.clear(); refreshAllData();
                showAlert(Alert.AlertType.INFORMATION, "Rented", "Vehicle rented successfully.");
            } else {
                showAlert(Alert.AlertType.WARNING, "Missing Data", "Please select a vehicle and enter a customer name.");
            }
        });
        root.setCenter(form);
        return root;
    }

    private BorderPane createReturnPane() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(12));
        root.getStyleClass().add("return-pane");
        Label header = new Label("Return Vehicle");
        header.getStyleClass().add("header-label");
        HBox top = new HBox(header);
        top.getStyleClass().add("header-box");
        top.setAlignment(Pos.CENTER);
        root.setTop(top);
        GridPane form = new GridPane();
        form.setHgap(12); form.setVgap(12); form.setPadding(new Insets(15));
        returnRecordCombo = new ComboBox<>(); returnRecordCombo.setPromptText("Select rented record");
        DatePicker returnDatePicker = new DatePicker(LocalDate.now());
        Spinner<Integer> returnHour = new Spinner<>(0, 23, LocalTime.now().getHour());
        Spinner<Integer> returnMinute = new Spinner<>(0, 59, LocalTime.now().getMinute());
        ComboBox<String> paymentCombo = new ComboBox<>();
        paymentCombo.getItems().addAll("Cash", "UPI", "Credit Card", "Debit Card", "Net Banking");
        paymentCombo.setPromptText("Payment Method");
        Label amountLabel = new Label("Amount: ₹0.00");
        Button calcBtn = new Button("Calculate Amount");
        Button completeReturnBtn = new Button("Complete Return");
        TextArea receiptArea = new TextArea(); receiptArea.setEditable(false);
        form.add(new Label("Rented Record:"), 0, 0); form.add(returnRecordCombo, 1, 0, 3, 1);
        form.add(new Label("Return Date:"), 0, 1); form.add(returnDatePicker, 1, 1);
        form.add(new Label("Time:"), 2, 1); form.add(new HBox(5, returnHour, new Label(":"), returnMinute), 3, 1);
        form.add(calcBtn, 1, 2); form.add(amountLabel, 2, 2, 2, 1);
        form.add(new Label("Payment:"), 0, 3); form.add(paymentCombo, 1, 3);
        form.add(completeReturnBtn, 2, 3);
        form.add(new Label("Receipt History:"), 0, 4); form.add(receiptArea, 0, 5, 4, 1);
        calcBtn.setOnAction(e -> {
            RentRecord rec = returnRecordCombo.getValue();
            if (rec != null) {
                long minutes = Duration.between(rec.getStartTime(), LocalDateTime.of(returnDatePicker.getValue(), LocalTime.of(returnHour.getValue(), returnMinute.getValue()))).toMinutes();
                long hours = (minutes <= 0) ? 1 : (minutes + 59) / 60;
                amountLabel.setText(String.format("Amount: ₹%.2f (%d hr)", hours * rec.getVehicle().getPricePerHour(), hours));
            }
        });
        completeReturnBtn.setOnAction(e -> {
            RentRecord rec = returnRecordCombo.getValue();
            if (rec != null && paymentCombo.getValue() != null) {
                rec.setReturnTime(LocalDateTime.of(returnDatePicker.getValue(), LocalTime.of(returnHour.getValue(), returnMinute.getValue())));
                rec.setPaymentMethod(paymentCombo.getValue());
                long minutes = Duration.between(rec.getStartTime(), rec.getReturnTime()).toMinutes();
                long hours = (minutes <= 0) ? 1 : (minutes + 59) / 60;
                double amount = hours * rec.getVehicle().getPricePerHour();
                rec.setAmountPaid(amount);
                DatabaseManager.completeReturn(rec);
                receiptArea.appendText(buildReceipt(rec, hours, amount) + "\n\n");
                refreshAllData();
                showAlert(Alert.AlertType.INFORMATION, "Return Complete", "Payment received.");
            }
        });
        root.setCenter(form);
        return root;
    }

    private void refreshRentVehicleCombo() { if (rentVehicleCombo != null) { rentVehicleCombo.setItems(vehicleList.stream().filter(Vehicle::isAvailable).collect(Collectors.toCollection(FXCollections::observableArrayList))); } }
    private void refreshReturnCombo() { if (returnRecordCombo != null) { returnRecordCombo.setItems(rentList); } }
    private void updateRentedListView() { if (rentedListView != null) { rentedListView.getItems().setAll(rentList.stream().map(this::formatRentRecordShort).collect(Collectors.toList())); } }
    private String formatRentRecordShort(RentRecord r) { return r.getVehicle().getId() + " - " + r.getVehicle().getModel() + " | " + r.getCustomerName() + " | Rent Time: " + r.getStartTime().format(dtf); }
    private String buildReceipt(RentRecord r, long hours, double amount) { return String.format("Receipt\n------------------\nVehicle: %s - %s\nCustomer: %s\nStart: %s\nReturn: %s\nTotal Hours: %d\nAmount Paid: ₹%.2f via %s\n------------------", r.getVehicle().getId(), r.getVehicle().getModel(), r.getCustomerName(), r.getStartTime().format(dtf), r.getReturnTime().format(dtf), hours, amount, r.getPaymentMethod()); }
    private void showAlert(Alert.AlertType type, String title, String txt) { Alert a = new Alert(type, txt); a.setTitle(title); a.setHeaderText(null); a.showAndWait(); }

    public static class Vehicle {
        private final StringProperty id; private final StringProperty type; private final StringProperty model;
        private final DoubleProperty pricePerHour; private final BooleanProperty available;
        public Vehicle(String id, String type, String model, double pricePerHour) { this.id = new SimpleStringProperty(id); this.type = new SimpleStringProperty(type); this.model = new SimpleStringProperty(model); this.pricePerHour = new SimpleDoubleProperty(pricePerHour); this.available = new SimpleBooleanProperty(true); }
        public StringProperty idProperty() { return id; } public StringProperty typeProperty() { return type; } public StringProperty modelProperty() { return model; }
        public DoubleProperty pricePerHourProperty() { return pricePerHour; } public BooleanProperty availableProperty() { return available; }
        public String getId() { return id.get(); } public String getType() { return type.get(); } public String getModel() { return model.get(); }
        public double getPricePerHour() { return pricePerHour.get(); } public boolean isAvailable() { return available.get(); }
        public void setType(String s) { type.set(s); } public void setModel(String s) { model.set(s); }
        public void setPricePerHour(double p) { pricePerHour.set(p); } public void setAvailable(boolean b) { available.set(b); }
        @Override public String toString() { return String.format("%s - %s (₹%.2f/hr)", getId(), getModel(), getPricePerHour()); }
    }

    public static class RentRecord {
        private final int id; private final String customerName; private final String license; private final String securityId;
        private final Vehicle vehicle; private final LocalDateTime startTime; private LocalDateTime returnTime; private double amountPaid; private String paymentMethod;
        public RentRecord(int id, String customerName, String license, String securityId, Vehicle vehicle, LocalDateTime startTime) { this.id = id; this.customerName = customerName; this.license = license; this.securityId = securityId; this.vehicle = vehicle; this.startTime = startTime; }
        public int getId() { return id; } public String getCustomerName() { return customerName; } public String getLicense() { return license; }
        public String getSecurityId() { return securityId; } public Vehicle getVehicle() { return vehicle; } public LocalDateTime getStartTime() { return startTime; }
        public LocalDateTime getReturnTime() { return returnTime; } public String getPaymentMethod() { return paymentMethod; }
        public double getAmountPaid() { return amountPaid; }
        public void setReturnTime(LocalDateTime rt) { this.returnTime = rt; } public void setAmountPaid(double ap) { this.amountPaid = ap; } public void setPaymentMethod(String pm) { this.paymentMethod = pm; }
        @Override public String toString() { return vehicle.getId() + " - " + vehicle.getModel() + " | " + customerName; }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
