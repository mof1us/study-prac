package ru.mofius.prac.data.configuration;

import org.jooq.DSLContext;
import org.jooq.DeleteWhereStep;
import org.jooq.InsertSetStep;
import org.jooq.Record;
import org.jooq.ResultQuery;
import org.jooq.RowCountQuery;
import org.jooq.SelectWhereStep;
import org.jooq.Table;
import org.jooq.UpdateSetFirstStep;
import org.jooq.Condition;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.function.Function;

/**
 * Реактивная обёртка над jOOQ DSLContext: сборка запросов синхронная,
 * выполнение — асинхронное (Reactor), без блокирующих вызовов.
 */
public final class JooqScope {

    private final DSLContext dsl;

    public JooqScope(DSLContext dsl) {
        this.dsl = dsl;
    }

    public DSLContext dsl() {
        return dsl;
    }

    /** Выполняет блок в текущем coroutine-контексте и возвращает его результат без преобразований. */
    public <T> T use(Function<JooqScope, T> block) {
        return block.apply(this);
    }

    /** Строит SELECT с типом записи заданной таблицы. */
    public <R extends Record> SelectWhereStep<R> selectFrom(Table<R> table) {
        return dsl.selectFrom(table);
    }

    /** Строит INSERT; выполнение начинается только при подписке на результат. */
    public <R extends Record> InsertSetStep<R> insertInto(Table<R> table) {
        return dsl.insertInto(table);
    }

    /** Строит UPDATE; набор полей задаётся расширением соответствующего агрегата. */
    public <R extends Record> UpdateSetFirstStep<R> update(Table<R> table) {
        return dsl.update(table);
    }

    /** Строит DELETE с возможностью добавить условие. */
    public <R extends Record> DeleteWhereStep<R> deleteFrom(Table<R> table) {
        return dsl.deleteFrom(table);
    }

    /** Возвращает все записи запроса, включая INSERT/UPDATE с RETURNING. */
    public <R extends Record> List<R> awaitList(ResultQuery<R> query) {
        return Flux.from(query).collectList().block();
    }

    /** Возвращает запись или null; несколько записей считаются ошибкой. */
    public <R extends Record> R awaitOne(ResultQuery<R> query) {
        return Flux.from(query).singleOrEmpty().block();
    }

    /** Считает строки таблицы с заданным условием без блокирующего DSLContext.fetchCount. */
    public int fetchCount(Table<?> table, Condition condition) {
        return Flux.from(dsl.selectCount().from(table).where(condition))
                .single()
                .block()
                .value1();
    }

    /** Выполняет запрос без RETURNING и возвращает число изменённых строк, включая ноль. */
    public int awaitRowsUpdated(RowCountQuery query) {
        return Flux.from(query).single().block();
    }
}
