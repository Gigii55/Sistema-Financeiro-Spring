package com.ifpr.backend.service;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ifpr.backend.dto.AdicionarMembroDTO;
import com.ifpr.backend.entity.Carteira;
import com.ifpr.backend.entity.CarteiraMembro;
import com.ifpr.backend.entity.Usuario;
import com.ifpr.backend.entity.enums.PapelCarteira;
import com.ifpr.backend.entity.enums.PerfilUsuario;
import com.ifpr.backend.repository.CarteiraMembroRepository;
import com.ifpr.backend.repository.CarteiraRepository;
import com.ifpr.backend.repository.UsuarioRepository;

@Service
public class CarteiraMembroService {

    @Autowired
    private CarteiraMembroRepository repository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CarteiraRepository carteiraRepository;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private AutenticacaoService autenticacao;

    @Transactional
    public CarteiraMembro adicionarMembro(UUID carteiraId, AdicionarMembroDTO dados) {
        Carteira carteira = verificarGestao(carteiraId);
        verificarPapel(dados.getPapel());
        Usuario usuario = usuarioRepository.findByEmail(dados.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
        if (carteira.getDono().getId() == usuario.getId()
                || repository.findByCarteiraIdAndUsuarioId(carteiraId, usuario.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este usuário já participa da carteira.");
        }

        CarteiraMembro membro = new CarteiraMembro();
        membro.setCarteira(carteira);
        membro.setUsuario(usuario);
        membro.setPapel(dados.getPapel());
        return repository.save(membro);
    }

    @Transactional
    public CarteiraMembro alterarPapel(UUID carteiraId, Long usuarioMembroId, PapelCarteira novoPapel) {
        Carteira carteira = verificarGestao(carteiraId);
        verificarPapel(novoPapel);
        CarteiraMembro membro = buscarMembroAlteravel(carteira, usuarioMembroId);
        membro.setPapel(novoPapel);
        return repository.save(membro);
    }

    @Transactional
    public void removerMembro(UUID carteiraId, Long usuarioMembroId) {
        Carteira carteira = verificarGestao(carteiraId);
        repository.delete(buscarMembroAlteravel(carteira, usuarioMembroId));
    }

    public List<CarteiraMembro> buscarMembrosDaCarteira(UUID carteiraId) {
        if (repository.findByCarteiraIdAndUsuarioId(carteiraId, autenticacao.usuarioId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso não permitido.");
        }
        return repository.findByCarteiraId(carteiraId);
    }

    private Carteira verificarGestao(UUID carteiraId) {
        Usuario ator = usuarioService.buscarPorId(autenticacao.usuarioId());
        Carteira carteira = carteiraRepository.findById(carteiraId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Carteira não encontrada."));
        if (carteira.getDono().getId() != ator.getId() && ator.getPerfil() != PerfilUsuario.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Apenas o dono ou um administrador pode gerenciar membros.");
        }
        return carteira;
    }

    private CarteiraMembro buscarMembroAlteravel(Carteira carteira, Long usuarioMembroId) {
        if (carteira.getDono().getId() == usuarioMembroId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "O vínculo do dono não pode ser alterado.");
        }
        return repository.findByCarteiraIdAndUsuarioId(carteira.getId(), usuarioMembroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Membro não encontrado."));
    }

    private void verificarPapel(PapelCarteira papel) {
        if (papel == null || papel == PapelCarteira.DONO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um papel de membro válido.");
        }
    }
}
