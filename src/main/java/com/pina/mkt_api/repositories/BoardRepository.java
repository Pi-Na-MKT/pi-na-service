package com.pina.mkt_api.repositories;

import com.pina.mkt_api.entities.Board;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BoardRepository extends JpaRepository<Board, Long> {

    @Query("SELECT u.id FROM Board b JOIN b.users u WHERE b.id = :boardId")
    List<Long> findMemberIdsByBoardId(@Param("boardId") Long boardId);

    List<Board> findByUsersEmail(String email);

    boolean existsByIdAndUsersEmail(Long id, String email);

    boolean existsByCompanyId(Long companyId);

    List<Board> findByCompanyIdOrderByIdAsc(Long companyId);

    // Empresas com mais de um board (dados de antes da regra "um board por empresa").
    @Query("SELECT b.company.id FROM Board b GROUP BY b.company.id HAVING COUNT(b) > 1")
    List<Long> findCompanyIdsWithMultipleBoards();

    @Modifying
    @Query(value = "DELETE FROM board_user WHERE user_id = :userId", nativeQuery = true)
    void removeUserFromAllBoards(@Param("userId") Long userId);
}
