package com.pina.mkt_api.controllers;

import com.pina.mkt_api.dtos.TagDTOs.TagRequestDTO;
import com.pina.mkt_api.dtos.TagDTOs.TagResponseDTO;
import com.pina.mkt_api.services.TagService;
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
@Tag(name = "6 - Tags", description = "Tags (etiquetas) personalizáveis de cada board")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping("/boards/{boardId}/tags")
    @Operation(summary = "Listar tags do board", description = "Retorna as tags do board, em ordem alfabética")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Tags retornadas com sucesso"),
            @ApiResponse(responseCode = "404", description = "Board não encontrado ou sem acesso")
    })
    public ResponseEntity<List<TagResponseDTO>> listByBoard(
            @Parameter(description = "ID do board") @PathVariable Long boardId) {
        return ResponseEntity.ok(tagService.findByBoard(boardId).stream().map(TagResponseDTO::from).toList());
    }

    @PostMapping("/boards/{boardId}/tags")
    @Operation(summary = "Criar tag", description = "Cria uma tag no board. Qualquer membro do board pode criar")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Tag criada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Erro de validação"),
            @ApiResponse(responseCode = "404", description = "Board não encontrado ou sem acesso")
    })
    public ResponseEntity<TagResponseDTO> create(
            @Parameter(description = "ID do board") @PathVariable Long boardId,
            @Valid @RequestBody TagRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(TagResponseDTO.from(tagService.create(boardId, dto.name(), dto.color())));
    }

    @PutMapping("/tags/{id}")
    @Operation(summary = "Editar tag", description = "Altera o nome e a cor da tag em todos os cards que a usam")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Tag atualizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Erro de validação"),
            @ApiResponse(responseCode = "404", description = "Tag não encontrada ou sem acesso")
    })
    public ResponseEntity<TagResponseDTO> update(@PathVariable Long id, @Valid @RequestBody TagRequestDTO dto) {
        return ResponseEntity.ok(TagResponseDTO.from(tagService.update(id, dto.name(), dto.color())));
    }

    @DeleteMapping("/tags/{id}")
    @Operation(summary = "Excluir tag", description = "Exclui a tag do board e a remove de todos os cards")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Tag excluída com sucesso"),
            @ApiResponse(responseCode = "404", description = "Tag não encontrada ou sem acesso")
    })
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        tagService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
