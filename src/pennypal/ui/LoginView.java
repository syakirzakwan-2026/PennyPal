package pennypal.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import pennypal.model.User;

/** Welcome/login screen (screen 1 of the spec). */
public class LoginView {

    private AppContext ctx;

    public LoginView(AppContext ctx) {
        this.ctx = ctx;
    }

    public Scene build() {
        Label title = new Label("PennyPal");
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: bold;");
        Label subtitle = new Label("Group Expense & Cost-of-Living Manager");
        subtitle.setStyle("-fx-text-fill: #555;");

        TextField emailField = new TextField();
        emailField.setPromptText("Email");
        emailField.setPrefWidth(260);

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");
        passwordField.setPrefWidth(260);

        Label message = new Label();
        message.setStyle("-fx-text-fill: #b00020;");

        Button loginButton = new Button("Log in");
        Button registerButton = new Button("Create an account");

        loginButton.setOnAction(e -> {
            User user = ctx.userManager.login(emailField.getText(), passwordField.getText());
            if (user == null) {
                message.setText("Invalid email or password. Please try again.");
                return;
            }
            ctx.currentUser = user;
            // demonstrate polymorphism through the abstract User reference
            System.out.println("Logged in as: " + user.getUserId() + " (" + user.getRoleName() + ")");
            DashboardView dashboard = new DashboardView(ctx);
            ctx.switchScene(dashboard.build(), "PennyPal - Dashboard");
        });

        registerButton.setOnAction(e -> {
            RegisterView register = new RegisterView(ctx);
            ctx.switchScene(register.build(), "PennyPal - Register");
        });

        VBox root = new VBox(12, title, subtitle, emailField, passwordField, loginButton, registerButton, message);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(40));
        Scene scene = new Scene(root, 480, 420);
        return scene;
    }
}
