package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Partial-update request for a product listing.
 * Both omitted fields and explicit {@code null} values are ignored so existing
 * persisted values are never overwritten with {@code null}.
 * Any non-null value must satisfy the validation constraints below.
 */
public class ProductPatchRequest {

	@Pattern(regexp = "(?s).*\\S.*", message = "name must not be blank")
	@Size(max = 255, message = "name must not exceed 255 characters")
	private String name;

	@Pattern(regexp = "(?s).*\\S.*", message = "description must not be blank")
	@Size(max = 2000, message = "description must not exceed 2000 characters")
	private String description;

	@Size(min = 1, message = "tags must not be empty")
	private List<@NotBlank(message = "each tag must not be blank") @Size(max = 100, message = "each tag must not exceed 100 characters") String> tags;

	private Long ownerId;

	public ProductPatchRequest() {
	}

	public ProductPatchRequest(String name, String description, List<String> tags, Long ownerId) {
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
