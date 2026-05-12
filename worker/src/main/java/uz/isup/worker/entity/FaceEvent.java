package uz.isup.worker.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "face_events")
@Getter
@Setter
public class FaceEvent {

    @Id
    private UUID id;

    @Column(name = "device_id")
    private String deviceId;

    @Column(name = "matched_user_id")
    private UUID matchedUserId;

    @Column(name = "confidence_score")
    private Double confidenceScore;

    @Column(name = "device_timestamp", nullable = false)
    private OffsetDateTime deviceTimestamp;

    @Column(name = "processed_at")
    private OffsetDateTime processedAt;

    @Column(name = "image_path")
    private String imagePath;

    @Column(name = "status", nullable = false)
    private String status;
}
