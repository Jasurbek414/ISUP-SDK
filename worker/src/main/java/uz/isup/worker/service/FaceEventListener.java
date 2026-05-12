package uz.isup.worker.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import uz.isup.worker.dto.FaceEventMessage;

@Slf4j
@Service
@RequiredArgsConstructor
public class FaceEventListener {

    // private final FaceRecognitionService recognitionService;
    // private final FaceEventRepository eventRepository;

    @RabbitListener(queues = "${isup.rabbitmq.queue}")
    public void processFaceEvent(FaceEventMessage message) {
        log.info("Received event {} from device {} with timestamp {}", 
                message.eventId(), message.deviceId(), message.timestamp());

        try {
            // 1. Decode Base64 Image
            // byte[] imageBytes = Base64.getDecoder().decode(message.imageBase64());

            // 2. Extract Face Embedding (Using DL library like DeepFace / OpenCV)
            // float[] embedding = recognitionService.extractEmbedding(imageBytes);

            // 3. Perform Vector Similarity Search in PostgreSQL (pgvector)
            // MatchResult result = recognitionService.findClosestMatch(embedding);

            // 4. Save Event Record to DB
            // FaceEvent event = new FaceEvent(...);
            // event.setStatus(result.isMatch() ? "MATCHED" : "UNKNOWN");
            // eventRepository.save(event);

            log.info("Successfully processed event {}. Match status: simulated", message.eventId());
            
        } catch (Exception e) {
            log.error("Error processing face event {}", message.eventId(), e);
            // In a real scenario, you might want to push to a Dead Letter Queue (DLQ)
            // or save the event with "ERROR" status
        }
    }
}
