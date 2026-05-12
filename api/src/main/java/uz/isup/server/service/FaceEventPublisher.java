package uz.isup.server.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import uz.isup.server.dto.FaceEventMessage;
import uz.isup.server.dto.FaceEventRequest;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FaceEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${isup.rabbitmq.exchange}")
    private String exchange;

    @Value("${isup.rabbitmq.routing-key}")
    private String routingKey;

    public UUID publishEvent(FaceEventRequest request) {
        UUID eventId = UUID.randomUUID();
        
        FaceEventMessage message = new FaceEventMessage(
                eventId,
                request.deviceId(),
                request.timestamp(),
                request.image(),
                request.meta(),
                System.currentTimeMillis()
        );

        rabbitTemplate.convertAndSend(exchange, routingKey, message);
        log.info("Published face event {} for device {} to exchange {}", eventId, request.deviceId(), exchange);
        
        return eventId;
    }
}
