package si.podjetje.potninalogi.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import si.podjetje.potninalogi.model.PotniNalog;

import java.util.List;

public interface PotniNalogRepository extends JpaRepository<PotniNalog, Long> {
    List<PotniNalog> findByAvtorIdOrderByIdDesc(Long avtorId);

    List<PotniNalog> findByAvtorPotrjevalecIdOrderByIdDesc(Long potrjevalecId);
}
