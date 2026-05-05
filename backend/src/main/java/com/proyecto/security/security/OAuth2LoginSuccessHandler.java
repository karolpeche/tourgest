package com.proyecto.security.security;

import com.proyecto.security.model.Rol;
import com.proyecto.security.model.Usuario;
import com.proyecto.security.repository.RolRepository;
import com.proyecto.security.repository.UsuarioRepository;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    public OAuth2LoginSuccessHandler(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            JwtService jwtService,
            PasswordEncoder passwordEncoder
    ) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {

        try {
            OAuth2User oauthUser = (OAuth2User) authentication.getPrincipal();

            String email = oauthUser.getAttribute("email");
            String nombre = oauthUser.getAttribute("name");

            if (email == null || email.isBlank()) {
                response.sendRedirect("http://127.0.0.1:5501/login.html?oauth=email_error");
                return;
            }

            Usuario usuario = usuarioRepository.findByEmail(email)
                    .orElseGet(() -> crearUsuarioOAuth(email, nombre));

            User userDetails = new User(
                    usuario.getEmail(),
                    usuario.getPassword(),
                    List.of(() -> "ROLE_" + usuario.getRol().getNombre())
            );

            String token = jwtService.generateToken(userDetails);
            String tokenEncoded = URLEncoder.encode(token, StandardCharsets.UTF_8);

            response.sendRedirect("http://127.0.0.1:5501/frontend/oauth-success.html?token=" + tokenEncoded);

        } catch (Exception e) {
            e.printStackTrace();
            response.sendRedirect("http://127.0.0.1:5501/login.html?oauth=error");
        }
    }

    private Usuario crearUsuarioOAuth(String email, String nombre) {
        Rol rolUsuario = rolRepository.findByNombre("USUARIO")
                .orElseThrow(() -> new RuntimeException("Rol USUARIO no existe"));

        Usuario usuario = new Usuario();
        usuario.setNombre(nombre != null ? nombre : "Usuario Google");
        usuario.setEmail(email);

        String passwordTemporal = UUID.randomUUID().toString();
        usuario.setPassword(passwordEncoder.encode(passwordTemporal));

        usuario.setRol(rolUsuario);

        return usuarioRepository.save(usuario);
    }
}