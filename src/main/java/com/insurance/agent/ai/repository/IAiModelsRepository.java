package com.insurance.agent.ai.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.insurance.agent.ai.entity.AiModelsEntity;

public interface IAiModelsRepository
		extends JpaRepository<AiModelsEntity, Long>, JpaSpecificationExecutor<AiModelsEntity> {

	List<AiModelsEntity> findByIsActiveAndDeletedFlagOrderByPriorityAsc(String isActive, String deletedFlag);
}
