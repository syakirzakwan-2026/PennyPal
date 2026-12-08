package pennypal.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import pennypal.exception.DuplicateUserException;
import pennypal.model.Student;
import pennypal.model.User;

/** Registration screen (screen 2 of the spec). */
public class RegisterView {

    private AppContext ctx;

    public RegisterView(AppContext ctx) {
        this.ctx = ctx;
    }

    public Scene build() {
        Label title = new Label("Create your student account");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        TextField nameField = new TextField();
        nameField.setPromptText("Full name");

        javafx.scene.control.TextField usernameField = new javafx.scene.control.TextField();
        usernameField.setPromptText("Username (shown to everyone)");

        TextField emailField = new TextField();
        emailField.setPromptText("Email");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password (min 4 characters)");

        TextField universityField = new TextField();
        universityField.setPromptText("University");

        TextField cityField = new TextField();
        cityField.setPromptText("City");

        TextField areaField = new TextField();
        areaField.setPromptText("Residential area");

        ComboBox<String> currencyBox = new ComboBox<>();
        currencyBox.getItems().addAll("MYR", "BDT", "IDR", "USD", "SGD", "PKR", "INR", "CNY");
        currencyBox.setValue("MYR");

        ComboBox<String> languageBox = new ComboBox<>();
        languageBox.getItems().addAll("EN", "BM", "ZH", "TA");
        languageBox.setValue("EN");

        Label message = new Label();
        message.setStyle("-fx-text-fill: #b00020;");
        message.setWrapText(true);

        Button registerButton = new Button("Register");
        Button backButton = new Button("Back to login");

        registerButton.setOnAction(e -> {
            try {
                Student student = ctx.userManager.registerStudent(
                        nameField.getText(), usernameField.getText(), emailField.getText(), passwordField.getText(),
                        universityField.getText(), cityField.getText(), areaField.getText(),
                        currencyBox.getValue(), languageBox.getValue());
                ctx.fileManager.saveUsers();
                ctx.currentUser = student;
                DashboardView dashboard = new DashboardView(ctx);
                ctx.switchScene(dashboard.build(), "PennyPal - Dashboard");
            } catch (DuplicateUserException ex) {
                message.setStyle("-fx-text-fill: #b00020;");
                message.setText("Registration failed: " + ex.getMessage());
            } catch (java.io.IOException ex) {
                message.setStyle("-fx-text-fill: #b00020;");
                message.setText("Account created in memory, but saving to file failed: " + ex.getMessage());
            }
        });

        backButton.setOnAction(e -> {
            LoginView login = new LoginView(ctx);
            ctx.switchScene(login.build(), "PennyPal - Login");
        });

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Name"), nameField);
        grid.addRow(1, new Label("Username"), usernameField);
        grid.addRow(2, new Label("Email"), emailField);
        grid.addRow(3, new Label("Password"), passwordField);
        grid.addRow(4, new Label("University"), universityField);
        grid.addRow(5, new Label("City"), cityField);
        grid.addRow(6, new Label("Area"), areaField);
        grid.addRow(7, new Label("Home currency"), currencyBox);
        grid.addRow(8, new Label("Language"), languageBox);

        VBox root = new VBox(14, title, grid, registerButton, backButton, message);
        root.setAlignment(Pos.TOP_CENTER);
        root.setPadding(new Insets(30));
        return new Scene(root, 520, 560);
    }
}
