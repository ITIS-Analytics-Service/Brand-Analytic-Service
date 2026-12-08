package redis;

import com.fasterxml.jackson.databind.ObjectMapper;
import config.RedisStreamConfig;
import dto.RawMention;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamListener;
import org.springframework.stereotype.Component;
import service.MentionProcessingService;

@Slf4j
@Component
@RequiredArgsConstructor
public class RawMentionRedisConsumer implements StreamListener<String, MapRecord<String, String, String>> {

    private final MentionProcessingService processingService;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public void onMessage(MapRecord<String, String, String> message) {
        log.info("Received message from Redis: {}", message.getId());
        try {
            // Мы ожидаем, что collection-service положит JSON в поле "payload"
            String json = message.getValue().get("payload");
            RawMention rawMention = objectMapper.readValue(json, RawMention.class);

            processingService.process(rawMention);

            // Подтверждаем (ACK), что сообщение успешно обработано
            redisTemplate.opsForStream().acknowledge(
                    RedisStreamConfig.STREAM_NAME,
                    RedisStreamConfig.GROUP_NAME,
                    message.getId()
            );
            log.info("Mention successfully processed and ACKed");

        } catch (Exception e) {
            log.error("Error processing message: {}. It remains in Pending list.", message.getId(), e);
            // Если произошла ошибка, мы НЕ вызываем acknowledge.
            // Сообщение останется в "Pending" (PEL), и его можно будет обработать позже.
        }
    }
}
