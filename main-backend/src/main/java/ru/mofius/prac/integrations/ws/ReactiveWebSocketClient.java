package ru.mofius.prac.integrations.ws;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.WebSocketMessage;
import org.springframework.web.reactive.socket.client.ReactorNettyWebSocketClient;
import org.springframework.web.reactive.socket.client.WebSocketClient;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.net.URI;
import java.time.Duration;
import java.util.function.Function;

@Component
public class ReactiveWebSocketClient {
    private final WebSocketClient client = new ReactorNettyWebSocketClient();
    private final Logger log = LoggerFactory.getLogger(getClass());

    public Flux<Void> listen(URI uri, Function<String, Mono<Void>> consume) {
        return Mono.defer(
                        () ->
                                client.execute(
                                        uri,
                                        session ->
                                                session.receive()
                                                        .map(WebSocketMessage::getPayloadAsText)
                                                        .concatMap(consume, 1)
                                                        .then()))
                .repeatWhen(completed -> completed.delayElements(Duration.ofSeconds(1)))
                .retryWhen(
                        Retry.backoff(Long.MAX_VALUE, Duration.ofSeconds(1))
                                .maxBackoff(Duration.ofSeconds(15))
                                .doBeforeRetry(
                                        signal ->
                                                log.warn(
                                                        "Переподключение к датчикам: {}",
                                                        signal.failure().getMessage())));
    }
}
