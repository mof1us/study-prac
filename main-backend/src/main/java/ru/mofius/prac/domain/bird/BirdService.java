package ru.mofius.prac.domain.bird;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import ru.mofius.prac.data.repository.bird.BirdRepository;
import ru.mofius.prac.domain.bird.entity.BirdEntity;

@Service
public class BirdService {
    @Autowired
    private BirdRepository birdRepository;

    public Flux<BirdEntity> getAllBirds(){
        return birdRepository.getAllBirds();
    }
}
