package uz.isup.server.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Alarm Event Processor - qabul qilingan alarm/xodisalarni qayta ishlash.
 * Bu xizmat RabbitMQ ga yuborish, bazaga yozish va boshqa ishlarni bajaradi.
 */
@Slf4j
@Service
public class AlarmEventProcessor {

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

        // TODO: Bu yerda quyidagilarni amalga oshirish kerak:
        // 1. Yuz rasmini SS (Storage Service) dan yuklab olish
        // 2. Rasmdan yuz vektorini hisoblash (face embedding)
        // 3. PostgreSQL pgvector orqali eng yaqin xodimni topish
        // 4. Agar xodim topilsa - davomat (attendance) yozuvini yaratish
        // 5. RabbitMQ ga natijani yuborish (real-time notification uchun)
    }

    /**
     * Kirish nazorati (Access Control) xodisasini qayta ishlash.
     * Karta yoki yuz orqali eshik ochilganda shu metod chaqiriladi.
     */
    public void processAccessEvent(String xmlData) {
        log.info("Processing Access Control Event:");
        log.info("  XML Data: {}", xmlData.substring(0, Math.min(500, xmlData.length())));

        // TODO: XML dan xodim ID, eshik raqami va vaqtni ajratib olish
        // va davomat (attendance) tizimiga yozish
    }

    /**
     * ISAPI alarm xodisasini qayta ishlash.
     * Bu eng ko'p ishlatiladigan format - JSON yoki XML ko'rinishida keladi.
     */
    public void processIsapiEvent(String content, byte dataType) {
        String type = dataType == 1 ? "XML" : dataType == 2 ? "JSON" : "Unknown";
        log.info("Processing ISAPI Event ({}): {}", type, content.substring(0, Math.min(500, content.length())));

        // TODO: JSON/XML ni parse qilib, mos xodisaga yo'naltirish
    }
}
