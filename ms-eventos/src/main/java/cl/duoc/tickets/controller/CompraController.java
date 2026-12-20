package cl.duoc.tickets.controller;

import cl.duoc.tickets.dto.CompraRegistroRequest;
import cl.duoc.tickets.model.Compra;
import cl.duoc.tickets.service.CompraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/compras")
public class CompraController {

    private final CompraService service;

    public CompraController(CompraService service) {
        this.service = service;
    }

    // Lo llama el BFF al consumir la cola 1
    @PostMapping("/registro")
    public ResponseEntity<Compra> registrar(@Valid @RequestBody CompraRegistroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrar(request));
    }

    @GetMapping("/historial")
    public List<Compra> historial() {
        return service.historial();
    }
}
