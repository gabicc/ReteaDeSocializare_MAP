package social_network.tests;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import social_network.domain.CererePrietenie;
import social_network.domain.Friendship;
import social_network.domain.StatusEnum;
import social_network.domain.User;
import social_network.domain.validators.ValidatorUser;
import social_network.repo.CererePrietenieDbRepository;
import social_network.repo.FriendshipDbRepository;
import social_network.repo.PagingRepository;
import social_network.repo.UserDbRepository;
import social_network.service.NetworkService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/*
* Nu exista CererePrietenieService; metodele sendFriendRequest și respondToRequest sunt în NetworkService.
* */

public class NetworkServiceTest {
    @Mock
    private CererePrietenieDbRepository requestRepo;

    @Mock
    private FriendshipDbRepository friendshipRepo;

    @Mock
    private PagingRepository<Long, User> userRepo;

    @Mock
    private UserDbRepository userRepoDb;

    private AutoCloseable mocks;
    private NetworkService service;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        service = new NetworkService(requestRepo, friendshipRepo, userRepo, new ValidatorUser(), userRepoDb);
    }

    @AfterEach
    void tearDown() throws Exception{
        mocks.close();
    }

    @Test
    void duplicatePendingRequestThrows() {
        when(userRepo.findOne(1L)).thenReturn(Optional.of(mock(User.class)));
        when(userRepo.findOne(2L)).thenReturn(Optional.of(mock(User.class)));
        when(friendshipRepo.findAll()).thenReturn(List.of());

        CererePrietenie existingRequest = new CererePrietenie(10L, 1L, 2L, StatusEnum.APPROVED, LocalDateTime.now());

        when(requestRepo.findAll()).thenReturn(List.of(existingRequest));

        assertThrows(IllegalArgumentException.class, () -> service.sendFriendRequest(1L, 2L));

        verify(requestRepo, never()).save(any());
    }

    @Test
    void acceptingRequestSetsApprovedAndSavesFriendship() {
        CererePrietenie request = new CererePrietenie(
                10L, 1L, 2L, StatusEnum.PENDING, LocalDateTime.now()
        );
        when(requestRepo.findOne(10L)).thenReturn(Optional.of(request));
        when(requestRepo.update(request)).thenReturn(Optional.empty());
        when(friendshipRepo.save(any(Friendship.class))).thenReturn(Optional.empty());

        service.respondToRequest(10L, 2L, true);

        assertEquals(StatusEnum.APPROVED, request.getStatus());

        ArgumentCaptor<Friendship> captor = ArgumentCaptor.forClass(Friendship.class);
        verify(friendshipRepo).save(captor.capture());
        assertEquals(1L, captor.getValue().getId1());
        assertEquals(2L, captor.getValue().getId2());
    }

    @Test
    void rejectingRequestSetsRejectedAndDoesNotSaveFriendship() {
        CererePrietenie request = new CererePrietenie(
                10L, 1L, 2L, StatusEnum.PENDING, LocalDateTime.now()
        );
        when(requestRepo.findOne(10L)).thenReturn(Optional.of(request));
        when(requestRepo.update(request)).thenReturn(Optional.empty());

        service.respondToRequest(10L, 2L, false);

        assertEquals(StatusEnum.REJECTED, request.getStatus());
        verify(friendshipRepo, never()).save(any());
    }

    @Test
    void respondingAsAnotherUserThrows() {
        CererePrietenie request = new CererePrietenie(
                10L, 1L, 2L, StatusEnum.PENDING, LocalDateTime.now()
        );
        when(requestRepo.findOne(10L)).thenReturn(Optional.of(request));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.respondToRequest(10L, 3L, true)
        );

        verify(requestRepo, never()).update(any());
        verify(friendshipRepo, never()).save(any());
    }
}
