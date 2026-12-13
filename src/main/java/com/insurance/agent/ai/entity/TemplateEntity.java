package com.insurance.agent.ai.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "insurance_agent_ai_template", uniqueConstraints = {
		@UniqueConstraint(name = "uk_template_code_version_locale", columnNames = { "template_code", "template_version",
				"locale" }) }, indexes = {
						@Index(name = "idx_template_lookup", columnList = "template_code, template_type, template_status") })
@Getter
@Setter
@NoArgsConstructor
public class TemplateEntity extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "template_id")
	private Long templateId;

	@Column(name = "template_code", nullable = false, length = 100)
	private String templateCode;

	@Column(name = "template_name", nullable = false, length = 150)
	private String templateName;

	@Column(name = "template_description", length = 1000)
	private String templateDescription;

	@Column(name = "template_type", nullable = false, length = 50)
	private String templateType;

	@Column(name = "template_format", nullable = false, length = 30)
	private String templateFormat;

	@Lob
	@Column(name = "template_content", nullable = false, columnDefinition = "LONGTEXT")
	private String templateContent;

	@Column(name = "subject_template", length = 500)
	private String subjectTemplate;

	@Column(name = "template_version", nullable = false, length = 20)
	private String templateVersion;

	@Column(name = "template_status", nullable = false, length = 20)
	private String templateStatus;

	@Column(name = "locale", nullable = false, length = 10)
	private String locale = "en-IN";
}