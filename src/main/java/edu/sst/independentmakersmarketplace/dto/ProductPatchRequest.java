package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

/**
 * Partial-update request for a product listing with explicit field-presence tracking.
 *
 * <ul>
 *   <li>Omitted JSON properties leave their corresponding {@code *Present} flag {@code false}
 *       and keep the existing persisted value.</li>
 *   <li>Explicit JSON {@code null} values set {@code *Present} to {@code true} with a {@code null}
 *       value and are rejected with HTTP 400 by {@code ProductService}.</li>
 *   <li>An empty {@code tags} array ({@code []}) is valid and clears all tags.</li>
 *   <li>An empty JSON object ({@code {}}) is a valid no-op.</li>
 * </ul>
 */
public class ProductPatchRequest {

	@Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
	@Size(min = 2, max = 100, message = "must be between 2 and 100 characters")
	private String name;
	private boolean namePresent;

	@Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
	@Size(min = 5, max = 1000, message = "must be between 5 and 1000 characters")
	private String description;
	private boolean descriptionPresent;

	@Size(max = 10, message = "must contain at most 10 tags")
	private List<@NotBlank(message = "must not be blank") @Size(min = 1, max = 40, message = "must be between 1 and 40 characters") String> tags;
	private boolean tagsPresent;

	@Positive(message = "must be a positive integer")
	private Long ownerId;
	private boolean ownerIdPresent;

	public ProductPatchRequest() {
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name == null ? null : name.trim();
		this.namePresent = true;
	}

	public boolean isNamePresent() {
		return namePresent;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description == null ? null : description.trim();
		this.descriptionPresent = true;
	}

	public boolean isDescriptionPresent() {
		return descriptionPresent;
	}

	public List<String> getTags() {
		return tags;
	}

	public void setTags(List<String> tags) {
		this.tags = trimTags(tags);
		this.tagsPresent = true;
	}

	public boolean isTagsPresent() {
		return tagsPresent;
	}

	public Long getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(Long ownerId) {
		this.ownerId = ownerId;
		this.ownerIdPresent = true;
	}

	public boolean isOwnerIdPresent() {
		return ownerIdPresent;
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
