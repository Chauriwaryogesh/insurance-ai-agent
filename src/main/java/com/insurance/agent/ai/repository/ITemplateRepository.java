package com.insurance.agent.ai.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.insurance.agent.ai.entity.TemplateEntity;

@Repository
public interface ITemplateRepository
		extends JpaRepository<TemplateEntity, Long>, JpaSpecificationExecutor<TemplateEntity> {

	@Query(value = "SELECT u FROM TemplateEntity u WHERE u.templateCode = :templateCode AND u.templateType = :templateType AND u.templateStatus = :templateStatus AND u.deletedFlag = :deletedFlag AND u.templateVersion = :templateVersion")
	TemplateEntity findActiveTemplateByCodeAndTypeAndStatusAndVersion(String templateCode, String templateType,
			String templateStatus, String deletedFlag, String templateVersion);
}
