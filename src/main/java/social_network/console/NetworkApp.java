package social_network.console;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import social_network.controller.NetworkController;
import social_network.domain.User;
import social_network.domain.validators.Validator;
import social_network.domain.validators.ValidatorUser;
import social_network.repo.Network;
import social_network.repo.PagingRepository;
import social_network.repo.Repository;
import social_network.repo.RepositoryFactory;
import social_network.service.NetworkService;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class NetworkApp extends Application{
    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(NetworkApp.class.getResource("/retea_socializare/network-view.fxml")); // !!!
        stage.setScene(new Scene(loader.load()));
        NetworkController controller = loader.getController();
        controller.setService(new NetworkService(createRepository(), new ValidatorUser()));
        stage.setTitle("SocialNetwork");
//        stage.getIcons().add(new ImageMovieValidator(NetworkApp.class.getResourceAsStream("cinema-logo.png")));
        stage.show();
    }

    private static PagingRepository<Long, User> createRepository() throws IOException {
        Properties props = new Properties();
        Validator<User> valUser = new ValidatorUser();
        try (InputStream in = NetworkApp.class.getResourceAsStream("/config.properties")) {
            props.load(in);
        }
        Repository<Long, User> repo = new RepositoryFactory(props).createUserRepository(valUser);
        if (!(repo instanceof PagingRepository<Long, User> pagingRepo))
            throw new IllegalStateException("Pagination requires repository.type=DATABASE");
        return pagingRepo;
    }
}
