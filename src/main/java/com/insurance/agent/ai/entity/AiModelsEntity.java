package com.insurance.agent.ai.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "insurance_agent_ai_models")
//insurance_agent_ai_models
@RequiredArgsConstructor
@Getter
@Data
@Setter
@AllArgsConstructor
public class AiModelsEntity extends BaseEntity {

	// modelId, modelName, priority, isActive

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "model_id")
	private long modelId;

	@Column(name = "model_name", unique = true, length = 500, nullable = false)
	@NotBlank
	private String modelName;

	@Column(name = "priority", length = 1, nullable = false)
	@NotBlank
	private String priority;

	@Column(name = "is_active", length = 1, nullable = false)
	@NotBlank
	private String isActive;

}
