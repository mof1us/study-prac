package ru.mofius.prac.server.rest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import ru.mofius.prac.domain.bird.BirdService;
import ru.mofius.prac.domain.bird.entity.BirdEntity;

@RestController
@RequestMapping("/api/v1/bird")
public class BirdController {
    @Autowired
    private BirdService birdService;

    @GetMapping
    Flux<BirdEntity> allBirds(){
        return birdService.getAllBirds();
    }
}
