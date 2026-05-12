package uz.isup.worker.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uz.isup.worker.entity.FaceEvent;

import java.util.UUID;

@Repository
public interface FaceEventRepository extends JpaRepository<FaceEvent, UUID> {
}
