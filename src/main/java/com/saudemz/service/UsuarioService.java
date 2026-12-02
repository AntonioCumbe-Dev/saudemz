package com.saudemz.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.saudemz.model.PerfilUsuario;
import com.saudemz.model.Usuario;
import com.saudemz.repository.UsuarioRepository;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // BUSCAR UTILIZADOR PELO EMAIL
    public Usuario buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(email)
                .orElse(null);
    }

    // REGISTAR RECEPCIONISTA
    @Transactional
    public Usuario registarRecepcionista(
            String nome,
            String email,
            String senha) {

        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException(
                    "O nome é obrigatório.");
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "O email é obrigatório.");
        }

        if (senha == null || senha.length() < 8) {
            throw new IllegalArgumentException(
                    "A senha deve ter pelo menos 8 caracteres.");
        }

        nome = nome.trim();
        email = email.trim().toLowerCase();

        if (usuarioRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException(
                    "Este email já está associado a outra conta.");
        }

        Usuario recepcionista = new Usuario(
                nome,
                email,
                passwordEncoder.encode(senha),
                PerfilUsuario.RECEPCAO
        );

        recepcionista.setAtivo(true);

        return usuarioRepository.save(recepcionista);
    }
}