
package com.saudemz.service;

import java.util.List;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.saudemz.dto.RegistoPacienteRequest;
import com.saudemz.model.Paciente;
import com.saudemz.model.PerfilUsuario;
import com.saudemz.model.Usuario;
import com.saudemz.repository.ConsultaRepository;
import com.saudemz.repository.PacienteRepository;
import com.saudemz.repository.UsuarioRepository;

@Service
public class PacienteService {

    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final ConsultaRepository consultaRepository;
    private final PasswordEncoder passwordEncoder;

    public PacienteService(
            PacienteRepository pacienteRepository,
            UsuarioRepository usuarioRepository,
            ConsultaRepository consultaRepository,
            PasswordEncoder passwordEncoder) {

        this.pacienteRepository = pacienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.consultaRepository = consultaRepository;
        this.passwordEncoder = passwordEncoder;
    }

 // REGISTAR PACIENTE
    @Transactional
    public Paciente registarPaciente(RegistoPacienteRequest dados) {

        if (dados == null) {
            throw new IllegalArgumentException(
                    "Os dados do paciente são obrigatórios.");
        }

        String nome = dados.getNome() == null
                ? ""
                : dados.getNome().trim();

        String email = dados.getEmail() == null
                ? ""
                : dados.getEmail().trim().toLowerCase();
        String senha = dados.getSenha() == null
                ? ""
                : dados.getSenha();
        if (nome.isBlank()) {
            throw new IllegalArgumentException(
                    "O nome do paciente é obrigatório.");
        }

        if (email.isBlank()) {
            throw new IllegalArgumentException(
                    "O email do paciente é obrigatório.");
        }

        if (senha.isBlank()) {
            throw new IllegalArgumentException(
                    "A senha do paciente é obrigatória.");
        }

        if (usuarioRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException(
                    "Este email já está associado a outra conta.");
        }

        Usuario usuario = new Usuario(
                nome,
                email,
                passwordEncoder.encode(senha),
                PerfilUsuario.PACIENTE
        );

        usuario.setAtivo(true);
        usuario = usuarioRepository.save(usuario);

        Paciente paciente = new Paciente();
        paciente.setNome(nome);
        paciente.setTelefone(dados.getTelefone());
        paciente.setDataNascimento(dados.getDataNascimento());
        paciente.setEmail(email);
        paciente.setEndereco(dados.getEndereco());
        paciente.setSexo(dados.getSexo());
        paciente.setUsuario(usuario);

        return pacienteRepository.save(paciente);
    }

    // LISTAR PACIENTES
    public List<Paciente> listarPacientes() {
        return pacienteRepository.findAll();
    }

    // BUSCAR PACIENTE PELO ID
    public Optional<Paciente> buscarPacientePorId(Long id) {
        return pacienteRepository.findById(id);
    }

    // ACTUALIZAR DADOS DO PACIENTE
    @Transactional
    public Paciente actualizarPaciente(
            Long id,
            Paciente dadosActualizados) {

        if (dadosActualizados == null) {
            throw new IllegalArgumentException(
                    "Os dados actualizados são obrigatórios.");
        }

        Paciente pacienteExistente = pacienteRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Paciente não encontrado."));

        Usuario usuario = pacienteExistente.getUsuario();

        String nome = dadosActualizados.getNome() == null
                ? ""
                : dadosActualizados.getNome().trim();

        String novoEmail = dadosActualizados.getEmail() == null
                ? ""
                : dadosActualizados.getEmail().trim().toLowerCase();

        if (nome.isBlank()) {
            throw new IllegalArgumentException(
                    "O nome do paciente é obrigatório.");
        }

        if (novoEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "O email do paciente é obrigatório.");
        }

        Optional<Usuario> contaComEmail =
                usuarioRepository.findByEmail(novoEmail);

        if (contaComEmail.isPresent()
                && (usuario == null
                || !contaComEmail.get().getId().equals(usuario.getId()))) {

            throw new IllegalArgumentException(
                    "Este email já está associado a outra conta.");
        }

        // Actualizar os dados do paciente
        pacienteExistente.setNome(nome);
        pacienteExistente.setTelefone(dadosActualizados.getTelefone());
        pacienteExistente.setDataNascimento(
                dadosActualizados.getDataNascimento());
        pacienteExistente.setEmail(novoEmail);
        pacienteExistente.setEndereco(dadosActualizados.getEndereco());
        pacienteExistente.setSexo(dadosActualizados.getSexo());

        // Sincronizar a conta apenas quando existir
        if (usuario != null) {
            usuario.setNome(nome);
            usuario.setEmail(novoEmail);
            usuarioRepository.save(usuario);
        }

        return pacienteRepository.save(pacienteExistente);
    }

    // ELIMINAR PACIENTE SEM PERDER O HISTÓRICO CLÍNICO
    @Transactional
    public void eliminarPaciente(Long id) {

        Paciente paciente = pacienteRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Paciente não encontrado."));

        // Não permitir eliminar pacientes com histórico de consultas
        if (!consultaRepository.findByPacienteId(id).isEmpty()) {
            throw new IllegalStateException(
                    "Não é possível eliminar este paciente porque possui "
                    + "consultas registadas no histórico.");
        }

        Usuario usuario = paciente.getUsuario();

        // Eliminar o paciente para libertar a chave estrangeira
        pacienteRepository.delete(paciente);

        // Preservar a conta, mas impedir novos acessos
        if (usuario != null) {
            usuario.setAtivo(false);
            usuarioRepository.save(usuario);
        }
    }
}
