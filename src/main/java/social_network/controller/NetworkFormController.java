package social_network.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import social_network.domain.User;
import social_network.exceptions.RepoException;
import social_network.exceptions.ValidationException;
import social_network.service.NetworkService;

/**
 * Form used both for adding (movie == null) and updating a movie.
 * The id is never editable: it is generated on add and kept on update.
 */
public class NetworkFormController {
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;

    private NetworkService service;
    private User user;          // null = add mode
    private boolean saved = false;

    public void setService(NetworkService service, User user) {
        if(user != null) {
            firstNameField.setText(user.getFirstName());
            lastNameField.setText(user.getLastName());
            usernameField.setText(user.getUsername());
            passwordField.setText(user.getPassword());
        }
        this.service = service;
        this.user = user;
        if (user != null) {
            // TODO 7: edit mode - fill titleField, directorField, yearField and durationField
            //  with the data of the movie (hint: String.valueOf for numbers)
        }
    }

    public boolean isSaved() {
        return saved;
    }

    @FXML
    private void onSave() {
        String firstName = firstNameField.getText().trim();
        String lastName = lastNameField.getText().trim();
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();
        User result;
        try {
            result = user == null
                    ? service.addUser(firstName, lastName, username, password)
                    : service.updateUser(user.getId(), firstName, lastName, username, password);
        } catch (ValidationException e) {
            showAlert(Alert.AlertType.ERROR, "Invalid user", String.join("\n", e.getMessage().split(";")));
            return;
        } catch (RepoException e) {
            showAlert(Alert.AlertType.ERROR, "Eroare repository", e.getMessage());
            return;
        } catch (IllegalArgumentException e) {
            showAlert(Alert.AlertType.ERROR, "Date invalide", e.getMessage());
            return;
        }
        saved = true;
        showAlert(Alert.AlertType.INFORMATION, user == null ? "User saved" : "User updated",
                "\"" + result.getFirstName() + "\" was " + (user == null ? "saved" : "updated")
                        + " (id " + result.getId() + ").");
        close();
    }

    @FXML
    private void onCancel() {
        close();
    }

    private void close() {
        ((Stage) firstNameField.getScene().getWindow()).close();
    }

    private void showAlert(Alert.AlertType type, String header, String message) {
        Alerts.show(firstNameField, type, header, message);
    }
}
