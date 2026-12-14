package cl.sonidovivo.catalogo.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import cl.sonidovivo.catalogo.model.Producto;
import cl.sonidovivo.catalogo.repository.ProductoRepository;

@Service
public class ProductoService {

    private static final List<String> CATEGORIAS = List.of("Cuerdas", "Teclados", "Vientos", "Percusión", "Audio", "Accesorios");

    private final ProductoRepository repository;

    public ProductoService(ProductoRepository repository) {
        this.repository = repository;
    }

    public List<Producto> listar() {
        return repository.findAll();
    }

    public Producto buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Producto no encontrado con id: " + id));
    }

    public Producto guardar(Producto producto) {
        validar(producto);

        producto.setId(null);
        return repository.save(producto);
    }

    public Producto editar(Long id, Producto datos) {
        Producto producto = buscar(id);

        validar(datos);

        producto.setTitulo(datos.getTitulo());
        producto.setDescripcion(datos.getDescripcion());
        producto.setPrecio(datos.getPrecio());
        producto.setImagen(datos.getImagen());
        producto.setStock(datos.getStock());
        producto.setCategoria(datos.getCategoria());

        return repository.save(producto);
    }

    // Revisa que el producto venga completo antes de guardarlo
    private void validar(Producto producto) {
        if (producto.getTitulo() == null || producto.getTitulo().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe ingresar el titulo del producto");
        }

        if (producto.getDescripcion() == null || producto.getDescripcion().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe ingresar la descripcion del producto");
        }

        if (producto.getPrecio() == null || producto.getPrecio() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El precio debe ser mayor a 0");
        }

        if (producto.getImagen() == null || producto.getImagen().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe ingresar la imagen del producto");
        }

        if (producto.getStock() == null || producto.getStock() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El stock no puede ser negativo");
        }

        if (producto.getCategoria() == null || !CATEGORIAS.contains(producto.getCategoria())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Categoria no valida. Use: " + String.join(", ", CATEGORIAS));
        }
    }

    public Producto descontarStock(Long id, Integer cantidad) {
        Producto producto = buscar(id);

        if (cantidad == null || cantidad <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad debe ser mayor a 0");
        }

        // No se puede vender mas de lo que hay en bodega
        if (cantidad > producto.getStock()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo quedan " + producto.getStock() + " unidades de " + producto.getTitulo());
        }

        producto.setStock(producto.getStock() - cantidad);
        return repository.save(producto);
    }

    public void eliminar(Long id) {
        Producto producto = buscar(id);
        repository.delete(producto);
    }

    public Producto actualizarStock(Long id, Integer cantidad) {
        Producto producto = buscar(id);

        if (cantidad == null || cantidad < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El stock no puede ser negativo");
        }

        producto.setStock(cantidad);
        return repository.save(producto);
    }
}
