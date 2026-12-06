package com.abhay.lms.repository;

import com.abhay.lms.entity.learning.StudentGroupMemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudentGroupMemberRepository extends JpaRepository<StudentGroupMemberEntity, Long> {
    List<StudentGroupMemberEntity> findByGroupId(Long groupId);
    void deleteByGroupId(Long groupId);
}
