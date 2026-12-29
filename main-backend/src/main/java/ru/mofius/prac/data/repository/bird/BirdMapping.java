package ru.mofius.prac.data.repository.bird;

import ru.mofius.prac.domain.bird.entity.BirdEntity;
import ru.mofius.prac.data.jooq.tables.records.BirdRecord;
import java.time.OffsetDateTime;

public record BirdMapping(
        Long id,
        String name,
        OffsetDateTime createAt
) {
    public static BirdEntity from(BirdRecord record){
        return new BirdEntity(
                record.getId(),
                record.getName(),
                record.getCreateAt().toLocalDateTime()
        );
    }
}