package cl.duoc.bff.controller;

import cl.duoc.bff.dto.CompraRequest;
import cl.duoc.bff.dto.ResumenCompra;
import cl.duoc.bff.service.CompraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/compras")
public class CompraController {

    private final CompraService service;

    public CompraController(CompraService service) {
        this.service = service;
    }

    // Produce: envia la compra a la cola 1 y responde el resumen
    @PostMapping
    public ResponseEntity<ResumenCompra> comprar(@Valid @RequestBody CompraRequest request,
                                                 @AuthenticationPrincipal Jwt jwt) {
        String usuario = jwt.getClaimAsString("preferred_username") != null
                ? jwt.getClaimAsString("preferred_username") : jwt.getSubject();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.comprar(request, usuario, jwt.getTokenValue()));
    }
}
