package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public class SellerProfileReplaceRequest {

	@NotBlank(message = "shopName must not be blank")
	@Size(max = 255, message = "shopName must not exceed 255 characters")
	private String shopName;

	@NotBlank(message = "email must not be blank")
	@Email(message = "email must be a valid email address")
	@Size(max = 255, message = "email must not exceed 255 characters")
	private String email;

	@NotBlank(message = "description must not be blank")
	@Size(max = 2000, message = "description must not exceed 2000 characters")
	private String description;

	@NotEmpty(message = "tags must not be empty")
	private List<@NotBlank(message = "each tag must not be blank") @Size(max = 100, message = "each tag must not exceed 100 characters") String> tags;

	public SellerProfileReplaceRequest() {
	}

	public SellerProfileReplaceRequest(String shopName, String email, String description, List<String> tags) {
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
