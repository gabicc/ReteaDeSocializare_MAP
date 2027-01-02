package social_network.console;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import social_network.controller.LoginController;
import social_network.controller.NetworkController;
import social_network.domain.User;
import social_network.domain.validators.ValidatorFriendship;
import social_network.domain.validators.ValidatorMessage;
import social_network.domain.validators.ValidatorRequest;
import social_network.domain.validators.ValidatorUser;
import social_network.repo.*;
import social_network.service.NetworkService;
import social_network.service.RaportService;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class NetworkApp extends Application{
    private static Properties loadProperties() throws IOException{
        Properties props = new Properties();
        try(InputStream in = NetworkApp.class.getResourceAsStream("/config.properties")) {
            if(in == null) {
                throw new IOException("Nu s-a gasit config.properties");
            }
            props.load(in);
        }
        return props;
    }

    @Override
    public void start(Stage stage) throws Exception {
        Properties props = loadProperties();
        RepositoryFactory factory = new RepositoryFactory(props);

        UserDbRepository userRepoDb =
                (UserDbRepository) factory.createUserRepository(new ValidatorUser());
        PagingRepository<Long, User> userRepo = userRepoDb;

        CererePrietenieDbRepository requestRepo =
                factory.createFriendRequestRepository(new ValidatorRequest());
        FriendshipDbRepository friendshipRepo =
                factory.createFriendshipDbRepository(new ValidatorFriendship());

        MessageDbRepository messageDbRepository =
                factory.createMessageDbRepository(new ValidatorMessage());

        NetworkService service = new NetworkService(
                requestRepo, friendshipRepo, userRepo, new ValidatorUser(), userRepoDb, messageDbRepository);
        RaportService raportService =
                new RaportService(userRepo, friendshipRepo, requestRepo);

        FXMLLoader loginLoader = new FXMLLoader(
                NetworkApp.class.getResource("/retea_socializare/login-view.fxml"));
        stage.setScene(new Scene(loginLoader.load()));

        LoginController loginController = loginLoader.getController();
        loginController.setService(service);
        loginController.setOnAuthenticated(user -> {
            try {
                FXMLLoader networkLoader = new FXMLLoader(
                        NetworkApp.class.getResource("/retea_socializare/network-view.fxml"));
                Scene networkScene = new Scene(networkLoader.load());

                NetworkController controller = networkLoader.getController();
                controller.setRaportService(raportService);
                controller.setService(service);
                controller.setAuthenticatedUser(user);

                Stage networkStage = new Stage();
                networkStage.setScene(networkScene);
                networkStage.setTitle("Social Network - " + user.getFirstName() + " " + user.getLastName());
                networkStage.show();
            } catch (IOException e) {
                throw new IllegalStateException(
                        "Nu s-a putut deschide fereastra principală", e);
            }
        });

        stage.setTitle("Autentificare");
        stage.show();
    }

//    private static PagingRepository<Long, User> createRepository() throws IOException {
//        Properties props = new Properties();
//        Validator<User> valUser = new ValidatorUser();
//        try (InputStream in = NetworkApp.class.getResourceAsStream("/config.properties")) {
//            props.load(in);
//        }
//        Repository<Long, User> repo = new RepositoryFactory(props).createUserRepository(valUser);
//        if (!(repo instanceof PagingRepository<Long, User> pagingRepo))
//            throw new IllegalStateException("Pagination requires repository.type=DATABASE");
//        return pagingRepo;
//    }
}
