package com.pulse.repository;

import com.pulse.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    Page<Message> findByGroupId(Long groupId, Pageable pageable);

    @Modifying
    @Query("delete from Message m where m.group.id = :groupId")
    int deleteByGroupId(@Param("groupId") Long groupId);

}
