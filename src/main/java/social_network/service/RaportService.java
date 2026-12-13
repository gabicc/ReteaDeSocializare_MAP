package social_network.service;

import social_network.domain.CererePrietenie;
import social_network.domain.Friendship;
import social_network.domain.StatusEnum;
import social_network.domain.User;
import social_network.exceptions.RaportException;
import social_network.repo.CererePrietenieDbRepository;
import social_network.repo.FriendshipDbRepository;
import social_network.repo.Repository;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

public class RaportService {
    public enum TipIstoric {
        PRIETENIE, CERERE_TRIMISA, CERERE_PRIMITA
    }

    public record ElementIstoric(
            LocalDateTime data,
            TipIstoric tip,
            User celalaltUtilizator,
            StatusEnum status
    ) {
    }

    public record UserStat(User user, long nrPrieteni) {
    }

    public record SugestiePrietenie(User user, long nrPrieteniComuni) {
    }

    public record CereriPeStatus(StatusEnum status, long nrCereri) {
    }

    public record PrieteniiPeLuna(YearMonth luna, long nrPrieteni) {
    }

    private final Repository<Long, User> userRepository;
    private final FriendshipDbRepository friendshipRepository;
    private final CererePrietenieDbRepository requestRepository;

    public RaportService(
            Repository<Long, User> userRepository,
            FriendshipDbRepository friendshipRepository,
            CererePrietenieDbRepository requestRepository
    ) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
        this.requestRepository = requestRepository;
    }

    public List<ElementIstoric> istoric(
            Long userId, LocalDateTime from, LocalDateTime to
    ) {
        validateUser(userId);
        if (from == null || to == null || from.isAfter(to)) {
            throw new RaportException("Perioada este invalida. Start de la " + from + " pana la " + to);
        }

        Map<Long, User> users = usersById();
        List<ElementIstoric> rezultat = new ArrayList<>();

//        for (Friendship friendship : friendshipRepository.findAllByIdWithInterval(userId, from, to)) {
//            Long otherId = userId.equals(friendship.getId1())
//                    ? friendship.getId2() : friendship.getId1();
//            rezultat.add(new ElementIstoric(
//                    friendship.getDate(),
//                    TipIstoric.PRIETENIE,
//                    findUser(users, otherId),
//                    null
//            ));
//        }

        var friendships = StreamSupport.stream(friendshipRepository.findAllByIdWithInterval(userId, from, to).spliterator(), false)
                .map(fr -> {
                    Long otherId = userId.equals(fr.getId1())
                            ? fr.getId2() : fr.getId1();
                    return new ElementIstoric(
                            fr.getDate(),
                            TipIstoric.PRIETENIE,
                            findUser(users, otherId),
                            StatusEnum.APPROVED);
                });

//        for (CererePrietenie request : requestRepository.findAllByIdWithInterval(userId, from, to)) {
//            boolean sent = userId.equals(request.getFrom());
//            boolean received = userId.equals(request.getTo());
//            Long otherId = sent ? request.getTo() : request.getFrom();
//            rezultat.add(new ElementIstoric(
//                    request.getDate(),
//                    sent ? TipIstoric.CERERE_TRIMISA : TipIstoric.CERERE_PRIMITA,
//                    findUser(users, otherId),
//                    request.getStatus()
//            ));
        // }

        var requests = StreamSupport.stream(requestRepository.findAllByIdWithInterval(userId, from, to).spliterator(), false)
                .map(req -> {
                    boolean sent = userId.equals(req.getFrom());
                    boolean received = userId.equals(req.getTo());
                    Long otherId = sent ? req.getTo() : req.getFrom();
                    return new ElementIstoric(
                            req.getDate(),
                            sent ? TipIstoric.CERERE_TRIMISA : TipIstoric.CERERE_PRIMITA,
                            findUser(users, otherId),
                            req.getStatus()
                    );
                });

        return Stream.concat(friendships, requests)
                .sorted(Comparator.comparing(ElementIstoric::data)
                        .thenComparing(ElementIstoric::tip))
                .toList();
    }

    /**
     * Top N utilizatori după numărul de prieteni; egalitățile se departajează după nume.
     */
    public List<UserStat> topUtilizatori(int n) {
        if (n <= 0)
            throw new IllegalArgumentException("n nu poate fi 0 sau negativ");

        //Long nr_users = StreamSupport.stream(userRepository.findAll().spliterator(), false).count();
        List<Friendship> friendshipList = StreamSupport.stream(friendshipRepository.findAll().spliterator(), false).toList();
        List<UserStat> user_nr_friends = StreamSupport.stream(userRepository.findAll().spliterator(), false)
                .map(user -> new UserStat(user, friendshipList.stream()
                        .filter(f -> f.getId1().equals(user.getId()) || f.getId2().equals(user.getId()))
                        .count()
                )).sorted(Comparator.comparingLong(UserStat::nrPrieteni).reversed()
                        .thenComparing(stat -> stat.user().getLastName())
                        .thenComparing(stat -> stat.user().getFirstName()))
                .limit(n)
                .toList();
        return user_nr_friends;
    }

    /**
     * Prietenii prietenilor, excluzând utilizatorul curent și prietenii existenți.
     */
    public List<SugestiePrietenie> sugestii(Long userId) {
        validateUser(userId);
        Map<Long, Set<Long>> prieteni = getAllUsersWithFriendsMapping();
        Set<Long> prieteniDirecti = prieteni.getOrDefault(userId, Set.of());
        Map<Long, Long> comune = new HashMap<>();

//        for (Long prietenId : prieteniDirecti) {
//            for (Long candidatId : prieteni.getOrDefault(prietenId, Set.of())) {
//                if (!candidatId.equals(userId) && !prieteniDirecti.contains(candidatId)) {
//                    comune.merge(candidatId, 1L, Long::sum);
//                }
//            }
//        }

        StreamSupport.stream(prieteniDirecti.spliterator(), false)
                .forEach(prietenId -> {
                    StreamSupport.stream(prieteni.getOrDefault(prietenId, Set.of()).spliterator(), false)
                            .filter( cId -> !cId.equals(userId) && !prieteniDirecti.contains(cId))
                            .forEach(cId -> comune.merge(cId, 1L, Long::sum));
                });

        Map<Long, User> users = usersById();
        return comune.entrySet().stream()
                .map(entry -> new SugestiePrietenie(
                        findUser(users, entry.getKey()), entry.getValue()
                ))
                .sorted(Comparator.comparingLong(
                                SugestiePrietenie::nrPrieteniComuni).reversed()
                        .thenComparing(s -> s.user().getLastName(),
                                String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(s -> s.user().getFirstName(),
                                String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(s -> s.user().getId()))
                .toList();
    }

    /**
     * Numărul cererilor utilizatorului curent pentru fiecare status, inclusiv statusurile cu zero.
     */
    public List<CereriPeStatus> cereriPeStatus(Long userId) {
        validateUser(userId);
        Map<StatusEnum, Long> counts = new EnumMap<>(StatusEnum.class);
        for (StatusEnum status : StatusEnum.values()) {
            counts.put(status, 0L);
        }

//        for (CererePrietenie request : requestRepository.findAllById(userId)) {
//            counts.merge(request.getStatus(), 1L, Long::sum);
//        }

        StreamSupport.stream(requestRepository.findAllById(userId).spliterator(), false)
                .forEach(req -> counts.merge(req.getStatus(), 1L, Long::sum));

        return counts.entrySet().stream()
                .map(entry -> new CereriPeStatus(entry.getKey(), entry.getValue()))
                .toList();
    }

    /**
     * Prieteniile utilizatorului curent grupate pe luna în care au fost create.
     */
    public List<PrieteniiPeLuna> prieteniiPeLuna(Long userId) {
        validateUser(userId);

        Map<YearMonth, Long> counts = stream(friendshipRepository.findAll())
                .filter(friendship -> userId.equals(friendship.getId1())
                        || userId.equals(friendship.getId2()))
                .collect(Collectors.groupingBy(
                        friendship -> YearMonth.from(friendship.getDate()),
                        TreeMap::new,
                        Collectors.counting()
                ));

        return counts.entrySet().stream()
                .map(entry -> new PrieteniiPeLuna(entry.getKey(), entry.getValue()))
                .toList();
    }

    private Map<Long, Set<Long>> getAllUsersWithFriendsMapping() {
        Map<Long, Set<Long>> result = new HashMap<>();
        for (Friendship friendship : friendshipRepository.findAll()) {
            result.computeIfAbsent(friendship.getId1(), ignored -> new HashSet<>())
                    .add(friendship.getId2());
            result.computeIfAbsent(friendship.getId2(), ignored -> new HashSet<>())
                    .add(friendship.getId1());
        }
        return result;
    }

    private Map<Long, User> usersById() {
        return stream(userRepository.findAll())
                .collect(Collectors.toMap(User::getId, user -> user));
    }

    private User findUser(Map<Long, User> users, Long id) {
        User user = users.get(id);
        if (user == null) {
            throw new IllegalStateException("Nu exista utilizatorul cu id " + id);
        }
        return user;
    }

    private void validateUser(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("Utilizatorul curent nu este selectat");
        }
    }

    private boolean inInterval(LocalDateTime date, LocalDateTime from, LocalDateTime to) {
        return !date.isBefore(from) && !date.isAfter(to);
    }

    private static <T> Stream<T> stream(Iterable<T> iterable) {
        return StreamSupport.stream(iterable.spliterator(), false);
    }
}