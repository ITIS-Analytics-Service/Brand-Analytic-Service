package config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;
import org.springframework.data.redis.stream.StreamMessageListenerContainer.StreamMessageListenerContainerOptions;
import redis.RawMentionRedisConsumer;

import java.time.Duration;

@Configuration
public class RedisStreamConfig {

    public static final String STREAM_NAME = "raw-mentions";
    public static final String GROUP_NAME = "processing-group";

    @Bean
    public StreamMessageListenerContainer<String, MapRecord<String, String, String>> streamContainer(
            RedisConnectionFactory connectionFactory,
            RawMentionRedisConsumer consumer) {

        var options = StreamMessageListenerContainerOptions.builder()
                .pollTimeout(Duration.ofSeconds(1))
                .build();

        var container = StreamMessageListenerContainer.create(connectionFactory, options);

        // Создаем группу, если её еще нет
        try {
            connectionFactory.getConnection().xGroupCreate(
                    STREAM_NAME.getBytes(),
                    GROUP_NAME,
                    ReadOffset.from("0"),
                    true // mkstream = true (создать поток, если не существует)
            );
        } catch (Exception ignored) {
            // Группа уже существует
        }

        // Начинаем слушать
        container.receive(
                Consumer.from(GROUP_NAME, "consumer-1"),
                StreamOffset.create(STREAM_NAME, ReadOffset.lastConsumed()),
                consumer
        );

        container.start();
        return container;
    }
}
