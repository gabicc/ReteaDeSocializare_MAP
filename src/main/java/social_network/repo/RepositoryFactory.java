package social_network.repo;

import social_network.domain.*;
import social_network.domain.validators.Validator;
import social_network.repo.file.FriendshipFileRepository;
import social_network.repo.file.MessageFileRepository;
import social_network.repo.file.UserFileRepository;

import java.util.Properties;

public class RepositoryFactory {

    String repoType;
    Properties props;
    public RepositoryFactory(Properties props){
        this.props = props;
        repoType = props.getProperty("repository.type");
    }



    public Repository<Long, User> createUserRepository(Validator<User> validator) {

        // asta daca repo type e NULL, nu ar fi mers cum era initial, adica repoType.equals("MEMORY")
        if("MEMORY".equals(repoType)) {
            return new InMemoryRepository<>(validator);
        }

        else if("FILE".equals(repoType)) {
            return new UserFileRepository(validator, "data/users.csv");
        }

        else if("DATABASE".equals(repoType)) {
            //throw new UnsupportedOperationException("Repo type DATABASE not implemented");
            return new UserDbRepository(validator, props);
        }
        else{
            throw new UnsupportedOperationException("This repo type doesn't exist: " + repoType);
        }
        //return new UserFileRepository(validator, "data/users.csv");
    }

    //TODO as previeusly in the user part
    public Repository<Tuple<Long, Long>, Friendship> createFriendshipRepository(Validator<Friendship> validator) {
        if("MEMORY".equals(repoType)) {
            return new InMemoryRepository<>(validator);
        }

        else if("FILE".equals(repoType)) {
            return new FriendshipFileRepository(validator, "data/friendships.csv");
        }

        else if("DATABASE".equals(repoType)) {
            //throw new UnsupportedOperationException("Repo type DATABASE not implemented");
            return new FriendshipDbRepository(validator, props);
        }
        else{
            throw new UnsupportedOperationException("This repo type doesn't exist: " + repoType);
        }
    }

    //TODO same as above
    public Repository<Long, Message> createMessageRepository(Validator<Message> validator) {
        if("MEMORY".equals(repoType)) {
            return new InMemoryRepository<>(validator);
        }

        else if("FILE".equals(repoType)) {
            return new MessageFileRepository(validator, "data/messages.csv");
        }

        else if("DATABASE".equals(repoType)) {
            //throw new UnsupportedOperationException("Repo type DATABASE not implemented");
            return new MessageDbRepository(validator, props);
        }
        else{
            throw new UnsupportedOperationException("This repo type doesn't exist: " + repoType);
        }
    }

    public MessageDbRepository createMessageDbRepository(Validator<Message> validator) {
        if("DATABASE".equals(repoType)) {
            return new MessageDbRepository(validator, props);
        }
        else{
            throw new UnsupportedOperationException("This repo type doesn't exist: " + repoType);
        }
    }

    public FriendshipDbRepository createFriendshipDbRepository(Validator<Friendship> validator) {
        if(!"DATABASE".equals(repoType)) {
            throw new UnsupportedOperationException("Friend pagination requires repo type = DATABASE");
        }
        return new FriendshipDbRepository(validator, props);
    }

    public CererePrietenieDbRepository createFriendRequestRepository(
            Validator<CererePrietenie> validator) {
        if (!"DATABASE".equals(repoType)) {
            throw new UnsupportedOperationException(
                    "Friend requests require repository.type=DATABASE");
        }
        return new CererePrietenieDbRepository(validator, props);
    }
}
