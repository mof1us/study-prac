package ru.mofius.prac.data.repository.bird;

import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import ru.mofius.prac.data.configuration.JooqScope;
import ru.mofius.prac.domain.bird.entity.BirdEntity;
import static ru.mofius.prac.data.jooq.Tables.BIRD;

@Repository
public class BirdRepository {
    @Autowired
    private JooqScope jooqScope;

    public Flux<BirdEntity> getAllBirds(){
        return Flux.from(jooqScope.selectFrom(BIRD))
                .map(BirdMapping::from);
    }

}
