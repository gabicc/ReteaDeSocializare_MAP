package social_network.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import social_network.domain.User;
import social_network.exceptions.ValidationException;
import social_network.service.NetworkService;

/**
 * Form used both for adding (movie == null) and updating a movie.
 * The id is never editable: it is generated on add and kept on update.
 */
public class NetworkFormController {
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;

    private NetworkService service;
    private User user;          // null = add mode
    private boolean saved = false;

    public void setService(NetworkService service, User user) {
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
//        int year, duration;
//        try {
//            year = Integer.parseInt(yearField.getText().trim());
//            duration = Integer.parseInt(durationField.getText().trim());
//        } catch (NumberFormatException e) {
//            showAlert(Alert.AlertType.ERROR, "Invalid movie", "Year and duration must be numbers.");
//            return;
//        }
        String firstName = firstNameField.getText().trim();
        String lastName = lastNameField.getText().trim();
        User result;
        try {
            result = user == null
                    ? service.addUser(firstName, lastName)
                    : service.updateUser(user.getId(), firstName, lastName);
        } catch (ValidationException e) {
            showAlert(Alert.AlertType.ERROR, "Invalid movie", String.join("\n", e.getMessage().split(";")));
            return;
        } catch (RuntimeException e) {
            showAlert(Alert.AlertType.ERROR, "Save failed", "Error while saving the movie: " + e.getMessage());
            return;
        }
        saved = true;
        showAlert(Alert.AlertType.INFORMATION, user == null ? "Movie saved" : "Movie updated",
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
