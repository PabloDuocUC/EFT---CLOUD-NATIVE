package cl.duoc.tickets.service;

import cl.duoc.tickets.dto.EventoRequest;
import cl.duoc.tickets.model.Evento;
import cl.duoc.tickets.repository.EventoRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EventoService {

    private final EventoRepository repository;

    public EventoService(EventoRepository repository) {
        this.repository = repository;
    }

    public List<Evento> listar() {
        return repository.findAllByOrderByFechaAsc();
    }

    public Evento buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Evento " + id + " no existe"));
    }

    public Evento crear(EventoRequest req) {
        Evento e = new Evento();
        e.setNombre(req.nombre());
        e.setFecha(req.fecha());
        e.setPrecio(req.precio());
        return repository.save(e);
    }
}
