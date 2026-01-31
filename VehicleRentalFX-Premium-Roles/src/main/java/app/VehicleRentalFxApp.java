package app;

import app.Domain.*;
import javafx.animation.FadeTransition;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Locale;

public class VehicleRentalFxApp extends javafx.application.Application {

    private final VehicleRentalSystem system = new VehicleRentalSystem();

    private Stage stage;
    private Scene loginScene;
    private Scene appScene;

    private final StackPane overlay = new StackPane(); // toast overlay
    private final BorderPane appRoot = new BorderPane();
    private final BorderPane pageHolder = new BorderPane();

    private AppUser currentUser;

    // nav
    private Button btnDashboard, btnVehicles, btnRequests, btnAdminApprovals, btnAdminCustomers;

    // dashboard charts
    private PieChart chartTypes;
    private PieChart chartStatus;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;

        seedDemoData();

        loginScene = new Scene(buildLoginRoot(), 1250, 780);
        loginScene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());

        stage.setTitle("Vehicle Rental System — Premium Roles");
        stage.setScene(loginScene);
        stage.show();
    }

    /* =========================
       LOGIN
       ========================= */
    private StackPane buildLoginRoot() {
        StackPane root = new StackPane();
        Pane bg = buildPremiumBackground();
        bg.getStyleClass().add("bg");

        VBox card = new VBox(12);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(420);

        Label pill = new Label("PREMIUM • JavaFX");
        pill.getStyleClass().add("hero-pill");

        Label title = new Label("Welcome back");
        title.getStyleClass().add("login-title");

        Label sub = new Label("Login with name + username. Use username 'admin' to enter Admin view.");
        sub.getStyleClass().add("login-subtitle");
        sub.setWrapText(true);

        TextField name = new TextField();
        name.setPromptText("Your name");
        TextField username = new TextField();
        username.setPromptText("Username (admin for Admin)");

        Button login = new Button("Login");
        login.getStyleClass().addAll("button", "btn-primary");
        login.setDefaultButton(true);
        UiUtil.applyHoverScale(login);

        Label hint = new Label("Tip: try (Name=Sara, Username=sara) or (Name=Admin, Username=admin)");
        hint.getStyleClass().add("card-muted");
        hint.setWrapText(true);

        BooleanBinding disable = name.textProperty().isEmpty().or(username.textProperty().isEmpty());
        login.disableProperty().bind(disable);

        login.setOnAction(e -> {
            try {
                currentUser = system.login(name.getText(), username.getText());
                openApp();
                UiUtil.toast(overlay, "Logged in", currentUser.getRole().name());
            } catch (RuntimeException ex) {
                showError("Login failed", ex.getMessage());
            }
        });

        card.getChildren().addAll(pill, title, sub, new Separator(), name, username, login, hint);

        root.getChildren().addAll(bg, card);
        StackPane.setAlignment(card, Pos.CENTER);

        // overlay must exist in app scene; add now to avoid null later
        overlay.setPickOnBounds(false);

        return root;
    }

    private Pane buildPremiumBackground() {
        Pane p = new Pane();
        // glow circles
        Circle c1 = new Circle(220, Color.rgb(99, 102, 241, 0.20));
        c1.setTranslateX(-320);
        c1.setTranslateY(-200);
        c1.setEffect(new GaussianBlur(50));

        Circle c2 = new Circle(280, Color.rgb(16, 185, 129, 0.14));
        c2.setTranslateX(420);
        c2.setTranslateY(-120);
        c2.setEffect(new GaussianBlur(60));

        Circle c3 = new Circle(260, Color.rgb(244, 114, 182, 0.10));
        c3.setTranslateX(320);
        c3.setTranslateY(320);
        c3.setEffect(new GaussianBlur(70));

        p.getChildren().addAll(c1, c2, c3);
        return p;
    }

    /* =========================
       APP SHELL
       ========================= */
    private void openApp() {
        StackPane stack = new StackPane();
        Pane bg = buildPremiumBackground();
        bg.getStyleClass().add("bg");

        appRoot.setPadding(new Insets(16));
        appRoot.setTop(buildHeader());
        BorderPane.setMargin(appRoot.getTop(), new Insets(0, 0, 14, 0));

        appRoot.setLeft(buildSidebar());
        BorderPane.setMargin(appRoot.getLeft(), new Insets(0, 14, 0, 0));

        appRoot.setCenter(pageHolder);

        stack.getChildren().addAll(bg, appRoot, overlay);

        appScene = new Scene(stack, 1250, 780);
        appScene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
        stage.setScene(appScene);

        // Default page
        setActive(btnDashboard);
        showPage(buildDashboardPage());
    }

    private HBox buildHeader() {
        VBox titles = new VBox(2);
        Label title = new Label("Vehicle Rental System");
        title.getStyleClass().add("header-title");

        Label subtitle = new Label("Logged in: " + currentUser.getName() + " • @" + currentUser.getUsername());
        subtitle.getStyleClass().add("header-subtitle");

        titles.getChildren().addAll(title, subtitle);

        Label badge = new Label(currentUser.getRole() == Role.ADMIN ? "ADMIN" : "CUSTOMER");
        badge.getStyleClass().add("badge");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button logout = new Button("Logout");
        logout.setGraphic(UiUtil.icon(Icons.LOGOUT, 18));
        logout.getStyleClass().addAll("button", "btn-neutral");
        UiUtil.applyHoverScale(logout);
        logout.setOnAction(e -> {
            currentUser = null;
            stage.setScene(loginScene);
        });

        HBox header = new HBox(12, titles, badge, spacer, logout);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("header");
        return header;
    }

    private VBox buildSidebar() {
        btnDashboard = navButton("Dashboard", Icons.GRID, () -> showPage(buildDashboardPage()));
        btnVehicles = navButton("Vehicles", Icons.CAR, () -> {
            if (currentUser.getRole() == Role.ADMIN) showPage(buildAdminVehiclesPage());
            else showPage(buildCustomerVehiclesPage());
        });

        if (currentUser.getRole() == Role.ADMIN) {
            btnAdminApprovals = navButton("Approvals", Icons.CLIPBOARD, () -> showPage(buildAdminApprovalsPage()));
            btnAdminCustomers = navButton("Customers", Icons.USERS, () -> showPage(buildAdminCustomersPage()));

            VBox box = new VBox(10, btnDashboard, btnVehicles, btnAdminApprovals, btnAdminCustomers);
            box.getStyleClass().add("sidebar");
            box.setPrefWidth(230);
            return box;
        } else {
            btnRequests = navButton("My Requests", Icons.CLIPBOARD, () -> showPage(buildCustomerRequestsPage()));
            VBox box = new VBox(10, btnDashboard, btnVehicles, btnRequests);
            box.getStyleClass().add("sidebar");
            box.setPrefWidth(230);
            return box;
        }
    }

    private Button navButton(String text, String iconSvg, Runnable action) {
        Button b = new Button(text);
        b.setGraphic(UiUtil.icon(iconSvg, 18));
        b.getStyleClass().add("nav-btn");
        b.setMaxWidth(Double.MAX_VALUE);
        UiUtil.applyHoverScale(b);
        b.setOnAction(e -> {
            setActive(b);
            action.run();
        });
        return b;
    }

    private void setActive(Button active) {
        if (btnDashboard != null) btnDashboard.getStyleClass().remove("nav-btn-active");
        if (btnVehicles != null) btnVehicles.getStyleClass().remove("nav-btn-active");
        if (btnRequests != null) btnRequests.getStyleClass().remove("nav-btn-active");
        if (btnAdminApprovals != null) btnAdminApprovals.getStyleClass().remove("nav-btn-active");
        if (btnAdminCustomers != null) btnAdminCustomers.getStyleClass().remove("nav-btn-active");
        active.getStyleClass().add("nav-btn-active");
    }

    private void showPage(Pane page) {
        pageHolder.setCenter(page);
        FadeTransition ft = new FadeTransition(Duration.millis(220), page);
        ft.setFromValue(0.0);
        ft.setToValue(1.0);
        ft.play();
    }

    /* =========================
       DASHBOARD
       ========================= */
    private Pane buildDashboardPage() {
        VBox container = new VBox(14);

        VBox card1 = metricCard("Total Vehicles", Bindings.size(system.vehicles()).asString(), "All types");
        VBox card2 = metricCard("Available Now",
                Bindings.size(system.vehicles().filtered(Vehicle::isAvailable)).asString(),
                "Customer can request");
        VBox card3 = metricCard("Pending Requests",
                Bindings.size(system.bookings().filtered(b -> b.getStatus() == BookingStatus.PENDING)).asString(),
                "Waiting admin");
        VBox card4 = metricCard("Active Rentals",
                Bindings.size(system.bookings().filtered(b -> b.getStatus() == BookingStatus.APPROVED)).asString(),
                "Approved by admin");

        HBox cards = new HBox(12, card1, card2, card3, card4);

        chartTypes = new PieChart();
        chartTypes.setTitle("Vehicle Types");

        chartStatus = new PieChart();
        chartStatus.setTitle("Booking Status");

        updateDashboardCharts();
        system.vehicles().addListener((ListChangeListener<Vehicle>) c -> updateDashboardCharts());
        system.bookings().addListener((ListChangeListener<Booking>) c -> updateDashboardCharts());

        HBox charts = new HBox(12,
                wrapCard("Analytics", chartTypes),
                wrapCard("Status", chartStatus)
        );
        HBox.setHgrow(charts.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(charts.getChildren().get(1), Priority.ALWAYS);

        container.getChildren().addAll(cards, charts);
        return container;
    }

    private void updateDashboardCharts() {
        long cars = system.vehicles().stream().filter(v -> "Car".equals(v.getType())).count();
        long bikes = system.vehicles().stream().filter(v -> "Bike".equals(v.getType())).count();
        long vans = system.vehicles().stream().filter(v -> "Van".equals(v.getType())).count();

        long pending = system.bookings().stream().filter(b -> b.getStatus() == BookingStatus.PENDING).count();
        long approved = system.bookings().stream().filter(b -> b.getStatus() == BookingStatus.APPROVED).count();
        long rejected = system.bookings().stream().filter(b -> b.getStatus() == BookingStatus.REJECTED).count();
        long closed = system.bookings().stream().filter(b -> b.getStatus() == BookingStatus.CLOSED).count();

        chartTypes.setData(FXCollections.observableArrayList(
                new PieChart.Data("Car", cars),
                new PieChart.Data("Bike", bikes),
                new PieChart.Data("Van", vans)
        ));

        chartStatus.setData(FXCollections.observableArrayList(
                new PieChart.Data("Pending", pending),
                new PieChart.Data("Approved", approved),
                new PieChart.Data("Rejected", rejected),
                new PieChart.Data("Closed", closed)
        ));
    }

    private VBox metricCard(String title, javafx.beans.value.ObservableValue<String> metric, String hint) {
        Label t = new Label(title);
        t.getStyleClass().add("card-title");

        Label m = new Label();
        m.getStyleClass().add("card-metric");
        m.textProperty().bind(metric);

        Label h = new Label(hint);
        h.getStyleClass().add("card-muted");

        VBox box = new VBox(6, t, m, h);
        box.getStyleClass().add("card");
        box.setPrefWidth(260);
        return box;
    }

    private VBox wrapCard(String title, javafx.scene.Node contentNode) {
        Label t = new Label(title);
        t.getStyleClass().add("card-title");
        VBox box = new VBox(10, t, contentNode);
        box.getStyleClass().add("card");
        VBox.setVgrow(contentNode, Priority.ALWAYS);
        return box;
    }

    /* =========================
       CUSTOMER: Vehicles + Requests
       ========================= */
    private Pane buildCustomerVehiclesPage() {
        VBox container = new VBox(14);

        TextField search = new TextField();
        search.setPromptText("Search by id / brand / model...");
        search.setPrefWidth(380);

        Button request = new Button("Request rent");
        request.getStyleClass().addAll("button", "btn-primary");
        UiUtil.applyHoverScale(request);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox tools = new HBox(10, search, spacer, request);
        tools.setAlignment(Pos.CENTER_LEFT);

        TableView<Vehicle> table = buildVehicleTable();

        FilteredList<Vehicle> filtered = new FilteredList<>(system.vehicles(), v -> v.isAvailable());
        search.textProperty().addListener((obs, oldV, q) -> filtered.setPredicate(v ->
                v.isAvailable() && matchVehicle(v, q)
        ));
        table.setItems(filtered);

        request.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        request.setOnAction(e -> {
            Vehicle v = table.getSelectionModel().getSelectedItem();
            if (v != null) showRequestDialog(v);
        });

        container.getChildren().addAll(wrapCard("Available Vehicles", tools), table);
        VBox.setVgrow(table, Priority.ALWAYS);
        return container;
    }

    private Pane buildCustomerRequestsPage() {
        VBox container = new VBox(14);

        TableView<Booking> table = buildBookingTable();
        table.setItems(system.bookings().filtered(b -> b.getCustomerId().equals(currentUser.getId())));

        Button cancel = new Button("Cancel pending");
        cancel.getStyleClass().addAll("button", "btn-danger");
        UiUtil.applyHoverScale(cancel);
        cancel.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());

        cancel.setOnAction(e -> {
            Booking b = table.getSelectionModel().getSelectedItem();
            if (b == null) return;
            try {
                system.cancelByCustomer(currentUser, b.getId());
                UiUtil.toast(overlay, "Canceled", b.getId());
            } catch (RuntimeException ex) {
                showError("Cancel failed", ex.getMessage());
            }
        });

        VBox card = wrapCard("My Requests", new HBox(10, cancel));
        container.getChildren().addAll(card, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        return container;
    }

    /* =========================
       ADMIN: Vehicles + Approvals + Customers
       ========================= */
    private Pane buildAdminVehiclesPage() {
        VBox container = new VBox(14);

        Button addVehicle = new Button("Add vehicle");
        addVehicle.getStyleClass().addAll("button", "btn-primary");
        UiUtil.applyHoverScale(addVehicle);
        addVehicle.setOnAction(e -> showAddVehicleDialog());

        TableView<Vehicle> table = buildVehicleTable();
        table.setItems(system.vehicles());

        VBox card = wrapCard("Vehicle Management", new HBox(10, addVehicle));
        container.getChildren().addAll(card, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        return container;
    }

    private Pane buildAdminApprovalsPage() {
        VBox container = new VBox(14);

        TableView<Booking> table = buildBookingTable();
        table.setItems(system.bookings());

        Button approve = new Button("Approve");
        approve.getStyleClass().addAll("button", "btn-primary");
        UiUtil.applyHoverScale(approve);

        Button reject = new Button("Reject");
        reject.getStyleClass().addAll("button", "btn-danger");
        UiUtil.applyHoverScale(reject);

        Button ret = new Button("Return (close)");
        ret.getStyleClass().addAll("button", "btn-neutral");
        UiUtil.applyHoverScale(ret);

        BooleanBinding none = table.getSelectionModel().selectedItemProperty().isNull();
        approve.disableProperty().bind(none);
        reject.disableProperty().bind(none);
        ret.disableProperty().bind(none);

        approve.setOnAction(e -> {
            Booking b = table.getSelectionModel().getSelectedItem();
            if (b == null) return;
            try {
                system.approve(b.getId());
                UiUtil.toast(overlay, "Approved", b.getId());
            } catch (RuntimeException ex) {
                showError("Approve failed", ex.getMessage());
            }
        });

        reject.setOnAction(e -> {
            Booking b = table.getSelectionModel().getSelectedItem();
            if (b == null) return;
            try {
                system.reject(b.getId());
                UiUtil.toast(overlay, "Rejected", b.getId());
            } catch (RuntimeException ex) {
                showError("Reject failed", ex.getMessage());
            }
        });

        ret.setOnAction(e -> {
            Booking b = table.getSelectionModel().getSelectedItem();
            if (b == null) return;
            try {
                system.returnVehicle(b.getId());
                UiUtil.toast(overlay, "Returned", b.getVehicleId());
            } catch (RuntimeException ex) {
                showError("Return failed", ex.getMessage());
            }
        });

        HBox actions = new HBox(10, approve, reject, ret);
        VBox card = wrapCard("Approvals & Rentals", actions);

        container.getChildren().addAll(card, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        return container;
    }

    private Pane buildAdminCustomersPage() {
        VBox container = new VBox(14);

        TableView<AppUser> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<AppUser, String> cId = new TableColumn<>("ID");
        cId.setCellValueFactory(new PropertyValueFactory<>("id"));

        TableColumn<AppUser, String> cName = new TableColumn<>("Name");
        cName.setCellValueFactory(new PropertyValueFactory<>("name"));

        TableColumn<AppUser, String> cUser = new TableColumn<>("Username");
        cUser.setCellValueFactory(new PropertyValueFactory<>("username"));

        table.getColumns().addAll(cId, cName, cUser);
        table.setItems(system.customers());

        container.getChildren().addAll(wrapCard("Customers", new Label("Customers are created automatically when they login.")), table);
        VBox.setVgrow(table, Priority.ALWAYS);
        return container;
    }

    /* =========================
       Tables
       ========================= */
    private TableView<Vehicle> buildVehicleTable() {
        TableView<Vehicle> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Vehicle, String> cId = new TableColumn<>("ID");
        cId.setCellValueFactory(new PropertyValueFactory<>("id"));

        TableColumn<Vehicle, String> cType = new TableColumn<>("Type");
        cType.setCellValueFactory(new PropertyValueFactory<>("type"));

        TableColumn<Vehicle, String> cBrand = new TableColumn<>("Brand");
        cBrand.setCellValueFactory(new PropertyValueFactory<>("brand"));

        TableColumn<Vehicle, String> cModel = new TableColumn<>("Model");
        cModel.setCellValueFactory(new PropertyValueFactory<>("model"));

        TableColumn<Vehicle, Integer> cYear = new TableColumn<>("Year");
        cYear.setCellValueFactory(new PropertyValueFactory<>("year"));

        TableColumn<Vehicle, Double> cRate = new TableColumn<>("Rate/day");
        cRate.setCellValueFactory(new PropertyValueFactory<>("dailyRate"));

        TableColumn<Vehicle, Boolean> cAvail = new TableColumn<>("Available");
        cAvail.setCellValueFactory(new PropertyValueFactory<>("available"));
        cAvail.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); return; }
                setText(item ? "Yes" : "No");
                setTextFill(item ? Color.rgb(16,185,129,0.92) : Color.rgb(239,68,68,0.92));
                setStyle("-fx-font-weight: 900;");
            }
        });

        table.getColumns().addAll(cId, cType, cBrand, cModel, cYear, cRate, cAvail);
        return table;
    }

    private TableView<Booking> buildBookingTable() {
        TableView<Booking> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Booking, String> cId = new TableColumn<>("Booking");
        cId.setCellValueFactory(new PropertyValueFactory<>("id"));

        TableColumn<Booking, String> cCust = new TableColumn<>("Customer");
        cCust.setCellValueFactory(new PropertyValueFactory<>("customerName"));

        TableColumn<Booking, String> cVeh = new TableColumn<>("Vehicle");
        cVeh.setCellValueFactory(new PropertyValueFactory<>("vehicleLabel"));

        TableColumn<Booking, LocalDate> cStart = new TableColumn<>("Start");
        cStart.setCellValueFactory(new PropertyValueFactory<>("startDate"));

        TableColumn<Booking, LocalDate> cEnd = new TableColumn<>("End");
        cEnd.setCellValueFactory(new PropertyValueFactory<>("endDate"));

        TableColumn<Booking, Double> cTotal = new TableColumn<>("Total");
        cTotal.setCellValueFactory(new PropertyValueFactory<>("total"));

        TableColumn<Booking, BookingStatus> cStatus = new TableColumn<>("Status");
        cStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        cStatus.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(BookingStatus item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); return; }
                setText(item.name());
                setStyle("-fx-font-weight: 900;");
                switch (item) {
                    case PENDING -> setTextFill(Color.rgb(245, 158, 11, 0.92));
                    case APPROVED -> setTextFill(Color.rgb(16,185,129,0.92));
                    case REJECTED, CANCELED -> setTextFill(Color.rgb(239,68,68,0.92));
                    case CLOSED -> setTextFill(Color.rgb(148,163,184,0.92));
                }
            }
        });

        table.getColumns().addAll(cId, cCust, cVeh, cStart, cEnd, cTotal, cStatus);
        return table;
    }

    private boolean matchVehicle(Vehicle v, String q) {
        String query = (q == null) ? "" : q.trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) return true;
        return v.getId().toLowerCase(Locale.ROOT).contains(query)
                || v.getBrand().toLowerCase(Locale.ROOT).contains(query)
                || v.getModel().toLowerCase(Locale.ROOT).contains(query);
    }

    /* =========================
       Dialogs
       ========================= */
    private void showRequestDialog(Vehicle vehicle) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Request Rent");

        ButtonType ok = new ButtonType("Request", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);

        Label veh = new Label(vehicle.getId() + " • " + vehicle.getBrand() + " " + vehicle.getModel());
        veh.setStyle("-fx-text-fill: rgba(255,255,255,0.92); -fx-font-weight: 900;");

        DatePicker start = new DatePicker(LocalDate.now());
        DatePicker end = new DatePicker(LocalDate.now().plusDays(1));

        Label total = new Label();
        total.setStyle("-fx-text-fill: rgba(255,255,255,0.96); -fx-font-size: 16px; -fx-font-weight: 900;");

        Runnable recompute = () -> {
            try {
                total.setText(String.format("Total: %.2f", system.previewTotal(vehicle, start.getValue(), end.getValue())));
            } catch (RuntimeException ex) {
                total.setText("Total: —");
            }
        };
        start.valueProperty().addListener((o,a,b) -> recompute.run());
        end.valueProperty().addListener((o,a,b) -> recompute.run());
        recompute.run();

        GridPane gp = new GridPane();
        gp.setHgap(10); gp.setVgap(10);
        gp.addRow(0, new Label("Vehicle:"), veh);
        gp.addRow(1, new Label("Start:"), start);
        gp.addRow(2, new Label("End:"), end);
        gp.addRow(3, new Label(""), total);

        dialog.getDialogPane().setContent(gp);

        dialog.setResultConverter(bt -> {
            if (bt != ok) return null;
            try {
                system.requestRent(currentUser, vehicle, start.getValue(), end.getValue());
                UiUtil.toast(overlay, "Requested", vehicle.getId());
            } catch (RuntimeException ex) {
                showError("Request failed", ex.getMessage());
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void showAddVehicleDialog() {
        Dialog<Vehicle> dialog = new Dialog<>();
        dialog.setTitle("Add Vehicle");

        ButtonType addBtn = new ButtonType("Add", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(addBtn, ButtonType.CANCEL);

        ChoiceBox<String> type = new ChoiceBox<>(FXCollections.observableArrayList("Car", "Bike", "Van"));
        type.getSelectionModel().selectFirst();

        TextField id = new TextField("X-" + (int)(Math.random()*9000 + 1000));
        TextField brand = new TextField();
        TextField model = new TextField();
        TextField year = new TextField("2024");
        TextField rate = new TextField("50");

        TextField seats = new TextField("5");
        CheckBox automatic = new CheckBox("Automatic");
        CheckBox electric = new CheckBox("Electric");
        TextField cargo = new TextField("10");

        GridPane gp = new GridPane();
        gp.setHgap(10); gp.setVgap(10);

        gp.addRow(0, new Label("Type:"), type);
        gp.addRow(1, new Label("ID:"), id);
        gp.addRow(2, new Label("Brand:"), brand);
        gp.addRow(3, new Label("Model:"), model);
        gp.addRow(4, new Label("Year:"), year);
        gp.addRow(5, new Label("Rate/day:"), rate);

        HBox carExtras = new HBox(10, new Label("Seats:"), seats, automatic);
        HBox bikeExtras = new HBox(10, electric);
        HBox vanExtras = new HBox(10, new Label("Cargo m³:"), cargo);

        VBox extrasBox = new VBox(8, carExtras, bikeExtras, vanExtras);
        gp.add(new Label("Extras:"), 0, 6);
        gp.add(extrasBox, 1, 6);

        type.getSelectionModel().selectedItemProperty().addListener((obs, o, t) -> {
            carExtras.setManaged("Car".equals(t)); carExtras.setVisible("Car".equals(t));
            bikeExtras.setManaged("Bike".equals(t)); bikeExtras.setVisible("Bike".equals(t));
            vanExtras.setManaged("Van".equals(t)); vanExtras.setVisible("Van".equals(t));
        });
        type.getSelectionModel().select(type.getSelectionModel().getSelectedItem());

        dialog.getDialogPane().setContent(gp);

        dialog.setResultConverter(bt -> {
            if (bt != addBtn) return null;
            try {
                int y = Integer.parseInt(year.getText().trim());
                double r = Double.parseDouble(rate.getText().trim());
                String t = type.getValue();

                return switch (t) {
                    case "Car" -> new Car(id.getText().trim(), brand.getText().trim(), model.getText().trim(),
                            y, r, Integer.parseInt(seats.getText().trim()), automatic.isSelected());
                    case "Bike" -> new Bike(id.getText().trim(), brand.getText().trim(), model.getText().trim(),
                            y, r, electric.isSelected());
                    case "Van" -> new Van(id.getText().trim(), brand.getText().trim(), model.getText().trim(),
                            y, r, Double.parseDouble(cargo.getText().trim()));
                    default -> throw new IllegalArgumentException("Unknown type");
                };
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Year/Rate/Extras must be numeric.");
            }
        });

        dialog.showAndWait().ifPresent(v -> {
            try {
                system.addVehicle(v);
                UiUtil.toast(overlay, "Vehicle added", v.getId());
            } catch (RuntimeException ex) {
                showError("Add Vehicle failed", ex.getMessage());
            }
        });
    }

    private void showError(String title, String message) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle(title);
        a.setHeaderText(title);
        a.setContentText(message);
        a.showAndWait();
    }

    /* =========================
       Demo data
       ========================= */
    private void seedDemoData() {
        system.addVehicle(new Car("C-100", "Toyota", "Corolla", 2022, 45.0, 5, true));
        system.addVehicle(new Car("C-200", "Hyundai", "Elantra", 2021, 40.0, 5, false));
        system.addVehicle(new Bike("B-300", "Giant", "Escape 3", 2020, 15.0, false));
        system.addVehicle(new Bike("B-350", "Specialized", "Vado", 2023, 25.0, true));
        system.addVehicle(new Van("V-400", "Ford", "Transit", 2022, 80.0, 10.0));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
