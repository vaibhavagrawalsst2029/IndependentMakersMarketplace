package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

public class SellerProfileReplaceRequest {

	@NotBlank(message = "must not be blank")
	@Size(min = 2, max = 100, message = "must be between 2 and 100 characters")
	private String shopName;

	@NotBlank(message = "must not be blank")
	@Email(message = "must be a valid email address")
	@Size(max = 254, message = "must not exceed 254 characters")
	private String email;

	@NotBlank(message = "must not be blank")
	@Size(min = 5, max = 1000, message = "must be between 5 and 1000 characters")
	private String description;

	@NotNull(message = "must not be null")
	@Size(max = 10, message = "must contain at most 10 tags")
	private List<@NotBlank(message = "must not be blank") @Size(min = 1, max = 40, message = "must be between 1 and 40 characters") String> tags;

	public SellerProfileReplaceRequest() {
	}

	public SellerProfileReplaceRequest(String shopName, String email, String description, List<String> tags) {
		setShopName(shopName);
		setEmail(email);
		setDescription(description);
		setTags(tags);
	}

	public String getShopName() {
		return shopName;
	}

	public void setShopName(String shopName) {
		this.shopName = shopName == null ? null : shopName.trim();
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email == null ? null : email.trim();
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
