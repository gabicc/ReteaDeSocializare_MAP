package social_network.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import social_network.domain.User;
import social_network.exceptions.RepoException;
import social_network.service.NetworkService;

public class LoginController {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    private NetworkService service;

    public void setService(NetworkService service) {
        this.service = service;
    }

    @FXML
    public void onLogin(){
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();

        if(username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Completeaza username-ul si parola");
            return;
        }

        try{
            User authenticatedUser = service.authentication(username, password);
            errorLabel.setText("");

            System.out.println("Autentificare reusita: " + authenticatedUser.getUsername());
        }
        catch (IllegalArgumentException e){
            errorLabel.setText(e.getMessage());
        }
        catch (RepoException e){
            errorLabel.setText("Nu s-a putut verifiva eutentificarea in database");
        }

    }
}
