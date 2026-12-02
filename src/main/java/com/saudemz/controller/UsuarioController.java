package com.saudemz.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.saudemz.model.RegistoRecepcionistaRequest;
import com.saudemz.model.Usuario;
import com.saudemz.service.UsuarioService;

@RestController
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    // IDENTIFICAR O UTILIZADOR AUTENTICADO
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> utilizadorAutenticado(
            Authentication authentication) {

        String perfil = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .filter(autoridade -> autoridade.startsWith("ROLE_"))
                .map(autoridade -> autoridade.substring(5))
                .findFirst()
                .orElse("SEM_PERFIL");

        Map<String, Object> resposta = Map.of(
                "email", authentication.getName(),
                "perfil", perfil
        );

        return ResponseEntity.ok(resposta);
    }

    // REGISTAR RECEPCIONISTA - EXCLUSIVO DO SUPERUTILIZADOR
    @PostMapping("/recepcionistas")
    @PreAuthorize("hasRole('SUPERUTILIZADOR')")
    public ResponseEntity<?> registarRecepcionista(
            @RequestBody RegistoRecepcionistaRequest dados) {

        try {
            Usuario recepcionista = usuarioService.registarRecepcionista(
                    dados.getNome(),
                    dados.getEmail(),
                    dados.getSenha()
            );

            Map<String, Object> resposta = Map.of(
                    "id", recepcionista.getId(),
                    "nome", recepcionista.getNome(),
                    "email", recepcionista.getEmail(),
                    "perfil", recepcionista.getPerfil().name(),
                    "ativo", recepcionista.isAtivo()
            );

            return ResponseEntity.status(HttpStatus.CREATED).body(resposta);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("erro", e.getMessage()));
        }
    }
}