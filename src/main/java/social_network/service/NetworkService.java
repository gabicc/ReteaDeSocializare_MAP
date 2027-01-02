package social_network.service;


import social_network.domain.*;
import social_network.domain.validators.Validator;
import social_network.events.FriendRequestEvent;
import social_network.events.UserAddEvent;
import social_network.events.UserRemoveEvent;
import social_network.events.UserUpdateEvent;
import social_network.observable.SocialObservable;
import social_network.repo.*;
import social_network.repo.util.Page;
import social_network.repo.util.Pageable;
import social_network.repo.util.Sort;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.StreamSupport;

public class NetworkService extends SocialObservable {
    private final UserDbRepository userReposDb;
    private final CererePrietenieDbRepository requestRepository;
    private final FriendshipDbRepository friendshipRepository;
    private final PagingRepository<Long, User> repository;
    private final Validator<User> validator;
    private final MessageDbRepository messageRepository;

    public NetworkService(CererePrietenieDbRepository requestRepository, FriendshipDbRepository friendshipRepository
            , PagingRepository<Long, User> repository, Validator<User> validator, UserDbRepository userRepo
            , MessageDbRepository messageRepository) {
        this.repository = repository;
        this.validator = validator;
        this.requestRepository = requestRepository;
        this.friendshipRepository = friendshipRepository;
        this.userReposDb = userRepo;
        this.messageRepository = messageRepository;
    }

    public Page<User> findAllOnPage(int pageNumber, int pageSize) {
        return repository.findAllOnPage(new Pageable(pageNumber, pageSize));
    }

    public Page<User> findAllOnPage(int pageNumber, int pageSize, Sort sort) {
        return repository.findAllOnPage(new Pageable(pageNumber, pageSize), sort);
    }

    /**
     * @throws social_network.exceptions.ValidationException if the user is not valid
     */
    public User addUser(String firstName, String lastName, String username, String password) {
        User user = new User(lastName, firstName, username, password);
        validator.validate(user);
        repository.save(user);
        notify(new UserAddEvent(user));
        return user;
    }

    /**
     * @throws social_network.exceptions.ValidationException if the new data is not valid
     * @throws IllegalArgumentException if there is no user with the given id
     */
    public User updateUser(Long id, String firstName, String lastName, String username, String password) {
        User user = new User(firstName, lastName, username, password);
        user.setId(id);
        validator.validate(user);
        if (repository.update(user).isPresent())
            throw new IllegalArgumentException("There is no user with id " + id);
        notify(new UserUpdateEvent(user));
        return user;
    }

    /**
     * @throws IllegalArgumentException if there is no user with the given id
     */
    public User deleteUser(Long id) {
        User deletedUser = repository.delete(id)
                .orElseThrow(() -> new IllegalArgumentException("There is no user with id " + id));
        notify(new UserRemoveEvent(deletedUser));
        return deletedUser;
    }

//    public void sendFriendRequest(Long fromId, Long toId) {
//        if(fromId.equals(toId))
//            throw new IllegalArgumentException("Nu poti trimite cerere catre tine insuti");
//
//        CererePrietenie request = new CererePrietenie(null, fromId, toId, StatusEnum.PENDING, LocalDateTime.now());
//
//        requestRepository.save(request);
//        notify(new FriendRequestEvent(request));
//    }

    public void sendFriendRequest(Long fromId, Long toId) {
        if (fromId == null || toId == null) {
            throw new IllegalArgumentException("Trebuie selectați ambii utilizatori");
        }
        if (Objects.equals(fromId, toId)) {
            throw new IllegalArgumentException("Nu poți trimite o cerere către tine însuți");
        }
        if (repository.findOne(fromId).isEmpty() || repository.findOne(toId).isEmpty()) {
            throw new IllegalArgumentException("Unul dintre utilizatori nu există");
        }

        boolean alreadyFriends = false;
        for (Friendship friendship : friendshipRepository.findAll()) {
            if ((Objects.equals(friendship.getId1(), fromId) && Objects.equals(friendship.getId2(), toId))
                    || (Objects.equals(friendship.getId1(), toId) && Objects.equals(friendship.getId2(), fromId))) {
                alreadyFriends = true;
                break;
            }
        }
        if (alreadyFriends) {
            throw new IllegalArgumentException("Utilizatorii sunt deja prieteni");
        }

        for (CererePrietenie request : requestRepository.findAll()) {
            boolean samePair =
                    (Objects.equals(request.getFrom(), fromId) && Objects.equals(request.getTo(), toId))
                            || (Objects.equals(request.getFrom(), toId) && Objects.equals(request.getTo(), fromId));

            if (samePair && request.getStatus() == StatusEnum.PENDING) {
                throw new IllegalArgumentException("Există deja o cerere în așteptare între acești utilizatori");
            }
        }

        CererePrietenie request = new CererePrietenie(
                null, fromId, toId, StatusEnum.PENDING, LocalDateTime.now());

        requestRepository.save(request);
        notify(new FriendRequestEvent(request));
    }

