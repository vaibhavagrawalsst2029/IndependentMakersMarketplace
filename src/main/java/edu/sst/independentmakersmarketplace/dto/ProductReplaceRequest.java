package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

public class ProductReplaceRequest {

	@NotBlank(message = "must not be blank")
	@Size(min = 2, max = 100, message = "must be between 2 and 100 characters")
	private String name;

	@NotBlank(message = "must not be blank")
	@Size(min = 5, max = 1000, message = "must be between 5 and 1000 characters")
	private String description;

	@NotNull(message = "must not be null")
	@Size(max = 10, message = "must contain at most 10 tags")
	private List<@NotBlank(message = "must not be blank") @Size(min = 1, max = 40, message = "must be between 1 and 40 characters") String> tags;

	@NotNull(message = "must not be null")
	@Positive(message = "must be a positive integer")
	private Long ownerId;

	public ProductReplaceRequest() {
	}

	public ProductReplaceRequest(String name, String description, List<String> tags, Long ownerId) {
		setName(name);
		setDescription(description);
		setTags(tags);
		setOwnerId(ownerId);
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name == null ? null : name.trim();
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description == null ? null : description.trim();
	}

	public List<String> getTags() {
		return tags;
	}

	public void setTags(List<String> tags) {
		this.tags = trimTags(tags);
	}

	public Long getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(Long ownerId) {
		this.ownerId = ownerId;
	}

	private static List<String> trimTags(List<String> rawTags) {
		if (rawTags == null) {
			return null;
		}
		List<String> trimmed = new ArrayList<>(rawTags.size());
		for (String tag : rawTags) {
			trimmed.add(tag == null ? null : tag.trim());
		}
		return trimmed;
	}

}
