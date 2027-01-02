package social_network.repo;

import social_network.domain.*;
import social_network.domain.validators.ValidatorFriendship;
import social_network.domain.validators.ValidatorMessage;
import social_network.domain.validators.ValidatorUser;
import social_network.events.*;
import social_network.exceptions.*;
import social_network.observable.SocialObservable;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

public class Network extends SocialObservable {
    private final RepositoryFactory repositoryFactory;

    private ValidatorUser validatorUser = new ValidatorUser();
    private ValidatorFriendship validatorFriendship = new ValidatorFriendship();
    private ValidatorMessage validatorMessage = new ValidatorMessage();
    //private UserFileRepository userFileRepository = new UserFileRepository(validatorUser, "data/users.csv");
    //private FriendshipFileRepository friendshipFileRepository = new FriendshipFileRepository(validatorFriendship, "data/friendships.csv");
    //private MessageFileRepository messageFileRepository = new MessageFileRepository(validatorMessage, "data/messages.csv");
    private Repository<Long, Message> messageRepository;
    private final Repository<Long, User> userRepository;
    private final Repository<Tuple<Long, Long>, Friendship> friendshipRepository;

    public Network(Properties props) {

        this.repositoryFactory = new RepositoryFactory(props);
        userRepository= repositoryFactory.createUserRepository(validatorUser);
        friendshipRepository = repositoryFactory.createFriendshipRepository(validatorFriendship);
        messageRepository = repositoryFactory.createMessageRepository(validatorMessage);
    }

    /*
     * @return the user that was removed
     * @param id the id of the user to be removed
     * */
    public Iterable<User> getAllUsers() {
        return userRepository.findAll();
    }

    public Iterable<Friendship> getAllFriendshipList() {
        return friendshipRepository.findAll();
    }

//    public Map<Long, Set<Long>> getAllFriendships() {
//        return friendships;
//    }

    /*
     * @return the user that was removed
     * @param id the id of the user to be removed
     * */
    public Iterable<Message> getAllMessages() {
        return messageRepository.findAll();
    }

    public void addUser(User u) {
        validatorUser.validate(u);

        userRepository.save(u);
        notify(new UserAddEvent(u));
    }

    /*
    * @return the user that was removed
    * @param id the id of the user to be removed
    * */

//public User removeUser(long id) {
//    User user = Optional
//            .ofNullable(userRepository.findOne(id))
//            .orElseThrow(() ->
//                    new UserDoesntExistException(
//                            "User with id " + id + " does not exist"));
//
//    StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
//            .filter(friendship ->
//                    Objects.equals(friendship.getId1(), id)
//                            || Objects.equals(friendship.getId2(), id))
//            .map(Friendship::getId)
//            .forEach(friendshipRepository::delete);
//
//    StreamSupport.stream(messageRepository.findAll().spliterator(), false)
//            .filter(message -> Objects.equals(message.getFromId(), id))
//            .map(Message::getId)
//            .forEach(messageRepository::delete);
//
//    userRepository.delete(user.getId());
//    notify(new UserRemoveEvent(user));
//
//    return user;
//}

    public User removeUser(long id) {
        Optional<User> userOpt = Optional
                .ofNullable(userRepository.findOne(id))
                .orElseThrow(() ->
                        new UserDoesntExistException(
                                "User with id " + id + " does not exist"));

        friendshipRepository.findAll(
                        friendship ->
                                Objects.equals(friendship.getId1(), id)
                                        || Objects.equals(friendship.getId2(), id))
                .stream()
                .map(Friendship::getId)
                .forEach(friendshipRepository::delete);
//
//        messageRepository.findAll(
//                        message -> Objects.equals(message.getFromId(), id))
//                .stream()
//                .map(Message::getId)
//                .forEach(messageRepository::delete);

        Optional<User> userToDelete = userOpt.map(u -> {
            Optional<User> deletedUser = userRepository.delete(u.getId());
            if(deletedUser.isPresent()) {
                notify(new UserRemoveEvent(u));
            }
            return u;
        });
        if(userToDelete.isPresent()) {
            User u = userToDelete.get();
            return u;
        }
        else{
            throw new IllegalArgumentException("Nu am gasit userul ca sa-i dau delete");
        }
            //User u = userOpt.get();


        //notify(new UserRemoveEvent(user));

        //return user;
    }

