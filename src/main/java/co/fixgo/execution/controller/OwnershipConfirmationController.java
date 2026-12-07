package co.fixgo.execution.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import co.fixgo.execution.dto.OwnershipConfirmationRequestDto;
import co.fixgo.execution.dto.OwnershipConfirmationResponseDto;
import co.fixgo.execution.service.OwnershipConfirmationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/ownership-confirmations")
@Tag(name = "Ownership Confirmations", description = "Confirmacion obligatoria de propiedad en sitio (RF5.1, RN-07)")
public class OwnershipConfirmationController {

    private final OwnershipConfirmationService confirmationService;

    public OwnershipConfirmationController(OwnershipConfirmationService confirmationService) {
        this.confirmationService = confirmationService;
    }

    @GetMapping
    @Operation(summary = "Listar confirmaciones de propiedad")
    public List<OwnershipConfirmationResponseDto> findAll() {
        return confirmationService.findAll();
    }

    @GetMapping("/request/{requestId}")
    @Operation(summary = "Buscar confirmacion por solicitud")
    public OwnershipConfirmationResponseDto findByRequestId(@PathVariable Long requestId) {
        return confirmationService.findByRequestId(requestId);
    }

    @GetMapping("/request/{requestId}/exists")
    @Operation(summary = "Verificar existencia de confirmacion por solicitud")
    public java.util.Map<String, Boolean> existsByRequestId(@PathVariable Long requestId) {
        return java.util.Map.of("exists", confirmationService.existsByRequestId(requestId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar confirmacion de propiedad", description = "Registra la aceptacion explicita de propiedad del bien antes de iniciar un servicio que la requiera.")
    public OwnershipConfirmationResponseDto save(@RequestBody OwnershipConfirmationRequestDto objRequest) {
        return confirmationService.save(objRequest);
    }
}
