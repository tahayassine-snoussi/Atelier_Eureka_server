package esprit.canditature.services;

import esprit.canditature.dto.CandidatureResponse;
import esprit.canditature.entity.Candidature;

import java.util.List;

public interface ICandidatureService {
    CandidatureResponse add(Candidature candidature);
    CandidatureResponse getById(Long id);
    List<CandidatureResponse> getAll();
    void delete(Long id);
}