package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Partial-update request for a seller profile.
 * Both omitted fields and explicit {@code null} values are ignored so existing
 * persisted values are never overwritten with {@code null}.
 * Any non-null value must satisfy the validation constraints below.
 */
public class SellerProfilePatchRequest {

	@Pattern(regexp = "(?s).*\\S.*", message = "shopName must not be blank")
	@Size(max = 255, message = "shopName must not exceed 255 characters")
	private String shopName;

	@Pattern(regexp = "(?s).*\\S.*", message = "email must not be blank")
	@Email(message = "email must be a valid email address")
	@Size(max = 255, message = "email must not exceed 255 characters")
	private String email;

	@Pattern(regexp = "(?s).*\\S.*", message = "description must not be blank")
	@Size(max = 2000, message = "description must not exceed 2000 characters")
	private String description;

	@Size(min = 1, message = "tags must not be empty")
	private List<@NotBlank(message = "each tag must not be blank") @Size(max = 100, message = "each tag must not exceed 100 characters") String> tags;

	public SellerProfilePatchRequest() {
	}

	public SellerProfilePatchRequest(String shopName, String email, String description, List<String> tags) {
		this.shopName = shopName;
		this.email = email;
		this.description = description;
		this.tags = tags;
	}

	public String getShopName() {
		return shopName;
	}

	public void setShopName(String shopName) {
		this.shopName = shopName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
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

}
