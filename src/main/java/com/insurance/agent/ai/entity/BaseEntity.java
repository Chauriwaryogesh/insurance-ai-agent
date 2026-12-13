package com.insurance.agent.ai.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;


@Getter
@Setter
@ToString
@MappedSuperclass
public abstract class BaseEntity {

	@Column(name = "deleted_flag", length = 1, nullable = false)
	private String deletedFlag = "N";
	
	@Column(name = "created_by", length = 100)
	private String createdBy;

	@Column(name = "updated_by", length = 100)
	private String updatedBy;

	@Column(name = "created_time", updatable = false)
	private LocalDateTime createdTime;

	@Column(name = "updated_time")
	private LocalDateTime updatedTime;

	@PrePersist
	protected void onCreate() {
		this.createdTime = LocalDateTime.now();
		this.updatedTime = this.createdTime;
	}

	@PreUpdate
	protected void onUpdate() {
		this.updatedTime = LocalDateTime.now();
	}
}
