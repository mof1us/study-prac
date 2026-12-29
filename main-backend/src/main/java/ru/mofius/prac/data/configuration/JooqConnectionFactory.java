package ru.mofius.prac.data.configuration;

import io.r2dbc.spi.Connection;
import io.r2dbc.spi.ConnectionFactory;
import lombok.experimental.Delegate;
import org.jspecify.annotations.NonNull;
import org.springframework.r2dbc.connection.ConnectionFactoryUtils;
import org.springframework.r2dbc.connection.TransactionAwareConnectionFactoryProxy;
import org.springframework.transaction.reactive.TransactionSynchronizationManager;
import reactor.core.publisher.Mono;

public class JooqConnectionFactory extends TransactionAwareConnectionFactoryProxy {

    JooqConnectionFactory(ConnectionFactory target) {
        super(target);
    }

    /** Создаёт обёртку поверх целевого ConnectionFactory. */
    public static JooqConnectionFactory wrapping(ConnectionFactory target) {
        return new JooqConnectionFactory(target);
    }

    @Override
    public @NonNull Mono<Connection> create() {
        return TransactionSynchronizationManager
                .forCurrentTransaction()
                .flatMap(manager -> {
                    if (manager.isActualTransactionActive() || manager.isSynchronizationActive()) {
                        return ConnectionFactoryUtils.doGetConnection(getTargetConnectionFactory())
                                .map(BorrowedConnection::new);
                    }
                    return super.create();
                })
                .onErrorResume(e -> super.create());
    }

    static class BorrowedConnection implements Connection {

        @Delegate
        private final Connection target;

        public BorrowedConnection(Connection target) {
            this.target = target;
        }

        @Override
        public @NonNull Mono<Void> close() {
            return Mono.empty();
        }
    }
}