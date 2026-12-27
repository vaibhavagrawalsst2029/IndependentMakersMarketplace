package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

/**
 * Partial-update request for a seller profile with explicit field-presence tracking.
 *
 * <ul>
 *   <li>Omitted JSON properties leave their corresponding {@code *Present} flag {@code false}
 *       and keep the existing persisted value.</li>
 *   <li>Explicit JSON {@code null} values set {@code *Present} to {@code true} with a {@code null}
 *       value and are rejected with HTTP 400 by {@code SellerProfileService}.</li>
 *   <li>An empty {@code tags} array ({@code []}) is valid and clears all tags.</li>
 *   <li>An empty JSON object ({@code {}}) is a valid no-op.</li>
 * </ul>
 */
public class SellerProfilePatchRequest {

	@Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
	@Size(min = 2, max = 100, message = "must be between 2 and 100 characters")
	private String shopName;
	private boolean shopNamePresent;

	@Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
	@Email(message = "must be a valid email address")
	@Size(max = 254, message = "must not exceed 254 characters")
	private String email;
	private boolean emailPresent;

	@Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
	@Size(min = 5, max = 1000, message = "must be between 5 and 1000 characters")
	private String description;
	private boolean descriptionPresent;

	@Size(max = 10, message = "must contain at most 10 tags")
	private List<@NotBlank(message = "must not be blank") @Size(min = 1, max = 40, message = "must be between 1 and 40 characters") String> tags;
	private boolean tagsPresent;

	public SellerProfilePatchRequest() {
	}

	public String getShopName() {
		return shopName;
	}

	public void setShopName(String shopName) {
		this.shopName = shopName == null ? null : shopName.trim();
		this.shopNamePresent = true;
	}

	public boolean isShopNamePresent() {
		return shopNamePresent;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email == null ? null : email.trim();
		this.emailPresent = true;
	}

	public boolean isEmailPresent() {
		return emailPresent;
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
