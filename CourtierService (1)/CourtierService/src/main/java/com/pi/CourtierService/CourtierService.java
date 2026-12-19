package com.pi.CourtierService;

import com.pi.CourtierService.exception.CourtierNotFoundException;
import com.pi.CourtierService.exception.DuplicateCourtierException;
import com.pi.CourtierService.exception.InvalidRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CourtierService {

    private final CourtierRepository courtierRepository;

    @Transactional
    public Courtier createCourtier(Courtier courtier) {
        if (courtierRepository.existsById(courtier.getCin())) {
            throw new DuplicateCourtierException(courtier.getCin());
        }
        if (courtier.getLocation() != null) {
            courtier.getLocation().setId(null);
        }
        return courtierRepository.save(courtier);
    }

    @Transactional
    public Courtier updateCourtier(String cin, Courtier data) {
        if (!cin.equals(data.getCin())) {
            throw new InvalidRequestException("Le CIN du corps (" + data.getCin()
                    + ") ne correspond pas à celui de l'URL (" + cin + ")");
        }
        Courtier courtier = findByCin(cin);
        courtier.setNom(data.getNom());
        courtier.setTelephone(data.getTelephone());
        courtier.setDisponible(data.isDisponible());
        return courtierRepository.save(courtier);
    }

    /** Appelé à chaque nouvelle livraison pour mettre à jour la position du courtier. */
    @Transactional
    public Courtier updateLocation(String cin, Location data) {
        Courtier courtier = findByCin(cin);
        Location location = courtier.getLocation();
        if (location == null) {
            location = new Location();
            courtier.setLocation(location);
        }
        location.setLongitude(data.getLongitude());
        location.setLatitude(data.getLatitude());
        return courtierRepository.save(courtier);
    }

    @Transactional
    public Courtier setAvailability(String cin, boolean disponible) {
        Courtier courtier = findByCin(cin);
        courtier.setDisponible(disponible);
        return courtierRepository.save(courtier);
    }

    @Transactional
    public void deleteCourtier(String cin) {
        courtierRepository.delete(findByCin(cin));
    }

    public Courtier findByCin(String cin) {
        return courtierRepository.findById(cin)
                .orElseThrow(() -> new CourtierNotFoundException(cin));
    }

    public List<Courtier> findAll(Boolean disponible) {
        return disponible == null ? courtierRepository.findAll()
                : courtierRepository.findByDisponible(disponible);
    }
}
