package social_network.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ListView;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.layout.BorderPane;
import social_network.exceptions.RepoException;
import social_network.service.RaportService;

import java.time.LocalDateTime;
import java.time.LocalTime;

public class RaportController {
    @FXML private BorderPane root;
    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private Spinner<Integer> topSpinner;
    @FXML private ListView<String> istoricList;
    @FXML private ListView<String> topList;
    @FXML private ListView<String> sugestiiList;
    @FXML private PieChart statusChart;
    @FXML private BarChart<String, Number> monthlyChart;

    private RaportService raportService;
    private Long currentUserId;

    @FXML
    private void initialize(){
        topSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 1000, 5)
        );
    }

    public void setReportContext(RaportService raportService, Long currentUserId) {
        this.raportService = raportService;
        this.currentUserId = currentUserId;
    }

    @FXML
    private void onIstoric() {
        var fromDate = fromDatePicker.getValue();
        var toDate = toDatePicker.getValue();

        if (fromDate == null || toDate == null) {
            Alerts.error(root, "Perioadă invalidă", "Selectează ambele date.");
            return;
        }
        if (fromDate.isAfter(toDate)) {
            Alerts.error(root, "Perioadă invalidă",
                    "Data de început trebuie să fie înaintea datei de sfârșit.");
            return;
        }

        try {
            LocalDateTime from = fromDate.atStartOfDay();
            LocalDateTime to = toDate.atTime(LocalTime.MAX);
            var rezultat = raportService.istoric(currentUserId, from, to);

            istoricList.getItems().clear();
            if (rezultat.isEmpty()) {
                Alerts.info(root, "Istoric", "Nu există activitate în perioada selectată.");
                return;
            }

            rezultat.forEach(item -> {
                String nume = item.celalaltUtilizator().getFirstName()
                        + " " + item.celalaltUtilizator().getLastName();
                String status = item.status() == null ? "" : " — " + item.status();
                istoricList.getItems().add(
                        item.data() + " — " + item.tip() + " — " + nume + status
                );
            });
        } catch (IllegalArgumentException e) {
            Alerts.error(root, "Perioadă invalidă", e.getMessage());
        } catch (RepoException e) {
            Alerts.error(root, "Eroare repository", e.getMessage());
        }
    }

    @FXML
    private void onTop() {
        try {
            var rezultat = raportService.topUtilizatori(topSpinner.getValue());
            topList.getItems().clear();

            if (rezultat.isEmpty()) {
                Alerts.info(root, "Top utilizatori", "Nu există utilizatori de afișat.");
                return;
            }

            rezultat.forEach(stat -> topList.getItems().add(
                    stat.user().getFirstName() + " " + stat.user().getLastName()
                            + " — prieteni: " + stat.nrPrieteni()
            ));
        } catch (IllegalArgumentException e) {
            Alerts.error(root, "Valoare invalidă", e.getMessage());
        } catch (RepoException e) {
            Alerts.error(root, "Eroare repository", e.getMessage());
        }
    }

    @FXML
    private void onSugestii() {
        try {
            var rezultat = raportService.sugestii(currentUserId);
            sugestiiList.getItems().clear();

            if (rezultat.isEmpty()) {
                Alerts.info(root, "Sugestii", "Nu există sugestii de prietenie.");
                return;
            }

            rezultat.forEach(sugestie -> sugestiiList.getItems().add(
                    sugestie.user().getFirstName() + " " + sugestie.user().getLastName()
                            + " — prieteni comuni: " + sugestie.nrPrieteniComuni()
            ));
        } catch (IllegalArgumentException e) {
            Alerts.error(root, "Date invalide", e.getMessage());
        } catch (RepoException e) {
            Alerts.error(root, "Eroare repository", e.getMessage());
        }
    }


    @FXML
    private void onStatistici() {
        try {
            var cereri = raportService.cereriPeStatus(currentUserId);
            var prietenii = raportService.prieteniiPeLuna(currentUserId);

            statusChart.getData().clear();
            monthlyChart.getData().clear();

            long nrCereri = cereri.stream()
                    .mapToLong(RaportService.CereriPeStatus::nrCereri)
                    .sum();

            if (nrCereri > 0) {
                cereri.stream()
                        .filter(stat -> stat.nrCereri() > 0)
                        .forEach(stat -> statusChart.getData().add(
                                new PieChart.Data(
                                        stat.status().toString(),
                                        stat.nrCereri()
                                )
                        ));
            }

            if (!prietenii.isEmpty()) {
                XYChart.Series<String, Number> serie = new XYChart.Series<>();
                serie.setName("Prietenii");
                prietenii.forEach(stat -> serie.getData().add(
                        new XYChart.Data<>(
                                stat.luna().toString(),
                                stat.nrPrieteni()
                        )
                ));
                monthlyChart.getData().add(serie);
            }

            if (nrCereri == 0 && prietenii.isEmpty()) {
                Alerts.info(root, "Statistici", "Nu există statistici de afișat.");
            } else if (nrCereri == 0 || prietenii.isEmpty()) {
                Alerts.info(root, "Statistici",
                        "Unul dintre rapoarte nu are date pentru utilizatorul curent.");
            }
        } catch (IllegalArgumentException e) {
            Alerts.error(root, "Date invalide", e.getMessage());
        } catch (RepoException e) {
            Alerts.error(root, "Eroare repository", e.getMessage());
        }
    }


}
