
package com.stoki.backend.service;

import com.stoki.backend.entity.Empresa;
import com.stoki.backend.entity.Rol;
import com.stoki.backend.entity.Usuario;

import com.stoki.backend.repository.EmpresaRepository;
import com.stoki.backend.repository.RolRepository;
import com.stoki.backend.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final EmpresaRepository empresaRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    // Constructor
    public UsuarioService(
            UsuarioRepository usuarioRepository,
            EmpresaRepository empresaRepository,
            RolRepository rolRepository,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.empresaRepository = empresaRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ==========================================
    // REGISTRAR USUARIO
    // ==========================================

    public Usuario registrar(
            Usuario usuario,
            Long empresaId,
            Long rolId,
            String contrasena) {

        validarDatos(usuario, contrasena);

        if (empresaId == null || rolId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La empresa y el rol son obligatorios"
            );
        }

        // Normalizar correo
        String correo = usuario.getCorreo()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Comprobar correo duplicado
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo ya está registrado"
            );
        }

        // Buscar empresa
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Empresa no encontrada"
                ));

        // Verificar que la empresa esté activa
        if (!"ACTIVA".equalsIgnoreCase(empresa.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La empresa está inactiva"
            );
        }

        // Buscar rol
        Rol rol = rolRepository.findById(rolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Rol no encontrado"
                ));

        // Verificar que el rol esté activo
        if (!Boolean.TRUE.equals(rol.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El rol seleccionado está inactivo"
            );
        }

        // Preparar usuario
        usuario.setId(null);
        usuario.setNombre(usuario.getNombre().trim());
        usuario.setCorreo(correo);

        // Encriptar contraseña con BCrypt
        usuario.setPasswordHash(
                passwordEncoder.encode(contrasena)
        );

        usuario.setEmpresa(empresa);
        usuario.setRol(rol);
        usuario.setEstado("ACTIVO");

        return usuarioRepository.save(usuario);
    }

    // ==========================================
    // LISTAR USUARIOS POR EMPRESA
    // ==========================================

    @Transactional(readOnly = true)
    public List<Usuario> listarPorEmpresa(Long empresaId) {

        verificarEmpresa(empresaId);

        return usuarioRepository.findByEmpresa_Id(empresaId);
    }

    // ==========================================
    // OBTENER USUARIO POR ID
    // ==========================================

    @Transactional(readOnly = true)
    public Usuario obtenerPorId(
            Long usuarioId,
            Long empresaId) {

        verificarEmpresa(empresaId);

        if (usuarioId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El identificador del usuario es obligatorio"
            );
        }

        return usuarioRepository.findById(usuarioId)
                .filter(usuario ->
                        usuario.getEmpresa().getId().equals(empresaId))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario no encontrado en esta empresa"
                ));
    }

    // ==========================================
    // OBTENER USUARIO POR CORREO
    // ==========================================

    @Transactional(readOnly = true)
    public Usuario obtenerPorCorreo(String correo) {

        if (correo == null || correo.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El correo es obligatorio"
            );
        }

        String correoNormalizado = correo.trim()
                .toLowerCase(Locale.ROOT);

        return usuarioRepository
                .findByCorreoIgnoreCase(correoNormalizado)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario no encontrado"
                ));
    }

    // ==========================================
    // ACTUALIZAR USUARIO
    // ==========================================

    public Usuario actualizar(
            Long usuarioId,
            Long empresaId,
            Usuario datos) {

        if (datos == null ||
                datos.getNombre() == null ||
                datos.getNombre().isBlank() ||
                datos.getCorreo() == null ||
                datos.getCorreo().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre y el correo son obligatorios"
            );
        }

        // Obtener usuario de la empresa
        Usuario usuario = obtenerPorId(usuarioId, empresaId);

        String correo = datos.getCorreo()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Verificar que el correo no pertenezca a otro usuario
        usuarioRepository.findByCorreoIgnoreCase(correo)
                .ifPresent(existente -> {

                    if (!existente.getId().equals(usuarioId)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "El correo ya está registrado"
                        );
                    }
                });

        usuario.setNombre(datos.getNombre().trim());
        usuario.setCorreo(correo);
        usuario.setTelefono(datos.getTelefono());

        return usuarioRepository.save(usuario);
    }

    // ==========================================
    // CAMBIAR ESTADO DEL USUARIO
    // ==========================================

    public Usuario cambiarEstado(
            Long usuarioId,
            Long empresaId,
            String estado) {

        Usuario usuario = obtenerPorId(usuarioId, empresaId);

        if (estado == null ||
                (!"ACTIVO".equalsIgnoreCase(estado) &&
                        !"INACTIVO".equalsIgnoreCase(estado))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El estado debe ser ACTIVO o INACTIVO"
            );
        }

        usuario.setEstado(
                estado.trim().toUpperCase(Locale.ROOT)
        );

        return usuarioRepository.save(usuario);
    }

    // ==========================================
    // VERIFICAR EMPRESA
    // ==========================================

    private void verificarEmpresa(Long empresaId) {

        if (empresaId == null ||
                !empresaRepository.existsById(empresaId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Empresa no encontrada"
            );
        }
    }

    // ==========================================
    // VALIDAR DATOS DEL USUARIO
    // ==========================================

    private void validarDatos(
            Usuario usuario,
            String contrasena) {

        if (usuario == null ||
                usuario.getNombre() == null ||
                usuario.getNombre().isBlank() ||
                usuario.getCorreo() == null ||
                usuario.getCorreo().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre y el correo son obligatorios"
            );
        }

        if (contrasena == null || contrasena.length() < 8) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La contraseña debe tener al menos 8 caracteres"
            );
        }
    }
}
