package ru.mofius.prac.domain.bird.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.NonNull;

import java.time.LocalDateTime;

@Setter
@Getter
@AllArgsConstructor
public class BirdEntity {
    private @NonNull Long id;
    private @NonNull String name;
    private @NonNull LocalDateTime created_at;
}
