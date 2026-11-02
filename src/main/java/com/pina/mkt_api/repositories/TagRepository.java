package com.pina.mkt_api.repositories;

import com.pina.mkt_api.entities.Tag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TagRepository extends JpaRepository<Tag, Long> {

    List<Tag> findByBoardIdOrderByNameAsc(Long boardId);

    // Tira a tag de todos os cards antes de excluí-la (a tabela CARD_TAG aponta para TAG).
    @Modifying
    @Query(value = "DELETE FROM card_tag WHERE tag_id = :tagId", nativeQuery = true)
    void removeTagFromAllCards(@Param("tagId") Long tagId);
}
