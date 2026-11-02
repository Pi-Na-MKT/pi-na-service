package com.pina.mkt_api.controllers;

import com.pina.mkt_api.dtos.CommentDTOs.CommentRequestDTO;
import com.pina.mkt_api.dtos.CommentDTOs.CommentResponseDTO;
import com.pina.mkt_api.dtos.UserDTOs.UserSummaryDTO;
import com.pina.mkt_api.entities.CardComment;
import com.pina.mkt_api.services.CardCommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "7 - Comentários", description = "Comentários dos cards")
public class CardCommentController {

    private final CardCommentService commentService;

    public CardCommentController(CardCommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping("/cards/{cardId}/comments")
    @Operation(summary = "Listar comentários do card", description = "Retorna os comentários, do mais recente para o mais antigo")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Comentários retornados com sucesso"),
            @ApiResponse(responseCode = "404", description = "Card não encontrado ou sem acesso")
    })
    public ResponseEntity<List<CommentResponseDTO>> listByCard(
            @Parameter(description = "ID do card") @PathVariable Long cardId) {
        return ResponseEntity.ok(commentService.findByCard(cardId).stream().map(this::toDTO).toList());
    }

    @PostMapping("/cards/{cardId}/comments")
    @Operation(summary = "Comentar no card", description = "Cria um comentário em nome do usuário autenticado")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Comentário criado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Erro de validação"),
            @ApiResponse(responseCode = "404", description = "Card não encontrado ou sem acesso")
    })
    public ResponseEntity<CommentResponseDTO> create(
            @Parameter(description = "ID do card") @PathVariable Long cardId,
            @Valid @RequestBody CommentRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(toDTO(commentService.create(cardId, dto.content())));
    }

    @PutMapping("/comments/{id}")
    @Operation(summary = "Editar comentário", description = "Só o autor pode editar o próprio comentário")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Comentário atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Erro de validação"),
            @ApiResponse(responseCode = "403", description = "Usuário não é o autor"),
            @ApiResponse(responseCode = "404", description = "Comentário não encontrado ou sem acesso")
    })
    public ResponseEntity<CommentResponseDTO> update(@PathVariable Long id, @Valid @RequestBody CommentRequestDTO dto) {
        return ResponseEntity.ok(toDTO(commentService.update(id, dto.content())));
    }

    @DeleteMapping("/comments/{id}")
    @Operation(summary = "Excluir comentário", description = "O autor ou um administrador pode excluir")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Comentário excluído com sucesso"),
            @ApiResponse(responseCode = "403", description = "Usuário não é o autor nem administrador"),
            @ApiResponse(responseCode = "404", description = "Comentário não encontrado ou sem acesso")
    })
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        commentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private CommentResponseDTO toDTO(CardComment comment) {
        return new CommentResponseDTO(comment.getId(), comment.getContent(),
                UserSummaryDTO.from(comment.getAuthor()), comment.getCreatedAt(), comment.getEditedAt());
    }
}
