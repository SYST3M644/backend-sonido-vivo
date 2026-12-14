package cl.sonidovivo.pedidos.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import cl.sonidovivo.pedidos.model.Pedido;
import cl.sonidovivo.pedidos.model.PedidoItem;
import cl.sonidovivo.pedidos.repository.PedidoRepository;

@Service
public class PedidoService {

    private static final List<String> ESTADOS = List.of("en preparacion", "despachado", "entregado");

    private static final List<String> ENTREGAS = List.of("despacho", "retiro en tienda");

    private final PedidoRepository repository;

    public PedidoService(PedidoRepository repository) {
        this.repository = repository;
    }

    public List<Pedido> listar() {
        return repository.findAll();
    }

    public Pedido buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Pedido no encontrado con id: " + id));
    }

    public List<Pedido> listarDeCliente(String cliente) {
        return repository.findByCliente(cliente);
    }

    public List<Pedido> listarDelMes(String mes) {
        if (mes == null || "todos".equals(mes)) {
            return repository.findAll();
        }

        YearMonth periodo = YearMonth.parse(mes);
        LocalDate desde = periodo.atDay(1);
        LocalDate hasta = periodo.atEndOfMonth();

        return repository.findByFechaBetween(desde, hasta);
    }

    public Pedido crear(Pedido pedido) {
        if (pedido.getCliente() == null || pedido.getCliente().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe ingresar el nombre del cliente");
        }

        if (pedido.getTotal() == null || pedido.getTotal() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El total debe ser mayor a 0");
        }

        if (pedido.getEntrega() == null || !ENTREGAS.contains(pedido.getEntrega())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La entrega debe ser despacho o retiro en tienda");
        }

        if (pedido.getItems() == null || pedido.getItems().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El pedido debe tener al menos un producto");
        }

        for (PedidoItem item : pedido.getItems()) {
            if (item.getProductoId() == null || item.getTitulo() == null || item.getPrecio() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cada producto debe tener productoId, titulo y precio");
            }

            if (item.getCantidad() == null || item.getCantidad() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad de cada producto debe ser mayor a 0");
            }
        }

        // Para despachar el pedido se necesita la direccion
        if ("despacho".equals(pedido.getEntrega())
                && (pedido.getDireccion() == null || pedido.getDireccion().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe ingresar la direccion de despacho");
        }

        pedido.setId(null);
        pedido.setEstado("en preparacion");

        for (PedidoItem item : pedido.getItems()) {
            item.setId(null);
            item.setPedido(pedido);
        }

        return repository.save(pedido);
    }

    public Pedido cambiarEstado(Long id, String estado) {
        if (estado == null || !ESTADOS.contains(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado no valido: " + estado);
        }

        Pedido pedido = buscar(id);
        pedido.setEstado(estado);
        return repository.save(pedido);
    }

    public void eliminar(Long id) {
        Pedido pedido = buscar(id);
        repository.delete(pedido);
    }
}
