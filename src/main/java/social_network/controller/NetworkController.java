package social_network.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;

import social_network.domain.User;
import social_network.repo.util.Page;
import social_network.repo.util.Sort;
import social_network.service.NetworkService;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class NetworkController {
    private static final int PAGE_SIZE = 3;

    @FXML private TableView<User> userTable;
    @FXML private TableColumn<User, Long> idColumn;
    //@FXML private TableColumn<User, String> titleColumn;
    @FXML private TableColumn<User, String> lastNameColumn;
    @FXML private TableColumn<User, String> firstNameColumn;
    @FXML private Button previousButton;
    @FXML private Button nextButton;
    @FXML private Label pageLabel;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;
    @FXML private ComboBox<String> sortFieldBox;
    @FXML private ComboBox<String> sortDirectionBox;
//    @FXML private ComboBox<String> sortFieldBox;
//    @FXML private ComboBox<String> sortDirectionBox;

    private NetworkService service;
    private int pageNumber = 0;
    private int totalPages = 1;

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        var noSelection = userTable.getSelectionModel().selectedItemProperty().isNull();
        // TODO 5: bind the disable property of updateButton and deleteButton to noSelection
        //  (the buttons must be disabled while no movie is selected)

        //updateButton.disabledProperty().bind(noSelection);
        //deleteButton.disabledProperty().bind(noSelection);

        sortFieldBox.getItems().setAll("id", "first_name", "last_name");
        sortFieldBox.setValue("id");
        sortDirectionBox.getItems().setAll("Ascending", "Descending");
        sortDirectionBox.setValue("Ascending");
        sortDirectionBox.disableProperty().bind(sortFieldBox.valueProperty().isEqualTo("id"));
    }

    @FXML
    private void onSortChanged() {
        if (service == null) return;
        pageNumber = 0;
        loadPage();

        // fired while initializing the combo boxes
        // TODO 4: the sort changed, so go back to the first page and reload the table
    }

    private Page<User> fetchPage() {
        String field = sortFieldBox.getValue();
        if ("id".equals(field))       // default order (by id) of the repository
            return service.findAllOnPage(pageNumber, PAGE_SIZE);
        return service.findAllOnPage(pageNumber, PAGE_SIZE,
                new Sort(field, "Ascending".equals(sortDirectionBox.getValue())));
    }

    public void setService(NetworkService service) {
        this.service = service;
        loadPage();
    }

    @FXML
    private void onPrevious() {
        if(pageNumber > 0) {
            pageNumber -= 1;
        }

        loadPage();
        // TODO 1: go to the previous page (update pageNumber, then reload the table using loadPage())
    }

    @FXML
    private void onNext() {
        if(pageNumber < totalPages - 1) {
            pageNumber += 1;
        }

        loadPage();
        // TODO 2: go to the next page (update pageNumber, then reload the table using loadPage())
    }

    @FXML
    private void onAdd() {
        openForm(null, "Add movie");
    }

    @FXML
    private void onUpdate() {
        // TODO 6: get the selected movie from movieTable and, if there is one,
        //  open the form with it (see onAdd() and openForm())
    }

    private void openForm(User user, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/retea_socializare/network-form-view.fxml"));
            Stage dialog = new Stage();
            dialog.setScene(new Scene(loader.load()));
            NetworkFormController controller = loader.getController();
            controller.setService(service, user);
            Stage owner = (Stage) userTable.getScene().getWindow();
            dialog.initOwner(owner);
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.getIcons().setAll(owner.getIcons());
            dialog.setTitle(title);
            dialog.setResizable(false);
            dialog.showAndWait();
            if (controller.isSaved())
                loadPage();
        } catch (IOException e) {
            Alerts.error(userTable, "Error", "Cannot open the form: " + e.getMessage());
        }
    }

    private void loadPage() {
        try {
            Page<User> page = fetchPage();
            totalPages = Math.max(1, (page.getTotalNumberOfElements() + PAGE_SIZE - 1) / PAGE_SIZE);
            if (pageNumber >= totalPages) {   // e.g. the last movie of the last page was deleted
                pageNumber = totalPages - 1;
                page = fetchPage();
            }
            List<User> users = new ArrayList<>();
            page.getElementsOnPage().forEach(users::add);
            userTable.setItems(FXCollections.observableList(users));

            pageLabel.setText("Page " + (pageNumber + 1) + " / " + totalPages);
            if(pageNumber == 0)
                previousButton.setDisable(true);
            else{
                previousButton.setDisable(false);
            }

            if(pageNumber == totalPages - 1) {
                nextButton.setDisable(true);
            }
            else{
                nextButton.setDisable(false);
            }
        } catch (RuntimeException e) {
            Alerts.error(userTable, "Database error", "Error while loading users: " + e.getMessage());
        }
        // TODO 3: show "Page x / y" in pageLabel (pageNumber starts at 0),
        //  disable previousButton on the first page and nextButton on the last page
    }

}
