package uz.isup.server.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Alarm Event Processor - qabul qilingan alarm/xodisalarni qayta ishlash.
 * Yuz aniqlash, eshik ochilishi va ISAPI alarm xodisalarini qayta ishlaydi.
 * Natijalarni RabbitMQ orqali Worker xizmatiga yuboradi.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmEventProcessor {

    private final RabbitTemplate rabbitTemplate;

    @Value("${isup.rabbitmq.exchange}")
    private String exchange;

    @Value("${isup.rabbitmq.routing-key}")
    private String routingKey;

    /**
     * Yuz aniqlash xodisasini qayta ishlash.
     * Face ID qurilmasi yuz ko'rganda shu metod chaqiriladi.
     */
    public void processFaceEvent(String deviceID, String alarmTime, String facePicUrl,
                                  int faceScore, byte sex) {
        log.info("Processing Face Event:");
        log.info("  Device ID: {}", deviceID);
        log.info("  Time: {}", alarmTime);
        log.info("  Face Score: {}", faceScore);
        log.info("  Gender: {}", sex == 1 ? "Male" : "Female");
        log.info("  Face Pic URL: {}", facePicUrl);

        // RabbitMQ ga yuborish — Worker xizmati qayta ishlaydi
        String message = String.format(
                "{\"type\":\"FACE_SNAP\",\"deviceId\":\"%s\",\"time\":\"%s\",\"picUrl\":\"%s\",\"score\":%d,\"sex\":%d}",
                deviceID, alarmTime, facePicUrl, faceScore, sex);

        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, message);
            log.info("Face event sent to RabbitMQ queue for async processing");
        } catch (Exception e) {
            log.error("Failed to send face event to RabbitMQ: {}", e.getMessage());
        }
    }

    /**
     * Kirish nazorati (Access Control) xodisasini qayta ishlash.
     * Karta yoki yuz orqali eshik ochilganda shu metod chaqiriladi.
     */
    public void processAccessEvent(String xmlData) {
        log.info("Processing Access Control Event");

        String message = String.format(
                "{\"type\":\"ACCESS_CONTROL\",\"data\":\"%s\"}",
                xmlData.replace("\"", "\\\"").substring(0, Math.min(2000, xmlData.length())));

        try {
            rabbitTemplate.convertAndSend(exchange, "access.event.created", message);
            log.info("Access event sent to RabbitMQ queue");
        } catch (Exception e) {
            log.error("Failed to send access event to RabbitMQ: {}", e.getMessage());
        }
    }

    /**
     * ISAPI alarm xodisasini qayta ishlash.
     * JSON yoki XML ko'rinishida keladi — eng ko'p ishlatiladigan format.
     */
    public void processIsapiEvent(String content, byte dataType) {
        String type = dataType == 1 ? "XML" : dataType == 2 ? "JSON" : "Unknown";
        log.info("Processing ISAPI Event (format: {})", type);

        String message = String.format(
                "{\"type\":\"ISAPI_ALARM\",\"format\":\"%s\",\"data\":\"%s\"}",
                type, content.replace("\"", "\\\"").substring(0, Math.min(2000, content.length())));

        try {
            rabbitTemplate.convertAndSend(exchange, "isapi.event.created", message);
            log.info("ISAPI event sent to RabbitMQ queue");
        } catch (Exception e) {
            log.error("Failed to send ISAPI event to RabbitMQ: {}", e.getMessage());
        }
    }
}
