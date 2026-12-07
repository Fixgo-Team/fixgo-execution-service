package co.fixgo.execution.service.impl;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import co.fixgo.execution.dto.OwnershipConfirmationRequestDto;
import co.fixgo.execution.dto.OwnershipConfirmationResponseDto;
import co.fixgo.execution.mapper.OwnershipConfirmationMapper;
import co.fixgo.execution.model.OwnershipConfirmation;
import co.fixgo.execution.repository.OwnershipConfirmationRepository;
import co.fixgo.execution.security.ActorRole;
import co.fixgo.execution.security.CurrentActor;
import co.fixgo.execution.security.CurrentActorProvider;
import co.fixgo.execution.service.AuditLogService;
import co.fixgo.execution.service.OwnershipConfirmationService;

@Service
public class OwnershipConfirmationServiceImpl implements OwnershipConfirmationService {

    private final OwnershipConfirmationRepository confirmationRepository;
    private final OwnershipConfirmationMapper confirmationMapper;
    private final AuditLogService auditLogService;
    private final CurrentActorProvider currentActorProvider;

    public OwnershipConfirmationServiceImpl(OwnershipConfirmationRepository confirmationRepository,
            OwnershipConfirmationMapper confirmationMapper,
            AuditLogService auditLogService,
            CurrentActorProvider currentActorProvider) {
        this.confirmationRepository = confirmationRepository;
        this.confirmationMapper = confirmationMapper;
        this.auditLogService = auditLogService;
        this.currentActorProvider = currentActorProvider;
    }

    @Override
    public List<OwnershipConfirmationResponseDto> findAll() {
        currentActorProvider.current().requireRole(ActorRole.ADMIN);
        return confirmationMapper.toResponseDtoList(confirmationRepository.findAll());
    }

    @Override
    public OwnershipConfirmationResponseDto findByRequestId(Long requestId) {
        CurrentActor actor = currentActorProvider.current();
        actor.requireRole(ActorRole.ADMIN, ActorRole.SERVICE, ActorRole.PROVIDER);
        OwnershipConfirmation objConfirmation = confirmationRepository.findByRequestId(requestId).orElse(null);
        if (objConfirmation == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "La solicitud " + requestId + " no tiene confirmacion de propiedad");
        }
        actor.requireOwnerOrRoles(objConfirmation.getProfessionalId(), ActorRole.PROVIDER,
                ActorRole.ADMIN, ActorRole.SERVICE);
        return confirmationMapper.toResponseDto(objConfirmation);
    }

    @Override
    public boolean existsByRequestId(Long requestId) {
        CurrentActor actor = currentActorProvider.current();
        actor.requireRole(ActorRole.ADMIN, ActorRole.SERVICE, ActorRole.PROVIDER);
        OwnershipConfirmation existing = confirmationRepository.findByRequestId(requestId).orElse(null);
        if (existing == null) {
            return false;
        }
        actor.requireOwnerOrRoles(existing.getProfessionalId(), ActorRole.PROVIDER,
                ActorRole.ADMIN, ActorRole.SERVICE);
        return true;
    }

    @Override
    public OwnershipConfirmationResponseDto save(OwnershipConfirmationRequestDto objRequest) {
        CurrentActor actor = currentActorProvider.current();
        actor.requireRole(ActorRole.PROVIDER);
        if (objRequest.getRequestId() == null || objRequest.getProfessionalId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "requestId y professionalId son obligatorios");
        }
        actor.requireOwnerOrRoles(objRequest.getProfessionalId(), ActorRole.PROVIDER);
        if (confirmationRepository.existsByRequestId(objRequest.getRequestId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La solicitud " + objRequest.getRequestId() + " ya tiene confirmacion de propiedad");
        }
        OwnershipConfirmation objConfirmation = confirmationMapper.toEntity(objRequest);
        OwnershipConfirmation objSaved = confirmationRepository.save(objConfirmation);
        auditLogService.record(actor.userId(), "OWNERSHIP_CONFIRMED",
                "technical-execution", "SUCCESS", null);
        return confirmationMapper.toResponseDto(objSaved);
    }
}
