package si.podjetje.potninalogi.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import si.podjetje.potninalogi.model.Uporabnik;

import java.util.Optional;

public interface UporabnikRepository extends JpaRepository<Uporabnik, Long> {
    Optional<Uporabnik> findByEmailIgnoreCase(String email);
}