    public List<CererePrietenie> getIncomingRequests(Long userId) {
        return requestRepository.findPendingFor(userId);
    }

    public Page<User> getFriendsOnPage(Long userId, int pageNo, int size) {
        return friendshipRepository.findFriendsOnPage(userId, new Pageable(pageNo, size));
    }

    public void respondToRequest(Long requestId, Long currentUserId, boolean accepted) {
        CererePrietenie request = requestRepository.findOne(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Cererea nu exista"));

        if(!request.getTo().equals(currentUserId)
        || request.getStatus() != StatusEnum.PENDING){
            throw new IllegalArgumentException("Cererea nu poate fi procesata");
        }

        if(accepted) {
            long id1 = Math.min(request.getFrom(), request.getTo());
            long id2 = Math.max(request.getFrom(), request.getTo());

            friendshipRepository.save(new Friendship(id1, id2, LocalDateTime.now()));
            request.setStatus(StatusEnum.APPROVED);
        }
        else{
            request.setStatus(StatusEnum.REJECTED);
        }

        if(requestRepository.update(request).isPresent()) {
            throw new IllegalArgumentException("Cererea nu a putut fi actualizata");
        }

        notify(new FriendRequestEvent(request));
    }

    public User authentication(String username, String password) {
        User userFind = userReposDb.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Username sau parola incorecta"));
        if(!password.equals(userFind.getPassword())){
            throw new IllegalArgumentException("Username sau parola incorecta");
        }
        return userFind;
    }

    public List<User> getAllUsers() {
        List<User> result = new ArrayList<>();
        repository.findAll().forEach(result::add);
        return result;
    }

    public List<Message> getAllMessages(Long currentUserId){
        List<Message> result = new ArrayList<>();
        messageRepository.findAllById(currentUserId).forEach(result::add);

        return result;
    }

    public Message sendMessage(Long fromId, List<Long> receiverIds,
                               String text, Long replyToId) {
        if (fromId == null || receiverIds == null || receiverIds.isEmpty()) {
            throw new IllegalArgumentException("Expeditorul și destinatarii sunt obligatorii");
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Mesajul nu poate fi gol");
        }
        if (receiverIds.contains(fromId)) {
            throw new IllegalArgumentException("Nu poți trimite un mesaj către tine însuți");
        }

        for (Long receiverId : receiverIds) {
            if (receiverId == null || !areFriends(fromId, receiverId)) {
                throw new IllegalArgumentException("Mesajele pot fi trimise doar prietenilor");
            }
        }

        if (replyToId != null && !messageRepository.wasReceivedBy(replyToId, fromId)) {
            throw new IllegalArgumentException("Poți răspunde doar la un mesaj primit de tine");
        }

        Message message = new Message(fromId, receiverIds, text);
        if (replyToId != null) {
            message = new Message(null, fromId, receiverIds, text,
                    LocalDateTime.now(), replyToId);
        }

        messageRepository.save(message);
        return message;
    }

    public List<Message> getConversation(Long user1Id, Long user2Id) {
        return messageRepository.getConversation(user1Id, user2Id);
    }

    public boolean areFriends(Long user1Id, Long user2Id) {
//        return friendshipRepository.findAll()
//                .stream().anyMatch(friendship ->
//                (Objects.equals(friendship.getId1(), user1Id)
//                        && Objects.equals(friendship.getId2(), user2Id))
//                        || (Objects.equals(friendship.getId1(), user2Id)
//                        && Objects.equals(friendship.getId2(), user1Id)));

        return StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
                .anyMatch(friendship ->
                (Objects.equals(friendship.getId1(), user1Id)
                        && Objects.equals(friendship.getId2(), user2Id))
                        || (Objects.equals(friendship.getId1(), user2Id)
                        && Objects.equals(friendship.getId2(), user1Id)));

    }
}
