
package com.stoki.backend.service;

import com.stoki.backend.dto.AuthResponse;
import com.stoki.backend.dto.LoginRequest;
import com.stoki.backend.dto.RegistroRequest;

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

import java.util.Locale;

@Service
@Transactional
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final EmpresaRepository empresaRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UsuarioRepository usuarioRepository,
            EmpresaRepository empresaRepository,
            RolRepository rolRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.usuarioRepository = usuarioRepository;
        this.empresaRepository = empresaRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    // Registrar una empresa y su administrador
    public AuthResponse registrar(RegistroRequest request) {

        if (request == null ||
                request.nombreEmpresa() == null ||
                request.nombreEmpresa().isBlank() ||
                request.nombreUsuario() == null ||
                request.nombreUsuario().isBlank() ||
                request.correo() == null ||
                request.correo().isBlank() ||
                request.contrasena() == null ||
                request.contrasena().length() < 8) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Verifique los datos. La contraseña debe tener al menos 8 caracteres."
            );
        }

        String correo = request.correo()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (!correo.contains("@")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El correo no tiene un formato válido"
            );
        }

        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo ya está registrado"
            );
        }

        // Obtener el rol de administrador
        Rol rolAdministrador = rolRepository
                .findByNombreIgnoreCase("ADMINISTRADOR")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "El rol ADMINISTRADOR todavía no está configurado"
                ));

        if (!Boolean.TRUE.equals(rolAdministrador.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "El rol ADMINISTRADOR está inactivo"
            );
        }

        // Crear empresa
        Empresa empresa = new Empresa();
        empresa.setNombre(request.nombreEmpresa().trim());
        empresa.setTelefono(request.telefono());
        empresa.setCorreo(correo);
        empresa.setEstado("ACTIVA");

        Empresa empresaGuardada = empresaRepository.save(empresa);

        // Crear usuario administrador
        Usuario usuario = new Usuario();
        usuario.setNombre(request.nombreUsuario().trim());
        usuario.setCorreo(correo);
        usuario.setTelefono(request.telefono());

        usuario.setPasswordHash(
                passwordEncoder.encode(request.contrasena())
        );

        usuario.setEmpresa(empresaGuardada);
        usuario.setRol(rolAdministrador);
        usuario.setEstado("ACTIVO");

        Usuario usuarioGuardado = usuarioRepository.save(usuario);

        return generarRespuesta(usuarioGuardado);
    }

    // Iniciar sesión
    @Transactional(readOnly = true)
    public AuthResponse iniciarSesion(LoginRequest request) {

        if (request == null ||
                request.correo() == null ||
                request.correo().isBlank() ||
                request.contrasena() == null ||
                request.contrasena().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe proporcionar correo y contraseña"
            );
        }

        String correo = request.correo()
                .trim()
                .toLowerCase(Locale.ROOT);

        Usuario usuario = usuarioRepository
                .findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Correo o contraseña incorrectos"
                ));

        // Verificar contraseña
        if (!passwordEncoder.matches(
                request.contrasena(),
                usuario.getPasswordHash())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Correo o contraseña incorrectos"
            );
        }

        // Verificar estado del usuario
        if (!"ACTIVO".equalsIgnoreCase(usuario.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La cuenta está desactivada"
            );
        }

        // Verificar estado de la empresa
        if (!"ACTIVA".equalsIgnoreCase(
                usuario.getEmpresa().getEstado())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La empresa está desactivada"
            );
        }

        return generarRespuesta(usuario);
    }

    // Generar respuesta con JWT e información del usuario
    private AuthResponse generarRespuesta(Usuario usuario) {

        String token = jwtService.generarToken(usuario);

        AuthResponse.UsuarioInfo informacion =
                new AuthResponse.UsuarioInfo(
                        usuario.getId(),
                        usuario.getNombre(),
                        usuario.getCorreo(),
                        usuario.getEmpresa().getId(),
                        usuario.getEmpresa().getNombre(),
                        usuario.getRol().getNombre()
                );

        return new AuthResponse(
                token,
                "Bearer",
                jwtService.obtenerTiempoExpiracionEnSegundos(),
                informacion
        );
    }
}
