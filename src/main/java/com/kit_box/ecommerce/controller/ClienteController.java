
package com.kit_box.ecommerce.controller;

import com.kit_box.ecommerce.dto.ClienteDto;
import com.kit_box.ecommerce.model.Cliente;
import com.kit_box.ecommerce.service.ClienteService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

import java.util.List;

import static com.kit_box.ecommerce.dto.ClienteDto.fromEntity;

@RestController
@RequestMapping("/api/cliente")
public class ClienteController {

  private final ClienteService clienteService;

  public ClienteController(ClienteService clienteService) {
    this.clienteService = clienteService;
  }

  private boolean puedeModificar(Long id, Authentication authentication) {
    boolean esAdmin = authentication.getAuthorities().stream()
            .anyMatch(permiso -> permiso.getAuthority().equals("ROLE_ADMIN"));
    if (esAdmin) {
      return true;
    }
    return clienteService.findById(id)
            .map(cliente -> cliente.getCorreo().equalsIgnoreCase(authentication.getName()))
            .orElse(false);
  }
  // ACTUALIZAR CLIENTE
  @PutMapping("/{id}")
  public ResponseEntity<?> update(
          @PathVariable Long id,
          @RequestBody ClienteDto clienteDto,
          Authentication authentication) {

    if (!puedeModificar(id, authentication)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    // Validar que el correo nuevo no esté ocupado por otro cliente
    if (clienteDto.getCorreo() != null && !clienteDto.getCorreo().isBlank()) {
      String correoLimpio = clienteDto.getCorreo().trim().toLowerCase();
      var clienteExistenteConCorreo = clienteService.findByEmail(correoLimpio);

      if (clienteExistenteConCorreo.isPresent() && !clienteExistenteConCorreo.get().getId().equals(id)) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body("Este correo ya está registrado por otro usuario.");
      }
    }

    Cliente cliente = clienteDto.toEntity();
    Cliente clienteActualizado = clienteService.update(id, cliente);

    if (clienteActualizado == null) {
      return ResponseEntity.notFound().build();
    }

    return ResponseEntity.ok(fromEntity(clienteActualizado));
  }

  // CONSULTAR TODOS LOS CLIENTES
  @GetMapping
  public ResponseEntity<List<ClienteDto>> findAll() {

    List<ClienteDto> clientes = clienteService.findAll()
        .stream()
        .map(ClienteDto::fromEntity)
        .toList();

    return ResponseEntity.ok(clientes);
  }

  // BUSCAR CLIENTE POR ID
  @GetMapping("/{id}")
  public ResponseEntity<ClienteDto> findById(@PathVariable Long id) {

    return clienteService.findById(id)
        .map(cliente -> ResponseEntity.ok(fromEntity(cliente)))
        .orElse(ResponseEntity.notFound().build());
  }

  // BUSCAR CLIENTE POR CORREO
  @GetMapping("/correo/{correo}")
  public ResponseEntity<ClienteDto> findByEmail(
      @PathVariable String correo) {

    return clienteService.findByEmail(correo)
        .map(cliente -> ResponseEntity.ok(fromEntity(cliente)))
        .orElse(ResponseEntity.notFound().build());
  }

  // ELIMINAR CLIENTE
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {

    if (!puedeModificar(id, authentication)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }
    if (clienteService.findById(id).isEmpty()) {
      return ResponseEntity.notFound().build();
    }

    clienteService.delete(id);

    return ResponseEntity.noContent().build();
  }


}
