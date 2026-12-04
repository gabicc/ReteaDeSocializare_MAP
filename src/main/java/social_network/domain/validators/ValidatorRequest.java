package social_network.domain.validators;

import social_network.domain.CererePrietenie;

public class ValidatorRequest implements Validator<CererePrietenie>{

    private final Validator<CererePrietenie> validator = entity -> {
        if (entity.getFrom() == null || entity.getTo() == null){
            throw new IllegalArgumentException("Request from ID or to ID can't be null");
        }
        if(entity.getFrom().equals(entity.getTo())){
            throw new IllegalArgumentException("Request from ID cannot be the same as to ID");
        }
    };

    @Override
    public void validate(CererePrietenie entity) {
        validator.validate(entity);
    }
}
