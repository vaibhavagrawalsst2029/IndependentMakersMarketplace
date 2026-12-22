package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public class ProductReplaceRequest {

	@NotBlank(message = "name must not be blank")
	@Size(max = 255, message = "name must not exceed 255 characters")
	private String name;

	@NotBlank(message = "description must not be blank")
	@Size(max = 2000, message = "description must not exceed 2000 characters")
	private String description;

	@NotEmpty(message = "tags must not be empty")
	private List<@NotBlank(message = "each tag must not be blank") @Size(max = 100, message = "each tag must not exceed 100 characters") String> tags;

	@NotNull(message = "ownerId must not be null")
	private Long ownerId;

	public ProductReplaceRequest() {
	}

	public ProductReplaceRequest(String name, String description, List<String> tags, Long ownerId) {
		this.name = name;
		this.description = description;
		this.tags = tags;
		this.ownerId = ownerId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public List<String> getTags() {
		return tags;
	}

	public void setTags(List<String> tags) {
		this.tags = tags;
	}

	public Long getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(Long ownerId) {
		this.ownerId = ownerId;
	}

}
