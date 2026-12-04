package social_network.events;

import social_network.domain.CererePrietenie;

public class FriendRequestEvent extends SocialEvent<CererePrietenie> {
    public FriendRequestEvent(CererePrietenie request){
        super(request);
    }
}
