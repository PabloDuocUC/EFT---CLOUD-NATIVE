package cl.duoc.tickets.service;

import cl.duoc.tickets.dto.EstadisticasEvento;
import cl.duoc.tickets.dto.TicketRequest;
import cl.duoc.tickets.dto.TicketUpdateRequest;
import cl.duoc.tickets.model.EstadoTicket;
import cl.duoc.tickets.model.Ticket;
import cl.duoc.tickets.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class TicketService {

    private final TicketRepository repository;
    private final S3Service s3Service;

    public TicketService(TicketRepository repository, S3Service s3Service) {
        this.repository = repository;
        this.s3Service = s3Service;
    }

    // 1. Generar ticket (se sube a S3 automaticamente)
    @Transactional
    public Ticket generar(TicketRequest req) {
        if (req.asiento() != null && repository.existsByEventoIdAndAsiento(req.eventoId(), req.asiento())) {
            throw new SolicitudInvalidaException("El asiento " + req.asiento() + " ya esta ocupado en el evento " + req.eventoId());
        }
        Ticket t = new Ticket();
        t.setEventoId(req.eventoId());
        t.setEventoNombre(req.eventoNombre());
        t.setUsuario(req.usuario());
        t.setPrecio(req.precio());
        t.setEstado(req.estado());
        t.setAsiento(req.asiento());
        Ticket guardado = repository.save(t);
        guardado.setS3Key(subirArchivo(guardado));
        return guardado;
    }

    public Ticket buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Ticket " + id + " no existe"));
    }

    public List<Ticket> listar() {
        return repository.findAll();
    }

    // 2. Subir ticket a S3
    @Transactional
    public Ticket subirAS3(Long id) {
        Ticket t = buscar(id);
        t.setS3Key(subirArchivo(t));
        return repository.save(t);
    }

    // 3. Descargar tickets por usuario o por evento (ZIP con los archivos guardados en S3)
    public byte[] descargarPorUsuario(String usuario) {
        return zipDesdeS3(repository.findByUsuario(usuario));
    }

    public byte[] descargarPorEvento(String eventoId) {
        return zipDesdeS3(repository.findByEventoId(eventoId));
    }

    private byte[] zipDesdeS3(List<Ticket> tickets) {
        List<Ticket> enS3 = tickets.stream().filter(t -> t.getS3Key() != null).toList();
        if (enS3.isEmpty()) {
            throw new NoEncontradoException("No hay tickets subidos a S3 para el criterio indicado");
        }
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ZipOutputStream zip = new ZipOutputStream(baos)) {
            for (Ticket t : enS3) {
                byte[] archivo = s3Service.descargar(t.getS3Key());
                zip.putNextEntry(new ZipEntry("ticket-" + t.getId() + ".txt"));
                zip.write(archivo);
                zip.closeEntry();
            }
            zip.finish();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Error al generar el ZIP", e);
        }
    }

    // 4. Modificar detalles del ticket (si ya estaba en S3, se actualiza el archivo)
    @Transactional
    public Ticket modificar(Long id, TicketUpdateRequest req) {
        Ticket t = buscar(id);
        if (req.eventoNombre() != null) t.setEventoNombre(req.eventoNombre());
        if (req.precio() != null) t.setPrecio(req.precio());
        if (req.estado() != null) t.setEstado(req.estado());
        if (req.asiento() != null) t.setAsiento(req.asiento());
        Ticket guardado = repository.save(t);
        if (guardado.getS3Key() != null) {
            s3Service.subir(guardado.getS3Key(), contenidoTicket(guardado), "text/plain; charset=utf-8");
        }
        return guardado;
    }

    // 5. Eliminar ticket especifico (tambien su archivo en S3)
    @Transactional
    public void eliminar(Long id) {
        Ticket t = buscar(id);
        if (t.getS3Key() != null) {
            s3Service.eliminar(t.getS3Key());
        }
        repository.delete(t);
    }

    // 6. Estadisticas de ventas y reservas por evento
    public EstadisticasEvento estadisticas(String eventoId) {
        List<Ticket> tickets = repository.findByEventoId(eventoId);
        if (tickets.isEmpty()) {
            throw new NoEncontradoException("El evento " + eventoId + " no tiene tickets");
        }
        List<Ticket> vendidos = tickets.stream().filter(t -> t.getEstado() == EstadoTicket.VENDIDO).toList();
        List<Ticket> reservados = tickets.stream().filter(t -> t.getEstado() == EstadoTicket.RESERVADO).toList();
        return new EstadisticasEvento(
                eventoId,
                tickets.get(0).getEventoNombre(),
                tickets.size(),
                vendidos.size(),
                reservados.size(),
                sumar(vendidos),
                sumar(reservados),
                tickets.stream().filter(t -> t.getS3Key() != null).count());
    }

    // Estructura en S3: tickets/evento-{id}/usuario-{usuario}/ticket-{id}.txt
    private String subirArchivo(Ticket t) {
        String key = "tickets/evento-" + t.getEventoId() + "/usuario-" + t.getUsuario()
                + "/ticket-" + t.getId() + ".txt";
        s3Service.subir(key, contenidoTicket(t), "text/plain; charset=utf-8");
        return key;
    }

    private BigDecimal sumar(List<Ticket> lista) {
        return lista.stream().map(Ticket::getPrecio).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private byte[] contenidoTicket(Ticket t) {
        String texto = """
                ===== TICKET DE EVENTO =====
                Ticket N°: %d
                Evento: %s (%s)
                Usuario: %s
                Asiento: %s
                Precio: %s
                Estado: %s
                Fecha emisión: %s
                ============================
                """.formatted(t.getId(), t.getEventoNombre(), t.getEventoId(), t.getUsuario(),
                t.getAsiento() == null ? "General" : t.getAsiento(), t.getPrecio(), t.getEstado(),
                t.getFechaCreacion());
        return texto.getBytes(StandardCharsets.UTF_8);
    }
}
