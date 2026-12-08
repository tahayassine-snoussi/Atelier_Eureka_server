package esprit.canditature.services;

import esprit.canditature.dto.Candidate;
import esprit.canditature.dto.CandidatureResponse;
import esprit.canditature.dto.JobResponse;
import esprit.canditature.entity.Candidature;
import esprit.canditature.feignClient.CandidatClient;
import esprit.canditature.feignClient.JobClient;
import esprit.canditature.repository.CandidatureRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class CandidatureService implements ICandidatureService {

    private final CandidatureRepository repository;
    private final CandidatClient candidatClient;
    private final JobClient jobClient;

    public CandidatureService(CandidatureRepository repository, CandidatClient candidatClient, JobClient jobClient) {
        this.repository = repository;
        this.candidatClient = candidatClient;
        this.jobClient = jobClient;
    }

    @Override
    public CandidatureResponse add(Candidature candidature) {
        if (candidature.getCandidateId() == null || candidature.getJobId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "candidateId et jobId sont obligatoires");
        }
        if (candidature.getMotivation() == null || candidature.getMotivation().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La motivation est obligatoire");
        }
        if (repository.existsByCandidateIdAndJobId(candidature.getCandidateId(), candidature.getJobId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce candidat a déjà postulé à ce job");
        }

        // 404 from CANDIDAT / JOB -> FeignException.NotFound -> handled by the controller
        Candidate candidate = candidatClient.findById(candidature.getCandidateId());
        JobResponse job = jobClient.findById(candidature.getJobId());

        candidature.setId(null);                       // never trust an id sent by the client
        if (candidature.getApplicationDate() == null) {
            candidature.setApplicationDate(LocalDate.now());
        }
        Candidature saved = repository.save(candidature);

        return new CandidatureResponse(saved.getId(), saved.getMotivation(),
                saved.getApplicationDate(), candidate, job);
    }

    @Override
    public CandidatureResponse getById(Long id) {
        Candidature candidature = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidature introuvable"));
        return toResponse(candidature);
    }

    @Override
    public List<CandidatureResponse> getAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidature introuvable");
        }
        repository.deleteById(id);
    }

    private CandidatureResponse toResponse(Candidature c) {
        Candidate candidate = candidatClient.findById(c.getCandidateId());
        JobResponse job = jobClient.findById(c.getJobId());
        return new CandidatureResponse(c.getId(), c.getMotivation(), c.getApplicationDate(), candidate, job);
    }
}