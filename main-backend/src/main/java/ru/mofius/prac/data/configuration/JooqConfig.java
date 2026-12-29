package ru.mofius.prac.data.configuration;

import io.r2dbc.spi.ConnectionFactory;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.jooq.reactor.extensions.CoreSubscriberProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.jooq.impl.DefaultConfiguration;

@Configuration
public class JooqConfig {

    /**
     * DSLContext поверх R2DBC-пула: jOOQ 3.21 умеет работать с R2DBC через
     * R2dbcConnectionProvider, запросы выполняются реактивно.
     */
    @Bean
    public DSLContext dslContext(ConnectionFactory connectionFactory) {
        org.jooq.Configuration configuration = new DefaultConfiguration()
                .set(JooqConnectionFactory.wrapping(connectionFactory))
                .set(SQLDialect.POSTGRES)
                .set(new CoreSubscriberProvider());
        return DSL.using(configuration);
    }

    @Bean
    public JooqScope jooqScope(DSLContext dslContext) {
        return new JooqScope(dslContext);
    }
}