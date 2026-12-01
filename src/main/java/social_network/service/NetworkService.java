package social_network.service;


import social_network.domain.User;
import social_network.domain.validators.Validator;
import social_network.repo.PagingRepository;
import social_network.repo.util.Page;
import social_network.repo.util.Pageable;
import social_network.repo.util.Sort;
import social_network.exceptions.ValidationException;

public class NetworkService {
    private final PagingRepository<Long, User> repository;
    private final Validator<User> validator;

    public NetworkService(PagingRepository<Long, User> repository, Validator<User> validator) {
        this.repository = repository;
        this.validator = validator;
    }

    public Page<User> findAllOnPage(int pageNumber, int pageSize) {
        return repository.findAllOnPage(new Pageable(pageNumber, pageSize));
    }

    public Page<User> findAllOnPage(int pageNumber, int pageSize, Sort sort) {
        return repository.findAllOnPage(new Pageable(pageNumber, pageSize), sort);
    }

    /**
     * @throws social_network.exceptions.ValidationException if the movie is not valid
     */
    public User addUser(String firstName, String lastName) {
        User movie = new User(lastName, firstName);
        validator.validate(movie);
        repository.save(movie);
        return movie;
    }

    /**
     * @throws social_network.exceptions.ValidationException if the new data is not valid
     * @throws IllegalArgumentException if there is no movie with the given id
     */
    public User updateUser(Long id, String firstName, String lastName) {
        User user = new User(firstName, lastName);
        user.setId(id);
        validator.validate(user);
        if (repository.update(user).isPresent())
            throw new IllegalArgumentException("There is no movie with id " + id);
        return user;
    }

    /**
     * @throws IllegalArgumentException if there is no movie with the given id
     */
    public User deleteUser(Long id) {
        return repository.delete(id)
                .orElseThrow(() -> new IllegalArgumentException("There is no movie with id " + id));
    }
}
