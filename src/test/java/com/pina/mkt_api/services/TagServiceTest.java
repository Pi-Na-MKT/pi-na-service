package com.pina.mkt_api.services;

import com.pina.mkt_api.entities.Board;
import com.pina.mkt_api.entities.Tag;
import com.pina.mkt_api.enums.TagColor;
import com.pina.mkt_api.exceptions.ResourceNotFoundException;
import com.pina.mkt_api.repositories.BoardRepository;
import com.pina.mkt_api.repositories.TagRepository;
import com.pina.mkt_api.security.SecurityUtils;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes da classe TagService")
class TagServiceTest {

    @Mock
    private TagRepository tagRepository;
    @Mock
    private BoardRepository boardRepository;
    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private TagService tagService;

    private Board board() {
        Board board = new Board();
        board.setId(1L);
        return board;
    }

    @Test
    @DisplayName("Membro do board deve criar tag com nome sem espaços nas pontas")
    void membroDeveCriarTag() {
        Mockito.when(boardRepository.findById(1L)).thenReturn(Optional.of(board()));
        Mockito.when(securityUtils.isAdmin()).thenReturn(false);
        Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("membro@email.com");
        Mockito.when(boardRepository.existsByIdAndUsersEmail(1L, "membro@email.com")).thenReturn(true);
        Mockito.when(tagRepository.save(Mockito.any(Tag.class))).thenAnswer(inv -> inv.getArgument(0));

        Tag tag = tagService.create(1L, "  Campanha ", TagColor.PURPLE);

        Assertions.assertEquals("Campanha", tag.getName());
        Assertions.assertEquals(TagColor.PURPLE, tag.getColor());
        Assertions.assertEquals(1L, tag.getBoard().getId());
    }

    @Test
    @DisplayName("Quem não é membro deve receber 404 ao listar as tags")
    void naoMembroNaoListaTags() {
        Mockito.when(boardRepository.findById(1L)).thenReturn(Optional.of(board()));
        Mockito.when(securityUtils.isAdmin()).thenReturn(false);
        Mockito.when(securityUtils.getAuthenticatedEmail()).thenReturn("outro@email.com");
        Mockito.when(boardRepository.existsByIdAndUsersEmail(1L, "outro@email.com")).thenReturn(false);

        Assertions.assertThrows(ResourceNotFoundException.class, () -> tagService.findByBoard(1L));
        Mockito.verify(tagRepository, Mockito.never()).findByBoardIdOrderByNameAsc(Mockito.any());
    }

    @Test
    @DisplayName("Excluir tag deve removê-la dos cards antes de apagar")
    void excluirRemoveDosCardsAntes() {
        Tag tag = new Tag();
        tag.setId(5L);
        tag.setBoard(board());

        Mockito.when(tagRepository.findById(5L)).thenReturn(Optional.of(tag));
        Mockito.when(securityUtils.isAdmin()).thenReturn(true);

        tagService.delete(5L);

        InOrder ordem = Mockito.inOrder(tagRepository);
        ordem.verify(tagRepository).removeTagFromAllCards(5L);
        ordem.verify(tagRepository).delete(tag);
    }
}