    /*
     * @return the user that was removed
     * @param id the id of the user to be removed
     * */
    public void updateUser(User u) {
        userRepository.update(u);
        notify(new UserUpdateEvent(u));
        // nu mai stiu ce sa pun aici
//        int gasit = 0;
//        for(User us: userFileRepository.findAll()) {
//            if(us.getId().equals(u.getId())){
//                gasit = 1;
//                us.setFirtName(u.getFirstName());
//                us.setLastname(u.getLastname());
//                notify(new UserUpdateEvent(u));
//            }
//        }
//        if(gasit == 0)
//            throw new UserDoesntExistException("User cannot be updated because it's not in the list");
    }

    //getall, crud firendship, message crud
//    public void addFriendship(long id1, long id2, LocalDateTime date) {
//        // nu mai stiu ce sa pun
//        Set<Long> a = friendships.getOrDefault(id1, new HashSet<Long>());
//        Friendship f = new Friendship(id1, id2, date);
//        validatorFriendship.validate(f);
//        if(a.contains(id2))
//            System.out.println("Friendship between user with id: " + id1 + " and user with id: " + id2 + " already exists");
//        a.add(id2);
//        friendships.put(id1, a);
//
//        Set<Long> b = friendships.getOrDefault(id2, new HashSet<Long>());
//        if(b.contains(id1))
//            System.out.println("Friendship between user with id: " + id1 + " and user with id: " + id2 + " already exists");
//        b.add(id1);
//        friendships.put(id2, b);
//        friendshipList.add(f);
//
//        notify(new FriendshipAddEvent(f));
//    }

    /*
     * @return the user that was removed
     * @param id the id of the user to be removed
     * */
    public void addFriendship(long id1, long id2, LocalDateTime date) {
//        long max_id = 0;
////        for(Friendship fr: friendshipRepository.findAll()) {
////            if (fr.getId() > max_id) {
////                max_id = fr.getId();
////            }
////        }
//
//        max_id = StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
//                .map(Friendship::getId).filter(Objects::nonNull)
//                .mapToLong(Long::longValue).max().orElse(0L);
        Friendship f = new Friendship( id1, id2, date);
        friendshipRepository.save(f);

        notify(new FriendshipAddEvent(f));
    }

    /*
     * @return the user that was removed
     * @param id the id of the user to be removed
     * */
    public void removeFriendship(long id1, long id2) {
//        for(Friendship f: friendshipRepository.findAll()) {
//            if(f.getId1() == id1 && f.getId2() == id2) {
//                friendshipRepository.delete(f.getId());
//                notify(new FriendshipRemoveEvent(f));
//                return;
//            }
//            if(f.getId1() == id2 && f.getId2() == id1) {
//                friendshipRepository.delete(f.getId());
//                notify(new FriendshipRemoveEvent(f));
//                return;
//            }
//        }
        Stream<Friendship> filtered = StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
                .filter(f -> (f.getId1() == id1 && f.getId2() == id2) || (f.getId1() == id2 && f.getId2() == id1));
        filtered.forEach(f -> {friendshipRepository.delete(f.getId());
            notify(new FriendshipRemoveEvent(f));
        });
    }

    public void addMessage(Message m) {
        validatorMessage.validate(m);
        messageRepository.save(m);
        notify(new MessageAddEvent(m));
    }

    public void removeMessages(Message messageToRemove) {
        // cam atat
        Optional<Message> removed = messageRepository.delete(messageToRemove.getId());

        if (removed == null) {
            throw new IllegalArgumentException(
                    "Message with id " + messageToRemove.getId() + " does not exist.");
        }

        notify(new MessageRemoveEvent(messageToRemove));
    }

