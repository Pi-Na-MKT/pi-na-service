package com.pina.mkt_api.repositories;

import com.pina.mkt_api.entities.Card;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CardRepository extends JpaRepository<Card, Long> {

    List<Card> findByColumnId(Long columnId);

    List<Card> findByCalendarSyncPendingTrue();

    // Cards ativos para o Dashboard, numa consulta só: o JOIN FETCH traz junto coluna, board,
    // empresa e responsáveis, sem uma consulta extra por card. Empresas desativadas ficam de fora.
    // email null = ADMIN (vê tudo); com email, só boards de que a pessoa participa.
    // companyId null = todas as empresas.
    @Query("""
            SELECT DISTINCT c FROM Card c
              JOIN FETCH c.column col
              JOIN FETCH col.board b
              JOIN FETCH b.company comp
              LEFT JOIN FETCH c.assignedUsers
            WHERE (c.isActive IS NULL OR c.isActive = true)
              AND (comp.isActive IS NULL OR comp.isActive = true)
              AND (:companyId IS NULL OR comp.id = :companyId)
              AND (:email IS NULL OR EXISTS (SELECT u FROM Board b2 JOIN b2.users u
                                             WHERE b2 = b AND u.email = :email))
            """)
    List<Card> findForDashboard(@Param("companyId") Long companyId, @Param("email") String email);

    @Query("SELECT c FROM Card c WHERE c.column.board IN (SELECT b FROM Board b JOIN b.users u WHERE u.email = :email)")
    List<Card> findAccessibleByUserEmail(@Param("email") String email);

    @Query("SELECT COUNT(c) FROM Card c JOIN c.column col JOIN col.board b JOIN b.users u WHERE c.id = :cardId AND u.email = :email")
    long countCardAccessForUser(@Param("cardId") Long cardId, @Param("email") String email);

    @Query("SELECT c FROM Card c JOIN c.tags t WHERE t.id = :tagId")
    List<Card> findByTagId(@Param("tagId") Long tagId);

    // Cards do board que têm algum destes usuários como responsável.
    @Query("SELECT DISTINCT c FROM Card c JOIN c.assignedUsers u WHERE c.column.board.id = :boardId AND u.id IN :userIds")
    List<Card> findByBoardIdAndAssignedUserIds(@Param("boardId") Long boardId, @Param("userIds") Collection<Long> userIds);

    // Cards com algum responsável que não é mais membro do board.
    @Query("""
            SELECT DISTINCT c FROM Card c
              JOIN c.assignedUsers u
              JOIN c.column col
              JOIN col.board b
            WHERE u NOT MEMBER OF b.users
            """)
    List<Card> findWithAssigneesOutsideBoard();

    @Modifying
    @Query(value = "DELETE FROM user_card WHERE user_id = :userId", nativeQuery = true)
    void removeUserFromAllCards(@Param("userId") Long userId);
}
