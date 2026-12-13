package social_network.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import social_network.domain.CererePrietenie;
import social_network.domain.User;
import social_network.events.SocialEvent;
import social_network.exceptions.RepoException;
import social_network.observable.SocialObserver;
import social_network.repo.util.Page;
import social_network.repo.util.Sort;
import social_network.service.NetworkService;
import social_network.service.RaportService;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class NetworkController extends SocialObserver {
    private final ObservableList<User> friends = FXCollections.observableArrayList();
    private final ObservableList<CererePrietenie> incomingRequests =
            FXCollections.observableArrayList();

    private static final int PAGE_SIZE = 3;
    private final ObservableList<User> users = FXCollections.observableArrayList();

    @FXML private TableView<User> userTable;
    @FXML private TableColumn<User, Long> idColumn;
    @FXML private TableColumn<User, String> lastNameColumn;
    @FXML private TableColumn<User, String> firstNameColumn;
    @FXML private Button previousButton;
    @FXML private Button nextButton;
    @FXML private Label pageLabel;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;
    @FXML private ComboBox<String> sortFieldBox;
    @FXML private ComboBox<String> sortDirectionBox;

    @FXML private TableView<User> friendsTable;
    @FXML private TableColumn<User, Long> friendIdColumn;
    @FXML private TableColumn<User, String> friendFirstNameColumn;
    @FXML private TableColumn<User, String> friendLastNameColumn;

    @FXML private TableView<CererePrietenie> requestsTable;
    @FXML private TableColumn<CererePrietenie, Long> requestFromColumn;
    @FXML private TableColumn<CererePrietenie, Object> requestDateColumn;

    @FXML private ComboBox<User> inviteeBox;
    @FXML private Label currentUserLabel;
    @FXML private Label friendsPageLabel;
    @FXML private Button friendsPreviousButton;
    @FXML private Button friendsNextButton;

    private Long currentUserId;
    private int friendsPageNumber;
    private int friendsTotalPages = 1;

    private NetworkService service;
    private int pageNumber = 0;
    private int totalPages = 1;

    private RaportService raportService;

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));

        friendsTable.setItems(friends);
        friendIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        friendFirstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        friendLastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));

        requestsTable.setItems(incomingRequests);
        requestFromColumn.setCellValueFactory(new PropertyValueFactory<>("from"));
        requestDateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));

        userTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldUser, selectedUser) -> {
                    currentUserId = selectedUser == null ? null : selectedUser.getId();
                    friendsPageNumber = 0;
                    loadRelationships();
                });

        userTable.setItems(users);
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

    private void loadRelationships() {
        if (service == null || currentUserId == null) {
            currentUserLabel.setText("Selectează un utilizator");
            friends.clear();
            incomingRequests.clear();
            inviteeBox.getItems().clear();
            friendsPageLabel.setText("Page 0 / 0");
            friendsPreviousButton.setDisable(true);
            friendsNextButton.setDisable(true);
            return;
        }

        try {
            User currentUser = users.stream()
                    .filter(user -> Objects.equals(user.getId(), currentUserId))
                    .findFirst()
                    .orElse(null);

            currentUserLabel.setText(currentUser == null
                    ? "Utilizator selectat"
                    : "Utilizator curent: " + currentUser.getFirstName()
                    + " " + currentUser.getLastName());

            Page<User> page = service.getFriendsOnPage(
                    currentUserId, friendsPageNumber, PAGE_SIZE);
            friendsTotalPages = Math.max(
                    1, (page.getTotalNumberOfElements() + PAGE_SIZE - 1) / PAGE_SIZE);

            List<User> pageFriends = new ArrayList<>();
            page.getElementsOnPage().forEach(pageFriends::add);
            friends.setAll(pageFriends);

            if (friendsPageNumber >= friendsTotalPages) {
                friendsPageNumber = friendsTotalPages - 1;
                loadRelationships();
                return;
            }

            friendsPageLabel.setText(
                    "Page " + (friendsPageNumber + 1) + " / " + friendsTotalPages);
            friendsPreviousButton.setDisable(friendsPageNumber == 0);
            friendsNextButton.setDisable(friendsPageNumber >= friendsTotalPages - 1);

            incomingRequests.setAll(service.getIncomingRequests(currentUserId));

            List<User> possibleInvitees = service.getAllUsers().stream()
                    .filter(user -> !Objects.equals(user.getId(), currentUserId))
                    .toList();
            inviteeBox.getItems().setAll(possibleInvitees);
        } catch (RepoException e) {
            Alerts.error(userTable, "Eroare repository", e.getMessage());
        } catch (IllegalArgumentException e) {
            Alerts.error(userTable, "Date invalide", e.getMessage());
        }
    }

    @FXML
    private void onFriendsPrevious() {
        if (friendsPageNumber > 0) {
            friendsPageNumber--;
            loadRelationships();
        }
    }

    @FXML
    private void onFriendsNext() {
        if (friendsPageNumber < friendsTotalPages - 1) {
            friendsPageNumber++;
            loadRelationships();
        }
    }

    @FXML
    private void onSendRequest() {
        User invitee = inviteeBox.getValue();
        if (currentUserId == null || invitee == null) {
            Alerts.error(userTable, "Invitație", "Selectează utilizatorul curent și destinatarul.");
            return;
        }

        try {
            service.sendFriendRequest(currentUserId, invitee.getId());
            Alerts.info(userTable, "Invitație trimisă", "Cererea a fost salvată.");
        } catch (RepoException e) {
            Alerts.error(userTable, "Eroare repository", e.getMessage());
        } catch (IllegalArgumentException e) {
            Alerts.error(userTable, "Cerere invalidă", e.getMessage());
        }
    }

    @FXML
    private void onAcceptRequest() {
        respondToSelectedRequest(true);
    }

    @FXML
    private void onRejectRequest() {
        respondToSelectedRequest(false);
    }

    private void respondToSelectedRequest(boolean accepted) {
        CererePrietenie request =
                requestsTable.getSelectionModel().getSelectedItem();

        if (request == null || currentUserId == null) {
            Alerts.error(userTable, "Cerere", "Selectează o cerere primită.");
            return;
        }

        try {
            service.respondToRequest(request.getId(), currentUserId, accepted);
        } catch (RepoException e) {
            Alerts.error(userTable, "Eroare repository", e.getMessage());
        } catch (IllegalArgumentException e) {
            Alerts.error(userTable, "Date invalide", e.getMessage());
        }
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
        if(this.service != null) {
            this.service.removeObserver(this);
        }

        this.service = service;
        this.service.addObserver(this);
        loadPage();
    }

    public void setRaportService(RaportService raportService) {
        this.raportService = raportService;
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
        openForm(null, "Add user");
    }

    @FXML
    private void onUpdate() {
        // TODO 6: get the selected movie from movieTable and, if there is one,
        //  open the form with it (see onAdd() and openForm())
        User newUser = userTable.getSelectionModel().getSelectedItem();
        if(newUser != null) {
            openForm(newUser, "update user");
        }
    }

    @FXML
    public void onDelete(ActionEvent actionEvent) {
        User user = userTable.getSelectionModel().getSelectedItem();
        if (user != null) {
            service.deleteUser(user.getId());
            //loadPage();
        }
    }

    @FXML
    private void onReports() {
        if (currentUserId == null) {
            Alerts.error(userTable, "Rapoarte", "Selectează utilizatorul curent.");
            return;
        }

        try {
            TextInputDialog fromDialog = new TextInputDialog();
            fromDialog.setHeaderText("Data de început (yyyy-MM-ddTHH:mm)");
            var fromInput = fromDialog.showAndWait();
            if (fromInput.isEmpty()) return;

            TextInputDialog toDialog = new TextInputDialog();
            toDialog.setHeaderText("Data de sfârșit (yyyy-MM-ddTHH:mm)");
            var toInput = toDialog.showAndWait();
            if (toInput.isEmpty()) return;

            TextInputDialog nDialog = new TextInputDialog("5");
            nDialog.setHeaderText("Numărul de utilizatori pentru Top N");
            var nInput = nDialog.showAndWait();
            if (nInput.isEmpty()) return;

            var from = java.time.LocalDateTime.parse(fromInput.get().trim());
            var to = java.time.LocalDateTime.parse(toInput.get().trim());
            int n = Integer.parseInt(nInput.get().trim());

            StringBuilder text = new StringBuilder();
            text.append("R1 — Istoric:\n");
            raportService.istoric(currentUserId, from, to).forEach(item ->
                    text.append(item.data()).append(" | ")
                            .append(item.tip()).append(" | ")
                            .append(item.celalaltUtilizator().getFirstName()).append(" ")
                            .append(item.celalaltUtilizator().getLastName())
                            .append(item.status() == null ? "" : " | " + item.status())
                            .append('\n'));

            text.append("\nR2 — Top utilizatori:\n");
            raportService.topUtilizatori(n).forEach(item ->
                    text.append(item.user().getFirstName()).append(" ")
                            .append(item.user().getLastName())
                            .append(" | prieteni: ").append(item.nrPrieteni()).append('\n'));

            text.append("\nR3 — Sugestii:\n");
            raportService.sugestii(currentUserId).forEach(item ->
                    text.append(item.user().getFirstName()).append(" ")
                            .append(item.user().getLastName())
                            .append(" | prieteni comuni: ")
                            .append(item.nrPrieteniComuni()).append('\n'));

            text.append("\nR4 — Cereri pe status:\n");
            raportService.cereriPeStatus(currentUserId).forEach(item ->
                    text.append(item.status()).append(": ")
                            .append(item.nrCereri()).append('\n'));

            text.append("\nR4 — Prietenii pe lună:\n");
            raportService.prieteniiPeLuna(currentUserId).forEach(item ->
                    text.append(item.luna()).append(": ")
                            .append(item.nrPrieteni()).append('\n'));

            TextArea area = new TextArea(text.toString());
            area.setEditable(false);
            area.setWrapText(true);
            area.setPrefSize(600, 450);

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Rapoarte");
            alert.setHeaderText("Rapoarte pentru utilizatorul curent");
            alert.getDialogPane().setContent(area);
            alert.showAndWait();
        } catch (IllegalArgumentException e) {
            Alerts.error(userTable, "Date invalide", e.getMessage());
        } catch (java.time.format.DateTimeParseException e) {
            Alerts.error(userTable, "Format invalid", "Folosește formatul yyyy-MM-ddTHH:mm.");
        }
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
//            if (controller.isSaved())
//                loadPage();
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
            List<User> usersFromPage = new ArrayList<>();
            page.getElementsOnPage().forEach(usersFromPage::add);

            Long selectedId = currentUserId;
            users.setAll(usersFromPage);

            User selection = users.stream()
                    .filter(user -> Objects.equals(user.getId(), selectedId))
                    .findFirst()
                    .orElse(users.isEmpty() ? null : users.get(0));

            if (selection != null) {
                userTable.getSelectionModel().select(selection);
            } else {
                currentUserId = null;
                loadRelationships();
            }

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
        } catch (RepoException e) {
            Alerts.error(userTable, "Eroare repository", e.getMessage());
        } catch (IllegalArgumentException e) {
            Alerts.error(userTable, "Date invalide", e.getMessage());
        }
        // TODO 3: show "Page x / y" in pageLabel (pageNumber starts at 0),
        //  disable previousButton on the first page and nextButton on the last page
    }

    @Override
    public void notify(SocialEvent<?> event) {
        loadPage();
        loadRelationships();
    }
}