    public List<Message> userAllSentMessages(long id){
        List<Message> ms = new ArrayList<Message>();
//        for(Message m: messageRepository.findAll()) {
//            if(m.getFromId() == id) {
//                ms.add(m);
//            }
//        }
        Stream<Message> filtered = StreamSupport.stream(messageRepository.findAll().spliterator(), false)
                .filter(m -> m.getFromId() == id);
        filtered.forEach(m -> ms.add(m));
        return ms;
    }

//    public List<Message> userAllReceivedMessages(long id){
//        List<Message> ms = new ArrayList<Message>();
////        for(Message m: messageRepository.findAll()) {
////            if(m.getToId() == id) {
////                ms.add(m);
////            }
////        }
//        Stream<Message> filtered = StreamSupport.stream(messageRepository.findAll().spliterator(), false)
//                .filter(m -> m.getToId() == id);
//        filtered.forEach(m -> ms.add(m));
//        return ms;
//    }

//    public Set<Long> userAllFriendsIds(long id) {
//        Set<Long> friends = new HashSet<>();
////        for(Friendship f: friendshipRepository.findAll()) {
////            if(f.getId1() == id) {
////                friends.add(f.getId2());
////            }
////            if(f.getId2() == id) {
////                friends.add(f.getId1());
////            }
////        }
//        Stream<Friendship> filtered1 = StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
//                .filter(f -> f.getId1() == id);
//        filtered1.forEach(f -> friends.add(f.getId2()));
//        Stream<Friendship> filtered2 = StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
//                .filter(f -> f.getId2() == id);
//        filtered2.forEach(f -> friends.add(f.getId1()));
//        return friends;
//    }
//    public Set<Long> userAllFriendsIds(long id) {
//        return friendshipRepository.findAll(
//                        friendship ->
//                                Objects.equals(friendship.getId1(), id)
//                                        || Objects.equals(friendship.getId2(), id)
//                )
//                .stream()
//                .map(friendship -> Objects.equals(friendship.getId1(), id)
//                        ? friendship.getId2()
//                        : friendship.getId1())
//                .collect(Collectors.toSet());
//    }
    public Set<Long> userAllFriendsIds(long id) {
        return friendshipRepository.findAll(
                        friendship ->
                                Objects.equals(friendship.getId1(), id)
                                        || Objects.equals(friendship.getId2(), id)
                )
                .stream()
                .flatMap(friendship ->
                        Stream.of(friendship.getId1(), friendship.getId2()))
                .filter(friendId -> !Objects.equals(friendId, id))
                .sorted()
                .distinct()
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

//    public Set<Long> getUserCommunity(long id) {
//        //long V = friendships.size();
//        Map<Long, Boolean> vizited = new HashMap<Long, Boolean>();
////        for(User u: userRepository.findAll()) {
////            vizited.put(u.getId(), false);
////        }
//        Stream<User> userStream = StreamSupport.stream(userRepository.findAll().spliterator(), false);
//        userStream.forEach(u -> vizited.put(u.getId(), false));
//
//        Set<Long> res = new HashSet<Long>();
//
//        Queue<Long> q = new LinkedList<>();
//        q.add(id);
//        while(!q.isEmpty()) {
//            long current = q.poll();
//            res.add(current);
//            vizited.put(current, true);
//            Set<Long> friends = userAllFriendsIds(current);
////            for(Long i: friends) {
////                if(vizited.get(i) == false) {
////                    vizited.put(i, true);
////                    q.add(i);
////                }
////            }
//            Stream<Long> filtered = friends.stream().filter(i -> vizited.get(i) == false);
//            filtered.forEach(i -> vizited.put(i, true));
//            filtered.forEach(i -> q.add(i));
//        }
//        return res;
//    }

public Set<Long> getUserCommunity(long id) {
    boolean userExists = StreamSupport
            .stream(userRepository.findAll().spliterator(), false)
            .anyMatch(user -> Objects.equals(user.getId(), id));

    if (!userExists) {
        return new HashSet<>();
    }

    Map<Long, Boolean> visited = new HashMap<>();

    StreamSupport
            .stream(userRepository.findAll().spliterator(), false)
            .forEach(user -> visited.put(user.getId(), false));

    Set<Long> result = new HashSet<>();
    Queue<Long> queue = new ArrayDeque<>();
    queue.add(id);

    Stream.generate(queue::poll)
            .takeWhile(Objects::nonNull)
            .forEach(current -> {
                result.add(current);
                visited.put(current, true);

                userAllFriendsIds(current).stream()
                        .filter(friendId ->
                                Boolean.FALSE.equals(visited.get(friendId)))
                        .forEach(friendId -> {
                            visited.put(friendId, true);
                            queue.add(friendId);
                        });
            });

    return result;
}

    private Long firstNotVisited(Map<Long, Boolean> visited) {
//        for(Map.Entry<Long, Boolean> entry: visited.entrySet()) {
//            if(!entry.getValue()) {
//                return entry.getKey();
//            }
//        }
        return visited.entrySet()
                .stream()
                .filter(entry -> !entry.getValue())
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
        //Stream<Map.Entry<Long, Boolean>> filtered = StreamSupport.stream(visited.entrySet().spliterator(), false);
    }

    public List<Set<Long>> getAllCommunities() {
        // nu mai am chef
        Map<Long, Boolean> visited = new HashMap<Long, Boolean>();
        List<Set<Long>> rezList = new ArrayList<>();
        for(User u: userRepository.findAll()) {
            visited.put(u.getId(), false);
        }
        Stream<User> userStream = StreamSupport.stream(userRepository.findAll().spliterator(), false);
        userStream.forEach(u -> visited.put(u.getId(), false));

//        Queue<Long> q = new LinkedList<>();
//        Long first = firstNotVisited(visited);
//        while(first != null) {
//            Set<Long> res = new HashSet<Long>();
//            q.add(first);
//            while (!q.isEmpty()) {
//                long current = q.poll();
//                res.add(current);
//                visited.put(current, true);
//                Set<Long> friends = userAllFriendsIds(current);
//                for (Long i : friends) {
//                    if (visited.get(i) == false) {
//                        visited.put(i, true);
//                        q.add(i);
//                    }
//                }
//            }
//            rezList.add(res);
//            first = firstNotVisited(visited);
//        }
//        return rezList;

        List<Set<Long>> result = Stream
                .generate(() -> firstNotVisited(visited))
                .takeWhile(Objects::nonNull)
                .map(first -> {
                    Set<Long> component = new HashSet<>();
                    Queue<Long> queue = new ArrayDeque<>();

                    queue.add(first);
                    visited.put(first, true);

                    Stream.generate(queue::poll)
                            .takeWhile(Objects::nonNull)
                            .map(current -> {
                                component.add(current);

                                userAllFriendsIds(current).stream()
                                        .filter(friendId ->
                                                Boolean.FALSE.equals(visited.get(friendId)))
                                        .forEach(friendId -> {
                                            visited.put(friendId, true);
                                            queue.add(friendId);
                                        });

                                return current;
                            })
                            .collect(Collectors.toList());

                    return component;
                })
                .toList();

        return result;
    }

    public Integer numberOfCommunities() {
        List<Set<Long>> rezList = getAllCommunities();
        return rezList.size();
    }

    public Set<Long> mostSociableCommunity() {
        List<Set<Long>> rezList = getAllCommunities();
        long maxx = 0;
        Set<Long> finn = new HashSet<>();
        for(Set<Long> res: rezList) {
            if(res.size()>maxx) {
                maxx = res.size();
                finn = res;
            }
        }
//        rezList.stream().filter(res -> res.size() > maxx).findFirst().ifPresent(res -> {
//            maxx = res.size();
//            finn = res;
//        });
        return finn;
    }
}
