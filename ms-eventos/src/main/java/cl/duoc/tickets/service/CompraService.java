package cl.duoc.tickets.service;

import cl.duoc.tickets.dto.CompraRegistroRequest;
import cl.duoc.tickets.model.Compra;
import cl.duoc.tickets.model.Evento;
import cl.duoc.tickets.repository.CompraRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class CompraService {

    private final CompraRepository repository;
    private final EventoService eventoService;
    private final S3Service s3Service;

    public CompraService(CompraRepository repository, EventoService eventoService, S3Service s3Service) {
        this.repository = repository;
        this.eventoService = eventoService;
        this.s3Service = s3Service;
    }

    // Registra la compra en Oracle y guarda el comprobante en S3
    @Transactional
    public Compra registrar(CompraRegistroRequest req) {
        Evento evento = eventoService.buscar(req.eventoId());
        BigDecimal total = evento.getPrecio().multiply(BigDecimal.valueOf(req.cantidad()));
        if (total.compareTo(req.total()) != 0) {
            throw new SolicitudInvalidaException("El total de la compra no coincide con el precio del evento");
        }
        Compra c = new Compra();
        c.setEventoId(evento.getId());
        c.setEventoNombre(evento.getNombre());
        c.setFechaEvento(evento.getFecha());
        c.setCantidad(req.cantidad());
        c.setPrecioUnitario(evento.getPrecio());
        c.setTotal(total);
        c.setUsuario(req.usuario());
        Compra guardada = repository.save(c);
        String key = "compras/evento-" + evento.getId() + "/compra-" + guardada.getId() + ".txt";
        s3Service.subir(key, comprobante(guardada), "text/plain; charset=utf-8");
        guardada.setS3Key(key);
        return guardada;
    }

    public List<Compra> historial() {
        return repository.findAllByOrderByIdDesc();
    }

    private byte[] comprobante(Compra c) {
        String texto = """
                ===== COMPROBANTE DE COMPRA =====
                Compra N°: %d
                Evento: %s
                Fecha del evento: %s
                Cantidad de entradas: %d
                Precio unitario: %s
                Total: %s
                Cliente: %s
                =================================
                """.formatted(c.getId(), c.getEventoNombre(), c.getFechaEvento(), c.getCantidad(),
                c.getPrecioUnitario(), c.getTotal(), c.getUsuario());
        return texto.getBytes(StandardCharsets.UTF_8);
    }
}
