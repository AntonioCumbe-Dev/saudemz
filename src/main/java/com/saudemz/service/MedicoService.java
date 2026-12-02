
package com.saudemz.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.saudemz.model.Medico;
import com.saudemz.model.PerfilUsuario;
import com.saudemz.model.Usuario;
import com.saudemz.repository.ConsultaRepository;
import com.saudemz.repository.DisponibilidadeMedicoRepository;
import com.saudemz.repository.MedicoRepository;
import com.saudemz.repository.UsuarioRepository;

@Service
public class MedicoService {

    private final MedicoRepository medicoRepository;
    private final ConsultaRepository consultaRepository;
    private final DisponibilidadeMedicoRepository disponibilidadeRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public MedicoService(
            MedicoRepository medicoRepository,
            ConsultaRepository consultaRepository,
            DisponibilidadeMedicoRepository disponibilidadeRepository,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {

        this.medicoRepository = medicoRepository;
        this.consultaRepository = consultaRepository;
        this.disponibilidadeRepository = disponibilidadeRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Registar mÃ©dico e criar conta automaticamente
    @Transactional
    public Medico salvarDados(Medico medico, String senha) {

        if (medico.getNome() == null || medico.getNome().isBlank()) {
            throw new IllegalArgumentException("O nome Ã© obrigatÃ³rio.");
        }

        if (medico.getEmail() == null || medico.getEmail().isBlank()) {
            throw new IllegalArgumentException("O email Ã© obrigatÃ³rio.");
        }

        if (senha == null || senha.length() < 8) {
            throw new IllegalArgumentException(
                    "A senha deve ter pelo menos 8 caracteres.");
        }

        String email = medico.getEmail().trim().toLowerCase();

        if (usuarioRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException(
                    "JÃ¡ existe uma conta com este email.");
        }

        medico.setEmail(email);

        Usuario usuario = new Usuario();
        usuario.setNome(medico.getNome().trim());
        usuario.setEmail(email);
        usuario.setSenha(passwordEncoder.encode(senha));
        usuario.setPerfil(PerfilUsuario.MEDICO);
        usuario.setAtivo(true);

        usuarioRepository.save(usuario);

        medico.setUsuario(usuario);

        return medicoRepository.save(medico);
    }

    // Listar todos os mÃ©dicos
    public List<Medico> listarTodos() {
        return medicoRepository.findAll();
    }

    // Buscar mÃ©dico pelo ID
    public Medico buscarPorId(Long id) {
        return medicoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "MÃ©dico nÃ£o encontrado."));
    }

    // Encontrar mÃ©dico atravÃ©s do email da conta
    public Medico buscarPorEmailUtilizador(String email) {
        return medicoRepository.findByUsuarioEmail(email)
                .orElseThrow(() -> new IllegalArgumentException(
                        "NÃ£o existe mÃ©dico associado a esta conta."));
    }

    // Associar conta de utilizador a um mÃ©dico
    @Transactional
    public Medico associarUtilizador(Long medicoId, Long usuarioId) {

        Medico medico = buscarPorId(medicoId);

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Utilizador nÃ£o encontrado."));

        if (medico.getUsuario() != null) {
            throw new IllegalArgumentException(
                    "Este mÃ©dico jÃ¡ possui uma conta associada.");
        }

        if (usuario.getPerfil() != PerfilUsuario.MEDICO) {
            throw new IllegalArgumentException(
                    "A conta seleccionada nÃ£o possui o perfil de mÃ©dico.");
        }

        if (medicoRepository.findByUsuarioEmail(usuario.getEmail()).isPresent()) {
            throw new IllegalArgumentException(
                    "Esta conta jÃ¡ estÃ¡ associada a outro mÃ©dico.");
        }

        medico.setUsuario(usuario);

        return medicoRepository.save(medico);
    }

    // Actualizar mÃ©dico e sincronizar os dados da conta associada
    @Transactional
    public Medico actualizar(Long id, Medico dados) {

        Medico medicoExistente = buscarPorId(id);

        if (dados.getNome() == null || dados.getNome().isBlank()) {
            throw new IllegalArgumentException("O nome Ã© obrigatÃ³rio.");
        }

        if (dados.getEmail() == null || dados.getEmail().isBlank()) {
            throw new IllegalArgumentException("O email Ã© obrigatÃ³rio.");
        }

        String email = dados.getEmail().trim().toLowerCase();
        String nome = dados.getNome().trim();

        boolean emailAlterado = !email.equalsIgnoreCase(
                medicoExistente.getEmail());

        if (emailAlterado) {
            boolean emailEmUso = usuarioRepository.findByEmail(email)
                    .filter(usuario -> medicoExistente.getUsuario() == null
                            || !usuario.getId().equals(
                                    medicoExistente.getUsuario().getId()))
                    .isPresent();

            if (emailEmUso) {
                throw new IllegalArgumentException(
                        "JÃ¡ existe uma conta com este email.");
            }
        }

        medicoExistente.setNome(nome);
        medicoExistente.setEspecialidade(dados.getEspecialidade());
        medicoExistente.setTelefone(dados.getTelefone());
        medicoExistente.setEmail(email);

        if (medicoExistente.getUsuario() != null) {
            medicoExistente.getUsuario().setNome(nome);
            medicoExistente.getUsuario().setEmail(email);
        }

        return medicoRepository.save(medicoExistente);
    }

    // Eliminar mÃ©dico
    @Transactional
    public void eliminar(Long id) {
        Medico medico = buscarPorId(id);

        if (!consultaRepository.findByMedicoId(id).isEmpty()) {
            throw new IllegalStateException(
                    "Não é possível eliminar este médico porque existem consultas associadas.");
        }

        disponibilidadeRepository.deleteAll(disponibilidadeRepository.findByMedicoId(id));
        disponibilidadeRepository.flush();

        Usuario usuario = medico.getUsuario();
        medicoRepository.delete(medico);
        medicoRepository.flush();

        if (usuario != null) {
            usuario.setAtivo(false);
            usuarioRepository.save(usuario);
        }
    }
}
